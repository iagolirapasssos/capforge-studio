// -*- mode: java; c-basic-offset: 2; -*-
// Copyright 2026 CapForge Studio
// Released under the Apache License, Version 2.0
// http://www.apache.org/licenses/LICENSE-2.0

package com.google.appinventor.buildserver.util;

import com.google.appinventor.buildserver.FormPropertiesAnalyzer;
import com.google.appinventor.buildserver.Project;

import java.io.File;
import java.nio.charset.StandardCharsets;
import java.nio.file.Files;

import org.codehaus.jettison.json.JSONArray;
import org.codehaus.jettison.json.JSONObject;

/**
 * Reads the Play Games project ID that the PlayGames component holds in the designer, so the
 * build can write it into the app's resources for the manifest's
 * com.google.android.gms.games.APP_ID.
 */
public final class PlayGamesConfig {
  /** Name of the string resource that the PlayGames component's manifest entry points to. */
  public static final String RESOURCE = "capforge_play_games_app_id";

  private PlayGamesConfig() {
  }

  /** The AppId of the first PlayGames component with one, or empty text. */
  public static String appId(Project project) {
    try {
      for (Project.SourceDescriptor source : project.getSources()) {
        String path = source.getFile().getAbsolutePath();
        File scm = new File(path.substring(0, path.length() - ".yail".length()) + ".scm");
        if (!scm.isFile()) {
          continue;
        }
        String text = new String(Files.readAllBytes(scm.toPath()), StandardCharsets.UTF_8);
        if (!text.contains("\"PlayGames\"")) {
          continue;
        }
        String id = find(FormPropertiesAnalyzer.parseSourceFile(text).getJSONObject("Properties"));
        if (!id.isEmpty()) {
          return id;
        }
      }
    } catch (Exception e) {
      // A screen that cannot be read leaves the ID empty; PlayGames then reports the error.
    }
    return "";
  }

  private static String find(JSONObject component) throws Exception {
    if ("PlayGames".equals(component.optString("$Type"))) {
      String id = component.optString("AppId", "").trim();
      if (id.matches("[0-9]{1,30}")) {
        return id;
      }
    }
    JSONArray children = component.optJSONArray("$Components");
    if (children != null) {
      for (int i = 0; i < children.length(); i++) {
        String id = find(children.getJSONObject(i));
        if (!id.isEmpty()) {
          return id;
        }
      }
    }
    return "";
  }
}
