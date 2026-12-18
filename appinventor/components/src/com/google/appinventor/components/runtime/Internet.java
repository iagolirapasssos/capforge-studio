// -*- mode: java; c-basic-offset: 2; -*-
// Copyright 2026 CapForge Studio
// Released under the Apache License, Version 2.0
// http://www.apache.org/licenses/LICENSE-2.0

package com.google.appinventor.components.runtime;

import android.content.Context;
import android.net.ConnectivityManager;
import android.net.Network;
import android.net.NetworkCapabilities;
import android.net.NetworkInfo;
import android.net.wifi.WifiInfo;
import android.net.wifi.WifiManager;
import android.os.Build;
import android.telephony.TelephonyManager;

import com.google.appinventor.components.annotations.DesignerComponent;
import com.google.appinventor.components.annotations.DesignerProperty;
import com.google.appinventor.components.annotations.PropertyCategory;
import com.google.appinventor.components.annotations.SimpleEvent;
import com.google.appinventor.components.annotations.SimpleFunction;
import com.google.appinventor.components.annotations.SimpleObject;
import com.google.appinventor.components.annotations.SimpleProperty;
import com.google.appinventor.components.annotations.UsesPermissions;
import com.google.appinventor.components.common.ComponentCategory;
import com.google.appinventor.components.common.PropertyTypeConstants;
import com.google.appinventor.components.common.YaVersion;
import com.google.appinventor.components.runtime.util.AsynchUtil;

import java.net.HttpURLConnection;
import java.net.URL;

/**
 * Tells whether the phone is online and how: Wi-Fi, mobile data or cable, whether the
 * connection costs data, how fast it is, and how long a site takes to answer.
 */
@DesignerComponent(version = YaVersion.INTERNET_COMPONENT_VERSION,
    description = "Tells whether the phone is online and how: Wi-Fi, mobile data, cable or VPN, "
        + "whether the connection is metered, its estimated speed and the Wi-Fi signal. "
        + "<code>ConnectionChanged</code> runs when the phone goes online or offline, and "
        + "<code>Ping</code> measures how long a site takes to answer.",
    category = ComponentCategory.CONNECTIVITY,
    nonVisible = true,
    iconName = "images/internet.svg")
@SimpleObject
@UsesPermissions({"android.permission.INTERNET", "android.permission.ACCESS_NETWORK_STATE",
    "android.permission.ACCESS_WIFI_STATE"})
