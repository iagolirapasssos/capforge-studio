// -*- mode: java; c-basic-offset: 2; -*-
// Copyright 2026 CapForge Studio
// Released under the Apache License, Version 2.0
// http://www.apache.org/licenses/LICENSE-2.0

package com.google.appinventor.components.runtime;

import android.app.ActivityManager;
import android.content.BroadcastReceiver;
import android.content.Context;
import android.content.Intent;
import android.content.IntentFilter;
import android.hardware.Sensor;
import android.hardware.SensorManager;
import android.os.BatteryManager;
import android.os.Build;
import android.os.Environment;
import android.os.StatFs;
import android.os.SystemClock;
import android.util.DisplayMetrics;
import android.view.Display;
import android.view.View;
import android.view.Window;
import android.view.WindowManager;

import com.google.appinventor.components.annotations.DesignerComponent;
import com.google.appinventor.components.annotations.DesignerProperty;
import com.google.appinventor.components.annotations.PropertyCategory;
import com.google.appinventor.components.annotations.SimpleEvent;
import com.google.appinventor.components.annotations.SimpleFunction;
import com.google.appinventor.components.annotations.SimpleObject;
import com.google.appinventor.components.annotations.SimpleProperty;
import com.google.appinventor.components.common.ComponentCategory;
import com.google.appinventor.components.common.PropertyTypeConstants;
import com.google.appinventor.components.common.YaVersion;
import com.google.appinventor.components.runtime.util.YailList;

import java.util.ArrayList;
import java.util.List;
import java.util.Locale;
import java.util.TimeZone;

/**
 * Reads the phone's details for maintenance apps: model, system, battery, memory, storage,
 * screen and sensors. It can also keep the screen on, set its brightness and hide the
 * system bars, which helps tests such as finding dead pixels.
 */
@DesignerComponent(version = YaVersion.DEVICEINFO_COMPONENT_VERSION,
    description = "Reads the phone's details for maintenance apps: maker and model, system "
        + "version, battery (level, charging, temperature, health), memory, storage, screen "
        + "(size, density, refresh rate) and sensors. It can keep the screen on, set its "
        + "brightness and hide the system bars for screen tests such as dead pixels.",
    category = ComponentCategory.SENSORS,
    nonVisible = true,
    iconName = "images/deviceInfo.svg")
