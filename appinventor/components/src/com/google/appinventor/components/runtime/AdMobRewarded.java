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
import com.google.appinventor.components.runtime.ads.AdMobLibraries;
import com.google.appinventor.components.runtime.ads.AdMobSdk;

/**
 * A full-screen ad from Google AdMob that gives the user a reward for watching it.
 */
@DesignerComponent(version = YaVersion.ADMOBREWARDED_COMPONENT_VERSION,
    description = "<p>A full-screen ad from Google AdMob that gives the user a reward, like an extra life, "
        + "for watching it. Call <code>LoadAd</code>, wait for <code>AdLoaded</code>, then call "
        + "<code>ShowAd</code> when the user asks for the reward. <code>UserEarnedReward</code> "
        + "tells you when to give it. Set <code>AdUnitId</code> to a rewarded ad unit and the "
        + "AdMob app ID in Project Properties. Leave <code>TestMode</code> on while you test.</p>"
        + "<p>Ads show in the built app (APK or AAB). Android only.</p>",
    category = ComponentCategory.ADS,
    nonVisible = true,
    androidMinSdk = 24,
    iconName = "images/admob.svg")
@SimpleObject
@UsesLibraries(libraries = AdMobLibraries.LIST)
@UsesPermissions({
    "android.permission.INTERNET",
    "android.permission.ACCESS_NETWORK_STATE",
    "android.permission.WAKE_LOCK",
    "com.google.android.gms.permission.AD_ID",
    "android.permission.ACCESS_ADSERVICES_AD_ID",
    "android.permission.ACCESS_ADSERVICES_ATTRIBUTION",
    "android.permission.ACCESS_ADSERVICES_TOPICS"})
@UsesApplicationMetadata(metaDataElements = {
    @MetaDataElement(name = "com.google.android.gms.ads.APPLICATION_ID", value = "%admobAppId%"),
    @MetaDataElement(name = "com.google.android.gms.version",
        value = "@integer/google_play_services_version")})
@UsesActivities(activities = {
    @ActivityElement(name = "com.google.android.gms.ads.AdActivity",
        configChanges = "keyboard|keyboardHidden|orientation|screenLayout|uiMode|screenSize|smallestScreenSize",
        exported = "false", theme = "@android:style/Theme.Translucent"),
    @ActivityElement(name = "com.google.android.gms.ads.OutOfContextTestingActivity",
        configChanges = "keyboard|keyboardHidden|orientation|screenLayout|uiMode|screenSize|smallestScreenSize",
        exported = "false"),
    @ActivityElement(name = "com.google.android.gms.ads.NotificationHandlerActivity",
        excludeFromRecents = "true", exported = "false", launchMode = "singleTask",
        taskAffinity = "", theme = "@android:style/Theme.Translucent.NoTitleBar"),
    @ActivityElement(name = "com.google.android.gms.common.api.GoogleApiActivity",
        exported = "false", theme = "@android:style/Theme.Translucent.NoTitleBar"),
    @ActivityElement(name = "com.google.android.play.core.hsdp.service.HsdpShimActivity",
        configChanges = "orientation|screenSize|screenLayout|keyboardHidden",
        excludeFromRecents = "true", exported = "false", launchMode = "singleTop",
        theme = "@style/Theme.HsdpServiceTransparent")})
@UsesQueries(packageNames = {"com.android.vending"},
    intents = {
        @IntentFilterElement(
            actionElements = {@ActionElement(name = "android.intent.action.VIEW")},
            categoryElements = {@CategoryElement(name = "android.intent.category.BROWSABLE")},
            dataElements = {@DataElement(scheme = "https")}),
        @IntentFilterElement(actionElements = {
            @ActionElement(name = "android.support.customtabs.action.CustomTabsService")})})
@UsesContentProviders(providers = {
    @ProviderElement(name = "com.google.android.gms.ads.MobileAdsInitProvider",
        authorities = "%packageName%.mobileadsinitprovider", exported = "false", initOrder = "100"),
    @ProviderElement(name = "androidx.startup.InitializationProvider",
        authorities = "%packageName%.androidx-startup", exported = "false",
        metaDataElements = {
            @MetaDataElement(name = "androidx.work.WorkManagerInitializer", value = "androidx.startup")})})
