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
 * Designer stand-in for DashboardChart: a sample of the chosen chart type, theme and title.
 */
public final class MockDashboardChart extends MockVisibleComponent {
  public static final String TYPE = "DashboardChart";

  private static final String[] MODERN = {"#2563eb", "#14b8a6", "#f59e0b", "#ef4444",
      "#8b5cf6", "#ec4899"};
  private static final String[] POWERBI = {"#118dff", "#12239e", "#e66c37", "#6b007b",
      "#e044a7", "#744ec2"};
  private static final String[] PASTEL = {"#93c5fd", "#99f6e4", "#fde68a", "#fca5a5",
      "#c4b5fd", "#f9a8d4"};
  private static final String[] VIVID = {"#ff006e", "#3a86ff", "#ffbe0b", "#fb5607",
      "#8338ec", "#06d6a0"};
  private static final String[] OCEAN = {"#0ea5e9", "#0284c7", "#22d3ee", "#0e7490",
      "#38bdf8", "#155e75"};
  private static final int[] SAMPLE = {42, 68, 55, 81, 63, 74};

  private final HTML view = new HTML();
  private String type = "Column";
  private String title = "";
  private boolean dark = false;
  private String[] colors = MODERN;

  public MockDashboardChart(SimpleEditor editor) {
    super(editor, TYPE, new Image("images/dashboardChart.svg"));
    initComponent(view);
    render();
  }

