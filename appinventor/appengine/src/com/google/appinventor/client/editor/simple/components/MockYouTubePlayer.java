// -*- mode: java; c-basic-offset: 2; -*-
// Copyright 2026 CapForge Studio
// Released under the Apache License, Version 2.0
// http://www.apache.org/licenses/LICENSE-2.0

package com.google.appinventor.client.editor.simple.components;

import com.google.appinventor.client.editor.simple.SimpleEditor;
import com.google.gwt.safehtml.shared.SafeHtmlUtils;
import com.google.gwt.user.client.ui.HTML;
import com.google.gwt.user.client.ui.Image;

/**
 * Designer stand-in for YouTubePlayer: a dark 16:9 frame with a play button.
 */
public final class MockYouTubePlayer extends MockVisibleComponent {
  public static final String TYPE = "YouTubePlayer";

  private final HTML view = new HTML();
  private String videoId = "";

  public MockYouTubePlayer(SimpleEditor editor) {
    super(editor, TYPE, new Image("images/youTubePlayer.svg"));
    initComponent(view);
    render();
  }

  private void render() {
    StringBuilder b = new StringBuilder();
    b.append("<div style=\"position:relative;height:100%;min-height:180px;background:#0f0f0f;")
        .append("display:flex;align-items:center;justify-content:center;overflow:hidden\">")
        .append("<div style=\"width:68px;height:48px;border-radius:14px;background:#ff0033;")
        .append("display:flex;align-items:center;justify-content:center\">")
        .append("<div style=\"width:0;height:0;border-left:18px solid #fff;")
        .append("border-top:11px solid transparent;border-bottom:11px solid transparent;")
        .append("margin-left:4px\"></div></div>");
    if (!videoId.isEmpty()) {
      b.append("<div style=\"position:absolute;left:8px;bottom:6px;color:#e5e7eb;")
          .append("font:12px Poppins,sans-serif\">").append(SafeHtmlUtils.htmlEscape(videoId))
          .append("</div>");
    }
    b.append("</div>");
    view.setHTML(b.toString());
  }

  @Override
  int getWidthHint() {
    int widthHint = super.getWidthHint();
    return widthHint == LENGTH_PREFERRED ? LENGTH_FILL_PARENT : widthHint;
  }

  @Override
  int getHeightHint() {
    int heightHint = super.getHeightHint();
    return heightHint == LENGTH_PREFERRED ? 220 : heightHint;
  }

  @Override
  public void onPropertyChange(String propertyName, String newValue) {
    super.onPropertyChange(propertyName, newValue);
    if ("VideoId".equals(propertyName)) {
      videoId = newValue == null ? "" : newValue;
      render();
      refreshForm();
    }
  }
}
