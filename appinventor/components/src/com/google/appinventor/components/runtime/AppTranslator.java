// -*- mode: java; c-basic-offset: 2; -*-
// Copyright 2026 CapForge Studio
// Released under the Apache License, Version 2.0
// http://www.apache.org/licenses/LICENSE-2.0

package com.google.appinventor.components.runtime;

import com.google.appinventor.components.annotations.DesignerComponent;
import com.google.appinventor.components.annotations.DesignerProperty;
import com.google.appinventor.components.annotations.PropertyCategory;
import com.google.appinventor.components.annotations.SimpleEvent;
import com.google.appinventor.components.annotations.SimpleFunction;
import com.google.appinventor.components.annotations.SimpleObject;
import com.google.appinventor.components.annotations.SimpleProperty;
import com.google.appinventor.components.common.ComponentCategory;
import com.google.appinventor.components.common.PropertyTypeConstants;
import com.google.appinventor.components.common.YaVersion;
import com.google.appinventor.components.runtime.util.MediaUtil;
import com.google.appinventor.components.runtime.util.OnInitializeListener;
import com.google.appinventor.components.runtime.util.YailDictionary;
import com.google.appinventor.components.runtime.util.YailList;

import java.io.ByteArrayOutputStream;
import java.io.InputStream;
import java.lang.reflect.Method;
import java.util.ArrayList;
import java.util.HashMap;
import java.util.Iterator;
import java.util.List;
import java.util.Locale;
import java.util.Map;
import java.util.WeakHashMap;

import org.json.JSONObject;

/**
 * Translates the texts of the app's components into other languages while the app runs.
 * The app is written in one language (DefaultLanguage). For each other language the app
 * holds a table from each original text to its translation, in a JSON file or added with
 * blocks. SetLanguage changes every Text, Hint and Title on the screen at once and can be
 * called again to switch back.
 */
@DesignerComponent(version = YaVersion.APPTRANSLATOR_COMPONENT_VERSION,
    description = "Translates the texts of the app's components (Text, Hint, Title and list "
        + "items) into another language while the app runs. Load the translations from a "
        + "JSON media file such as {\"en\": {\"Olá\": \"Hello\"}, \"es\": {\"Olá\": \"Hola\"}} "
        + "or add them with blocks, then call SetLanguage.",
    category = ComponentCategory.USERINTERFACE,
    nonVisible = true,
    iconName = "images/appTranslator.svg")
@SimpleObject
public class AppTranslator extends AndroidNonvisibleComponent implements OnInitializeListener {

  private static final String[] TEXT_PROPERTIES = {"Text", "Hint", "Title", "Message"};
  private static final String LIST_PROPERTY = "ElementsFromString";

  private final Map<String, Map<String, String>> tables = new HashMap<>();
  private final Map<Component, Map<String, String>> originals = new WeakHashMap<>();
  private String defaultLanguage = "pt";
  private String language = "pt";
  private String file = "";
  private boolean followDevice = true;

  public AppTranslator(ComponentContainer container) {
    super(container.$form());
    form.registerForOnInitialize(this);
  }

  @Override
  public void onInitialize() {
    if (followDevice) {
      String device = DeviceLanguage();
      if (hasLanguage(device) && !device.equals(language)) {
        SetLanguage(device);
      }
    }
  }

  private static String norm(String lang) {
    String l = lang == null ? "" : lang.trim().replace('_', '-').toLowerCase(Locale.ROOT);
    return l;
  }

  private boolean hasLanguage(String lang) {
    String l = norm(lang);
    return l.equals(defaultLanguage) || tables.containsKey(l)
        || (l.contains("-") && tables.containsKey(l.substring(0, l.indexOf('-'))));
  }

  private Map<String, String> table(String lang) {
    String l = norm(lang);
    Map<String, String> t = tables.get(l);
    if (t == null && l.contains("-")) {
      t = tables.get(l.substring(0, l.indexOf('-')));
    }
    return t;
  }

  private String translate(String text, Map<String, String> t) {
    if (text == null || t == null) {
      return text;
    }
    String found = t.get(text);
    if (found == null) {
      found = t.get(text.trim());
    }
    return found == null ? text : found;
  }

