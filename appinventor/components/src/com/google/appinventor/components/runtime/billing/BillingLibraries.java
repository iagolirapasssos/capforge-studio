// -*- mode: java; c-basic-offset: 2; -*-
// Copyright 2026 CapForge Studio
// Released under the Apache License, Version 2.0
// http://www.apache.org/licenses/LICENSE-2.0

package com.google.appinventor.components.runtime.billing;

/**
 * Libraries of the Google Play Billing Library, for @UsesLibraries.
 *
 * <p>The library is not part of CapForge. When an app uses the InAppBilling
 * component, the user's build downloads the newest version
 * (appinventor/lib/admob/fetch-admob.sh billing) and the build server puts the
 * downloaded files in place of the {@link #LIST} marker.
 */
public final class BillingLibraries {
  /** Marker that the build server replaces with the downloaded library files. */
  public static final String LIST = "billing-sdk";

  private BillingLibraries() {
  }
}