public class Internet extends AndroidNonvisibleComponent implements OnResumeListener,
    OnPauseListener, OnDestroyListener {

  private final ConnectivityManager connectivity;
  private Object callback;
  private boolean monitor = true;
  private boolean lastConnected;
  private String lastType = "";

  public Internet(ComponentContainer container) {
    super(container.$form());
    connectivity = (ConnectivityManager) form.getSystemService(Context.CONNECTIVITY_SERVICE);
    lastConnected = IsConnected();
    lastType = ConnectionType();
    form.registerForOnResume(this);
    form.registerForOnPause(this);
    form.registerForOnDestroy(this);
    startMonitoring();
  }

  // region Properties

  /** When true, ConnectionChanged runs whenever the phone goes online, offline or changes network. */
  @DesignerProperty(editorType = PropertyTypeConstants.PROPERTY_TYPE_BOOLEAN, defaultValue = "True")
  @SimpleProperty(category = PropertyCategory.BEHAVIOR)
  public void MonitorChanges(boolean on) {
    monitor = on;
    if (on) {
      startMonitoring();
    } else {
      stopMonitoring();
    }
  }

  @SimpleProperty(description = "When true, ConnectionChanged runs when the connection changes.")
  public boolean MonitorChanges() {
    return monitor;
  }

  /** True when the phone has a network that reaches the internet. */
  @SimpleProperty(category = PropertyCategory.BEHAVIOR,
      description = "True when the phone has a network that can reach the internet.")
  public boolean IsConnected() {
    if (Build.VERSION.SDK_INT >= 23) {
      NetworkCapabilities caps = caps();
      return caps != null && caps.hasCapability(NetworkCapabilities.NET_CAPABILITY_INTERNET);
    }
    NetworkInfo info = connectivity == null ? null : connectivity.getActiveNetworkInfo();
    return info != null && info.isConnected();
  }

  /**
   * True when Android checked that the network really reaches the internet, for example
   * that a Wi-Fi is not waiting for a sign-in page.
   */
  @SimpleProperty(category = PropertyCategory.BEHAVIOR,
      description = "True when Android checked that the network really reaches the internet "
          + "(for example, the Wi-Fi is not waiting for a sign-in page).")
  public boolean IsValidated() {
    if (Build.VERSION.SDK_INT >= 23) {
      NetworkCapabilities caps = caps();
      return caps != null && caps.hasCapability(NetworkCapabilities.NET_CAPABILITY_VALIDATED);
    }
    return IsConnected();
  }

  /** wifi, mobile, ethernet, vpn, bluetooth or none. */
  @SimpleProperty(category = PropertyCategory.BEHAVIOR,
      description = "How the phone is connected: wifi, mobile, ethernet, vpn, bluetooth or none.")
  public String ConnectionType() {
    if (Build.VERSION.SDK_INT >= 23) {
      NetworkCapabilities caps = caps();
      if (caps == null) {
        return "none";
      }
      if (caps.hasTransport(NetworkCapabilities.TRANSPORT_VPN)) {
        return "vpn";
      }
      if (caps.hasTransport(NetworkCapabilities.TRANSPORT_WIFI)) {
        return "wifi";
      }
      if (caps.hasTransport(NetworkCapabilities.TRANSPORT_CELLULAR)) {
        return "mobile";
      }
      if (caps.hasTransport(NetworkCapabilities.TRANSPORT_ETHERNET)) {
        return "ethernet";
      }
      if (caps.hasTransport(NetworkCapabilities.TRANSPORT_BLUETOOTH)) {
        return "bluetooth";
      }
      return "other";
    }
    NetworkInfo info = connectivity == null ? null : connectivity.getActiveNetworkInfo();
    if (info == null || !info.isConnected()) {
      return "none";
    }
    switch (info.getType()) {
      case ConnectivityManager.TYPE_WIFI: return "wifi";
      case ConnectivityManager.TYPE_MOBILE: return "mobile";
      case ConnectivityManager.TYPE_ETHERNET: return "ethernet";
      case ConnectivityManager.TYPE_VPN: return "vpn";
      case ConnectivityManager.TYPE_BLUETOOTH: return "bluetooth";
      default: return "other";
    }
  }

  @SimpleProperty(category = PropertyCategory.BEHAVIOR,
      description = "True when connected by Wi-Fi.")
  public boolean IsWifi() {
    return "wifi".equals(ConnectionType());
  }

  @SimpleProperty(category = PropertyCategory.BEHAVIOR,
      description = "True when connected by mobile data (3G, 4G, 5G).")
  public boolean IsMobile() {
    return "mobile".equals(ConnectionType());
  }

  /** True when the connection may cost money, such as mobile data or a hotspot. */
  @SimpleProperty(category = PropertyCategory.BEHAVIOR,
      description = "True when the connection may cost money, such as mobile data or a hotspot.")
  public boolean IsMetered() {
    return connectivity != null && Build.VERSION.SDK_INT >= 16 && connectivity.isActiveNetworkMetered();
  }

  /** True when the phone is roaming on mobile data. */
  @SimpleProperty(category = PropertyCategory.BEHAVIOR,
      description = "True when the phone uses mobile data away from its home network.")
  public boolean IsRoaming() {
    if (Build.VERSION.SDK_INT >= 28) {
      NetworkCapabilities caps = caps();
      return caps != null && !caps.hasCapability(NetworkCapabilities.NET_CAPABILITY_NOT_ROAMING)
          && caps.hasTransport(NetworkCapabilities.TRANSPORT_CELLULAR);
    }
    NetworkInfo info = connectivity == null ? null : connectivity.getActiveNetworkInfo();
    return info != null && info.isRoaming();
  }

  /** The estimated download speed in kilobits per second, or 0 when unknown. */
  @SimpleProperty(category = PropertyCategory.BEHAVIOR,
      description = "Estimated download speed in kilobits per second (0 when unknown).")
  public int DownloadSpeedKbps() {
    NetworkCapabilities caps = Build.VERSION.SDK_INT >= 23 ? caps() : null;
    return caps == null ? 0 : caps.getLinkDownstreamBandwidthKbps();
  }

  /** The estimated upload speed in kilobits per second, or 0 when unknown. */
  @SimpleProperty(category = PropertyCategory.BEHAVIOR,
      description = "Estimated upload speed in kilobits per second (0 when unknown).")
  public int UploadSpeedKbps() {
    NetworkCapabilities caps = Build.VERSION.SDK_INT >= 23 ? caps() : null;
    return caps == null ? 0 : caps.getLinkUpstreamBandwidthKbps();
  }

  /** Wi-Fi signal from 0 (none) to 4 (excellent), or 0 when not on Wi-Fi. */
  @SimpleProperty(category = PropertyCategory.BEHAVIOR,
      description = "Wi-Fi signal from 0 (none) to 4 (excellent); 0 when not on Wi-Fi.")
  @SuppressWarnings("deprecation")
  public int WifiSignalLevel() {
    if (!IsWifi()) {
      return 0;
    }
    WifiManager wifi = (WifiManager) form.getApplicationContext()
        .getSystemService(Context.WIFI_SERVICE);
    if (wifi == null) {
      return 0;
    }
    WifiInfo info = wifi.getConnectionInfo();
    return info == null ? 0 : WifiManager.calculateSignalLevel(info.getRssi(), 5);
  }

  /** The Wi-Fi signal strength in dBm (closer to 0 is stronger), or 0 when not on Wi-Fi. */
  @SimpleProperty(category = PropertyCategory.BEHAVIOR,
      description = "Wi-Fi signal strength in dBm (closer to 0 is stronger); 0 when not on Wi-Fi.")
  @SuppressWarnings("deprecation")
  public int WifiSignalStrength() {
    if (!IsWifi()) {
      return 0;
    }
    WifiManager wifi = (WifiManager) form.getApplicationContext()
        .getSystemService(Context.WIFI_SERVICE);
    WifiInfo info = wifi == null ? null : wifi.getConnectionInfo();
    return info == null ? 0 : info.getRssi();
  }

  /** The name of the mobile operator, such as Vivo or Claro. */
  @SimpleProperty(category = PropertyCategory.BEHAVIOR,
      description = "The name of the mobile operator, such as Vivo, Claro or TIM.")
  public String OperatorName() {
    TelephonyManager tm = (TelephonyManager) form.getSystemService(Context.TELEPHONY_SERVICE);
    return tm == null || tm.getNetworkOperatorName() == null ? "" : tm.getNetworkOperatorName();
  }

  // endregion

  // region Methods

  /**
   * Measures how long the address takes to answer. PingResult gives the time in
   * milliseconds, or -1 when it did not answer.
   */
  @SimpleFunction(description = "Measures how long an address takes to answer, such as "
      + "https://www.google.com. PingResult gives the time in milliseconds, or -1 when it "
      + "did not answer.")
  public void Ping(final String url) {
    final String target = url == null || url.trim().isEmpty() ? "https://www.google.com"
        : url.trim();
    AsynchUtil.runAsynchronously(new Runnable() {
      @Override
      public void run() {
        long start = System.currentTimeMillis();
        int code = 0;
        HttpURLConnection conn = null;
        try {
          conn = (HttpURLConnection) new URL(target).openConnection();
          conn.setRequestMethod("HEAD");
          conn.setConnectTimeout(10000);
          conn.setReadTimeout(10000);
          conn.setInstanceFollowRedirects(true);
          code = conn.getResponseCode();
        } catch (Exception e) {
          code = 0;
        } finally {
          if (conn != null) {
            conn.disconnect();
          }
        }
        final boolean ok = code > 0;
        final int ms = ok ? (int) (System.currentTimeMillis() - start) : -1;
        form.runOnUiThread(new Runnable() {
          @Override
          public void run() {
            PingResult(target, ok, ms);
          }
        });
      }
    });
  }

  /** Reads the connection again and runs ConnectionChanged with what it found. */
  @SimpleFunction(description = "Reads the connection again and runs ConnectionChanged.")
  public void CheckNow() {
    lastConnected = IsConnected();
    lastType = ConnectionType();
    ConnectionChanged(lastConnected, lastType);
  }

  // endregion

  // region Events

  @SimpleEvent(description = "Runs when the phone goes online or offline, or changes network. "
      + "connectionType is wifi, mobile, ethernet, vpn, bluetooth or none.")
  public void ConnectionChanged(boolean isConnected, String connectionType) {
    EventDispatcher.dispatchEvent(this, "ConnectionChanged", isConnected, connectionType);
  }

  @SimpleEvent(description = "Runs after Ping. milliseconds is -1 when the address did not "
      + "answer.")
  public void PingResult(String url, boolean reachable, int milliseconds) {
    EventDispatcher.dispatchEvent(this, "PingResult", url, reachable, milliseconds);
  }

  // endregion

  private NetworkCapabilities caps() {
    if (connectivity == null || Build.VERSION.SDK_INT < 23) {
      return null;
    }
    Network n = connectivity.getActiveNetwork();
    return n == null ? null : connectivity.getNetworkCapabilities(n);
  }

  private void changed() {
    form.runOnUiThread(new Runnable() {
      @Override
      public void run() {
        boolean now = IsConnected();
        String type = ConnectionType();
        if (now != lastConnected || !type.equals(lastType)) {
          lastConnected = now;
          lastType = type;
          ConnectionChanged(now, type);
        }
      }
    });
  }

  private void startMonitoring() {
    if (!monitor || callback != null || connectivity == null || Build.VERSION.SDK_INT < 24) {
      return;
    }
    ConnectivityManager.NetworkCallback cb = new ConnectivityManager.NetworkCallback() {
      @Override
      public void onAvailable(Network network) {
        changed();
      }

      @Override
      public void onLost(Network network) {
        changed();
      }

      @Override
      public void onCapabilitiesChanged(Network network, NetworkCapabilities caps) {
        changed();
      }
    };
    try {
      connectivity.registerDefaultNetworkCallback(cb);
      callback = cb;
    } catch (RuntimeException e) {
      callback = null;
    }
  }

  private void stopMonitoring() {
    if (callback != null && connectivity != null && Build.VERSION.SDK_INT >= 24) {
      try {
        connectivity.unregisterNetworkCallback((ConnectivityManager.NetworkCallback) callback);
      } catch (RuntimeException e) {
        // Already unregistered.
      }
    }
    callback = null;
  }

  @Override
  public void onResume() {
    startMonitoring();
    changed();
  }

  @Override
  public void onPause() {
    stopMonitoring();
  }

  @Override
  public void onDestroy() {
    stopMonitoring();
  }
}