  private static Method find(Object target, String name, Class<?>... types) {
    try {
      return target.getClass().getMethod(name, types);
    } catch (NoSuchMethodException e) {
      return null;
    }
  }

  private void translateComponent(Component component, Map<String, String> t) {
    Map<String, String> saved = originals.get(component);
    if (saved == null) {
      saved = new HashMap<>();
      originals.put(component, saved);
    }
    List<String> names = new ArrayList<>();
    for (String n : TEXT_PROPERTIES) {
      names.add(n);
    }
    names.add(LIST_PROPERTY);
    for (String name : names) {
      Method getter = find(component, name);
      Method setter = find(component, name, String.class);
      if (getter == null || setter == null || getter.getReturnType() != String.class) {
        continue;
      }
      try {
        if (!saved.containsKey(name)) {
          saved.put(name, (String) getter.invoke(component));
        }
        String original = saved.get(name);
        String value;
        if (LIST_PROPERTY.equals(name)) {
          StringBuilder b = new StringBuilder();
          for (String item : original.split(",", -1)) {
            if (b.length() > 0) {
              b.append(',');
            }
            b.append(translate(item.trim(), t));
          }
          value = original.isEmpty() ? original : b.toString();
        } else {
          value = translate(original, t);
        }
        setter.invoke(component, value);
      } catch (Exception e) {
        // a property that cannot be read or written is left as it is
      }
    }
  }

  private void walk(Component component, Map<String, String> t) {
    if (component != this) {
      translateComponent(component, t);
    }
    if (component instanceof ComponentContainer) {
      for (Component child : new ArrayList<Component>(
          ((ComponentContainer) component).getChildren())) {
        walk(child, t);
      }
    }
  }

  private void addTable(String lang, Map<?, ?> entries) {
    String l = norm(lang);
    Map<String, String> t = tables.get(l);
    if (t == null) {
      t = new HashMap<>();
      tables.put(l, t);
    }
    for (Map.Entry<?, ?> e : entries.entrySet()) {
      t.put(String.valueOf(e.getKey()), String.valueOf(e.getValue()));
    }
  }

  private void loadJson(String json) throws Exception {
    JSONObject root = new JSONObject(json);
    Iterator<String> langs = root.keys();
    while (langs.hasNext()) {
      String lang = langs.next();
      JSONObject entries = root.getJSONObject(lang);
      Map<String, String> map = new HashMap<>();
      Iterator<String> keys = entries.keys();
      while (keys.hasNext()) {
        String k = keys.next();
        map.put(k, entries.getString(k));
      }
      addTable(lang, map);
    }
  }

  /**
   * The language the app is written in, like pt or en.
   */
  @DesignerProperty(editorType = PropertyTypeConstants.PROPERTY_TYPE_STRING, defaultValue = "pt")
  @SimpleProperty(description = "The language the app is written in, like pt or en.")
  public void DefaultLanguage(String lang) {
    boolean same = language.equals(defaultLanguage);
    defaultLanguage = norm(lang).isEmpty() ? "pt" : norm(lang);
    if (same) {
      language = defaultLanguage;
    }
  }

  @SimpleProperty(category = PropertyCategory.BEHAVIOR)
  public String DefaultLanguage() {
    return defaultLanguage;
  }

  /**
   * A JSON media file with the translations, one table per language.
   */
  @DesignerProperty(editorType = PropertyTypeConstants.PROPERTY_TYPE_ASSET, defaultValue = "")
  @SimpleProperty(description = "A JSON media file with the translations, one table per "
      + "language, like {\"en\": {\"Olá\": \"Hello\"}}.")
  public void TranslationsFile(String path) {
    file = path == null ? "" : path;
    if (file.isEmpty()) {
      return;
    }
    try {
      InputStream in = MediaUtil.openMedia(form, file);
      ByteArrayOutputStream out = new ByteArrayOutputStream();
      byte[] buf = new byte[8192];
      int n;
      while ((n = in.read(buf)) > 0) {
        out.write(buf, 0, n);
      }
      in.close();
      loadJson(out.toString("UTF-8"));
    } catch (Exception e) {
      ErrorOccurred("Could not read the translations file: " + e.getMessage());
    }
  }

