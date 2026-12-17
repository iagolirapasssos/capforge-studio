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
 * Designer stand-in for the MenuBar component: draws the items in the chosen
 * style so the screen layout shows the real menu.
 */
public final class MockMenuBar extends MockVisibleComponent {
  public static final String TYPE = "MenuBar";

  private final HTML bar = new HTML();
  private String style = "Tabs";
  private String items = "Home,Search,Profile";
  private int selected = 1;
  private String background = "#ffffff";
  private String textColor = "#475569";
  private String selectedColor = "#4f46e5";
  private String fontSize = "14";

  public MockMenuBar(SimpleEditor editor) {
    super(editor, TYPE, new Image("images/menuBar.svg"));
    initComponent(bar);
    render();
  }

  static String css(String argb, String fallback) {
    try {
      return MockComponentsUtil.getColor(argb).toString();
    } catch (RuntimeException e) {
      return fallback;
    }
  }

  private void render() {
    boolean bottom = "BottomNavigation".equals(style);
    boolean chips = "Chips".equals(style);
    StringBuilder b = new StringBuilder();
    b.append("<div style=\"display:flex;align-items:center;overflow:hidden;padding:")
        .append(chips ? "8px" : "4px").append(";background:").append(background)
        .append(";font-family:Poppins,sans-serif;font-size:").append(fontSize).append("px\">");
    String[] parts = items.split(",");
    int index = 0;
    for (String raw : parts) {
      String item = raw.trim();
      if (item.isEmpty()) {
        continue;
      }
      index++;
      boolean on = index == selected;
      String color = on ? selectedColor : textColor;
      b.append("<div style=\"white-space:nowrap;text-align:center;color:").append(color)
          .append(";font-weight:").append(on ? "600" : "400");
      if (bottom) {
        b.append(";flex:1;padding:6px 4px;font-size:.85em\">")
            .append("<div style=\"width:22px;height:22px;margin:0 auto 2px;border-radius:6px;")
            .append("background:").append(color).append(";opacity:.25\"></div>");
      } else if (chips) {
        b.append(";margin:0 4px;padding:6px 14px;border-radius:18px;border:1px solid ")
            .append(on ? selectedColor : "rgba(100,116,139,.4)")
            .append(on ? ";background:rgba(79,70,229,.12)" : "").append("\">");
      } else {
        b.append(";padding:10px 14px");
        if (on && "Tabs".equals(style)) {
          b.append(";box-shadow:inset 0 -3px 0 ").append(selectedColor);
        }
        b.append("\">");
      }
      b.append(SafeHtmlUtils.htmlEscape(item)).append("</div>");
    }
    if (index == 0) {
      b.append("<div style=\"padding:10px;color:#94a3b8\">MenuBar</div>");
    }
    b.append("</div>");
    bar.setHTML(b.toString());
  }

  @Override
  int getWidthHint() {
    int widthHint = super.getWidthHint();
    return widthHint == LENGTH_PREFERRED ? LENGTH_FILL_PARENT : widthHint;
  }

  @Override
  public void onPropertyChange(String propertyName, String newValue) {
    super.onPropertyChange(propertyName, newValue);
    String v = newValue == null ? "" : newValue;
    if ("Style".equals(propertyName)) {
      style = v;
    } else if ("ItemsFromString".equals(propertyName)) {
      items = v;
    } else if ("SelectionIndex".equals(propertyName)) {
      try {
        selected = Integer.parseInt(v.trim());
      } catch (NumberFormatException e) {
        selected = 0;
      }
    } else if ("BackgroundColor".equals(propertyName)) {
      background = css(v, "#ffffff");
    } else if ("TextColor".equals(propertyName)) {
      textColor = css(v, "#475569");
    } else if ("SelectedColor".equals(propertyName)) {
      selectedColor = css(v, "#4f46e5");
    } else if ("FontSize".equals(propertyName)) {
      fontSize = v.replaceAll("[^0-9.]", "");
      if (fontSize.isEmpty()) {
        fontSize = "14";
      }
    } else {
      return;
    }
    render();
    refreshForm();
  }
}