  private void render() {
    String bg = dark ? "#111827" : "#ffffff";
    String fg = dark ? "#e5e7eb" : "#111827";
    String grid = dark ? "#374151" : "#e5e7eb";
    StringBuilder s = new StringBuilder();
    s.append("<svg viewBox=\"0 0 320 170\" preserveAspectRatio=\"none\" ")
        .append("style=\"width:100%;height:100%;display:block\">");
    if ("Pie".equals(type) || "Donut".equals(type) || "Gauge".equals(type)) {
      if ("Gauge".equals(type)) {
        s.append("<path d=\"M100 140 A60 60 0 0 1 220 140\" fill=\"none\" stroke=\"").append(grid)
            .append("\" stroke-width=\"18\"/><path d=\"M100 140 A60 60 0 0 1 196 92\" ")
            .append("fill=\"none\" stroke=\"").append(colors[0])
            .append("\" stroke-width=\"18\"/><text x=\"160\" y=\"135\" text-anchor=\"middle\" ")
            .append("font-size=\"22\" font-weight=\"700\" fill=\"").append(fg)
            .append("\">72</text>");
      } else {
        double[] parts = {0.35, 0.25, 0.2, 0.2};
        double a = -Math.PI / 2;
        for (int i = 0; i < parts.length; i++) {
          double b = a + parts[i] * 2 * Math.PI;
          int large = parts[i] > 0.5 ? 1 : 0;
          s.append("<path d=\"M160 85 L").append(160 + 60 * Math.cos(a)).append(' ')
              .append(85 + 60 * Math.sin(a)).append(" A60 60 0 ").append(large).append(" 1 ")
              .append(160 + 60 * Math.cos(b)).append(' ').append(85 + 60 * Math.sin(b))
              .append(" Z\" fill=\"").append(colors[i]).append("\"/>");
          a = b;
        }
        if ("Donut".equals(type)) {
          s.append("<circle cx=\"160\" cy=\"85\" r=\"34\" fill=\"").append(bg).append("\"/>");
        }
      }
    } else if ("KPI".equals(type)) {
      s.append("<text x=\"20\" y=\"80\" font-size=\"40\" font-weight=\"700\" fill=\"")
          .append(fg).append("\">12.5k</text><text x=\"20\" y=\"108\" font-size=\"14\" ")
          .append("fill=\"#16a34a\">+8.2%</text><polyline fill=\"none\" stroke=\"")
          .append(colors[0]).append("\" stroke-width=\"3\" points=\"20,150 70,140 120,145 ")
          .append("170,128 220,132 270,118 300,112\"/>");
    } else if ("Line".equals(type) || "Area".equals(type) || "Scatter".equals(type)) {
      StringBuilder pts = new StringBuilder();
      for (int i = 0; i < SAMPLE.length; i++) {
        int x = 30 + i * 54;
        int y = 150 - SAMPLE[i] * 13 / 10;
        pts.append(x).append(',').append(y).append(' ');
        if ("Scatter".equals(type)) {
          s.append("<circle cx=\"").append(x).append("\" cy=\"").append(y)
              .append("\" r=\"6\" fill=\"").append(colors[i % colors.length]).append("\"/>");
        }
      }
      if ("Area".equals(type)) {
        s.append("<polygon fill=\"").append(colors[0]).append("\" fill-opacity=\"0.25\" ")
            .append("points=\"30,150 ").append(pts).append("300,150\"/>");
      }
      if (!"Scatter".equals(type)) {
        s.append("<polyline fill=\"none\" stroke=\"").append(colors[0])
            .append("\" stroke-width=\"3\" points=\"").append(pts).append("\"/>");
      }
    } else {
      boolean horizontal = type.endsWith("Bar") || "Funnel".equals(type);
      for (int i = 0; i < SAMPLE.length; i++) {
        int v = "Funnel".equals(type) ? 90 - i * 13 : SAMPLE[i];
        if (horizontal) {
          int w = v * 28 / 10;
          int x = "Funnel".equals(type) ? 160 - w / 2 : 20;
          s.append("<rect x=\"").append(x).append("\" y=\"").append(12 + i * 25)
              .append("\" width=\"").append(w).append("\" height=\"18\" rx=\"4\" fill=\"")
              .append(colors["Funnel".equals(type) ? i % colors.length : 0]).append("\"/>");
        } else {
          int h = v * 13 / 10;
          s.append("<rect x=\"").append(28 + i * 48).append("\" y=\"").append(150 - h)
              .append("\" width=\"30\" height=\"").append(h).append("\" rx=\"4\" fill=\"")
              .append(colors[type.startsWith("Stacked") ? 0 : i % colors.length])
              .append("\"/>");
          if (type.startsWith("Stacked")) {
            s.append("<rect x=\"").append(28 + i * 48).append("\" y=\"").append(150 - h)
                .append("\" width=\"30\" height=\"").append(h / 3).append("\" fill=\"")
                .append(colors[1]).append("\"/>");
          }
        }
      }
    }
    s.append("<line x1=\"16\" y1=\"151\" x2=\"304\" y2=\"151\" stroke=\"").append(grid)
        .append("\"/></svg>");
    StringBuilder b = new StringBuilder();
    b.append("<div style=\"height:100%;min-height:200px;box-sizing:border-box;padding:12px;")
        .append("border-radius:12px;background:").append(bg).append(";color:").append(fg)
        .append(";font:13px Poppins,sans-serif;display:flex;flex-direction:column\">")
        .append("<div style=\"font-weight:600;margin-bottom:6px\">")
        .append(SafeHtmlUtils.htmlEscape(title.isEmpty() ? type : title))
        .append("</div><div style=\"flex:1;min-height:150px\">").append(s).append("</div></div>");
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
    return heightHint == LENGTH_PREFERRED ? 260 : heightHint;
  }

  @Override
  public void onPropertyChange(String propertyName, String newValue) {
    super.onPropertyChange(propertyName, newValue);
    String v = newValue == null ? "" : newValue;
    if ("ChartType".equals(propertyName)) {
      type = v.isEmpty() ? "Column" : v;
    } else if ("Title".equals(propertyName)) {
      title = v;
    } else if ("Theme".equals(propertyName)) {
      dark = "Dark".equalsIgnoreCase(v);
    } else if ("Palette".equals(propertyName)) {
      colors = "PowerBI".equals(v) ? POWERBI : "Pastel".equals(v) ? PASTEL
          : "Vivid".equals(v) ? VIVID : "Ocean".equals(v) ? OCEAN : MODERN;
    } else {
      return;
    }
    render();
    refreshForm();
  }
}
