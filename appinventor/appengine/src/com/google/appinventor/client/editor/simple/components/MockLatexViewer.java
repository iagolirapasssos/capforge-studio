// -*- mode: java; c-basic-offset: 2; -*-
// Copyright 2026 CapForge Studio
// Released under the Apache License, Version 2.0
// http://www.apache.org/licenses/LICENSE-2.0

package com.google.appinventor.client.editor.simple.components;

import com.google.appinventor.client.editor.simple.SimpleEditor;
import com.google.gwt.dom.client.Element;
import com.google.gwt.safehtml.shared.SafeHtmlUtils;
import com.google.gwt.user.client.ui.HTML;
import com.google.gwt.user.client.ui.Image;

/**
 * Designer stand-in for LatexViewer: draws the text with KaTeX, as the app does.
 */
public final class MockLatexViewer extends MockVisibleComponent {
  public static final String TYPE = "LatexViewer";

  private final HTML view = new HTML();
  private String latex = "";
  private String fontSize = "16";
  private String color = "#000000";
  private String background = "#ffffff";
  private String align = "left";

  public MockLatexViewer(SimpleEditor editor) {
    super(editor, TYPE, new Image("images/latexViewer.svg"));
    initComponent(view);
    render();
  }

  private void render() {
    StringBuilder body = new StringBuilder();
    String text = latex.trim().isEmpty() ? "$E = mc^2$ \u2014 $$\\int_0^1 x^2\\,dx = \\frac{1}{3}$$"
        : latex;
    for (String line : text.split("\\r?\\n")) {
      if (!line.trim().isEmpty()) {
        body.append("<p>").append(SafeHtmlUtils.htmlEscape(line.trim())).append("</p>");
      }
    }
    String doc = "<!DOCTYPE html><html><head><meta charset='UTF-8'>"
        + "<script src='static/js/capforge-katex.js'></script>"
        + "<style>html,body{margin:0;background:" + background + "}body{padding:6px 10px;"
        + "font:" + fontSize + "px sans-serif;line-height:1.6;color:" + color + ";text-align:"
        + align + ";overflow:hidden}p{margin:4px 0}</style></head><body>" + body
        + "<script>renderMathInElement(document.body,{throwOnError:false,delimiters:["
        + "{left:'$$',right:'$$',display:true},{left:'$',right:'$',display:false}]});</script>"
        + "</body></html>";
    view.setHTML("<iframe style=\"border:0;width:100%;height:100%;min-height:60px;"
        + "pointer-events:none;display:block\"></iframe>");
    Element frame = view.getElement().getFirstChildElement();
    if (frame != null) {
      frame.setAttribute("srcdoc", doc);
    }
  }

  @Override
  int getWidthHint() {
    int widthHint = super.getWidthHint();
    return widthHint == LENGTH_PREFERRED ? LENGTH_FILL_PARENT : widthHint;
  }

  @Override
  int getHeightHint() {
    int heightHint = super.getHeightHint();
    return heightHint == LENGTH_PREFERRED ? 120 : heightHint;
  }

  @Override
  public void onPropertyChange(String propertyName, String newValue) {
    super.onPropertyChange(propertyName, newValue);
    String v = newValue == null ? "" : newValue;
    if ("Latex".equals(propertyName)) {
      latex = v;
    } else if ("FontSize".equals(propertyName)) {
      fontSize = v.isEmpty() ? "16" : v;
    } else if ("TextColor".equals(propertyName)) {
      color = MockMenuBar.css(v, "#000000");
    } else if ("BackgroundColor".equals(propertyName)) {
      background = MockMenuBar.css(v, "#ffffff");
    } else if ("TextAlignment".equals(propertyName)) {
      align = v.isEmpty() ? "left" : v.toLowerCase();
    } else {
      return;
    }
    render();
    refreshForm();
  }
}
