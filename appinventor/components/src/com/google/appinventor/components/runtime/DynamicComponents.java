// -*- mode: java; c-basic-offset: 2; -*-
// Copyright 2026 the CapForge Studio contributors
// Based on DynamicComponents by Francisco Iago Lira Passos
// Released under the Apache License, Version 2.0
// http://www.apache.org/licenses/LICENSE-2.0

package com.google.appinventor.components.runtime;

import android.os.Handler;
import android.os.Looper;
import android.util.Log;
import android.view.View;
import android.view.ViewGroup;

import com.google.appinventor.components.annotations.DesignerComponent;
import com.google.appinventor.components.annotations.DesignerProperty;
import com.google.appinventor.components.annotations.PropertyCategory;
import com.google.appinventor.components.annotations.SimpleEvent;
import com.google.appinventor.components.annotations.SimpleFunction;
import com.google.appinventor.components.annotations.SimpleObject;
import com.google.appinventor.components.annotations.SimpleProperty;
import com.google.appinventor.components.common.ComponentCategory;
import com.google.appinventor.components.common.OptionList;
import com.google.appinventor.components.common.PropertyTypeConstants;
import com.google.appinventor.components.common.YaVersion;
import com.google.appinventor.components.runtime.util.YailDictionary;
import com.google.appinventor.components.runtime.util.YailList;

import java.lang.reflect.Constructor;
import java.lang.reflect.InvocationTargetException;
import java.lang.reflect.Method;
import java.util.ArrayList;
import java.util.LinkedHashMap;
import java.util.List;
import java.util.Map;

/**
 * Creates any visible component while the app runs: buttons, labels, text boxes,
 * arrangements, images, sliders, lists and the rest, or copies of a component
 * made in the Designer. Each new component gets an id. Its properties come
 * from a dictionary, and the "any component" blocks and events work with it.
 */
@DesignerComponent(version = YaVersion.DYNAMICCOMPONENTS_COMPONENT_VERSION,
    description = "Creates components while the app runs. Create makes any visible "
        + "component (Button, Label, TextBox, VerticalArrangement, Image, ...) inside an "
        + "arrangement or the Screen, with its properties in a dictionary. Copy duplicates a "
        + "component made in the Designer. Use the \"any component\" event blocks, such as "
        + "when any Button.Click, to handle events of the new components. To create a type that "
        + "is not in the Designer, such as Map or YouTubePlayer, list it in IncludeComponents so "
        + "the app gets its permissions and libraries.",
    category = ComponentCategory.LAYOUT,
    nonVisible = true,
    iconName = "images/dynamicComponents.svg")
@SimpleObject
public final class DynamicComponents extends AndroidNonvisibleComponent {

  private static final String LOG_TAG = "DynamicComponents";
  private static final String RUNTIME_PACKAGE = "com.google.appinventor.components.runtime.";

  private final Map<String, Component> byId = new LinkedHashMap<>();
  private final Map<Component, String> idOf = new LinkedHashMap<>();
  private final Handler handler = new Handler(Looper.getMainLooper());
  private int counter = 0;

  public DynamicComponents(ComponentContainer container) {
    super(container.$form());
  }

  // ------------------------------------------------------------ creating

  @SimpleFunction(description = "Creates a component of the given type (for example \"Button\", "
      + "\"Label\" or \"VerticalArrangement\") inside an arrangement or the Screen. Give it an id, "
      + "or leave the id empty to get one made for you. Properties is a dictionary of property "
      + "names and values, such as Text, BackgroundColor, Width (\"fill\", \"auto\", \"50%\" or "
      + "pixels) and FontSize. Returns the new component.")
  public Object Create(Component in, String type, String id, YailDictionary properties) {
    ComponentContainer parent = containerOf(in);
    if (parent == null) {
      error("Create", "\"in\" must be an arrangement or the Screen");
      return null;
    }
    String key = newId(id);
    if (key == null) {
      return null;
    }
    Component made;
    try {
      made = construct(type, parent);
    } catch (Exception e) {
      error("Create", "Can't create " + type + ": " + message(e));
      return null;
    }
    register(key, made);
    applyAll(made, properties, "Create");
    Created(key, made, made.getClass().getSimpleName());
    return made;
  }

