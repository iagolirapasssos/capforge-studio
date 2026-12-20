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

import com.google.appinventor.components.runtime.ads.UnitySdk;

/**
 * A banner ad from Unity Ads. Set GameId and PlacementId from the Unity dashboard and leave TestMode on while you test.
 */
@DesignerComponent(version = YaVersion.UNITYBANNER_COMPONENT_VERSION,
    description = "<p>A banner ad from Unity Ads. Set GameId and PlacementId from the Unity dashboard and leave TestMode on while you test.</p><p>Ads show in the built app (APK or AAB). Android only.</p>",
    category = ComponentCategory.ADS,
    androidMinSdk = 23,
    iconName = "images/unityAds.svg")
@SimpleObject
@UsesLibraries(libraries = "unity-sdk")
@UsesPermissions({
    "android.permission.INTERNET",
    "android.permission.ACCESS_NETWORK_STATE",
    "android.permission.WAKE_LOCK",
    "com.google.android.gms.permission.AD_ID",
    "android.permission.ACCESS_ADSERVICES_TOPICS",
    "android.permission.ACCESS_ADSERVICES_ATTRIBUTION"})
@UsesApplicationMetadata(metaDataElements = {
    @MetaDataElement(name = "com.google.android.gms.version",
        value = "@integer/google_play_services_version")})
@UsesQueries(packageNames = {"com.android.vending", "com.google.market", "com.amazon.venezia",
    "com.sec.android.app.samsungapps", "com.xiaomi.market", "com.huawei.appmarket",
    "com.oppo.market", "com.bbk.appstore"},
    intents = {@IntentFilterElement(actionElements = {
        @ActionElement(name = "com.attribution.REFERRAL_PROVIDER")})})
@UsesActivities(activities = {
    @ActivityElement(name = "com.unity3d.ads.adplayer.FullScreenWebViewDisplay",
        configChanges = "fontScale|keyboard|keyboardHidden|locale|mnc|mcc|navigation|orientation|screenLayout|screenSize|smallestScreenSize|uiMode|touchscreen",
        exported = "false", hardwareAccelerated = "true",
        theme = "@android:style/Theme.NoTitleBar.Fullscreen"),
    @ActivityElement(name = "com.google.android.gms.common.api.GoogleApiActivity",
        exported = "false", theme = "@android:style/Theme.Translucent.NoTitleBar")})
@UsesContentProviders(providers = {
    @ProviderElement(name = "androidx.startup.InitializationProvider",
        authorities = "%packageName%.androidx-startup", exported = "false",
        metaDataElements = {
            @MetaDataElement(name = "androidx.work.WorkManagerInitializer", value = "androidx.startup"),
            @MetaDataElement(name = "androidx.lifecycle.ProcessLifecycleInitializer",
                value = "androidx.startup"),
            @MetaDataElement(name = "com.unity3d.services.core.configuration.AdsSdkInitializer",
                value = "androidx.startup")})})
@UsesServices(services = {
    @ServiceElement(name = "com.unity3d.ads.adplayer.AdTaskRemovalDetectionService",
        exported = "false"),
    @ServiceElement(name = "androidx.room.MultiInstanceInvalidationService",
        directBootAware = "true", exported = "false"),
    @ServiceElement(name = "androidx.work.impl.background.systemalarm.SystemAlarmService",
        directBootAware = "false", enabled = "@bool/enable_system_alarm_service_default",
        exported = "false"),
    @ServiceElement(name = "androidx.work.impl.background.systemjob.SystemJobService",
        directBootAware = "false", enabled = "@bool/enable_system_job_service_default",
        exported = "true", permission = "android.permission.BIND_JOB_SERVICE"),
    @ServiceElement(name = "androidx.work.impl.foreground.SystemForegroundService",
        directBootAware = "false", enabled = "@bool/enable_system_foreground_service_default",
        exported = "false")})
