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

import com.google.appinventor.components.runtime.ads.StartIoSdk;

/**
 * A full-screen ad from Start.io: Interstitial, Video or Rewarded. Set AppId, call LoadAd, then ShowAd after AdLoaded.
 */
@DesignerComponent(version = YaVersion.STARTIOINTERSTITIAL_COMPONENT_VERSION,
    description = "<p>A full-screen ad from Start.io: Interstitial, Video or Rewarded. Set AppId, call LoadAd, then ShowAd after AdLoaded.</p><p>Ads show in the built app (APK or AAB). Android only.</p>",
    category = ComponentCategory.ADS,
    nonVisible = true,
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
public final class StartIoInterstitial extends AndroidNonvisibleComponent {
  private final Activity activity;
  private String appId = "";
  private String placement = "";
  private boolean testMode = true;
  private String adType = "Interstitial";
  private Object ad;
  private boolean loaded;

  public StartIoInterstitial(ComponentContainer container) {
    super(container.$form());
    activity = container.$context();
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
      defaultValue = "Interstitial", editorArgs = {"Interstitial", "Video", "Rewarded"})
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
      AdFailedToLoad(0, "Set AppId from your Start.io account first.");
      return;
    }
    loaded = false;
    try {
      StartIoSdk.init(activity, appId, testMode);
      ad = StartIoSdk.newFullScreen(activity);
      StartIoSdk.load(ad, adType, events);
    } catch (Throwable e) {
      AdFailedToLoad(-1, "Start.io ads show in the built app (APK or AAB): " + e);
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
      StartIoSdk.show(ad, events);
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