  @SimpleFunction(description = "Creates a copy of a component, with the same type and Designer "
      + "properties, inside an arrangement or the Screen. Changes is a dictionary of properties "
      + "to set on the copy (it can be empty). Copies of arrangements include their children. "
      + "Returns the new component.")
  public Object Copy(Component component, Component in, String id, YailDictionary changes) {
    ComponentContainer parent = containerOf(in);
    if (component == null || parent == null) {
      error("Copy", "Give a component and an arrangement or the Screen");
      return null;
    }
    String key = newId(id);
    if (key == null) {
      return null;
    }
    Component made;
    try {
      made = copy(component, parent, key);
    } catch (Exception e) {
      error("Copy", "Can't copy " + component.getClass().getSimpleName() + ": " + message(e));
      return null;
    }
    applyAll(made, changes, "Copy");
    Created(key, made, made.getClass().getSimpleName());
    return made;
  }

  @SimpleFunction(description = "Returns a dictionary with the Designer properties of a "
      + "component type and their default values, ready to change and pass to Create.")
  public YailDictionary PropertiesOf(String type) {
    YailDictionary dict = new YailDictionary();
    Class<?> cls = classFor(type);
    if (cls == null) {
      error("PropertiesOf", "Unknown component type " + type);
      return dict;
    }
    if (AndroidViewComponent.class.isAssignableFrom(cls)) {
      dict.put("Width", "auto");
      dict.put("Height", "auto");
    }
    for (Method m : cls.getMethods()) {
      DesignerProperty dp = m.getAnnotation(DesignerProperty.class);
      if (dp == null || m.getParameterTypes().length != 1 || isAsset(dp.editorType())) {
        continue;
      }
      dict.put(m.getName(), designerDefault(dp));
    }
    return dict;
  }

  // ------------------------------------------------------------ properties

  @SimpleFunction(description = "Sets the properties in the dictionary on a component.")
  public void SetProperties(Component component, YailDictionary properties) {
    if (component != null) {
      applyAll(component, properties, "SetProperties");
    }
  }

  @SimpleFunction(description = "Sets one property of a component by its name.")
  public void SetProperty(Component component, String name, Object value) {
    if (component == null) {
      return;
    }
    try {
      setProperty(component, name, value);
    } catch (Exception e) {
      error("SetProperty", name + ": " + message(e));
    }
  }

  @SimpleFunction(description = "Returns the value of a property of a component by its name.")
  public Object GetProperty(Component component, String name) {
    if (component == null) {
      return "";
    }
    Method getter = findMethod(component.getClass(), name, 0, true);
    if (getter == null) {
      error("GetProperty", component.getClass().getSimpleName() + " has no property " + name);
      return "";
    }
    try {
      Object v = getter.invoke(component);
      return toYail(v);
    } catch (Exception e) {
      error("GetProperty", name + ": " + message(e));
      return "";
    }
  }

  @SimpleFunction(description = "Calls a method of a component by its name, with a list of "
      + "arguments, and returns its result.")
  public Object CallMethod(Component component, String method, YailList arguments) {
    if (component == null) {
      return "";
    }
    int n = arguments == null ? 0 : arguments.size();
    Method m = findFunction(component.getClass(), method, n);
    if (m == null) {
      error("CallMethod", component.getClass().getSimpleName() + " has no method " + method
          + " with " + n + " arguments");
      return "";
    }
    Class<?>[] types = m.getParameterTypes();
    Object[] args = new Object[n];
    try {
      for (int i = 0; i < n; i++) {
        args[i] = coerce(arguments.getObject(i), types[i], method);
      }
      return toYail(m.invoke(component, args));
    } catch (Exception e) {
      error("CallMethod", method + ": " + message(e));
      return "";
    }
  }

  // ------------------------------------------------------------ finding

  @SimpleFunction(description = "Returns the component with this id, or an empty text if there "
      + "is none.")
  public Object GetComponent(String id) {
    Component c = byId.get(id);
    return c == null ? "" : c;
  }

  @SimpleFunction(description = "Returns the id of a component made by this DynamicComponents, "
      + "or an empty text.")
  public String GetId(Component component) {
    String id = idOf.get(component);
    return id == null ? "" : id;
  }

