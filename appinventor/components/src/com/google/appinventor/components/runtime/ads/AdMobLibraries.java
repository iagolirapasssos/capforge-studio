// -*- mode: java; c-basic-offset: 2; -*-
// Copyright 2026 CapForge Studio
// Released under the Apache License, Version 2.0
// http://www.apache.org/licenses/LICENSE-2.0

package com.google.appinventor.components.runtime.ads;

/**
 * Libraries of the Google Mobile Ads SDK, for @UsesLibraries.
 *
 * <p>The SDK is not part of CapForge. When an app uses an AdMob component, the
 * user's build downloads the newest SDK (appinventor/lib/admob/fetch-admob.sh)
 * and the build server puts every ads-* file it finds in CAPFORGE_ADMOB_DIR in
 * place of the {@link #LIST} marker.
 */
public final class AdMobLibraries {
  /** Marker that the build server replaces with the downloaded SDK files. */
  public static final String LIST = "ads-sdk";

  private AdMobLibraries() {
  }
}