@UsesServices(services = {
    @ServiceElement(name = "com.google.android.gms.ads.AdService", enabled = "true", exported = "false"),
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
public final class AdMobRewarded extends AndroidNonvisibleComponent {
  private static final String LOG_TAG = "AdMobRewarded";

  private final Activity activity;
  private final AdMobSdk.Loaded slot;
  private String adUnitId = "";
  private boolean testMode = true;

  public AdMobRewarded(ComponentContainer container) {
    super(container.$form());
    activity = container.$context();
    AdMobSdk.Loaded s = null;
    try {
      s = new AdMobSdk.Loaded();
    } catch (Throwable e) {
      // The SDK is missing; LoadAd reports it.
    }
    slot = s;
  }

  /**
   * The ad unit ID from your AdMob account, like ca-app-pub-1234567890123456/1234567890.
   */
  @DesignerProperty(editorType = PropertyTypeConstants.PROPERTY_TYPE_STRING, defaultValue = "")
  @SimpleProperty(category = PropertyCategory.BEHAVIOR)
  public void AdUnitId(String id) {
    adUnitId = id == null ? "" : id.trim();
  }

  @SimpleProperty(description = "The ad unit ID from your AdMob account, like "
      + "ca-app-pub-1234567890123456/1234567890.")
  public String AdUnitId() {
    return adUnitId;
  }

  /**
   * When true, Google's test ads are shown instead of your own ad unit. Keep it on while you
   * build and test the app, because clicking your own real ads can get your AdMob account closed.
   */
  @DesignerProperty(editorType = PropertyTypeConstants.PROPERTY_TYPE_BOOLEAN, defaultValue = "True")
  @SimpleProperty(category = PropertyCategory.BEHAVIOR)
  public void TestMode(boolean test) {
    // The Companion always shows test ads, because real ads there would break the ad
    // networks' rules (the Companion is not the app that owns the ad unit).
    testMode = test || form instanceof ReplForm;
  }

  @SimpleProperty(description = "When true, Google's test ads are shown instead of your own ad "
      + "unit. Keep it on while you build and test the app.")
  public boolean TestMode() {
    return testMode;
  }

  private String unitToUse(String testUnit) {
    return testMode || adUnitId.isEmpty() ? testUnit : adUnitId;
  }

  @SimpleProperty(description = "True when an ad is loaded and ShowAd can show it.")
  public boolean IsLoaded() {
    return slot != null && slot.isLoaded();
  }

  @SimpleFunction(description = "Loads an rewarded ad. Call ShowAd after AdLoaded, at a "
      + "natural pause in the app, like between two levels.")
  public void LoadAd() {
    try {
      if (slot == null) {
        throw new IllegalStateException("Mobile Ads SDK missing");
      }
      AdMobSdk.loadRewarded(activity, unitToUse(AdMobSdk.TEST_REWARDED), slot, events);
    } catch (Throwable e) {
      unavailable(e);
    }
  }

  @SimpleFunction(description = "Shows the loaded ad over the whole screen. Does nothing and "
      + "fires AdFailedToShow when no ad is loaded yet.")
  public void ShowAd() {
    if (!IsLoaded()) {
      AdFailedToShow("No ad is loaded yet. Call LoadAd and wait for AdLoaded.");
      return;
    }
    try {
      AdMobSdk.showRewarded(activity, slot, events);
    } catch (Throwable e) {
      AdFailedToShow(String.valueOf(e));
    }
  }

  @SimpleEvent(description = "An ad was loaded and can be shown.")
  public void AdLoaded() {
    EventDispatcher.dispatchEvent(this, "AdLoaded");
  }

  @SimpleEvent(description = "No ad could be loaded. errorCode 3 means AdMob had no ad to show "
      + "right now, which is common for new ad units.")
  public void AdFailedToLoad(int errorCode, String message) {
    EventDispatcher.dispatchEvent(this, "AdFailedToLoad", errorCode, message);
  }

  @SimpleEvent(description = "The user tapped the ad.")
  public void AdClicked() {
    EventDispatcher.dispatchEvent(this, "AdClicked");
  }
  @SimpleEvent(description = "The ad now covers the screen.")
  public void AdShown() {
    EventDispatcher.dispatchEvent(this, "AdShown");
  }

  @SimpleEvent(description = "The user closed the ad and is back in the app.")
  public void AdClosed() {
    EventDispatcher.dispatchEvent(this, "AdClosed");
  }

  @SimpleEvent(description = "The ad could not be shown.")
  public void AdFailedToShow(String message) {
    EventDispatcher.dispatchEvent(this, "AdFailedToShow", message);
  }

  @SimpleEvent(description = "The user watched the ad long enough to earn the reward. Give the "
      + "reward here, for example extra lives or coins.")
  public void UserEarnedReward(String rewardType, int amount) {
    EventDispatcher.dispatchEvent(this, "UserEarnedReward", rewardType, amount);
  }

  /** Reports that the Mobile Ads SDK is missing or failed, instead of closing the app. */
  private void unavailable(Throwable e) {
    String msg = "Ads are not available in this build: " + e;
    android.util.Log.w(LOG_TAG, msg, e);
    AdFailedToLoad(-1, msg);
  }

  private final AdEvents events = new AdEvents() {
    @Override public void onLoaded() { AdLoaded(); }
    @Override public void onFailedToLoad(int code, String message) { AdFailedToLoad(code, message); }
    @Override public void onShown() { AdShown(); }
    @Override public void onDismissed() { AdClosed(); }
    @Override public void onFailedToShow(String message) { AdFailedToShow(message); }
    @Override public void onClicked() { AdClicked(); }
    @Override public void onReward(String type, int amount) { UserEarnedReward(type, amount); }
  };
}
