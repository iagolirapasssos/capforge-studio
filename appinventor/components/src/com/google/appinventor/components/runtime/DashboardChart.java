// -*- mode: java; c-basic-offset: 2; -*-
// Copyright 2026 CapForge Studio
// Released under the Apache License, Version 2.0
// http://www.apache.org/licenses/LICENSE-2.0

package com.google.appinventor.components.runtime;

import android.graphics.Color;
import android.os.Build;
import android.os.Handler;
import android.os.Looper;
import android.view.View;
import android.webkit.JavascriptInterface;
import android.webkit.WebSettings;
import android.webkit.WebView;
import android.webkit.WebViewClient;

import com.google.appinventor.components.annotations.DesignerComponent;
import com.google.appinventor.components.annotations.DesignerProperty;
import com.google.appinventor.components.annotations.PropertyCategory;
import com.google.appinventor.components.annotations.SimpleEvent;
import com.google.appinventor.components.annotations.SimpleFunction;
import com.google.appinventor.components.annotations.SimpleObject;
import com.google.appinventor.components.annotations.SimpleProperty;
import com.google.appinventor.components.common.ComponentCategory;
import com.google.appinventor.components.common.PropertyTypeConstants;
import com.google.appinventor.components.common.YaVersion;
import com.google.appinventor.components.runtime.util.CsvUtil;
import com.google.appinventor.components.runtime.util.DashboardHtml;
import com.google.appinventor.components.runtime.util.YailDictionary;
import com.google.appinventor.components.runtime.util.YailList;

import java.util.ArrayList;
import java.util.List;

import org.json.JSONArray;
import org.json.JSONObject;

/**
 * A modern chart in the style of business dashboards: column, bar, stacked, line, area,
 * scatter, pie, donut, gauge, KPI card, funnel, treemap and heatmap. It draws offline, with
 * tooltips and animation, and reports the item the user taps.
 */
@DesignerComponent(version = YaVersion.DASHBOARDCHART_COMPONENT_VERSION,
    description = "A modern dashboard chart: Column, Bar, StackedColumn, StackedBar, Line, "
        + "Area, Scatter, Pie, Donut, Gauge, KPI, Funnel, Treemap and Heatmap, with themes, "
        + "tooltips and animation. Fill it with SetData, AddSeries, a dictionary or CSV, for "
        + "example the output of DataScience or the vision components.",
    category = ComponentCategory.CHARTS,
    iconName = "images/dashboardChart.svg")
@SimpleObject
public class DashboardChart extends AndroidViewComponent {

  private final Form form;
  private final WebView web;
  private final Handler handler = new Handler(Looper.getMainLooper());
  private boolean pageReady = false;
  private boolean pending = false;

  private String chartType = "Column";
  private String title = "";
  private String subtitle = "";
  private String theme = "Light";
  private String palette = "Modern";
  private boolean showLegend = true;
  private boolean animated = true;
  private int decimals = -1;
  private String prefix = "";
  private String suffix = "";
  private String minimum = "";
  private String maximum = "";
  private String centerLabel = "Total";
  private String emptyText = "";

  private List<String> labels = new ArrayList<>();
  private final List<String> seriesNames = new ArrayList<>();
  private final List<List<Double>> seriesValues = new ArrayList<>();
  private final List<String> colors = new ArrayList<>();
  private JSONObject kpi = null;

  private final Runnable renderNow = new Runnable() {
    @Override
    public void run() {
      pending = false;
      if (!pageReady) {
        return;
      }
      String code = "cf.render(" + spec().toString() + ")";
      if (Build.VERSION.SDK_INT >= 19) {
        web.evaluateJavascript(code, null);
      } else {
        web.loadUrl("javascript:" + code);
      }
    }
  };

  private final class Bridge {
    @JavascriptInterface
    public void post(final String message) {
      handler.post(new Runnable() {
        @Override
        public void run() {
          try {
            JSONObject o = new JSONObject(message);
            String event = o.optString("event");
            if ("ready".equals(event)) {
              pageReady = true;
              renderNow.run();
            } else if ("click".equals(event)) {
              ItemClick(o.optString("series"), o.optString("label"), o.optDouble("value", 0),
                  o.optInt("index", 0));
            }
          } catch (Exception e) {
            // ignore malformed messages
          }
        }
      });
    }
  }

