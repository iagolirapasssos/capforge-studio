// -*- mode: java; c-basic-offset: 2; -*-
// Copyright 2026 the App Inventor CapForge edition contributors
// Released under the Apache License, Version 2.0
// http://www.apache.org/licenses/LICENSE-2.0

package com.google.appinventor.client.actions;

import static com.google.appinventor.client.Ode.MESSAGES;

import com.google.appinventor.client.editor.blocks.BlocklyPanel;
import com.google.appinventor.client.widgets.DialogBox;
import com.google.gwt.safehtml.shared.SafeHtmlUtils;
import com.google.gwt.user.client.Command;
import com.google.gwt.user.client.ui.Button;
import com.google.gwt.user.client.ui.FlowPanel;
import com.google.gwt.user.client.ui.HTML;
import com.google.gwt.user.client.ui.SimplePanel;

/**
 * Shows where to download the Companion for Android (APK) and iOS (IPA).
 * The Companion workflow of this repository publishes both in its release
 * "companion".
 */
public class CompanionDownloadAction implements Command {
  private static final String RELEASE =
      "https://github.com/iagolirapasssos/capforge-studio/releases/download/companion/";
  public static final String ANDROID_URL = RELEASE + "AICompanion.apk";
  public static final String IOS_URL = RELEASE + "AICompanion-unsigned.ipa";
  private static final String STARTER =
      "https://github.com/iagolirapasssos/capforge-studio/releases/download/capforge-starter/CapForgeStarter-";
  private static final String[][] STARTER_FILES = {
      {"Windows", "windows-x64.zip"},
      {"Linux", "linux-x64.zip"},
      {"macOS (Apple M)", "macos-arm64.zip"},
      {"macOS (Intel)", "macos-x64.zip"}};

  @Override
  public void execute() {
    final DialogBox db = new DialogBox(false, true);
    db.setText(MESSAGES.companionDownloadTitle());
    db.setStyleName("ode-DialogBox");
    db.setWidth("560px");
    db.setGlassEnabled(true);
    db.setAnimationEnabled(true);

    StringBuilder html = new StringBuilder();
    html.append("<p class=\"cf-dl-intro\">")
        .append(SafeHtmlUtils.htmlEscape(MESSAGES.companionDownloadIntro())).append("</p>");
    html.append("<div class=\"cf-dl-grid\">");
    // Android card: QR code to scan with the phone, and a button for this computer.
    html.append("<div class=\"cf-dl-card\"><div class=\"cf-dl-title\">&#129302; Android</div>")
        .append("<div class=\"cf-dl-qr\">").append(BlocklyPanel.getQRCode(ANDROID_URL)).append("</div>")
        .append("<small>").append(SafeHtmlUtils.htmlEscape(MESSAGES.companionDownloadAndroidHint()))
        .append("</small>")
        .append("<a class=\"cf-dl-btn\" href=\"").append(ANDROID_URL)
        .append("\" target=\"_blank\" rel=\"noopener\"><span class=\"cf-ms\" aria-hidden=\"true\">download</span> ")
        .append(SafeHtmlUtils.htmlEscape(MESSAGES.companionDownloadAndroid())).append("</a></div>");
    // iOS card.
    html.append("<div class=\"cf-dl-card\"><div class=\"cf-dl-title\">&#63743; iOS</div>")
        .append("<small>").append(SafeHtmlUtils.htmlEscape(MESSAGES.companionDownloadIosHint()))
        .append("</small>")
        .append("<a class=\"cf-dl-btn cf-dl-btn-alt\" href=\"").append(IOS_URL)
        .append("\" target=\"_blank\" rel=\"noopener\"><span class=\"cf-ms\" aria-hidden=\"true\">download</span> ")
        .append(SafeHtmlUtils.htmlEscape(MESSAGES.companionDownloadIos())).append("</a></div>");
    // USB and emulator: CapForge Starter for the computer.
    html.append("<div class=\"cf-dl-card\"><div class=\"cf-dl-title\">&#128187; ")
        .append(SafeHtmlUtils.htmlEscape(MESSAGES.starterDownloadTitle())).append("</div>")
        .append("<small>").append(SafeHtmlUtils.htmlEscape(MESSAGES.starterDownloadHint()))
        .append("</small><div class=\"cf-dl-row\">");
    for (String[] f : STARTER_FILES) {
      html.append("<a class=\"cf-dl-btn cf-dl-btn-small\" href=\"").append(STARTER).append(f[1])
          .append("\" target=\"_blank\" rel=\"noopener\"><span class=\"cf-ms\" aria-hidden=\"true\">download</span> ").append(f[0]).append("</a>");
    }
    html.append("</div></div>");
    html.append("</div>");

    FlowPanel contents = new FlowPanel();
    contents.setStyleName("ode-VerticalLayout");
    contents.add(new HTML(html.toString()));
    SimplePanel holder = new SimplePanel();
    holder.setStyleName("cf-dl-footer");
    Button ok = new Button(MESSAGES.hdrClose());
    ok.addClickHandler((e) -> db.hide());
    holder.add(ok);
    contents.add(holder);
    db.setWidget(contents);
    db.center();
    db.show();
  }
}
