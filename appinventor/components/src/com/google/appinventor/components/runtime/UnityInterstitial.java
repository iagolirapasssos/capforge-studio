// -*- mode: java; c-basic-offset: 2; -*-
// Copyright 2026 CapForge Studio
// Released under the Apache License, Version 2.0
// http://www.apache.org/licenses/LICENSE-2.0

package com.google.appinventor.components.runtime;

import android.app.Activity;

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
 * A full-screen ad from Unity Ads: Interstitial or Rewarded. Set GameId, call LoadAd, then ShowAd after AdLoaded.
 */
@DesignerComponent(version = YaVersion.UNITYINTERSTITIAL_COMPONENT_VERSION,
    description = "<p>A full-screen ad from Unity Ads: Interstitial or Rewarded. Set GameId, call LoadAd, then ShowAd after AdLoaded.</p><p>Ads show in the built app (APK or AAB). Android only.</p>",
    category = ComponentCategory.ADS,
    nonVisible = true,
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
public final class UnityInterstitial extends AndroidNonvisibleComponent {
  private final Activity activity;
  private String appId = "";
  private String placement = "";
  private boolean testMode = true;
  private String adType = "Interstitial";
  private Object ad;
  private boolean loaded;

  public UnityInterstitial(ComponentContainer container) {
    super(container.$form());
    activity = container.$context();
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

  @DesignerProperty(editorType = PropertyTypeConstants.PROPERTY_TYPE_STRING, defaultValue = "")
  @SimpleProperty(category = PropertyCategory.BEHAVIOR,
      description = "The placement (Ad Unit ID) from the Unity dashboard. Empty uses "
          + "Interstitial_Android or Rewarded_Android, Unity's default units.")
  public void PlacementId(String id) {
    placement = id == null ? "" : id.trim();
  }

  @SimpleProperty
  public String PlacementId() {
    return placement;
  }

  private String unit() {
    return !placement.isEmpty() ? placement
        : "Rewarded".equals(adType) ? "Rewarded_Android" : "Interstitial_Android";
  }

  @DesignerProperty(editorType = PropertyTypeConstants.PROPERTY_TYPE_BOOLEAN, defaultValue = "True")
  @SimpleProperty(category = PropertyCategory.BEHAVIOR,
      description = "When true, test ads are shown. Keep it on while you build and test the app.")
  public void TestMode(boolean test) {
    // The Companion always shows test ads, because real ads there would break the ad
    // networks' rules (the Companion is not the app that owns the ad unit).
    testMode = test || form instanceof ReplForm;
  }

  @SimpleProperty
  public boolean TestMode() {
    return testMode;
  }

  @DesignerProperty(editorType = PropertyTypeConstants.PROPERTY_TYPE_CHOICES,
      defaultValue = "Interstitial", editorArgs = {"Interstitial", "Rewarded"})
  @SimpleProperty(category = PropertyCategory.BEHAVIOR,
      description = "The kind of full-screen ad: Interstitial or Rewarded (a video that gives "
          + "a reward in UserEarnedReward when it is watched to the end).")
  public void AdType(String type) {
    adType = type == null || type.isEmpty() ? "Interstitial" : type;
  }

  @SimpleProperty
  public String AdType() {
    return adType;
  }

  @SimpleProperty(category = PropertyCategory.BEHAVIOR,
      description = "Whether an ad is loaded and ready for ShowAd.")
  public boolean IsLoaded() {
    return loaded;
  }

  @SimpleFunction(description = "Loads an ad. AdLoaded or AdFailedToLoad tells you how it went. "
      + "Load it a little before you want to show it.")
  public void LoadAd() {
    if (appId.isEmpty()) {
      AdFailedToLoad(0, "Set GameId from your Unity Ads account first.");
      return;
    }
    loaded = false;
    try {
      UnitySdk.init(activity, appId, testMode, new UnitySdk.Ready() {
        @Override
        public void ready(final String error) {
          if (error != null) {
            events.onFailedToLoad(0, error);
            return;
          }
          try {
            UnitySdk.load(unit(), events);
          } catch (Throwable e) {
            events.onFailedToLoad(-1, String.valueOf(e));
          }
        }
      });
    } catch (Throwable e) {
      AdFailedToLoad(-1, "Unity Ads ads show in the built app (APK or AAB): " + e);
    }
  }

  @SimpleFunction(description = "Shows the loaded ad over the app. AdShown, AdDismissed or "
      + "AdFailedToShow tell you what happened.")
  public void ShowAd() {
    if (!loaded) {
      AdFailedToShow("The ad is not loaded yet. Call LoadAd and wait for AdLoaded.");
      return;
    }
    loaded = false;
    try {
      UnitySdk.show(activity, unit(), "Rewarded".equals(adType), events);
    } catch (Throwable e) {
      AdFailedToShow(String.valueOf(e));
    }
  }

  final AdEvents events = new AdEvents() {
    @Override
    public void onLoaded() {
      run(new Runnable() { public void run() { loaded = true; AdLoaded(); } });
    }

    @Override
    public void onFailedToLoad(final int code, final String message) {
      run(new Runnable() { public void run() { AdFailedToLoad(code, message); } });
    }

    @Override
    public void onShown() {
      run(new Runnable() { public void run() { AdShown(); } });
    }

    @Override
    public void onDismissed() {
      run(new Runnable() { public void run() { AdDismissed(); } });
    }

    @Override
    public void onFailedToShow(final String message) {
      run(new Runnable() { public void run() { AdFailedToShow(message); } });
    }

    @Override
    public void onClicked() {
      run(new Runnable() { public void run() { AdClicked(); } });
    }

    @Override
    public void onReward(final String type, final int amount) {
      run(new Runnable() { public void run() { UserEarnedReward(type, amount); } });
    }
  };

  private void run(Runnable r) {
    activity.runOnUiThread(r);
  }

  @SimpleEvent(description = "An ad was loaded and ShowAd can show it.")
  public void AdLoaded() {
    EventDispatcher.dispatchEvent(this, "AdLoaded");
  }

  @SimpleEvent(description = "No ad could be loaded. errorCode 3 means there was no ad to "
      + "show right now, which is common for new apps.")
  public void AdFailedToLoad(int errorCode, String message) {
    EventDispatcher.dispatchEvent(this, "AdFailedToLoad", errorCode, message);
  }

  @SimpleEvent(description = "The ad is on the screen.")
  public void AdShown() {
    EventDispatcher.dispatchEvent(this, "AdShown");
  }

  @SimpleEvent(description = "The user closed the ad and is back in the app.")
  public void AdDismissed() {
    EventDispatcher.dispatchEvent(this, "AdDismissed");
  }

  @SimpleEvent(description = "The ad could not be shown.")
  public void AdFailedToShow(String message) {
    EventDispatcher.dispatchEvent(this, "AdFailedToShow", message);
  }

  @SimpleEvent(description = "The user tapped the ad.")
  public void AdClicked() {
    EventDispatcher.dispatchEvent(this, "AdClicked");
  }

  @SimpleEvent(description = "A Rewarded ad was watched to the end: give the reward now.")
  public void UserEarnedReward(String rewardType, int amount) {
    EventDispatcher.dispatchEvent(this, "UserEarnedReward", rewardType, amount);
  }
}