  @SimpleFunction(description = "Tells whether a component with this id exists.")
  public boolean Exists(String id) {
    return byId.containsKey(id);
  }

  @SimpleFunction(description = "Returns the type of a component, such as Button.")
  public String TypeOf(Component component) {
    return component == null ? "" : component.getClass().getSimpleName();
  }

  @SimpleFunction(description = "Returns the ids of the components made inside an arrangement "
      + "(or the Screen), in order.")
  public YailList IdsIn(Component in) {
    List<String> out = new ArrayList<>();
    ComponentContainer parent = containerOf(in);
    if (parent != null) {
      for (Component child : parent.getChildren()) {
        String id = idOf.get(child);
        if (id != null) {
          out.add(id);
        }
      }
    }
    return YailList.makeList(out);
  }

  private String includeComponents = "";

  /**
   * Component types, separated by commas, to put in the app even though no component of that
   * type is in the Designer, so that Create can make them with their permissions and libraries.
   */
  @DesignerProperty(editorType = PropertyTypeConstants.PROPERTY_TYPE_TEXTAREA, defaultValue = "")
  @SimpleProperty(userVisible = false, description = "Component types, separated by commas, "
      + "to put in the app even though none is in the Designer, for example Map, YouTubePlayer, "
      + "DashboardChart. The build adds their permissions and libraries.")
  public void IncludeComponents(String types) {
    includeComponents = types == null ? "" : types;
  }

  @SimpleProperty(category = PropertyCategory.BEHAVIOR,
      description = "The component types added to the app for Create.")
  public String IncludeComponents() {
    return includeComponents;
  }

  @SimpleProperty(description = "The ids of all the components that exist, in the order they "
      + "were made.")
  public YailList Ids() {
    return YailList.makeList(new ArrayList<>(byId.keySet()));
  }

  @SimpleProperty(description = "How many components exist.")
  public int Count() {
    return byId.size();
  }

  // ------------------------------------------------------------ moving and removing

  @SimpleFunction(description = "Moves a component to another arrangement (or the Screen), at "
      + "the end.")
  public void Move(Component component, Component in) {
    ComponentContainer parent = containerOf(in);
    if (!(component instanceof AndroidViewComponent) || parent == null) {
      error("Move", "Give a visible component and an arrangement or the Screen");
      return;
    }
    AndroidViewComponent view = (AndroidViewComponent) component;
    detach(view);
    parent.$add(view);
  }

  @SimpleFunction(description = "Removes the component with this id, and the components inside "
      + "it.")
  public void Remove(String id) {
    Component c = byId.get(id);
    if (c != null) {
      removeComponent(c);
    }
  }

  @SimpleFunction(description = "Removes a component made by this DynamicComponents.")
  public void RemoveComponent(Component component) {
    if (component != null && idOf.containsKey(component)) {
      removeComponent(component);
    }
  }

  @SimpleFunction(description = "Removes every component made by this DynamicComponents.")
  public void RemoveAll() {
    for (Component c : new ArrayList<>(byId.values())) {
      if (idOf.containsKey(c)) {
        removeComponent(c);
      }
    }
  }

  // ------------------------------------------------------------ events

  @SimpleEvent(description = "A component was created by Create or Copy.")
  public void Created(String id, Object component, String type) {
    EventDispatcher.dispatchEvent(this, "Created", id, component, type);
  }

  @SimpleEvent(description = "A component was removed.")
  public void Removed(String id) {
    EventDispatcher.dispatchEvent(this, "Removed", id);
  }

  @SimpleEvent(description = "Something went wrong, for example an unknown type or property.")
  public void ErrorOccurred(String function, String message) {
    if (!EventDispatcher.dispatchEvent(this, "ErrorOccurred", function, message)) {
      form.dispatchErrorOccurredEvent(this, function,
          com.google.appinventor.components.runtime.util.ErrorMessages.ERROR_EXTENSION_ERROR,
          0, LOG_TAG, message);
    }
  }

  // ------------------------------------------------------------ internals

  private void error(String function, String message) {
    Log.w(LOG_TAG, function + ": " + message);
    ErrorOccurred(function, message);
  }