@SimpleObject
public class DeviceInfo extends AndroidNonvisibleComponent implements OnResumeListener,
    OnPauseListener, OnDestroyListener {

  private boolean monitorBattery = true;
  private boolean receiverOn = false;
  private boolean keepScreenOn = false;
  private boolean hideBars = false;
  private int lastLevel = -1;
  private boolean lastCharging = false;

  private final BroadcastReceiver batteryReceiver = new BroadcastReceiver() {
    @Override
    public void onReceive(Context context, Intent intent) {
      int level = levelOf(intent);
      boolean charging = chargingOf(intent);
      if (level != lastLevel || charging != lastCharging) {
        lastLevel = level;
        lastCharging = charging;
        BatteryChanged(level, charging);
      }
    }
  };

  public DeviceInfo(ComponentContainer container) {
    super(container.$form());
    form.registerForOnResume(this);
    form.registerForOnPause(this);
    form.registerForOnDestroy(this);
    startBattery();
  }

  // region Device

  @SimpleProperty(category = PropertyCategory.BEHAVIOR, description = "The maker, such as Samsung.")
  public String Manufacturer() {
    return Build.MANUFACTURER == null ? "" : Build.MANUFACTURER;
  }

  @SimpleProperty(category = PropertyCategory.BEHAVIOR, description = "The brand, such as samsung or motorola.")
  public String Brand() {
    return Build.BRAND == null ? "" : Build.BRAND;
  }

  @SimpleProperty(category = PropertyCategory.BEHAVIOR, description = "The model, such as SM-A546E.")
  public String Model() {
    return Build.MODEL == null ? "" : Build.MODEL;
  }

  @SimpleProperty(category = PropertyCategory.BEHAVIOR,
      description = "The hardware name the maker gave the board, such as the device code name.")
  public String DeviceCode() {
    return Build.DEVICE == null ? "" : Build.DEVICE;
  }

  @SimpleProperty(category = PropertyCategory.BEHAVIOR, description = "android or ios.")
  public String Platform() {
    return "android";
  }

  @SimpleProperty(category = PropertyCategory.BEHAVIOR, description = "The system version, such as 15.")
  public String SystemVersion() {
    return Build.VERSION.RELEASE == null ? "" : Build.VERSION.RELEASE;
  }

  @SimpleProperty(category = PropertyCategory.BEHAVIOR, description = "The Android API level, such as 35.")
  public int ApiLevel() {
    return Build.VERSION.SDK_INT;
  }

  @SimpleProperty(category = PropertyCategory.BEHAVIOR,
      description = "The date of the last Android security update, such as 2026-11-01.")
  public String SecurityPatch() {
    return Build.VERSION.SDK_INT >= 23 && Build.VERSION.SECURITY_PATCH != null
        ? Build.VERSION.SECURITY_PATCH : "";
  }

  @SimpleProperty(category = PropertyCategory.BEHAVIOR,
      description = "True when the app runs in an emulator rather than a real phone.")
  public boolean IsEmulator() {
    String fp = Build.FINGERPRINT == null ? "" : Build.FINGERPRINT;
    String model = Model();
    return fp.startsWith("generic") || fp.contains("emulator") || model.contains("Emulator")
        || model.contains("Android SDK built for") || Build.HARDWARE.contains("ranchu")
        || Build.HARDWARE.contains("goldfish");
  }

  @SimpleProperty(category = PropertyCategory.BEHAVIOR, description = "The number of processor cores.")
  public int ProcessorCores() {
    return Runtime.getRuntime().availableProcessors();
  }

  @SimpleProperty(category = PropertyCategory.BEHAVIOR,
      description = "The processor families the phone runs, such as arm64-v8a.")
  public String ProcessorArchitecture() {
    if (Build.VERSION.SDK_INT >= 21 && Build.SUPPORTED_ABIS != null && Build.SUPPORTED_ABIS.length > 0) {
      return join(Build.SUPPORTED_ABIS);
    }
    return Build.CPU_ABI == null ? "" : Build.CPU_ABI;
  }

  @SimpleProperty(category = PropertyCategory.BEHAVIOR,
      description = "How long the phone has been on since it last started, in seconds.")
  public long UptimeSeconds() {
    return SystemClock.elapsedRealtime() / 1000;
  }

  @SimpleProperty(category = PropertyCategory.BEHAVIOR, description = "The phone's language, such as pt-BR.")
  public String Language() {
    Locale l = Locale.getDefault();
    return l.getCountry().isEmpty() ? l.getLanguage() : l.getLanguage() + "-" + l.getCountry();
  }

  @SimpleProperty(category = PropertyCategory.BEHAVIOR, description = "The time zone, such as America/Fortaleza.")
  public String TimeZone() {
    return TimeZone.getDefault().getID();
  }

  // endregion

  // region Battery

  @DesignerProperty(editorType = PropertyTypeConstants.PROPERTY_TYPE_BOOLEAN, defaultValue = "True")
  @SimpleProperty(category = PropertyCategory.BEHAVIOR)
  public void MonitorBattery(boolean on) {
    monitorBattery = on;
    if (on) {
      startBattery();
    } else {
      stopBattery();
    }
  }

  @SimpleProperty(description = "When true, BatteryChanged runs when the level or charging changes.")
  public boolean MonitorBattery() {
    return monitorBattery;
  }

  @SimpleProperty(category = PropertyCategory.BEHAVIOR, description = "Battery level from 0 to 100.")
  public int BatteryLevel() {
    return levelOf(battery());
  }

  @SimpleProperty(category = PropertyCategory.BEHAVIOR, description = "True while the phone is charging.")
  public boolean IsCharging() {
    return chargingOf(battery());
  }

  @SimpleProperty(category = PropertyCategory.BEHAVIOR,
      description = "Where the power comes from: usb, ac, wireless or none.")
  public String ChargingSource() {
    Intent b = battery();
    int plugged = b == null ? 0 : b.getIntExtra(BatteryManager.EXTRA_PLUGGED, 0);
    if (plugged == BatteryManager.BATTERY_PLUGGED_USB) {
      return "usb";
    } else if (plugged == BatteryManager.BATTERY_PLUGGED_AC) {
      return "ac";
    } else if (plugged == BatteryManager.BATTERY_PLUGGED_WIRELESS) {
      return "wireless";
    }
    return "none";
  }

  @SimpleProperty(category = PropertyCategory.BEHAVIOR, description = "Battery temperature in degrees Celsius.")
  public double BatteryTemperature() {
    Intent b = battery();
    return b == null ? 0 : b.getIntExtra(BatteryManager.EXTRA_TEMPERATURE, 0) / 10.0;
  }

  @SimpleProperty(category = PropertyCategory.BEHAVIOR, description = "Battery voltage in volts.")
  public double BatteryVoltage() {
    Intent b = battery();
    return b == null ? 0 : b.getIntExtra(BatteryManager.EXTRA_VOLTAGE, 0) / 1000.0;
  }

  @SimpleProperty(category = PropertyCategory.BEHAVIOR,
      description = "Battery health: good, overheat, dead, overvoltage, cold, failure or unknown.")
  public String BatteryHealth() {
    Intent b = battery();
    int h = b == null ? 0 : b.getIntExtra(BatteryManager.EXTRA_HEALTH, 0);
    switch (h) {
      case BatteryManager.BATTERY_HEALTH_GOOD: return "good";
      case BatteryManager.BATTERY_HEALTH_OVERHEAT: return "overheat";
      case BatteryManager.BATTERY_HEALTH_DEAD: return "dead";
      case BatteryManager.BATTERY_HEALTH_OVER_VOLTAGE: return "overvoltage";
      case BatteryManager.BATTERY_HEALTH_COLD: return "cold";
      case BatteryManager.BATTERY_HEALTH_UNSPECIFIED_FAILURE: return "failure";
      default: return "unknown";
    }
  }

  @SimpleProperty(category = PropertyCategory.BEHAVIOR,
      description = "The battery's chemistry, such as Li-ion.")
  public String BatteryTechnology() {
    Intent b = battery();
    String t = b == null ? null : b.getStringExtra(BatteryManager.EXTRA_TECHNOLOGY);
    return t == null ? "" : t;
  }

  @SimpleProperty(category = PropertyCategory.BEHAVIOR,
      description = "How many full charge cycles the battery has done, or -1 when the phone "
          + "does not say (Android 14 and later).")
  public int BatteryCycleCount() {
    Intent b = battery();
    return b == null || Build.VERSION.SDK_INT < 34 ? -1
        : b.getIntExtra("android.os.extra.CYCLE_COUNT", -1);
  }

  // endregion

  // region Memory and storage

  @SimpleProperty(category = PropertyCategory.BEHAVIOR, description = "Total memory (RAM) in megabytes.")
  public long TotalMemoryMB() {
    ActivityManager.MemoryInfo m = memory();
    return m == null ? 0 : m.totalMem / (1024 * 1024);
  }

  @SimpleProperty(category = PropertyCategory.BEHAVIOR, description = "Free memory (RAM) in megabytes.")
  public long AvailableMemoryMB() {
    ActivityManager.MemoryInfo m = memory();
    return m == null ? 0 : m.availMem / (1024 * 1024);
  }

  @SimpleProperty(category = PropertyCategory.BEHAVIOR, description = "True when the phone is low on memory.")
  public boolean IsLowMemory() {
    ActivityManager.MemoryInfo m = memory();
    return m != null && m.lowMemory;
  }

  @SimpleProperty(category = PropertyCategory.BEHAVIOR, description = "Total internal storage in megabytes.")
  public long TotalStorageMB() {
    StatFs s = new StatFs(Environment.getDataDirectory().getPath());
    return s.getBlockCountLong() * s.getBlockSizeLong() / (1024 * 1024);
  }

  @SimpleProperty(category = PropertyCategory.BEHAVIOR, description = "Free internal storage in megabytes.")
  public long FreeStorageMB() {
    StatFs s = new StatFs(Environment.getDataDirectory().getPath());
    return s.getAvailableBlocksLong() * s.getBlockSizeLong() / (1024 * 1024);
  }

  // endregion

  // region Screen

  @SimpleProperty(category = PropertyCategory.BEHAVIOR, description = "Screen width in real pixels.")
  public int ScreenWidthPixels() {
    return realMetrics().widthPixels;
  }

  @SimpleProperty(category = PropertyCategory.BEHAVIOR, description = "Screen height in real pixels.")
  public int ScreenHeightPixels() {
    return realMetrics().heightPixels;
  }

  @SimpleProperty(category = PropertyCategory.BEHAVIOR, description = "Screen density in dots per inch.")
  public int ScreenDpi() {
    return realMetrics().densityDpi;
  }

  @SimpleProperty(category = PropertyCategory.BEHAVIOR,
      description = "Screen diagonal in inches, worked out from its pixels and density.")
  public double ScreenInches() {
    DisplayMetrics m = realMetrics();
    double w = m.widthPixels / (double) m.xdpi;
    double h = m.heightPixels / (double) m.ydpi;
    return Math.round(Math.sqrt(w * w + h * h) * 10) / 10.0;
  }

  @SimpleProperty(category = PropertyCategory.BEHAVIOR, description = "How many times a second the screen redraws, such as 60 or 120.")
  public int RefreshRate() {
    Display d = display();
    return d == null ? 60 : Math.round(d.getRefreshRate());
  }

  /** Keeps the screen from turning off while the app is open. */
  @DesignerProperty(editorType = PropertyTypeConstants.PROPERTY_TYPE_BOOLEAN, defaultValue = "False")
  @SimpleProperty(category = PropertyCategory.BEHAVIOR)
  public void KeepScreenOn(boolean on) {
    keepScreenOn = on;
    Window w = form.getWindow();
    if (on) {
      w.addFlags(WindowManager.LayoutParams.FLAG_KEEP_SCREEN_ON);
    } else {
      w.clearFlags(WindowManager.LayoutParams.FLAG_KEEP_SCREEN_ON);
    }
  }

  @SimpleProperty(description = "Keeps the screen from turning off while the app is open.")
  public boolean KeepScreenOn() {
    return keepScreenOn;
  }

  /**
   * The app's screen brightness from 0 to 100, or -1 to follow the phone's setting.
   * It only changes this app, not the phone's setting.
   */
  @SimpleProperty(category = PropertyCategory.BEHAVIOR)
  public void ScreenBrightness(int percent) {
    Window w = form.getWindow();
    WindowManager.LayoutParams lp = w.getAttributes();
    lp.screenBrightness = percent < 0 ? WindowManager.LayoutParams.BRIGHTNESS_OVERRIDE_NONE
        : Math.max(0.01f, Math.min(1f, percent / 100f));
    w.setAttributes(lp);
  }

  @SimpleProperty(description = "The app's screen brightness from 0 to 100, or -1 when it "
      + "follows the phone's setting.")
  public int ScreenBrightness() {
    float b = form.getWindow().getAttributes().screenBrightness;
    return b < 0 ? -1 : Math.round(b * 100);
  }

  /** Hides the status bar and the navigation bar so the app fills the whole screen. */
  @DesignerProperty(editorType = PropertyTypeConstants.PROPERTY_TYPE_BOOLEAN, defaultValue = "False")
  @SimpleProperty(category = PropertyCategory.APPEARANCE)
  @SuppressWarnings("deprecation")
  public void HideSystemBars(boolean hide) {
    hideBars = hide;
    View decor = form.getWindow().getDecorView();
    if (hide) {
      decor.setSystemUiVisibility(View.SYSTEM_UI_FLAG_FULLSCREEN
          | View.SYSTEM_UI_FLAG_HIDE_NAVIGATION | View.SYSTEM_UI_FLAG_IMMERSIVE_STICKY
          | View.SYSTEM_UI_FLAG_LAYOUT_FULLSCREEN | View.SYSTEM_UI_FLAG_LAYOUT_HIDE_NAVIGATION
          | View.SYSTEM_UI_FLAG_LAYOUT_STABLE);
      if (Build.VERSION.SDK_INT >= 28) {
        WindowManager.LayoutParams lp = form.getWindow().getAttributes();
        lp.layoutInDisplayCutoutMode =
            WindowManager.LayoutParams.LAYOUT_IN_DISPLAY_CUTOUT_MODE_SHORT_EDGES;
        form.getWindow().setAttributes(lp);
      }
    } else {
      decor.setSystemUiVisibility(View.SYSTEM_UI_FLAG_VISIBLE);
    }
  }

  @SimpleProperty(description = "Hides the status bar and the navigation bar.")
  public boolean HideSystemBars() {
    return hideBars;
  }

  // endregion

  // region Methods

  @SimpleFunction(description = "The names of the phone's sensors, such as accelerometer and gyroscope.")
  public YailList Sensors() {
    SensorManager sm = (SensorManager) form.getSystemService(Context.SENSOR_SERVICE);
    List<String> names = new ArrayList<String>();
    if (sm != null) {
      for (Sensor s : sm.getSensorList(Sensor.TYPE_ALL)) {
        names.add(s.getName());
      }
    }
    return YailList.makeList(names);
  }

  @SimpleFunction(description = "True when the phone has a sensor of this kind: accelerometer, "
      + "gyroscope, magnetometer, light, proximity, pressure, humidity, temperature, "
      + "stepcounter, heartrate or fingerprint.")
  public boolean HasSensor(String kind) {
    String k = kind == null ? "" : kind.trim().toLowerCase(Locale.US);
    if ("fingerprint".equals(k)) {
      return form.getPackageManager().hasSystemFeature("android.hardware.fingerprint");
    }
    int type;
    if ("accelerometer".equals(k)) {
      type = Sensor.TYPE_ACCELEROMETER;
    } else if ("gyroscope".equals(k)) {
      type = Sensor.TYPE_GYROSCOPE;
    } else if ("magnetometer".equals(k) || "compass".equals(k)) {
      type = Sensor.TYPE_MAGNETIC_FIELD;
    } else if ("light".equals(k)) {
      type = Sensor.TYPE_LIGHT;
    } else if ("proximity".equals(k)) {
      type = Sensor.TYPE_PROXIMITY;
    } else if ("pressure".equals(k) || "barometer".equals(k)) {
      type = Sensor.TYPE_PRESSURE;
    } else if ("humidity".equals(k)) {
      type = Sensor.TYPE_RELATIVE_HUMIDITY;
    } else if ("temperature".equals(k)) {
      type = Sensor.TYPE_AMBIENT_TEMPERATURE;
    } else if ("stepcounter".equals(k)) {
      type = Sensor.TYPE_STEP_COUNTER;
    } else if ("heartrate".equals(k)) {
      type = Sensor.TYPE_HEART_RATE;
    } else {
      return false;
    }
    SensorManager sm = (SensorManager) form.getSystemService(Context.SENSOR_SERVICE);
    return sm != null && sm.getDefaultSensor(type) != null;
  }

  @SimpleFunction(description = "A report with every reading, one per line, ready to show or "
      + "share.")
  public String Report() {
    StringBuilder b = new StringBuilder();
    line(b, "Manufacturer", Manufacturer());
    line(b, "Model", Model());
    line(b, "System", "Android " + SystemVersion() + " (API " + ApiLevel() + ")");
    line(b, "Security patch", SecurityPatch());
    line(b, "Processor", ProcessorCores() + " cores, " + ProcessorArchitecture());
    line(b, "Memory", AvailableMemoryMB() + " / " + TotalMemoryMB() + " MB free");
    line(b, "Storage", FreeStorageMB() + " / " + TotalStorageMB() + " MB free");
    line(b, "Battery", BatteryLevel() + "%, " + BatteryHealth() + ", " + BatteryTemperature()
        + " C, " + BatteryVoltage() + " V" + (IsCharging() ? ", charging (" + ChargingSource()
        + ")" : ""));
    line(b, "Screen", ScreenWidthPixels() + " x " + ScreenHeightPixels() + " px, " + ScreenDpi()
        + " dpi, " + ScreenInches() + " in, " + RefreshRate() + " Hz");
    line(b, "Uptime", (UptimeSeconds() / 3600) + " h " + ((UptimeSeconds() / 60) % 60) + " min");
    line(b, "Language", Language() + ", " + TimeZone());
    return b.toString().trim();
  }

  // endregion

  // region Events

  @SimpleEvent(description = "Runs when the battery level or charging changes.")
  public void BatteryChanged(int level, boolean isCharging) {
    EventDispatcher.dispatchEvent(this, "BatteryChanged", level, isCharging);
  }

  // endregion

  private static void line(StringBuilder b, String name, String value) {
    b.append(name).append(": ").append(value).append('\n');
  }

  private static String join(String[] parts) {
    StringBuilder b = new StringBuilder();
    for (String p : parts) {
      if (b.length() > 0) {
        b.append(", ");
      }
      b.append(p);
    }
    return b.toString();
  }

  private Intent battery() {
    return form.registerReceiver(null, new IntentFilter(Intent.ACTION_BATTERY_CHANGED));
  }

  private static int levelOf(Intent b) {
    if (b == null) {
      return 0;
    }
    int level = b.getIntExtra(BatteryManager.EXTRA_LEVEL, -1);
    int scale = b.getIntExtra(BatteryManager.EXTRA_SCALE, 100);
    return level < 0 || scale <= 0 ? 0 : Math.round(level * 100f / scale);
  }

  private static boolean chargingOf(Intent b) {
    if (b == null) {
      return false;
    }
    int status = b.getIntExtra(BatteryManager.EXTRA_STATUS, -1);
    return status == BatteryManager.BATTERY_STATUS_CHARGING
        || status == BatteryManager.BATTERY_STATUS_FULL;
  }

  private ActivityManager.MemoryInfo memory() {
    ActivityManager am = (ActivityManager) form.getSystemService(Context.ACTIVITY_SERVICE);
    if (am == null) {
      return null;
    }
    ActivityManager.MemoryInfo m = new ActivityManager.MemoryInfo();
    am.getMemoryInfo(m);
    return m;
  }

  @SuppressWarnings("deprecation")
  private Display display() {
    WindowManager wm = (WindowManager) form.getSystemService(Context.WINDOW_SERVICE);
    return wm == null ? null : wm.getDefaultDisplay();
  }

  @SuppressWarnings("deprecation")
  private DisplayMetrics realMetrics() {
    DisplayMetrics m = new DisplayMetrics();
    Display d = display();
    if (d != null) {
      d.getRealMetrics(m);
    } else {
      m = form.getResources().getDisplayMetrics();
    }
    return m;
  }

  private void startBattery() {
    if (!monitorBattery || receiverOn) {
      return;
    }
    Intent first = form.registerReceiver(batteryReceiver,
        new IntentFilter(Intent.ACTION_BATTERY_CHANGED));
    lastLevel = levelOf(first);
    lastCharging = chargingOf(first);
    receiverOn = true;
  }

  private void stopBattery() {
    if (receiverOn) {
      try {
        form.unregisterReceiver(batteryReceiver);
      } catch (IllegalArgumentException e) {
        // Already gone.
      }
      receiverOn = false;
    }
  }

  @Override
  public void onResume() {
    startBattery();
    if (hideBars) {
      HideSystemBars(true);
    }
  }

  @Override
  public void onPause() {
    stopBattery();
  }

  @Override
  public void onDestroy() {
    stopBattery();
  }
}
