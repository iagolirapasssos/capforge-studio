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
 * Designer stand-in for PdfViewer: draws two pages on the chosen background.
 */
public final class MockPdfViewer extends MockVisibleComponent {
  public static final String TYPE = "PdfViewer";

  private final HTML view = new HTML();
  private String background = "#e5e7eb";
  private String source = "";
  private String url = "";
  private String style = "Scroll";

  public MockPdfViewer(SimpleEditor editor) {
    super(editor, TYPE, new Image("images/pdfViewer.svg"));
    initComponent(view);
    render();
  }

  private void page(StringBuilder b, boolean first) {
    b.append("<div style=\"background:#fff;margin:8px auto;width:80%;padding:14px;")
        .append("box-shadow:0 1px 3px rgba(0,0,0,.2);box-sizing:border-box\">");
    if (first) {
      b.append("<div style=\"height:12px;width:60%;background:#334155;border-radius:2px;")
          .append("margin-bottom:10px\"></div>");
    }
    for (int i = 0; i < 6; i++) {
      b.append("<div style=\"height:6px;background:#cbd5e1;border-radius:2px;margin:6px 0;")
          .append("width:").append(i == 5 ? 55 : 95 - i * 3).append("%\"></div>");
    }
    b.append("</div>");
  }

  private void render() {
    StringBuilder b = new StringBuilder();
    b.append("<div style=\"height:100%;min-height:200px;overflow:hidden;padding-top:2px;")
        .append("box-sizing:border-box;background:").append(background).append("\">");
    page(b, true);
    if ("Scroll".equals(style)) {
      page(b, false);
    } else {
      // One page at a time: a turned corner for Book, arrows for Slide.
      b.append("<div style=\"text-align:center;font:18px 'Material Symbols Rounded','Material Icons',")
          .append("sans-serif;color:#475569\">")
          .append("Book".equals(style) ? "auto_stories" : "swipe").append("</div>");
    }
    String shown = !url.isEmpty() ? url : source;
    if (!shown.isEmpty()) {
      b.append("<div style=\"text-align:center;font:12px Poppins,sans-serif;color:#475569;")
          .append("overflow:hidden;text-overflow:ellipsis;white-space:nowrap;padding:0 8px\">")
          .append(SafeHtmlUtils.htmlEscape(shown)).append("</div>");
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
    return heightHint == LENGTH_PREFERRED ? LENGTH_FILL_PARENT : heightHint;
  }

  @Override
  public void onPropertyChange(String propertyName, String newValue) {
    super.onPropertyChange(propertyName, newValue);
    String v = newValue == null ? "" : newValue;
    if ("BackgroundColor".equals(propertyName)) {
      background = MockMenuBar.css(v, "#e5e7eb");
    } else if ("Source".equals(propertyName)) {
      source = v;
    } else if ("Url".equals(propertyName)) {
      url = v.trim();
    } else if ("PageStyle".equals(propertyName)) {
      style = v.isEmpty() ? "Scroll" : v;
    } else {
      return;
    }
    render();
    refreshForm();
  }
}
