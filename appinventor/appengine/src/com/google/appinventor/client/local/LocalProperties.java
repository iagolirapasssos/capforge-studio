// -*- mode: java; c-basic-offset: 2; -*-
// Copyright 2026 the App Inventor CapForge edition contributors
// Released under the Apache License, Version 2.0
// http://www.apache.org/licenses/LICENSE-2.0

package com.google.appinventor.client.local;

import com.google.appinventor.shared.properties.json.JSONUtil;
import com.google.appinventor.shared.settings.SettingsConstants;
import com.google.gwt.json.client.JSONObject;
import com.google.gwt.json.client.JSONParser;
import com.google.gwt.json.client.JSONString;
import com.google.gwt.json.client.JSONValue;
import java.util.LinkedHashMap;
import java.util.Map;

/**
 * Reads and writes youngandroidproject/project.properties the way the App
 * Inventor server does (java.util.Properties format), and converts it to and
 * from the project settings JSON that the editor uses.
 */
public final class LocalProperties {

  public static final String FILE_NAME = "youngandroidproject/project.properties";

  /** Settings key, property key, default value. Mirrors YoungAndroidSettingsBuilder. */
  private static final String[][] MAPPING = {
      {SettingsConstants.YOUNG_ANDROID_SETTINGS_ICON, "icon", ""},
      {SettingsConstants.YOUNG_ANDROID_SETTINGS_VERSION_CODE, "versioncode", "1"},
      {SettingsConstants.YOUNG_ANDROID_SETTINGS_ANDROID_MIN_SDK, "androidminsdk", "7"},
      {SettingsConstants.YOUNG_ANDROID_SETTINGS_VERSION_NAME, "versionname", "1.0"},
      {SettingsConstants.YOUNG_ANDROID_SETTINGS_USES_LOCATION, "useslocation", "false"},
      {SettingsConstants.YOUNG_ANDROID_SETTINGS_APP_NAME, "aname", ""},
      {SettingsConstants.YOUNG_ANDROID_SETTINGS_PACKAGE_NAME, "packagename", ""},
      {SettingsConstants.YOUNG_ANDROID_SETTINGS_ADMOB_APP_ID, "admobappid", ""},
      {SettingsConstants.YOUNG_ANDROID_SETTINGS_SIZING, "sizing", "Fixed"},
      {SettingsConstants.YOUNG_ANDROID_SETTINGS_SHOW_LISTS_AS_JSON, "showlistsasjson", "false"},
      {SettingsConstants.YOUNG_ANDROID_SETTINGS_TUTORIAL_URL, "tutorialurl", ""},
      {SettingsConstants.YOUNG_ANDROID_SETTINGS_BLOCK_SUBSET, "subsetjson", ""},
      {SettingsConstants.YOUNG_ANDROID_SETTINGS_ACTIONBAR, "actionbar", "false"},
      {SettingsConstants.YOUNG_ANDROID_SETTINGS_THEME, "theme", "AppTheme.Light.DarkActionBar"},
      {SettingsConstants.YOUNG_ANDROID_SETTINGS_PRIMARY_COLOR, "color.primary", "0"},
      {SettingsConstants.YOUNG_ANDROID_SETTINGS_PRIMARY_COLOR_DARK, "color.primary.dark", "0"},
      {SettingsConstants.YOUNG_ANDROID_SETTINGS_ACCENT_COLOR, "color.accent", "0"},
      {SettingsConstants.YOUNG_ANDROID_SETTINGS_DEFAULTFILESCOPE, "defaultfilescope", "App"},
      {SettingsConstants.YOUNG_ANDROID_SETTINGS_PROJECT_COLORS, "projectcolors", "{}"},
      {SettingsConstants.YOUNG_ANDROID_SETTINGS_AIVERSIONING, "aiversioning", ""},
      {SettingsConstants.YOUNG_ANDROID_SETTINGS_LAST_OPENED, "lastopened", "Screen1"},
      {SettingsConstants.YOUNG_ANDROID_SETTINGS_BUILDNUMBER, "buildnumber", "1"},
      {SettingsConstants.YOUNG_ANDROID_SETTINGS_NSBTALWAYSUSAGE,
          SettingsConstants.YOUNG_ANDROID_SETTINGS_NSBTALWAYSUSAGE, ""},
      {SettingsConstants.YOUNG_ANDROID_SETTINGS_NSBTPERIPHERALUSAGE,
          SettingsConstants.YOUNG_ANDROID_SETTINGS_NSBTPERIPHERALUSAGE, ""},
      {SettingsConstants.YOUNG_ANDROID_SETTINGS_NSCONTACTSUSAGE,
          SettingsConstants.YOUNG_ANDROID_SETTINGS_NSCONTACTSUSAGE, ""},
      {SettingsConstants.YOUNG_ANDROID_SETTINGS_NSMICROPHONEUSAGE,
          SettingsConstants.YOUNG_ANDROID_SETTINGS_NSMICROPHONEUSAGE, ""},
      {SettingsConstants.YOUNG_ANDROID_SETTINGS_NSCAMERAUSAGE,
          SettingsConstants.YOUNG_ANDROID_SETTINGS_NSCAMERAUSAGE, ""},
      {SettingsConstants.YOUNG_ANDROID_SETTINGS_NSSPEECHRECOGNITIONUSAGE,
          SettingsConstants.YOUNG_ANDROID_SETTINGS_NSSPEECHRECOGNITIONUSAGE, ""},
      {SettingsConstants.YOUNG_ANDROID_SETTINGS_NSLOCATIONUSAGE,
          SettingsConstants.YOUNG_ANDROID_SETTINGS_NSLOCATIONUSAGE, ""},
      {SettingsConstants.YOUNG_ANDROID_SETTINGS_IOS_MIN_SDK,
          SettingsConstants.YOUNG_ANDROID_SETTINGS_IOS_MIN_SDK, ""},
      {SettingsConstants.YOUNG_ANDROID_SETTINGS_STATUS,
          SettingsConstants.YOUNG_ANDROID_SETTINGS_STATUS, "unknown"},
  };