  public DashboardChart(ComponentContainer container) {
    super(container);
    form = container.$form();
    web = new WebView(form);
    WebSettings s = web.getSettings();
    s.setJavaScriptEnabled(true);
    web.setBackgroundColor(Color.TRANSPARENT);
    web.setVerticalScrollBarEnabled(false);
    web.setHorizontalScrollBarEnabled(false);
    web.addJavascriptInterface(new Bridge(), "CapForgeDash");
    web.setWebViewClient(new WebViewClient());
    web.loadDataWithBaseURL("https://capforge.app/", DashboardHtml.HTML, "text/html", "UTF-8",
        null);
    container.$add(this);
    Width(LENGTH_FILL_PARENT);
    Height(260);
  }

  @Override
  public View getView() {
    return web;
  }

  private void refresh() {
    if (!pending) {
      pending = true;
      handler.post(renderNow);
    }
  }

  private static String css(int argb) {
    return String.format("rgba(%d,%d,%d,%.3f)", (argb >> 16) & 0xFF, (argb >> 8) & 0xFF,
        argb & 0xFF, ((argb >>> 24) & 0xFF) / 255.0);
  }

  private static double toNumber(Object o) {
    if (o instanceof Number) {
      return ((Number) o).doubleValue();
    }
    try {
      return Double.parseDouble(String.valueOf(o).trim().replace(',', '.'));
    } catch (NumberFormatException e) {
      return 0;
    }
  }

  private static List<Double> numbers(YailList list) {
    List<Double> out = new ArrayList<>();
    if (list != null) {
      for (Object o : list.toArray()) {
        out.add(toNumber(o));
      }
    }
    return out;
  }

  private static List<String> strings(YailList list) {
    List<String> out = new ArrayList<>();
    if (list != null) {
      for (Object o : list.toArray()) {
        out.add(String.valueOf(o));
      }
    }
    return out;
  }

  private JSONObject spec() {
    JSONObject o = new JSONObject();
    try {
      o.put("type", chartType);
      o.put("title", title);
      o.put("subtitle", subtitle);
      o.put("theme", theme.toLowerCase());
      o.put("palette", palette.toLowerCase());
      o.put("legend", showLegend);
      o.put("animate", animated);
      if (decimals >= 0) {
        o.put("decimals", decimals);
      }
      o.put("prefix", prefix);
      o.put("suffix", suffix);
      if (!minimum.trim().isEmpty()) {
        o.put("min", toNumber(minimum));
      }
      if (!maximum.trim().isEmpty()) {
        o.put("max", toNumber(maximum));
      }
      o.put("centerLabel", centerLabel);
      if (!emptyText.isEmpty()) {
        o.put("emptyText", emptyText);
      }
      o.put("labels", new JSONArray(labels));
      JSONArray series = new JSONArray();
      for (int i = 0; i < seriesNames.size(); i++) {
        JSONObject s = new JSONObject();
        s.put("name", seriesNames.get(i));
        JSONArray values = new JSONArray();
        for (Double d : seriesValues.get(i)) {
          values.put(d.isNaN() || d.isInfinite() ? 0 : d);
        }
        s.put("values", values);
        series.put(s);
      }
      o.put("series", series);
      if (!colors.isEmpty()) {
        o.put("colors", new JSONArray(colors));
      }
      if (kpi != null) {
        o.put("kpi", kpi);
      }
    } catch (Exception e) {
      // a value that JSON cannot hold is left out
    }
    return o;
  }

  // Designer properties

  @DesignerProperty(editorType = PropertyTypeConstants.PROPERTY_TYPE_CHOICES,
      defaultValue = "Column",
      editorArgs = {"Column", "Bar", "StackedColumn", "StackedBar", "Line", "Area", "Scatter",
          "Pie", "Donut", "Gauge", "KPI", "Funnel", "Treemap", "Heatmap"})
  @SimpleProperty(description = "The kind of chart: Column, Bar, StackedColumn, StackedBar, "
      + "Line, Area, Scatter, Pie, Donut, Gauge, KPI, Funnel, Treemap or Heatmap.")
  public void ChartType(String type) {
    chartType = type == null || type.isEmpty() ? "Column" : type;
    refresh();
  }