  private static String message(Throwable e) {
    while ((e instanceof InvocationTargetException || e.getCause() != null && e.getMessage() == null)
        && e.getCause() != null) {
      e = e.getCause();
    }
    return e.getMessage() == null ? e.getClass().getSimpleName() : e.getMessage();
  }

  private String newId(String id) {
    String key = id == null ? "" : id.trim();
    if (key.isEmpty()) {
      do {
        key = "dyn" + (++counter);
      } while (byId.containsKey(key));
    } else if (byId.containsKey(key)) {
      error("Create", "The id " + key + " is already used");
      return null;
    }
    return key;
  }

  private void register(String id, Component c) {
    byId.put(id, c);
    idOf.put(c, id);
  }

  private ComponentContainer containerOf(Component in) {
    if (in instanceof ComponentContainer) {
      return (ComponentContainer) in;
    }
    if (in == null) {
      return null;
    }
    return null;
  }

  private static Class<?> classFor(String type) {
    String name = type == null ? "" : type.trim();
    if (name.isEmpty()) {
      return null;
    }
    String[] candidates = name.indexOf('.') >= 0
        ? new String[] {name} : new String[] {RUNTIME_PACKAGE + name};
    for (String c : candidates) {
      try {
        Class<?> cls = Class.forName(c);
        if (Component.class.isAssignableFrom(cls)) {
          return cls;
        }
      } catch (ClassNotFoundException e) {
        // try the next one
      }
    }
    return null;
  }

  private Component construct(String type, ComponentContainer parent) throws Exception {
    Class<?> cls = classFor(type);
    if (cls == null) {
      throw new IllegalArgumentException("unknown component type");
    }
    if (!AndroidViewComponent.class.isAssignableFrom(cls)) {
      throw new IllegalArgumentException("only visible components can be created");
    }
    Constructor<?> ctor = cls.getConstructor(ComponentContainer.class);
    return (Component) ctor.newInstance(parent);
  }

  private Component copy(Component source, ComponentContainer parent, String id) throws Exception {
    Component made = construct(source.getClass().getName(), parent);
    register(id, made);
    for (Method setter : source.getClass().getMethods()) {
      DesignerProperty dp = setter.getAnnotation(DesignerProperty.class);
      if (dp == null || setter.getParameterTypes().length != 1) {
        continue;
      }
      Method getter = findMethod(source.getClass(), setter.getName(), 0, true);
      if (getter == null) {
        continue;
      }
      try {
        Object v = getter.invoke(source);
        if (v != null && setter.getParameterTypes()[0].isInstance(v)
            || v != null && setter.getParameterTypes()[0].isPrimitive()) {
          setter.invoke(made, v);
        }
      } catch (Exception e) {
        Log.d(LOG_TAG, "Copy skipped " + setter.getName() + ": " + message(e));
      }
    }
    if (source instanceof AndroidViewComponent) {
      AndroidViewComponent s = (AndroidViewComponent) source;
      AndroidViewComponent d = (AndroidViewComponent) made;
      if (s.getLastSetWidth() != Component.LENGTH_UNKNOWN) {
        d.Width(s.getLastSetWidth());
      }
      if (s.getLastSetHeight() != Component.LENGTH_UNKNOWN) {
        d.Height(s.getLastSetHeight());
      }
      d.Visible(s.Visible());
    }
    if (source instanceof ComponentContainer && made instanceof ComponentContainer) {
      int i = 0;
      for (Component child : new ArrayList<>(((ComponentContainer) source).getChildren())) {
        if (child instanceof AndroidViewComponent) {
          String childId = id + "_" + (++i);
          while (byId.containsKey(childId)) {
            childId = id + "_" + (++i);
          }
          copy(child, (ComponentContainer) made, childId);
        }
      }
    }
    return made;
  }

  private void applyAll(Component c, YailDictionary props, String function) {
    if (props == null) {
      return;
    }
    for (Map.Entry<Object, Object> e : props.entrySet()) {
      String name = String.valueOf(e.getKey());
      try {
        setProperty(c, name, e.getValue());
      } catch (Exception ex) {
        error(function, name + ": " + message(ex));
      }
    }
  }