  @SimpleProperty(category = PropertyCategory.BEHAVIOR)
  public String TranslationsFile() {
    return file;
  }

  /**
   * When the app starts, show it in the phone's language if there are translations for it.
   */
  @DesignerProperty(editorType = PropertyTypeConstants.PROPERTY_TYPE_BOOLEAN,
      defaultValue = "True")
  @SimpleProperty(description = "When the app starts, show it in the phone's language if "
      + "there are translations for it.")
  public void FollowDeviceLanguage(boolean value) {
    followDevice = value;
  }

  @SimpleProperty(category = PropertyCategory.BEHAVIOR)
  public boolean FollowDeviceLanguage() {
    return followDevice;
  }

  @SimpleProperty(category = PropertyCategory.BEHAVIOR,
      description = "The language the app shows now.")
  public String Language() {
    return language;
  }

  @SimpleProperty(category = PropertyCategory.BEHAVIOR,
      description = "The phone's language, like pt-br or en-us.")
  public String DeviceLanguage() {
    Locale l = Locale.getDefault();
    String c = l.getCountry();
    return norm(l.getLanguage() + (c.isEmpty() ? "" : "-" + c));
  }

  @SimpleProperty(category = PropertyCategory.BEHAVIOR,
      description = "The languages that have translations, with the DefaultLanguage first.")
  public YailList Languages() {
    List<String> all = new ArrayList<>();
    all.add(defaultLanguage);
    for (String l : tables.keySet()) {
      if (!l.equals(defaultLanguage)) {
        all.add(l);
      }
    }
    return YailList.makeList(all);
  }

  @SimpleFunction(description = "Shows every text of the screen in the given language. "
      + "Use the DefaultLanguage to go back to the original texts.")
  public void SetLanguage(String lang) {
    String l = norm(lang);
    Map<String, String> t = l.equals(defaultLanguage) ? null : table(l);
    if (t == null && !l.equals(defaultLanguage)) {
      ErrorOccurred("There are no translations for " + lang + ".");
      return;
    }
    language = l;
    walk(form, t == null ? new HashMap<String, String>() : t);
    String title = form.Title();
    Map<String, String> saved = originals.get(form);
    if (saved != null && saved.containsKey("Title") && title != null) {
      form.Title(translate(saved.get("Title"), t));
    }
    LanguageChanged(l);
  }

  @SimpleFunction(description = "Translates the texts of one component, such as one made "
      + "with DynamicComponents, into the language shown now.")
  public void TranslateComponent(Component component) {
    if (component == null) {
      return;
    }
    Map<String, String> t = language.equals(defaultLanguage) ? null : table(language);
    walk(component, t == null ? new HashMap<String, String>() : t);
  }

  @SimpleFunction(description = "Returns the text in the language shown now, or the text "
      + "itself when it has no translation.")
  public String Translate(String text) {
    return language.equals(defaultLanguage) ? text : translate(text, table(language));
  }

  @SimpleFunction(description = "Adds one translation: in the given language, original "
      + "becomes translated.")
  public void AddTranslation(String lang, String original, String translated) {
    Map<String, String> m = new HashMap<>();
    m.put(original, translated);
    addTable(lang, m);
  }

  @SimpleFunction(description = "Adds many translations for one language from a dictionary "
      + "that goes from each original text to its translation.")
  public void AddTranslations(String lang, YailDictionary translations) {
    if (translations != null) {
      addTable(lang, translations);
    }
  }

  @SimpleFunction(description = "Adds translations from JSON text, one table per language.")
  public void LoadTranslations(String json) {
    try {
      loadJson(json);
    } catch (Exception e) {
      ErrorOccurred("The translations are not valid JSON: " + e.getMessage());
    }
  }

  @SimpleEvent(description = "The app now shows the given language.")
  public void LanguageChanged(String language) {
    EventDispatcher.dispatchEvent(this, "LanguageChanged", language);
  }

  @SimpleEvent(description = "Something went wrong, such as a file that could not be read.")
  public void ErrorOccurred(String message) {
    EventDispatcher.dispatchEvent(this, "ErrorOccurred", message);
  }
}
