// -*- mode: java; c-basic-offset: 2; -*-
// Copyright 2023 MIT, All rights reserved
// Released under the Apache License, Version 2.0
// http://www.apache.org/licenses/LICENSE-2.0

package com.google.appinventor.buildserver.tasks.android;

import com.google.appinventor.buildserver.context.AndroidCompilerContext;
import java.util.Set;

public class AndroidBuildUtils {
  static int computeMinSdk(AndroidCompilerContext context) {
    int minSdk = Integer.parseInt(context.getProject().getMinSdk());
    // A Companion built with the downloaded ad SDKs needs the Android version they need,
    // and that also lets it use more than one dex file without a main-dex list.
    if (!context.isForCompanion()
        || !com.google.appinventor.buildserver.util.AdMobSdkFiles.names().isEmpty()) {
      for (Set<String> minSdks : context.getComponentInfo().getMinSdksNeeded().values()) {
        for (String sdk : minSdks) {
          int sdkInt = Integer.parseInt(sdk);
          if (sdkInt > minSdk) {
            minSdk = sdkInt;
          }
        }
      }
    }
    return minSdk;
  }
}
