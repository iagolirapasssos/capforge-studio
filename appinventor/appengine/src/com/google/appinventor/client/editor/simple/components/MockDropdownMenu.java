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
 * Designer stand-in for the DropdownMenu component: the button with its text
 * and the arrow that shows it opens a list.
 */
public final class MockDropdownMenu extends MockVisibleComponent {
  public static final String TYPE = "DropdownMenu";

  private final HTML button = new HTML();
  private String text = "Menu";
  private String background = "#eef2ff";
  private String textColor = "#4f46e5";
  private String fontSize = "14";
  private boolean enabled = true;

  public MockDropdownMenu(SimpleEditor editor) {
    super(editor, TYPE, new Image("images/dropdownMenu.svg"));
    initComponent(button);
    render();
  }

  private void render() {
    button.setHTML("<div style=\"display:inline-flex;align-items:center;gap:8px;"
        + "padding:10px 14px;border-radius:10px;border:1px solid rgba(100,116,139,.35);"
        + "background:" + background + ";color:" + textColor + ";font:500 " + fontSize
        + "px Poppins,sans-serif;white-space:nowrap;opacity:" + (enabled ? "1" : ".5") + "\">"
        + SafeHtmlUtils.htmlEscape(text)
        + "<span class=\"cf-ms\" aria-hidden=\"true\">expand_more</span></div>");
  }

  @Override
  public void onPropertyChange(String propertyName, String newValue) {
    super.onPropertyChange(propertyName, newValue);
    String v = newValue == null ? "" : newValue;
    if ("Text".equals(propertyName)) {
      text = v;
    } else if ("BackgroundColor".equals(propertyName)) {
      background = MockMenuBar.css(v, "#eef2ff");
    } else if ("TextColor".equals(propertyName)) {
      textColor = MockMenuBar.css(v, "#4f46e5");
    } else if ("Enabled".equals(propertyName)) {
      enabled = Boolean.parseBoolean(v);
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