@UsesBroadcastReceivers(receivers = {
    @ReceiverElement(name = "androidx.work.impl.utils.ForceStopRunnable$BroadcastReceiver",
        directBootAware = "false", enabled = "true", exported = "false"),
    @ReceiverElement(name = "androidx.work.impl.background.systemalarm.ConstraintProxy$BatteryChargingProxy",
        directBootAware = "false", enabled = "false", exported = "false",
        intentFilters = {@IntentFilterElement(actionElements = {
            @ActionElement(name = "android.intent.action.ACTION_POWER_CONNECTED"),
            @ActionElement(name = "android.intent.action.ACTION_POWER_DISCONNECTED")})}),
    @ReceiverElement(name = "androidx.work.impl.background.systemalarm.ConstraintProxy$BatteryNotLowProxy",
        directBootAware = "false", enabled = "false", exported = "false",
        intentFilters = {@IntentFilterElement(actionElements = {
            @ActionElement(name = "android.intent.action.BATTERY_OKAY"),
            @ActionElement(name = "android.intent.action.BATTERY_LOW")})}),
    @ReceiverElement(name = "androidx.work.impl.background.systemalarm.ConstraintProxy$StorageNotLowProxy",
        directBootAware = "false", enabled = "false", exported = "false",
        intentFilters = {@IntentFilterElement(actionElements = {
            @ActionElement(name = "android.intent.action.DEVICE_STORAGE_LOW"),
            @ActionElement(name = "android.intent.action.DEVICE_STORAGE_OK")})}),
    @ReceiverElement(name = "androidx.work.impl.background.systemalarm.ConstraintProxy$NetworkStateProxy",
        directBootAware = "false", enabled = "false", exported = "false",
        intentFilters = {@IntentFilterElement(actionElements = {
            @ActionElement(name = "android.net.conn.CONNECTIVITY_CHANGE")})}),
    @ReceiverElement(name = "androidx.work.impl.background.systemalarm.RescheduleReceiver",
        directBootAware = "false", enabled = "false", exported = "false",
        intentFilters = {@IntentFilterElement(actionElements = {
            @ActionElement(name = "android.intent.action.BOOT_COMPLETED"),
            @ActionElement(name = "android.intent.action.TIME_SET"),
            @ActionElement(name = "android.intent.action.TIMEZONE_CHANGED")})}),
    @ReceiverElement(name = "androidx.work.impl.background.systemalarm.ConstraintProxyUpdateReceiver",
        directBootAware = "false", enabled = "@bool/enable_system_alarm_service_default",
        exported = "false",
        intentFilters = {@IntentFilterElement(actionElements = {
            @ActionElement(name = "androidx.work.impl.background.systemalarm.UpdateProxies")})}),
    @ReceiverElement(name = "androidx.work.impl.diagnostics.DiagnosticsReceiver",
        directBootAware = "false", enabled = "true", exported = "true",
        permission = "android.permission.DUMP",
        intentFilters = {@IntentFilterElement(actionElements = {
            @ActionElement(name = "androidx.work.diagnostics.REQUEST_DIAGNOSTICS")})})})
public final class UnityBanner extends AndroidViewComponent
    implements OnDestroyListener {
  private final Activity activity;
  private final FrameLayout frame;
  private View banner;
  private String appId = "";
  private String placement = "Banner_Android";
  private boolean testMode = true;
  private String adSize = "Banner";
  private boolean autoLoad = true;

  public UnityBanner(ComponentContainer container) {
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
      description = "The Android Game ID from the Unity dashboard (Monetization, Ad Units).")
  public void GameId(String id) {
    appId = id == null ? "" : id.trim();
  }

  @SimpleProperty
  public String GameId() {
    return appId;
  }

  @DesignerProperty(editorType = PropertyTypeConstants.PROPERTY_TYPE_STRING,
      defaultValue = "Banner_Android")
  @SimpleProperty(category = PropertyCategory.BEHAVIOR,
      description = "The banner placement (Ad Unit ID) from the Unity dashboard, such as "
          + "Banner_Android.")
  public void PlacementId(String id) {
    placement = id == null || id.trim().isEmpty() ? "Banner_Android" : id.trim();
  }

  @SimpleProperty
  public String PlacementId() {
    return placement;
  }

  @DesignerProperty(editorType = PropertyTypeConstants.PROPERTY_TYPE_BOOLEAN, defaultValue = "True")
  @SimpleProperty(category = PropertyCategory.BEHAVIOR,
      description = "When true, Unity sends test ads. Keep it on while you build and test the app.")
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
      defaultValue = "Banner", editorArgs = {"Banner", "MediumRectangle", "Leaderboard"})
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
      AdFailedToLoad(0, "Set GameId from your Unity Ads account first.");
      return;
    }
    try {
      if (banner != null) {
        frame.removeView(banner);
        UnitySdk.destroyBanner(banner);
      }
      UnitySdk.init(activity, appId, testMode, new UnitySdk.Ready() {
        @Override
        public void ready(final String error) {
          activity.runOnUiThread(new Runnable() {
            @Override
            public void run() {
              if (error != null) {
                AdFailedToLoad(0, error);
                return;
              }
              try {
                attach(UnitySdk.newBanner(activity, placement, adSize, events));
                UnitySdk.loadBanner(banner);
              } catch (Throwable e) {
                AdFailedToLoad(-1, String.valueOf(e));
              }
            }
          });
        }
      });
    } catch (Throwable e) {
      banner = null;
      if (frame.getChildCount() == 0) {
        TextView note = new TextView(activity);
        note.setText("Unity Ads banner: ads show in the built app");
        note.setPadding(12, 12, 12, 12);
        frame.addView(note);
      }
      AdFailedToLoad(-1, "Unity Ads ads show in the built app (APK or AAB): " + e);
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
        UnitySdk.destroyBanner(banner);
      } catch (Throwable e) {
        // nothing to free without the SDK
      }
    }
  }
}