  @SimpleProperty(category = PropertyCategory.APPEARANCE)
  public String ChartType() {
    return chartType;
  }

  @DesignerProperty(editorType = PropertyTypeConstants.PROPERTY_TYPE_STRING, defaultValue = "")
  @SimpleProperty(description = "The title shown above the chart.")
  public void Title(String text) {
    title = text == null ? "" : text;
    refresh();
  }

  @SimpleProperty(category = PropertyCategory.APPEARANCE)
  public String Title() {
    return title;
  }

  @DesignerProperty(editorType = PropertyTypeConstants.PROPERTY_TYPE_STRING, defaultValue = "")
  @SimpleProperty(description = "A smaller text beside the title.")
  public void Subtitle(String text) {
    subtitle = text == null ? "" : text;
    refresh();
  }

  @SimpleProperty(category = PropertyCategory.APPEARANCE)
  public String Subtitle() {
    return subtitle;
  }

  @DesignerProperty(editorType = PropertyTypeConstants.PROPERTY_TYPE_CHOICES,
      defaultValue = "Light", editorArgs = {"Light", "Dark"})
  @SimpleProperty(description = "Light or Dark.")
  public void Theme(String value) {
    theme = "Dark".equalsIgnoreCase(value) ? "Dark" : "Light";
    refresh();
  }

  @SimpleProperty(category = PropertyCategory.APPEARANCE)
  public String Theme() {
    return theme;
  }

  @DesignerProperty(editorType = PropertyTypeConstants.PROPERTY_TYPE_CHOICES,
      defaultValue = "Modern", editorArgs = {"Modern", "PowerBI", "Pastel", "Vivid", "Ocean"})
  @SimpleProperty(description = "The set of colors: Modern, PowerBI, Pastel, Vivid or Ocean. "
      + "SetColors overrides it.")
  public void Palette(String value) {
    palette = value == null || value.isEmpty() ? "Modern" : value;
    refresh();
  }

  @SimpleProperty(category = PropertyCategory.APPEARANCE)
  public String Palette() {
    return palette;
  }

  @DesignerProperty(editorType = PropertyTypeConstants.PROPERTY_TYPE_BOOLEAN,
      defaultValue = "True")
  @SimpleProperty(description = "Shows the legend under the chart.")
  public void ShowLegend(boolean value) {
    showLegend = value;
    refresh();
  }

  @SimpleProperty(category = PropertyCategory.APPEARANCE)
  public boolean ShowLegend() {
    return showLegend;
  }

  @DesignerProperty(editorType = PropertyTypeConstants.PROPERTY_TYPE_BOOLEAN,
      defaultValue = "True")
  @SimpleProperty(description = "Animates the chart when new data arrives.")
  public void Animated(boolean value) {
    animated = value;
    refresh();
  }

  @SimpleProperty(category = PropertyCategory.APPEARANCE)
  public boolean Animated() {
    return animated;
  }

  @DesignerProperty(editorType = PropertyTypeConstants.PROPERTY_TYPE_INTEGER,
      defaultValue = "-1")
  @SimpleProperty(description = "Decimal places in values. -1 shortens big numbers, like "
      + "12.5k.")
  public void Decimals(int value) {
    decimals = value;
    refresh();
  }

  @SimpleProperty(category = PropertyCategory.APPEARANCE)
  public int Decimals() {
    return decimals;
  }

  @DesignerProperty(editorType = PropertyTypeConstants.PROPERTY_TYPE_STRING, defaultValue = "")
  @SimpleProperty(description = "Text before every value, like R$ or US$.")
  public void Prefix(String text) {
    prefix = text == null ? "" : text;
    refresh();
  }

  @SimpleProperty(category = PropertyCategory.APPEARANCE)
  public String Prefix() {
    return prefix;
  }

