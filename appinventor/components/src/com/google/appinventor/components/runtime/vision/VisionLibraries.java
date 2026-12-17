// -*- mode: java; c-basic-offset: 2; -*-
// Copyright 2026 CapForge Studio
// Released under the Apache License, Version 2.0
// http://www.apache.org/licenses/LICENSE-2.0

package com.google.appinventor.components.runtime.vision;

/**
 * Google ML Kit is not shipped with CapForge: each build downloads it when the app has a
 * Computer Vision component (fetch-admob.sh vision).
 */
public final class VisionLibraries {
  /** Marker that the build server replaces with the downloaded library files. */
  public static final String LIST = "vision-sdk";

  private VisionLibraries() {
  }
}
