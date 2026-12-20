// -*- mode: java; c-basic-offset: 2; -*-
// Copyright 2026 CapForge Studio
// Released under the Apache License, Version 2.0
// http://www.apache.org/licenses/LICENSE-2.0

package com.google.appinventor.components.runtime;

import android.app.Activity;
import android.view.View;
import android.view.ViewGroup;
import android.widget.FrameLayout;
import android.widget.TextView;

import com.google.appinventor.components.annotations.DesignerComponent;
import com.google.appinventor.components.annotations.DesignerProperty;
import com.google.appinventor.components.annotations.PropertyCategory;
import com.google.appinventor.components.annotations.SimpleEvent;
import com.google.appinventor.components.annotations.SimpleFunction;
import com.google.appinventor.components.annotations.SimpleObject;
import com.google.appinventor.components.annotations.SimpleProperty;
import com.google.appinventor.components.annotations.UsesActivities;
import com.google.appinventor.components.annotations.UsesApplicationMetadata;
import com.google.appinventor.components.annotations.UsesBroadcastReceivers;
import com.google.appinventor.components.annotations.UsesContentProviders;
import com.google.appinventor.components.annotations.UsesLibraries;
import com.google.appinventor.components.annotations.UsesPermissions;
import com.google.appinventor.components.annotations.UsesServices;
import com.google.appinventor.components.annotations.androidmanifest.ActionElement;
import com.google.appinventor.components.annotations.androidmanifest.ActivityElement;
import com.google.appinventor.components.annotations.androidmanifest.DataElement;
import com.google.appinventor.components.annotations.androidmanifest.CategoryElement;
import com.google.appinventor.components.annotations.UsesQueries;
import com.google.appinventor.components.annotations.androidmanifest.IntentFilterElement;
import com.google.appinventor.components.annotations.androidmanifest.MetaDataElement;
import com.google.appinventor.components.annotations.androidmanifest.ProviderElement;
import com.google.appinventor.components.annotations.androidmanifest.ReceiverElement;
import com.google.appinventor.components.annotations.androidmanifest.ServiceElement;
import com.google.appinventor.components.common.ComponentCategory;
import com.google.appinventor.components.common.PropertyTypeConstants;
import com.google.appinventor.components.common.YaVersion;
import com.google.appinventor.components.runtime.ads.AdEvents;

import com.google.appinventor.components.runtime.ads.StartIoSdk;

/**
 * A banner ad from Start.io. Set AppId from your Start.io account and leave TestMode on while you test.
 */
@DesignerComponent(version = YaVersion.STARTIOBANNER_COMPONENT_VERSION,
    description = "<p>A banner ad from Start.io. Set AppId from your Start.io account and leave TestMode on while you test.</p><p>Ads show in the built app (APK or AAB). Android only.</p>",
    category = ComponentCategory.ADS,
    androidMinSdk = 23,
    iconName = "images/startio.svg")
@SimpleObject
@UsesLibraries(libraries = "startio-sdk")
@UsesPermissions({
    "android.permission.INTERNET",
    "android.permission.ACCESS_NETWORK_STATE",
    "android.permission.ACCESS_WIFI_STATE",
    "android.permission.RECEIVE_BOOT_COMPLETED",
    "com.google.android.finsky.permission.BIND_GET_INSTALL_REFERRER_SERVICE",
    "com.google.android.gms.permission.AD_ID",
    "android.permission.ACCESS_ADSERVICES_TOPICS"})
@UsesApplicationMetadata(metaDataElements = {
    @MetaDataElement(name = "com.google.android.gms.version",
        value = "@integer/google_play_services_version")})
@UsesQueries(intents = {
    @IntentFilterElement(actionElements = {@ActionElement(name = "android.intent.action.MAIN")})})
@UsesActivities(activities = {
    @ActivityElement(name = "com.startapp.sdk.adsbase.consent.ConsentActivity",
        configChanges = "orientation|screenSize|screenLayout|keyboardHidden",
        exported = "false", theme = "@android:style/Theme.Translucent"),
    @ActivityElement(name = "com.startapp.sdk.ads.list3d.List3DActivity",
        exported = "false", theme = "@android:style/Theme"),
    @ActivityElement(name = "com.startapp.sdk.ads.interstitials.OverlayActivity",
        configChanges = "orientation|screenSize|screenLayout|keyboardHidden",
        exported = "false", theme = "@android:style/Theme.Translucent"),
    @ActivityElement(name = "com.google.android.gms.common.api.GoogleApiActivity",
        exported = "false", theme = "@android:style/Theme.Translucent.NoTitleBar")})
@UsesContentProviders(providers = {
    @ProviderElement(name = "com.startapp.sdk.adsbase.StartAppInitProvider",
        authorities = "%packageName%.startappinitprovider", exported = "false")})
@UsesServices(services = {
    @ServiceElement(name = "com.startapp.sdk.cachedservice.BackgroundService", exported = "false"),
    @ServiceElement(name = "com.startapp.sdk.jobs.SchedulerService", exported = "false",
        permission = "android.permission.BIND_JOB_SERVICE")})
@UsesBroadcastReceivers(receivers = {
    @ReceiverElement(name = "com.startapp.sdk.adsbase.remoteconfig.BootCompleteListener",
        exported = "true",
        intentFilters = {@IntentFilterElement(actionElements = {
            @ActionElement(name = "android.intent.action.BOOT_COMPLETED")})})})