  private void setProperty(Component c, String name, Object value) throws Exception {
    if (c instanceof AndroidViewComponent && ("Width".equals(name) || "Height".equals(name))) {
      int len = length(value);
      if ("Width".equals(name)) {
        ((AndroidViewComponent) c).Width(len);
      } else {
        ((AndroidViewComponent) c).Height(len);
      }
      return;
    }
    Method setter = findMethod(c.getClass(), name, 1, true);
    if (setter == null) {
      throw new IllegalArgumentException(c.getClass().getSimpleName() + " has no property " + name);
    }
    setter.invoke(c, coerce(value, setter.getParameterTypes()[0], name));
  }

  /** "fill", "auto", "50%" or pixels. */
  private static int length(Object value) {
    if (value instanceof Number) {
      return ((Number) value).intValue();
    }
    String s = String.valueOf(value).trim().toLowerCase();
    if (s.equals("fill") || s.equals("fill parent") || s.equals("100%")) {
      return Component.LENGTH_FILL_PARENT;
    }
    if (s.equals("auto") || s.equals("automatic") || s.isEmpty()) {
      return Component.LENGTH_PREFERRED;
    }
    if (s.endsWith("%")) {
      int p = (int) Math.round(Double.parseDouble(s.substring(0, s.length() - 1).trim()));
      return Component.LENGTH_PERCENT_TAG - Math.max(0, Math.min(100, p));
    }
    if (s.endsWith("px")) {
      s = s.substring(0, s.length() - 2).trim();
    }
    return (int) Math.round(Double.parseDouble(s));
  }

  private static Method findMethod(Class<?> cls, String name, int params, boolean property) {
    Method fallback = null;
    for (Method m : cls.getMethods()) {
      if (!m.getName().equals(name) || m.getParameterTypes().length != params) {
        continue;
      }
      if (!property || m.isAnnotationPresent(SimpleProperty.class)) {
        // Prefer the int/String form over an OptionList form of the same property.
        if (params == 1 && OptionList.class.isAssignableFrom(m.getParameterTypes()[0])) {
          fallback = m;
          continue;
        }
        return m;
      }
    }
    return fallback;
  }

  private static Method findFunction(Class<?> cls, String name, int params) {
    for (Method m : cls.getMethods()) {
      if (m.getName().equals(name) && m.getParameterTypes().length == params
          && m.isAnnotationPresent(SimpleFunction.class)) {
        return m;
      }
    }
    return null;
  }

  private Object coerce(Object value, Class<?> type, String name) {
    if (value == null) {
      return null;
    }
    if (type == String.class) {
      if (value instanceof YailList) {
        StringBuilder sb = new StringBuilder();
        YailList l = (YailList) value;
        for (int i = 0; i < l.size(); i++) {
          if (i > 0) {
            sb.append(',');
          }
          sb.append(String.valueOf(l.getObject(i)));
        }
        return sb.toString();
      }
      if (value instanceof Double && ((Double) value) == Math.rint((Double) value)) {
        return String.valueOf(((Double) value).longValue());
      }
      return value.toString();
    }
    if (type == int.class || type == Integer.class) {
      return (int) number(value);
    }
    if (type == long.class || type == Long.class) {
      return (long) number(value);
    }
    if (type == float.class || type == Float.class) {
      return (float) number(value);
    }
    if (type == double.class || type == Double.class) {
      return number(value);
    }
    if (type == boolean.class || type == Boolean.class) {
      if (value instanceof Boolean) {
        return value;
      }
      String s = value.toString().trim();
      return s.equalsIgnoreCase("true") || s.equals("1") || s.equalsIgnoreCase("yes");
    }
    if (type == YailList.class) {
      if (value instanceof YailList) {
        return value;
      }
      if (value instanceof List) {
        return YailList.makeList((List<?>) value);
      }
      List<String> parts = new ArrayList<>();
      for (String p : value.toString().split(",")) {
        parts.add(p.trim());
      }
      return YailList.makeList(parts);
    }
    if (type == YailDictionary.class && value instanceof YailDictionary) {
      return value;
    }
    if (Component.class.isAssignableFrom(type) && value instanceof String) {
      Component c = byId.get(value);
      if (c != null) {
        return c;
      }
    }
    if (type.isEnum() && OptionList.class.isAssignableFrom(type) && !type.isInstance(value)) {
      for (Object constant : type.getEnumConstants()) {
        Object under = ((OptionList<?>) constant).toUnderlyingValue();
        if (String.valueOf(under).equalsIgnoreCase(String.valueOf(value))
            || ((Enum<?>) constant).name().equalsIgnoreCase(String.valueOf(value))
            || value instanceof Number && under instanceof Number
                && ((Number) under).doubleValue() == ((Number) value).doubleValue()) {
          return constant;
        }
      }
    }
    return value;
  }

