// -*- mode: java; c-basic-offset: 2; -*-
// Copyright 2026 CapForge Studio
// Released under the Apache License, Version 2.0
// http://www.apache.org/licenses/LICENSE-2.0

package com.google.appinventor.components.runtime.ads;

/**
 * Callbacks from an ad network back to a CapForge ad component. Kept free of any
 * ad SDK type so that a component can load even where the SDK is missing, as in
 * an older Companion.
 */
public interface AdEvents {
  void onLoaded();
  void onFailedToLoad(int code, String message);
  void onShown();
  void onDismissed();
  void onFailedToShow(String message);
  void onClicked();
  void onReward(String type, int amount);
}
