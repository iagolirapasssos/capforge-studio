// -*- mode: java; c-basic-offset: 2; -*-
// Copyright 2026 CapForge Studio
// Released under the Apache License, Version 2.0
// http://www.apache.org/licenses/LICENSE-2.0

package com.google.appinventor.buildserver.util;

import java.io.File;
import java.io.IOException;
import java.nio.charset.StandardCharsets;
import java.nio.file.Files;
import java.util.ArrayList;
import java.util.Collections;
import java.util.LinkedHashMap;
import java.util.List;
import java.util.Map;

/**
 * The Google Mobile Ads SDK files that the user's build downloaded.
 *
 * <p>The SDK is not packed into the build server. An app that uses the AdMob
 * components declares the library marker {@link #MARKER}; the user's build runs
 * fetch-admob.sh (shipped next to the build server) and points
 * {@code CAPFORGE_ADMOB_DIR} at its output. This class lists those files and
 * resolves their names to paths.
 *
 * <p>The same folder holds the Play Billing Library when the app has the
 * InAppBilling component: fetch-admob.sh downloads every library the app
 * needs in one go, so a library that both SDKs use is there once, at the
 * newest version either asks for. SDKS.txt names the SDKs it downloaded.
 */
public final class AdMobSdkFiles {
  public static final String MARKER = "ads-sdk";
  /** Marker of the InAppBilling component, for the Play Billing Library. */
  public static final String BILLING_MARKER = "billing-sdk";
  /** Marker of the Computer Vision components, for Google ML Kit. */
  public static final String VISION_MARKER = "vision-sdk";
  /** Marker of the StartIo ad components, for the Start.io SDK. */
  public static final String STARTIO_MARKER = "startio-sdk";
  /** Marker of the Unity ad components, for the Unity Ads SDK. */
  public static final String UNITY_MARKER = "unity-sdk";
  /** Marker of the PlayGames component, for Google Play Games Services v2. */
  public static final String GAMES_MARKER = "games-sdk";
  /** Every marker, in the order the build server checks them. */
  public static final String[] MARKERS = {
      "ads-sdk", "billing-sdk", "vision-sdk", "startio-sdk", "unity-sdk", "games-sdk"};
  public static final String PREFIX = "ads-";
  /** Main artifact that each marker needs in the download. */
  public static final String ADS_ARTIFACT = "play-services-ads";
  public static final String BILLING_ARTIFACT = "billing";
  public static final String VISION_ARTIFACT = "text-recognition";
  public static final String STARTIO_ARTIFACT = "inapp-sdk";
  public static final String UNITY_ARTIFACT = "unity-ads";
  public static final String GAMES_ARTIFACT = "play-services-games-v2";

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

  /** The SDKs in the download folder, from SDKS.txt: artifact to version. */
  public static Map<String, String> sdks() {
    Map<String, String> out = new LinkedHashMap<>();
    File dir = dir();
    if (dir == null) {
      return out;
    }
    File f = new File(dir, "SDKS.txt");
    if (!f.isFile()) {
      // A download made before SDKS.txt existed holds the ads SDK only.
      if (!names().isEmpty()) {
        out.put(ADS_ARTIFACT, "");
      }
      return out;
    }
    try {
      for (String line : Files.readAllLines(f.toPath(), StandardCharsets.UTF_8)) {
        String[] parts = line.trim().split("\\s+");
        if (parts.length == 2) {
          out.put(parts[0], parts[1]);
        }
      }
    } catch (IOException e) {
      // An unreadable list means nothing was downloaded.
    }
    return out;
  }

  /** The artifact a library marker needs, or null for any other library name. */
  public static String artifactFor(String marker) {
    if (MARKER.equals(marker)) {
      return ADS_ARTIFACT;
    }
    if (BILLING_MARKER.equals(marker)) {
      return BILLING_ARTIFACT;
    }
    if (VISION_MARKER.equals(marker)) {
      return VISION_ARTIFACT;
    }
    if (STARTIO_MARKER.equals(marker)) {
      return STARTIO_ARTIFACT;
    }
    if (UNITY_MARKER.equals(marker)) {
      return UNITY_ARTIFACT;
    }
    if (GAMES_MARKER.equals(marker)) {
      return GAMES_ARTIFACT;
    }
    return null;
  }

  /** The downloaded version of an SDK, or the fallback when it is unknown. */
  public static String version(String artifact, String fallback) {
    String v = sdks().get(artifact);
    return v == null || v.isEmpty() ? fallback : v;
  }
}
