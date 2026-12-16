// -*- mode: java; c-basic-offset: 2; -*-
// Copyright 2026 CapForge Studio
// Released under the Apache License, Version 2.0
// http://www.apache.org/licenses/LICENSE-2.0

package com.google.appinventor.buildserver.util;

import java.io.File;
import java.util.ArrayList;
import java.util.Collections;
import java.util.List;

/**
 * The Google Mobile Ads SDK files that the user's build downloaded.
 *
 * <p>The SDK is not packed into the build server. An app that uses the AdMob
 * components declares the library marker {@link #MARKER}; the user's build runs
 * fetch-admob.sh (shipped next to the build server) and points
 * {@code CAPFORGE_ADMOB_DIR} at its output. This class lists those files and
 * resolves their names to paths.
 */
public final class AdMobSdkFiles {
  public static final String MARKER = "ads-sdk";
  public static final String PREFIX = "ads-";

  private AdMobSdkFiles() {
  }

  /** The download folder, or null when none was given or it does not exist. */
  public static File dir() {
    String path = System.getProperty("capforge.admob.dir");
    if (path == null || path.isEmpty()) {
      path = System.getenv("CAPFORGE_ADMOB_DIR");
    }
    if (path == null || path.isEmpty()) {
      return null;
    }
    File dir = new File(path);
    return dir.isDirectory() ? dir : null;
  }

  /** Names of the ads-*.aar and ads-*.jar files in the download folder. */
  public static List<String> names() {
    List<String> names = new ArrayList<>();
    File dir = dir();
    if (dir == null) {
      return names;
    }
    String[] files = dir.list();
    if (files == null) {
      return names;
    }
    for (String f : files) {
      if (f.startsWith(PREFIX) && (f.endsWith(".aar") || f.endsWith(".jar"))) {
        names.add(f);
      }
    }
    Collections.sort(names);
    return names;
  }

  /** Path of a downloaded SDK file named like the end of resourcePath, or null. */
  public static String resolve(String resourcePath) {
    String name = resourcePath.substring(resourcePath.lastIndexOf('/') + 1);
    if (!name.startsWith(PREFIX)) {
      return null;
    }
    File dir = dir();
    if (dir == null) {
      return null;
    }
    File f = new File(dir, name);
    return f.isFile() ? f.getAbsolutePath() : null;
  }
}