  @DesignerProperty(editorType = PropertyTypeConstants.PROPERTY_TYPE_STRING, defaultValue = "")
  @SimpleProperty(description = "Text after every value, like % or kg.")
  public void Suffix(String text) {
    suffix = text == null ? "" : text;
    refresh();
  }

  @SimpleProperty(category = PropertyCategory.APPEARANCE)
  public String Suffix() {
    return suffix;
  }

  @DesignerProperty(editorType = PropertyTypeConstants.PROPERTY_TYPE_STRING, defaultValue = "")
  @SimpleProperty(description = "The lowest value of the scale and of a Gauge. Empty means "
      + "automatic.")
  public void Minimum(String value) {
    minimum = value == null ? "" : value;
    refresh();
  }

  @SimpleProperty(category = PropertyCategory.BEHAVIOR)
  public String Minimum() {
    return minimum;
  }

  @DesignerProperty(editorType = PropertyTypeConstants.PROPERTY_TYPE_STRING, defaultValue = "")
  @SimpleProperty(description = "The highest value of the scale and of a Gauge (100 when "
      + "empty). Empty means automatic.")
  public void Maximum(String value) {
    maximum = value == null ? "" : value;
    refresh();
  }

  @SimpleProperty(category = PropertyCategory.BEHAVIOR)
  public String Maximum() {
    return maximum;
  }

  @DesignerProperty(editorType = PropertyTypeConstants.PROPERTY_TYPE_STRING,
      defaultValue = "Total")
  @SimpleProperty(description = "The text under the total in the middle of a Donut.")
  public void CenterLabel(String text) {
    centerLabel = text == null ? "" : text;
    refresh();
  }

  @SimpleProperty(category = PropertyCategory.APPEARANCE)
  public String CenterLabel() {
    return centerLabel;
  }

  @DesignerProperty(editorType = PropertyTypeConstants.PROPERTY_TYPE_STRING, defaultValue = "")
  @SimpleProperty(description = "The text shown while the chart has no data.")
  public void EmptyText(String text) {
    emptyText = text == null ? "" : text;
    refresh();
  }

  @SimpleProperty(category = PropertyCategory.APPEARANCE)
  public String EmptyText() {
    return emptyText;
  }

  @SimpleProperty(category = PropertyCategory.BEHAVIOR,
      description = "The labels of the items, along the axis or in the legend.")
  public YailList Labels() {
    return YailList.makeList(labels);
  }

  @SimpleProperty(category = PropertyCategory.BEHAVIOR,
      description = "The names of the series.")
  public YailList SeriesNames() {
    return YailList.makeList(seriesNames);
  }

  // Methods

  @SimpleFunction(description = "Shows one series: a list of labels and a list of numbers.")
  public void SetData(YailList labels, YailList values) {
    this.labels = strings(labels);
    seriesNames.clear();
    seriesValues.clear();
    seriesNames.add(title.isEmpty() ? "Series 1" : title);
    seriesValues.add(numbers(values));
    refresh();
  }

  @SimpleFunction(description = "Sets the labels of the items.")
  public void SetLabels(YailList labels) {
    this.labels = strings(labels);
    refresh();
  }

  @SimpleFunction(description = "Adds a series of numbers with a name, or replaces the series "
      + "with that name.")
  public void AddSeries(String name, YailList values) {
    int i = seriesNames.indexOf(name);
    if (i >= 0) {
      seriesValues.set(i, numbers(values));
    } else {
      seriesNames.add(name);
      seriesValues.add(numbers(values));
    }
    refresh();
  }

  @SimpleFunction(description = "Removes the series with that name.")
  public void RemoveSeries(String name) {
    int i = seriesNames.indexOf(name);
    if (i >= 0) {
      seriesNames.remove(i);
      seriesValues.remove(i);
      refresh();
    }
  }