  private LocalProperties() {
  }

  /** Parses java.util.Properties text. */
  public static Map<String, String> parse(String text) {
    Map<String, String> result = new LinkedHashMap<>();
    if (text == null) {
      return result;
    }
    String[] lines = text.replace("\r\n", "\n").replace('\r', '\n').split("\n");
    StringBuilder logical = new StringBuilder();
    for (String raw : lines) {
      String line = logical.length() == 0 ? trimLeft(raw) : trimLeft(raw);
      if (logical.length() == 0 && (line.isEmpty() || line.startsWith("#")
          || line.startsWith("!"))) {
        continue;
      }
      if (endsWithContinuation(line)) {
        logical.append(line, 0, line.length() - 1);
        continue;
      }
      logical.append(line);
      addEntry(result, logical.toString());
      logical.setLength(0);
    }
    if (logical.length() > 0) {
      addEntry(result, logical.toString());
    }
    return result;
  }

  private static String trimLeft(String s) {
    int i = 0;
    while (i < s.length() && (s.charAt(i) == ' ' || s.charAt(i) == '\t' || s.charAt(i) == '\f')) {
      i++;
    }
    return s.substring(i);
  }

  private static boolean endsWithContinuation(String line) {
    int slashes = 0;
    for (int i = line.length() - 1; i >= 0 && line.charAt(i) == '\\'; i--) {
      slashes++;
    }
    return slashes % 2 == 1;
  }

  private static void addEntry(Map<String, String> map, String line) {
    int i = 0;
    StringBuilder key = new StringBuilder();
    while (i < line.length()) {
      char c = line.charAt(i);
      if (c == '\\' && i + 1 < line.length()) {
        key.append(line.charAt(i)).append(line.charAt(i + 1));
        i += 2;
        continue;
      }
      if (c == '=' || c == ':' || c == ' ' || c == '\t') {
        break;
      }
      key.append(c);
      i++;
    }
    while (i < line.length() && (line.charAt(i) == ' ' || line.charAt(i) == '\t')) {
      i++;
    }
    if (i < line.length() && (line.charAt(i) == '=' || line.charAt(i) == ':')) {
      i++;
    }
    while (i < line.length() && (line.charAt(i) == ' ' || line.charAt(i) == '\t')) {
      i++;
    }
    map.put(unescape(key.toString()), unescape(line.substring(i)));
  }