public final class StartIoBanner extends AndroidViewComponent
    implements OnDestroyListener {
  private final Activity activity;
  private final FrameLayout frame;
  private View banner;
  private String appId = "";
  private String placement = "Banner_Android";
  private boolean testMode = true;
  private String adSize = "Banner";
  private boolean autoLoad = true;

  public StartIoBanner(ComponentContainer container) {
    super(container);
    activity = container.$context();
    frame = new FrameLayout(activity);
    container.$add(this);
    Width(LENGTH_FILL_PARENT);
    container.$form().registerForOnDestroy(this);
    frame.post(new Runnable() {
      @Override
      public void run() {
        if (autoLoad && banner == null) {
          LoadAd();
        }
      }
    });
  }

  @Override
  public View getView() {
    return frame;
  }

  @DesignerProperty(editorType = PropertyTypeConstants.PROPERTY_TYPE_STRING, defaultValue = "")
  @SimpleProperty(category = PropertyCategory.BEHAVIOR,
      description = "The App ID from your Start.io account (portal.start.io).")
  public void AppId(String id) {
    appId = id == null ? "" : id.trim();
  }

  @SimpleProperty
  public String AppId() {
    return appId;
  }

  @DesignerProperty(editorType = PropertyTypeConstants.PROPERTY_TYPE_BOOLEAN, defaultValue = "True")
  @SimpleProperty(category = PropertyCategory.BEHAVIOR,
      description = "When true, Start.io sends test ads. Keep it on while you build and test the app.")
  public void TestMode(boolean test) {
    // The Companion always shows test ads, because real ads there would break the ad
    // networks' rules (the Companion is not the app that owns the ad unit).
    testMode = test || container.$form() instanceof ReplForm;
  }

  @SimpleProperty
  public boolean TestMode() {
    return testMode;
  }

  @DesignerProperty(editorType = PropertyTypeConstants.PROPERTY_TYPE_CHOICES,
      defaultValue = "Banner", editorArgs = {"Banner", "MediumRectangle"})
  @SimpleProperty(category = PropertyCategory.APPEARANCE,
      description = "The size of the ad.")
  public void AdSize(String size) {
    adSize = size == null || size.isEmpty() ? "Banner" : size;
  }

  @SimpleProperty
  public String AdSize() {
    return adSize;
  }

  @DesignerProperty(editorType = PropertyTypeConstants.PROPERTY_TYPE_BOOLEAN, defaultValue = "True")
  @SimpleProperty(category = PropertyCategory.BEHAVIOR,
      description = "When true, the banner loads an ad as soon as the screen opens.")
  public void AutoLoad(boolean load) {
    autoLoad = load;
  }

  @SimpleProperty
  public boolean AutoLoad() {
    return autoLoad;
  }

  @SimpleFunction(description = "Loads a new ad into the banner. AdLoaded or AdFailedToLoad "
      + "tells you how it went.")
  public void LoadAd() {
    if (appId.isEmpty()) {
      AdFailedToLoad(0, "Set AppId from your Start.io account first.");
      return;
    }
    try {
      if (banner != null) {
        frame.removeView(banner);
        banner = null;
      }
      StartIoSdk.init(activity, appId, testMode);
      attach(StartIoSdk.newBanner(activity, adSize, events));
      StartIoSdk.loadBanner(banner);
    } catch (Throwable e) {
      banner = null;
      if (frame.getChildCount() == 0) {
        TextView note = new TextView(activity);
        note.setText("Start.io banner: ads show in the built app");
        note.setPadding(12, 12, 12, 12);
        frame.addView(note);
      }
      AdFailedToLoad(-1, "Start.io ads show in the built app (APK or AAB): " + e);
    }
  }

  void attach(View view) {
    banner = view;
    frame.addView(view, new FrameLayout.LayoutParams(
        ViewGroup.LayoutParams.WRAP_CONTENT, ViewGroup.LayoutParams.WRAP_CONTENT,
        android.view.Gravity.CENTER));
  }

  final AdEvents events = new AdEvents() {
    @Override
    public void onLoaded() {
      run(new Runnable() { public void run() { AdLoaded(); } });
    }

    @Override
    public void onFailedToLoad(final int code, final String message) {
      run(new Runnable() { public void run() { AdFailedToLoad(code, message); } });
    }

    @Override
    public void onShown() {
    }

    @Override
    public void onDismissed() {
    }

    @Override
    public void onFailedToShow(String message) {
    }

    @Override
    public void onClicked() {
      run(new Runnable() { public void run() { AdClicked(); } });
    }

    @Override
    public void onReward(String type, int amount) {
    }
  };

  private void run(Runnable r) {
    activity.runOnUiThread(r);
  }

  @SimpleEvent(description = "An ad was loaded and is shown.")
  public void AdLoaded() {
    EventDispatcher.dispatchEvent(this, "AdLoaded");
  }

  @SimpleEvent(description = "No ad could be loaded. errorCode 3 means there was no ad to "
      + "show right now, which is common for new apps.")
  public void AdFailedToLoad(int errorCode, String message) {
    EventDispatcher.dispatchEvent(this, "AdFailedToLoad", errorCode, message);
  }

  @SimpleEvent(description = "The user tapped the ad.")
  public void AdClicked() {
    EventDispatcher.dispatchEvent(this, "AdClicked");
  }

  @Override
  public void onDestroy() {
    if (banner != null) {
      try {
        banner = null;
      } catch (Throwable e) {
        // nothing to free without the SDK
      }
    }
  }
}