  @SimpleFunction(description = "Adds one item at the end: its label and one value for each "
      + "series, in order. Good for live data.")
  public void AddPoint(String label, YailList values) {
    labels.add(label);
    List<Double> v = numbers(values);
    while (seriesNames.size() < v.size()) {
      seriesNames.add("Series " + (seriesNames.size() + 1));
      List<Double> empty = new ArrayList<>();
      for (int k = 0; k < labels.size() - 1; k++) {
        empty.add(0.0);
      }
      seriesValues.add(empty);
    }
    for (int s = 0; s < seriesValues.size(); s++) {
      seriesValues.get(s).add(s < v.size() ? v.get(s) : 0.0);
    }
    refresh();
  }

  @SimpleFunction(description = "Keeps only the last items, for a moving window of live "
      + "data.")
  public void KeepLast(int count) {
    while (labels.size() > Math.max(0, count)) {
      labels.remove(0);
      for (List<Double> v : seriesValues) {
        if (!v.isEmpty()) {
          v.remove(0);
        }
      }
    }
    refresh();
  }

  @SimpleFunction(description = "Shows one series from a dictionary: its keys are the labels "
      + "and its values the numbers.")
  public void SetDataFromDictionary(YailDictionary data) {
    labels = new ArrayList<>();
    List<Double> values = new ArrayList<>();
    if (data != null) {
      for (Object key : data.keySet()) {
        labels.add(String.valueOf(key));
        values.add(toNumber(data.get(key)));
      }
    }
    seriesNames.clear();
    seriesValues.clear();
    seriesNames.add(title.isEmpty() ? "Series 1" : title);
    seriesValues.add(values);
    refresh();
  }

  @SimpleFunction(description = "Reads a CSV table. The first row names the series, the "
      + "first column holds the labels and the other columns hold the numbers.")
  public void LoadCSV(String csv) {
    try {
      YailList table = CsvUtil.fromCsvTable(csv);
      Object[] rows = table.toArray();
      if (rows.length == 0) {
        return;
      }
      String[] head = ((YailList) rows[0]).toStringArray();
      labels = new ArrayList<>();
      seriesNames.clear();
      seriesValues.clear();
      for (int c = 1; c < head.length; c++) {
        seriesNames.add(head[c]);
        seriesValues.add(new ArrayList<Double>());
      }
      for (int r = 1; r < rows.length; r++) {
        String[] row = ((YailList) rows[r]).toStringArray();
        if (row.length == 0) {
          continue;
        }
        labels.add(row[0]);
        for (int c = 1; c < head.length; c++) {
          seriesValues.get(c - 1).add(c < row.length ? toNumber(row[c]) : 0.0);
        }
      }
      refresh();
    } catch (Exception e) {
      ErrorOccurred("The CSV could not be read: " + e.getMessage());
    }
  }

  @SimpleFunction(description = "For a KPI card: the big value, its label and the change in "
      + "percent (use 0 for no change). The first series, if any, draws the small line.")
  public void SetKPI(double value, String label, double change) {
    try {
      kpi = new JSONObject();
      kpi.put("value", value);
      kpi.put("label", label);
      if (change != 0) {
        kpi.put("change", change);
      }
    } catch (Exception e) {
      kpi = null;
    }
    refresh();
  }

  @SimpleFunction(description = "Uses these colors for the series or slices, in order, in "
      + "place of the Palette. An empty list goes back to the Palette.")
  public void SetColors(YailList colorList) {
    colors.clear();
    if (colorList != null) {
      for (Object o : colorList.toArray()) {
        colors.add(css((int) (long) toNumber(o)));
      }
    }
    refresh();
  }

  @SimpleFunction(description = "Removes all data.")
  public void ClearData() {
    labels = new ArrayList<>();
    seriesNames.clear();
    seriesValues.clear();
    kpi = null;
    refresh();
  }

  // Events

  @SimpleEvent(description = "The user tapped an item: its series, label, value and position, "
      + "counted from 1.")
  public void ItemClick(String series, String label, double value, int index) {
    EventDispatcher.dispatchEvent(this, "ItemClick", series, label, value, index);
  }

  @SimpleEvent(description = "Something went wrong, such as a CSV that could not be read.")
  public void ErrorOccurred(String message) {
    EventDispatcher.dispatchEvent(this, "ErrorOccurred", message);
  }
}
