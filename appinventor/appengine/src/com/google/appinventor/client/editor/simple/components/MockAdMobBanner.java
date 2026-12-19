// -*- mode: java; c-basic-offset: 2; -*-
// Copyright 2026 CapForge Studio
// Released under the Apache License, Version 2.0
// http://www.apache.org/licenses/LICENSE-2.0

package com.google.appinventor.client.editor.simple.components;

import com.google.appinventor.client.editor.simple.SimpleEditor;
import com.google.gwt.user.client.ui.HTML;
import com.google.gwt.user.client.ui.Image;

/**
 * Designer stand-in for the AdMobBanner component: a strip the size of the
 * chosen banner, so the layout of the screen shows where the ad goes.
 */
public final class MockAdMobBanner extends MockVisibleComponent {
  public static final String TYPE = "AdMobBanner";
  public static final String STARTIO_TYPE = "StartIoBanner";
  public static final String UNITY_TYPE = "UnityBanner";
  private static final String PROPERTY_NAME_ADSIZE = "AdSize";

  private final HTML strip = new HTML();
  private String adSize = "Adaptive";
  private final String network;

  public MockAdMobBanner(SimpleEditor editor) {
    this(editor, TYPE);
  }

  /** The banner of AdMob, Start.io (StartIoBanner) or Unity Ads (UnityBanner). */
  public MockAdMobBanner(SimpleEditor editor, String type) {
    super(editor, type, new Image(STARTIO_TYPE.equals(type) ? "images/startio.svg"
        : UNITY_TYPE.equals(type) ? "images/unityAds.svg" : "images/admob.svg"));
    network = STARTIO_TYPE.equals(type) ? "Start.io" : UNITY_TYPE.equals(type) ? "Unity" : "AdMob";
    if (!TYPE.equals(type)) {
      adSize = "Banner";
    }
    strip.setStylePrimaryName("cf-mock-ad");
    initComponent(strip);
    render();
  }

  private int heightFor(String size) {
    if ("LargeBanner".equals(size)) {
      return 100;
    } else if ("MediumRectangle".equals(size)) {
      return 250;
    } else if ("Leaderboard".equals(size)) {
      return 90;
    } else if ("FullBanner".equals(size)) {
      return 60;
    }
    return 50;
  }

  private void render() {
    int h = heightFor(adSize);
    strip.setHTML("<div style=\"height:" + h + "px;display:flex;align-items:center;"
        + "justify-content:center;gap:6px;background:repeating-linear-gradient(45deg,"
        + "rgba(79,70,229,.10) 0 10px,rgba(79,70,229,.04) 10px 20px);border:1px dashed "
        + "rgba(79,70,229,.6);border-radius:6px;color:#4f46e5;font:600 13px/1 Poppins,sans-serif\">"
        + "<span class=\"cf-ms\" aria-hidden=\"true\">ad</span>" + network + " " + adSize + "</div>");
  }

  @Override
  int getWidthHint() {
    int widthHint = super.getWidthHint();
    return widthHint == LENGTH_PREFERRED ? LENGTH_FILL_PARENT : widthHint;
  }

  @Override
  public int getPreferredHeight() {
    return heightFor(adSize) + 2;
  }

  @Override
  public void onPropertyChange(String propertyName, String newValue) {
    super.onPropertyChange(propertyName, newValue);
    if (PROPERTY_NAME_ADSIZE.equals(propertyName)) {
      adSize = newValue == null || newValue.isEmpty() ? "Adaptive" : newValue;
      // adSize contains only one of the designer choices; keep it plain text.
      adSize = adSize.replaceAll("[^A-Za-z]", "");
      render();
      refreshForm();
    }
  }
}