  /** Numbers, numeric text, and colors as "#RRGGBB", "#AARRGGBB" or "&HAARRGGBB". */
  private static double number(Object value) {
    if (value instanceof Number) {
      return ((Number) value).doubleValue();
    }
    if (value instanceof Boolean) {
      return ((Boolean) value) ? 1 : 0;
    }
    String s = value.toString().trim();
    String hex = null;
    if (s.startsWith("#")) {
      hex = s.substring(1);
    } else if (s.regionMatches(true, 0, "&H", 0, 2)) {
      hex = s.substring(2);
    }
    if (hex != null) {
      if (hex.length() == 3) {
        hex = "" + hex.charAt(0) + hex.charAt(0) + hex.charAt(1) + hex.charAt(1)
            + hex.charAt(2) + hex.charAt(2);
      }
      if (hex.length() == 6) {
        hex = "FF" + hex;
      }
      return (int) Long.parseLong(hex, 16);
    }
    return Double.parseDouble(s);
  }

  private static boolean isAsset(String editorType) {
    return "asset".equals(editorType);
  }

  private static Object designerDefault(DesignerProperty dp) {
    String v = dp.defaultValue();
    String t = dp.editorType();
    if ("color".equals(t) && v.startsWith("&H")) {
      return "#" + v.substring(2);
    }
    if ("boolean".equals(t) || "visibility".equals(t)) {
      return Boolean.valueOf(v);
    }
    if (t.contains("integer") || t.contains("float") || "textalignment".equals(t)
        || t.endsWith("_alignment") || "button_shape".equals(t)) {
      try {
        double d = Double.parseDouble(v);
        if (d == Math.rint(d)) {
          return (int) d;
        }
        return d;
      } catch (NumberFormatException e) {
        return v;
      }
    }
    return v;
  }

  private static Object toYail(Object v) {
    if (v == null) {
      return "";
    }
    if (v instanceof OptionList) {
      return ((OptionList<?>) v).toUnderlyingValue();
    }
    return v;
  }

  private void detach(AndroidViewComponent c) {
    View view = c.getView();
    if (view != null && view.getParent() instanceof ViewGroup) {
      ViewGroup g = (ViewGroup) view.getParent();
      // Arrangements wrap the views they hold in their own layout.
      g.removeView(view);
    }
    for (Component holder : new ArrayList<>(byId.values())) {
      if (holder instanceof ComponentContainer) {
        ((ComponentContainer) holder).getChildren().remove(c);
      }
    }
    try {
      form.getChildren().remove(c);
    } catch (UnsupportedOperationException e) {
      // read-only list
    }
    removeFromDesignerParents(c);
  }

  /** Children lists of arrangements made in the Designer. */
  private void removeFromDesignerParents(Component c) {
    List<Component> stack = new ArrayList<>(form.getChildren());
    while (!stack.isEmpty()) {
      Component k = stack.remove(stack.size() - 1);
      if (k instanceof ComponentContainer) {
        try {
          ((ComponentContainer) k).getChildren().remove(c);
        } catch (UnsupportedOperationException e) {
          // read-only list
        }
        stack.addAll(((ComponentContainer) k).getChildren());
      }
    }
  }

  private void removeComponent(Component c) {
    if (c instanceof ComponentContainer) {
      for (Component child : new ArrayList<>(((ComponentContainer) c).getChildren())) {
        if (idOf.containsKey(child)) {
          removeComponent(child);
        }
      }
    }
    if (c instanceof AndroidViewComponent) {
      detach((AndroidViewComponent) c);
    }
    if (c instanceof Deleteable) {
      try {
        ((Deleteable) c).onDelete();
      } catch (Exception e) {
        Log.d(LOG_TAG, "onDelete: " + message(e));
      }
    }
    String id = idOf.remove(c);
    if (id != null) {
      byId.remove(id);
      Removed(id);
    }
  }
}
