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
import com.google.appinventor.components.runtime.ads.AdMobLibraries;
import com.google.appinventor.components.runtime.ads.AdMobSdk;

/**
 * A banner ad from Google AdMob, shown inside the screen like any other component.
 */
@DesignerComponent(version = YaVersion.ADMOBBANNER_COMPONENT_VERSION,
    description = "<p>A banner ad from Google AdMob. Put it at the top or bottom of the screen, "
        + "set <code>AdUnitId</code> to a banner ad unit from your AdMob account and set the "
        + "AdMob app ID in Project Properties. Leave <code>TestMode</code> on while you test: "
        + "Google's test ads are shown and nothing is paid.</p>"
        + "<p>Ads show in the built app (APK or AAB). Android only.</p>",
    category = ComponentCategory.ADS,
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
public final class AdMobBanner extends AndroidViewComponent
    implements OnPauseListener, OnResumeListener, OnDestroyListener {
  private static final String LOG_TAG = "AdMobBanner";

  private final Activity activity;
  private final FrameLayout frame;
  private View banner;
  private String adUnitId = "";
  private boolean testMode = true;
  private String adSize = "Adaptive";
  private boolean autoLoad = true;
  private boolean loadPosted;

  public AdMobBanner(ComponentContainer container) {
    super(container);
    activity = container.$context();
    frame = new FrameLayout(activity);
    container.$add(this);
    Width(LENGTH_FILL_PARENT);
    container.$form().registerForOnPause(this);
    container.$form().registerForOnResume(this);
    container.$form().registerForOnDestroy(this);
    scheduleAutoLoad();
  }

  @Override
  public View getView() {
    return frame;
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
    testMode = test || container.$form() instanceof ReplForm;
  }

  @SimpleProperty(description = "When true, Google's test ads are shown instead of your own ad "
      + "unit. Keep it on while you build and test the app.")
  public boolean TestMode() {
    return testMode;
  }

  private String unitToUse(String testUnit) {
    return testMode || adUnitId.isEmpty() ? testUnit : adUnitId;
  }

  /**
   * The size of the banner. Adaptive fills the width of the screen and is what Google advises.
   */
  @DesignerProperty(editorType = PropertyTypeConstants.PROPERTY_TYPE_CHOICES,
      defaultValue = "Adaptive",
      editorArgs = {"Adaptive", "Banner", "LargeBanner", "MediumRectangle", "FullBanner",
          "Leaderboard"})
  @SimpleProperty(category = PropertyCategory.APPEARANCE)
  public void AdSize(String size) {
    adSize = size == null || size.isEmpty() ? "Adaptive" : size;
  }

  @SimpleProperty(description = "The size of the banner: Adaptive, Banner, LargeBanner, "
      + "MediumRectangle, FullBanner or Leaderboard.")
  public String AdSize() {
    return adSize;
  }

  /**
   * When true, the banner loads an ad as soon as the screen opens.
   */
  @DesignerProperty(editorType = PropertyTypeConstants.PROPERTY_TYPE_BOOLEAN, defaultValue = "True")
  @SimpleProperty(category = PropertyCategory.BEHAVIOR)
  public void AutoLoad(boolean load) {
    autoLoad = load;
  }

  @SimpleProperty(description = "When true, the banner loads an ad as soon as the screen opens.")
  public boolean AutoLoad() {
    return autoLoad;
  }

  private void scheduleAutoLoad() {
    if (loadPosted) {
      return;
    }
    loadPosted = true;
    // Wait until the designer properties are set before loading.
    frame.post(new Runnable() {
      @Override
      public void run() {
        if (autoLoad && banner == null) {
          LoadAd();
        }
      }
    });
  }

  @SimpleFunction(description = "Loads a new ad into the banner. AdLoaded or AdFailedToLoad "
      + "tells you how it went.")
  public void LoadAd() {
    try {
      if (banner != null) {
        frame.removeView(banner);
        AdMobSdk.destroyBanner(banner);
      }
      banner = AdMobSdk.newBanner(activity, unitToUse(AdMobSdk.TEST_BANNER), adSize, events);
      frame.addView(banner, new FrameLayout.LayoutParams(
          ViewGroup.LayoutParams.WRAP_CONTENT, ViewGroup.LayoutParams.WRAP_CONTENT,
          android.view.Gravity.CENTER));
      AdMobSdk.loadBanner(banner);
    } catch (Throwable e) {
      banner = null;
      if (frame.getChildCount() == 0) {
        TextView note = new TextView(activity);
        note.setText("AdMob banner: ads show in the built app");
        note.setPadding(12, 12, 12, 12);
        frame.addView(note);
      }
      unavailable(e);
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

  @SimpleEvent(description = "The ad opened a page over the app.")
  public void AdOpened() {
    EventDispatcher.dispatchEvent(this, "AdOpened");
  }

  @SimpleEvent(description = "The user came back to the app from the page the ad opened.")
  public void AdClosed() {
    EventDispatcher.dispatchEvent(this, "AdClosed");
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
    @Override public void onShown() { AdOpened(); }
    @Override public void onDismissed() { AdClosed(); }
    @Override public void onFailedToShow(String message) { }
    @Override public void onClicked() { AdClicked(); }
    @Override public void onReward(String type, int amount) { }
  };

  @Override
  public void onPause() {
    if (banner != null) {
      try {
        AdMobSdk.pauseBanner(banner);
      } catch (Throwable e) {
        // nothing to pause
      }
    }
  }

  @Override
  public void onResume() {
    if (banner != null) {
      try {
        AdMobSdk.resumeBanner(banner);
      } catch (Throwable e) {
        // nothing to resume
      }
    }
  }

  @Override
  public void onDestroy() {
    if (banner != null) {
      try {
        AdMobSdk.destroyBanner(banner);
      } catch (Throwable e) {
        // nothing to destroy
      }
      banner = null;
    }
  }
}
