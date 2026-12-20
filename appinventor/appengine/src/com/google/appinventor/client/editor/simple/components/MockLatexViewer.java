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
    String text = latex.trim().isEmpty() ? "$E = mc^2$ \u2014 $$\\int_0^1 x^2\\,dx = \\frac{1}{3}$$"
        : latex;
    String body = body(text);
    String doc = "<!DOCTYPE html><html><head><meta charset='UTF-8'>"
        + "<script src='static/js/capforge-katex.js'></script>"
        + "<style>html,body{margin:0;background:" + background + "}body{padding:6px 10px;"
        + "font:" + fontSize + "px sans-serif;line-height:1.6;color:" + color + ";text-align:"
        + align + ";overflow:hidden}p{margin:4px 0}</style></head><body>" + body
        + "<script>renderMathInElement(document.body,{throwOnError:false,delimiters:["
        + "{left:'$$',right:'$$',display:true},{left:'\\\\[',right:'\\\\]',display:true},{left:'$',right:'$',display:false},"
        + "{left:'\\\\(',right:'\\\\)',display:false}]});</script>"
        + "</body></html>";
    view.setHTML("<iframe style=\"border:0;width:100%;height:100%;min-height:60px;"
        + "pointer-events:none;display:block\"></iframe>");
    Element frame = view.getElement().getFirstChildElement();
    if (frame != null) {
      frame.setAttribute("srcdoc", doc);
    }
  }

  /**
   * Text with math. Each line is a paragraph, but a $$...$$ block may run over several lines.
   * Text with no $, \( or \[ at all that looks like LaTeX is shown as one math block, so a
   * formula such as \begin{aligned} ... \end{aligned} works without $$.
   */
  private static String body(String text) {
    String all = text == null ? "" : text.trim();
    if (all.isEmpty()) {
      return "";
    }
    if (isBareLatex(all)) {
      return "<div>$$" + SafeHtmlUtils.htmlEscape(all) + "$$</div>";
    }
    StringBuilder b = new StringBuilder();
    StringBuilder open = new StringBuilder();
    for (String line : all.split("\\r?\\n")) {
      String t = line.trim();
      if (open.length() > 0) {
        open.append('\n').append(t);
      } else if (t.isEmpty()) {
        continue;
      } else {
        open.append(t);
      }
      if (count(open.toString(), "$$") % 2 == 0) {
        b.append("<p>").append(SafeHtmlUtils.htmlEscape(open.toString())).append("</p>");
        open.setLength(0);
      }
    }
    if (open.length() > 0) {
      b.append("<p>").append(SafeHtmlUtils.htmlEscape(open.toString())).append("</p>");
    }
    return b.toString();
  }

  /** True for LaTeX written with no $, \( or \[ around it, like a formula pasted alone. */
  private static boolean isBareLatex(String t) {
    if (t.indexOf('$') >= 0 || t.contains("\\(")) {
      return false;
    }
    for (int i = t.indexOf("\\["); i >= 0; i = t.indexOf("\\[", i + 1)) {
      if (i == 0 || t.charAt(i - 1) != '\\') {
        return false;
      }
    }
    return t.indexOf('\\') >= 0 || t.indexOf('^') >= 0 || t.indexOf('_') >= 0;
  }

  private static int count(String s, String part) {
    int n = 0;
    for (int i = s.indexOf(part); i >= 0; i = s.indexOf(part, i + part.length())) {
      n++;
    }
    return n;
  }

  @Override
  int getWidthHint() {
    int widthHint = super.getWidthHint();
    return widthHint == LENGTH_PREFERRED ? LENGTH_FILL_PARENT : widthHint;
  }

  /** About the height the text needs: one row per line of text or per LaTeX line break. */
  private int preferredHeight() {
    String text = latex.trim();
    if (text.isEmpty()) {
      return 120;
    }
    int breaks = count(text, "\\\\") + 1;
    int lines = 0;
    for (String line : text.split("\\r?\\n")) {
      String t = line.trim();
      if (!t.isEmpty() && !t.startsWith("\\begin") && !t.startsWith("\\end")) {
        lines++;
      }
    }
    int rows = Math.max(breaks, lines);
    int size = 16;
    try {
      size = (int) Math.round(Double.parseDouble(fontSize));
    } catch (NumberFormatException e) {
      // keep 16
    }
    return Math.max(60, Math.min(600, rows * size * 22 / 10 + 32));
  }

  @Override
  int getHeightHint() {
    int heightHint = super.getHeightHint();
    return heightHint == LENGTH_PREFERRED ? preferredHeight() : heightHint;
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