  private static String unescape(String s) {
    StringBuilder out = new StringBuilder();
    for (int i = 0; i < s.length(); i++) {
      char c = s.charAt(i);
      if (c != '\\' || i + 1 >= s.length()) {
        out.append(c);
        continue;
      }
      char n = s.charAt(++i);
      switch (n) {
        case 't': out.append('\t'); break;
        case 'n': out.append('\n'); break;
        case 'r': out.append('\r'); break;
        case 'f': out.append('\f'); break;
        case 'u':
          if (i + 4 < s.length()) {
            out.append((char) Integer.parseInt(s.substring(i + 1, i + 5), 16));
            i += 4;
          }
          break;
        default: out.append(n);
      }
    }
    return out.toString();
  }

  private static String escape(String s, boolean isKey) {
    StringBuilder out = new StringBuilder();
    for (int i = 0; i < s.length(); i++) {
      char c = s.charAt(i);
      switch (c) {
        case '\\': out.append("\\\\"); break;
        case '\t': out.append("\\t"); break;
        case '\n': out.append("\\n"); break;
        case '\r': out.append("\\r"); break;
        case '\f': out.append("\\f"); break;
        case '=': case ':': case '#': case '!':
          out.append('\\').append(c);
          break;
        case ' ':
          if (isKey || i == 0) {
            out.append("\\ ");
          } else {
            out.append(' ');
          }
          break;
        default:
          if (c < 0x20 || c > 0x7e) {
            String hex = Integer.toHexString(c);
            out.append("\\u");
            for (int k = hex.length(); k < 4; k++) {
              out.append('0');
            }
            out.append(hex.toUpperCase());
          } else {
            out.append(c);
          }
      }
    }
    return out.toString();
  }

  /** Writes properties text. projectcolors is written raw, as the server does. */
  public static String serialize(Map<String, String> props) {
    StringBuilder sb = new StringBuilder("#\n");
    String colors = null;
    for (Map.Entry<String, String> e : props.entrySet()) {
      if ("projectcolors".equals(e.getKey())) {
        colors = e.getValue();
        continue;
      }
      sb.append(escape(e.getKey(), true)).append('=').append(escape(e.getValue(), false))
          .append('\n');
    }
    sb.append("projectcolors=").append(colors == null ? "{}" : colors);
    return sb.toString();
  }

  /** Default properties of a new project. */
  public static Map<String, String> defaults(String projectName, String qualifiedFormName) {
    Map<String, String> props = new LinkedHashMap<>();
    props.put("main", qualifiedFormName);
    props.put("name", projectName);
    props.put("assets", "../assets");
    props.put("source", "../src");
    props.put("build", "../build");
    for (String[] row : MAPPING) {
      if (!row[2].isEmpty()) {
        props.put(row[1], row[2]);
      }
    }
    props.put("aname", projectName);
    props.remove("androidminsdk");
    return props;
  }

  /** Builds the settings JSON ({"SimpleSettings":{...}}) from properties. */
  public static String toSettingsJson(Map<String, String> props) {
    StringBuilder sb = new StringBuilder("{\"");
    sb.append(SettingsConstants.PROJECT_YOUNG_ANDROID_SETTINGS).append("\":{");
    boolean first = true;
    for (String[] row : MAPPING) {
      String value = props.containsKey(row[1]) ? props.get(row[1]) : row[2];
      if (!first) {
        sb.append(',');
      }
      first = false;
      sb.append(JSONUtil.toJson(row[0])).append(':').append(JSONUtil.toJson(value));
    }
    sb.append("}}");
    return sb.toString();
  }

  /** Applies a settings JSON to properties, keeping main, name and the folders. */
  public static Map<String, String> applySettingsJson(Map<String, String> props, String json) {
    Map<String, String> result = new LinkedHashMap<>(props);
    JSONValue parsed = JSONParser.parseStrict(json);
    JSONObject root = parsed.isObject();
    if (root == null) {
      return result;
    }
    JSONValue simple = root.get(SettingsConstants.PROJECT_YOUNG_ANDROID_SETTINGS);
    JSONObject settings = simple == null ? null : simple.isObject();
    if (settings == null) {
      return result;
    }
    for (String[] row : MAPPING) {
      JSONValue v = settings.get(row[0]);
      if (v == null) {
        continue;
      }
      JSONString s = v.isString();
      String value = s != null ? s.stringValue() : v.toString();
      if (value.isEmpty()) {
        result.remove(row[1]);
      } else {
        result.put(row[1], value);
      }
    }
    return result;
  }
}
