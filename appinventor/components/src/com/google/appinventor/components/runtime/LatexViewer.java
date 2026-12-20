// -*- mode: java; c-basic-offset: 2; -*-
// Copyright 2026 CapForge Studio
// Based on the LatexViewer extension by Francisco Iago Lira Passos.
// Released under the Apache License, Version 2.0
// http://www.apache.org/licenses/LICENSE-2.0

package com.google.appinventor.components.runtime;

import android.annotation.SuppressLint;
import android.graphics.Color;
import android.view.View;
import android.view.ViewGroup;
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
import com.google.appinventor.components.annotations.UsesAssets;
import com.google.appinventor.components.common.ComponentCategory;
import com.google.appinventor.components.common.PropertyTypeConstants;
import com.google.appinventor.components.common.YaVersion;

import org.json.JSONObject;

import java.util.Iterator;

/**
 * Shows text with math written in LaTeX, drawn by KaTeX inside the app. KaTeX comes with the
 * app, so the formulas show without internet.
 */
@DesignerComponent(version = YaVersion.LATEXVIEWER_COMPONENT_VERSION,
    description = "Shows text with math written in LaTeX, drawn by KaTeX with no internet "
        + "needed. Write math between $...$ (in the line) or $$...$$ (on its own line), "
        + "for example: The area is $A = \\pi r^2$. It can also make the HTML page of a "
        + "solved exercise from JSON, as the LatexViewer extension did.",
    category = ComponentCategory.USERINTERFACE,
    iconName = "images/latexViewer.svg")
@SimpleObject
@UsesAssets(fileNames = "capforge-katex.js")
public class LatexViewer extends AndroidViewComponent {

  static final String KATEX_ASSET = "capforge-katex.js";
  static final String KATEX_CDN = "https://cdn.jsdelivr.net/npm/katex@0.19.1/dist/";

  private final WebView webView;
  private final Form form;
  private String latex = "";
  private float fontSize = 16f;
  private int textColor = Color.BLACK;
  private int backgroundColor = Color.WHITE;
  private String textAlignment = "Left";
  private boolean scrollable = true;
  private boolean copyEnabled = true;
  private boolean loggingEnabled = false;
  private String html = "";

  @SuppressLint({"SetJavaScriptEnabled", "AddJavascriptInterface"})
  public LatexViewer(ComponentContainer container) {
    super(container);
    form = container.$form();
    webView = new WebView(form);
    WebSettings ws = webView.getSettings();
    ws.setJavaScriptEnabled(true);
    ws.setAllowFileAccess(true);
    ws.setDomStorageEnabled(false);
    webView.setBackgroundColor(Color.TRANSPARENT);
    webView.setWebViewClient(new WebViewClient());
    webView.addJavascriptInterface(new Bridge(), "CapForgeLatex");
    container.$add(this);
    Width(LENGTH_FILL_PARENT);
    Height(LENGTH_PREFERRED);
    render();
  }

  @Override
  public View getView() {
    return webView;
  }

  /** Messages from the page: when KaTeX finished, or failed. */
  private class Bridge {
    @JavascriptInterface
    public void done(final int errors) {
      form.runOnUiThread(new Runnable() {
        @Override
        public void run() {
          Rendered(errors);
        }
      });
    }

    @JavascriptInterface
    public void error(final String message) {
      form.runOnUiThread(new Runnable() {
        @Override
        public void run() {
          OnError(message);
        }
      });
    }
  }

  // ------------------------------------------------------------------ HTML

  static String escapeHtml(String s) {
    StringBuilder b = new StringBuilder(s.length() + 16);
    for (int i = 0; i < s.length(); i++) {
      char c = s.charAt(i);
      switch (c) {
        case '<': b.append("&lt;"); break;
        case '>': b.append("&gt;"); break;
        case '&': b.append("&amp;"); break;
        case '"': b.append("&quot;"); break;
        default: b.append(c);
      }
    }
    return b.toString();
  }

  static String css(int argb) {
    return String.format(java.util.Locale.US, "rgba(%d,%d,%d,%.3f)", Color.red(argb),
        Color.green(argb), Color.blue(argb), Color.alpha(argb) / 255f);
  }

  /** The head of every page: KaTeX from the app, or from the internet if it is missing. */
  static String head(float fontSize, int textColor, int backgroundColor, String align,
      String extraCss) {
    StringBuilder h = new StringBuilder();
    h.append("<!DOCTYPE html><html><head><meta charset=\"UTF-8\">")
        .append("<meta name=\"viewport\" content=\"width=device-width, initial-scale=1.0\">")
        .append("<script src=\"file:///android_asset/").append(KATEX_ASSET).append("\"></script>")
        .append("<script>if(!window.katex){document.write('<link rel=\"stylesheet\" href=\"")
        .append(KATEX_CDN).append("katex.min.css\"><script src=\"").append(KATEX_CDN)
        .append("katex.min.js\"><\\/script><script src=\"").append(KATEX_CDN)
        .append("contrib/auto-render.min.js\"><\\/script>');}</script>")
        .append("<style>html,body{margin:0;padding:0;background:").append(css(backgroundColor))
        .append(";}body{font-family:sans-serif;font-size:").append(fontSize)
        .append("px;line-height:1.6;color:").append(css(textColor))
        .append(";padding:8px 12px;text-align:").append(align.toLowerCase())
        .append(";word-wrap:break-word;overflow-wrap:break-word;}")
        .append(".katex-display{overflow-x:auto;overflow-y:hidden;padding:4px 0;}")
        .append("p{margin:6px 0;}.err{color:#c62828;font-family:monospace;}")
        .append(extraCss == null ? "" : extraCss)
        .append("</style></head><body>");
    return h.toString();
  }

  static final String RENDER_SCRIPT = "<script>(function(){var bad=0;function go(){"
      + "if(!window.renderMathInElement){setTimeout(go,50);return;}"
      + "renderMathInElement(document.body,{delimiters:["
      + "{left:'$$',right:'$$',display:true},{left:'\\\\[',right:'\\\\]',display:true},"
      + "{left:'$',right:'$',display:false},{left:'\\\\(',right:'\\\\)',display:false}],"
      + "throwOnError:false,errorCallback:function(m){bad++;"
      + "if(window.CapForgeLatex)CapForgeLatex.error(String(m));}});"
      + "if(window.CapForgeLatex)CapForgeLatex.done(bad);}"
      + "if(document.readyState==='loading')document.addEventListener('DOMContentLoaded',go);"
      + "else go();})();</script>";

  /** LaTeX commands that start with n, whose \n a text block turns into a line break. */
  static final java.util.Set<String> N_COMMANDS = new java.util.HashSet<String>(
      java.util.Arrays.asList("nabla", "natural", "ne", "nearrow", "neg", "negmedspace",
      "negthickspace", "negthinspace", "neq", "newline", "nexists", "ngeq", "ngeqq",
      "ngeqslant", "ngtr", "ni", "nleftarrow", "nLeftarrow", "nleftrightarrow",
      "nLeftrightarrow", "nleq", "nleqq", "nleqslant", "nless", "nmid", "nobreakspace",
      "nolimits", "nonumber", "normalsize", "not", "notag", "notin", "notni", "nparallel",
      "nprec", "npreceq", "nrightarrow", "nRightarrow", "nshortmid", "nshortparallel", "nsim",
      "nsubseteq", "nsubseteqq", "nsucc", "nsucceq", "nsupseteq", "nsupseteqq",
      "ntriangleleft", "ntrianglelefteq", "ntriangleright", "ntrianglerighteq", "nu", "nvdash",
      "nvDash", "nVdash", "nVDash", "nwarrow"));

  /**
   * Gives back the backslashes that a text block took. In blocks, \n, \t and \r in a text
   * are a line break, a tab and a return, so \nabla, \times and \rho arrive as a line break
   * and "abla", a tab and "imes", a return and "ho". A tab or a return just before a letter,
   * and a line break just before the rest of a LaTeX command that starts with n, are put
   * back as \t, \r and \n.
   */
  static String restoreEscapes(String s) {
    if (s == null || (s.indexOf('\t') < 0 && s.indexOf('\r') < 0 && s.indexOf('\n') < 0)) {
      return s == null ? "" : s;
    }
    StringBuilder b = new StringBuilder(s.length() + 8);
    int n = s.length();
    for (int i = 0; i < n; i++) {
      char c = s.charAt(i);
      boolean letterNext = i + 1 < n && Character.isLetter(s.charAt(i + 1));
      if ((c == '\t' || c == '\r') && letterNext) {
        b.append('\\').append(c == '\t' ? 't' : 'r');
      } else if (c == '\n' && letterNext) {
        int j = i + 1;
        while (j < n && Character.isLetter(s.charAt(j))) {
          j++;
        }
        if (N_COMMANDS.contains("n" + s.substring(i + 1, j))) {
          b.append("\\n");
        } else {
          b.append(c);
        }
      } else {
        b.append(c);
      }
    }
    return b.toString();
  }

  /**
   * Text with math. Each line is a paragraph, but a $$...$$ block may run over several lines.
   * Text with no $, \( or \[ at all that looks like LaTeX is shown as one math block, so a
   * formula such as \begin{aligned} ... \end{aligned} works without $$.
   */
  static String body(String text) {
    String all = text == null ? "" : text.trim();
    if (all.isEmpty()) {
      return "";
    }
    if (isBareLatex(all)) {
      return "<div>$$" + escapeHtml(all) + "$$</div>";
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
        b.append("<p>").append(escapeHtml(open.toString())).append("</p>");
        open.setLength(0);
      }
    }
    if (open.length() > 0) {
      b.append("<p>").append(escapeHtml(open.toString())).append("</p>");
    }
    return b.toString();
  }

  /** True for LaTeX written with no $, \( or \[ around it, like a formula pasted alone. */
  static boolean isBareLatex(String t) {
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

  static int count(String s, String part) {
    int n = 0;
    for (int i = s.indexOf(part); i >= 0; i = s.indexOf(part, i + part.length())) {
      n++;
    }
    return n;
  }

  private void render() {
    html = head(fontSize, textColor, backgroundColor, textAlignment, null) + body(latex)
        + RENDER_SCRIPT + "</body></html>";
    webView.setVerticalScrollBarEnabled(scrollable);
    webView.setLongClickable(copyEnabled);
    webView.setOnLongClickListener(copyEnabled ? null : new View.OnLongClickListener() {
      @Override
      public boolean onLongClick(View v) {
        return true;
      }
    });
    webView.loadDataWithBaseURL("file:///android_asset/", html, "text/html", "UTF-8", null);
  }

  // ------------------------------------------------------------ Properties

  /**
   * The text to show. Write math between $...$ or $$...$$.
   */
  @DesignerProperty(editorType = PropertyTypeConstants.PROPERTY_TYPE_TEXTAREA,
      defaultValue = "")
  @SimpleProperty(description = "The text to show. Write math in LaTeX between $...$ (in the "
      + "line) or $$...$$ (on its own line). Each line of the text is a paragraph.")
  public void Latex(String value) {
    latex = restoreEscapes(value);
    render();
  }

  @SimpleProperty(category = PropertyCategory.APPEARANCE)
  public String Latex() {
    return latex;
  }

  @DesignerProperty(editorType = PropertyTypeConstants.PROPERTY_TYPE_NON_NEGATIVE_FLOAT,
      defaultValue = "16.0")
  @SimpleProperty(description = "The size of the text and the math.")
  public void FontSize(float size) {
    fontSize = size > 0 ? size : 16f;
    render();
  }

  @SimpleProperty(category = PropertyCategory.APPEARANCE)
  public float FontSize() {
    return fontSize;
  }

  @DesignerProperty(editorType = PropertyTypeConstants.PROPERTY_TYPE_COLOR,
      defaultValue = "&HFF000000")
  @SimpleProperty(description = "The color of the text and the math.")
  public void TextColor(int argb) {
    textColor = argb;
    render();
  }

  @SimpleProperty(category = PropertyCategory.APPEARANCE)
  public int TextColor() {
    return textColor;
  }

  @DesignerProperty(editorType = PropertyTypeConstants.PROPERTY_TYPE_COLOR,
      defaultValue = "&HFFFFFFFF")
  @SimpleProperty(description = "The color behind the text.")
  public void BackgroundColor(int argb) {
    backgroundColor = argb;
    render();
  }

  @SimpleProperty(category = PropertyCategory.APPEARANCE)
  public int BackgroundColor() {
    return backgroundColor;
  }

  @DesignerProperty(editorType = PropertyTypeConstants.PROPERTY_TYPE_CHOICES,
      defaultValue = "Left", editorArgs = {"Left", "Center", "Right", "Justify"})
  @SimpleProperty(category = PropertyCategory.APPEARANCE,
      description = "How the lines line up: Left, Center, Right or Justify.")
  public void TextAlignment(String value) {
    if ("Left".equals(value) || "Center".equals(value) || "Right".equals(value)
        || "Justify".equals(value)) {
      textAlignment = value;
      render();
    }
  }

  @SimpleProperty
  public String TextAlignment() {
    return textAlignment;
  }

  @DesignerProperty(editorType = PropertyTypeConstants.PROPERTY_TYPE_BOOLEAN,
      defaultValue = "True")
  @SimpleProperty(description = "Whether a long text can be scrolled inside the viewer.")
  public void Scrollable(boolean value) {
    scrollable = value;
    render();
  }

  @SimpleProperty(category = PropertyCategory.BEHAVIOR)
  public boolean Scrollable() {
    return scrollable;
  }

  @DesignerProperty(editorType = PropertyTypeConstants.PROPERTY_TYPE_BOOLEAN,
      defaultValue = "True")
  @SimpleProperty(description = "Whether the user can select and copy the text.")
  public void CopyEnabled(boolean value) {
    copyEnabled = value;
    render();
  }

  @SimpleProperty(category = PropertyCategory.BEHAVIOR)
  public boolean CopyEnabled() {
    return copyEnabled;
  }

  @SimpleProperty(category = PropertyCategory.BEHAVIOR,
      description = "The HTML page that the viewer shows now.")
  public String Html() {
    return html;
  }

  // ------------------------------------------------------------ Functions

  @SimpleFunction(description = "Shows a whole HTML page in the viewer, for example one made "
      + "by GenerateLatexHtml or GenerateHtmlFromLatex.")
  public void ShowHtml(String page) {
    html = page == null ? "" : page;
    webView.loadDataWithBaseURL("file:///android_asset/", html, "text/html", "UTF-8", null);
  }

  @SimpleFunction(description = "Turns logging to the Android log on or off.")
  public void SetLoggingEnabled(boolean enabled) {
    loggingEnabled = enabled;
  }

  /** Puts a LaTeX expression on its own line, between $$...$$. */
  static String display(String expr) {
    if (expr == null) {
      return "";
    }
    String e = restoreEscapes(expr).trim();
    if (e.isEmpty()) {
      return "";
    }
    if (e.startsWith("$$$") && e.endsWith("$$$") && e.length() >= 6) {
      e = e.substring(3, e.length() - 3).trim();
    } else if (e.startsWith("$$") && e.endsWith("$$") && e.length() >= 4) {
      e = e.substring(2, e.length() - 2).trim();
    } else if (e.startsWith("$") && e.endsWith("$") && e.length() >= 2) {
      e = e.substring(1, e.length() - 1).trim();
    }
    return "$$" + escapeHtml(e) + "$$";
  }

  @SimpleFunction(description = "Makes an HTML page from JSON with the parts of a solved "
      + "exercise: parameters (an object), question, resume and solution (an object of steps, "
      + "each with description, equation, substitution and calculation). The page comes in "
      + "HtmlGenerated.")
  public void GenerateLatexHtml(String jsonInput, float fontSize) {
    try {
      Progress(0);
      JSONObject json = new JSONObject(jsonInput);
      StringBuilder b = new StringBuilder(head(fontSize > 0 ? fontSize : this.fontSize,
          textColor, backgroundColor, "Left",
          ".resume{background:rgba(127,127,127,.12);padding:12px;border-radius:8px;}"
          + ".step{margin:10px 0;}h3,h4{margin:14px 0 6px;}"));
      Progress(20);
      JSONObject params = json.optJSONObject("parameters");
      if (params != null) {
        b.append("<h3>Parameters</h3><div>");
        for (Iterator<String> it = params.keys(); it.hasNext(); ) {
          String key = it.next();
          b.append("<div>").append(display(key + " = " + params.optString(key))).append("</div>");
        }
        b.append("</div>");
      }
      Progress(40);
      if (json.has("question")) {
        b.append("<h3>Question</h3><div>").append(escapeHtml(json.optString("question")))
            .append("</div>");
      }
      Progress(50);
      if (json.has("resume")) {
        b.append("<div class=\"resume\">").append(escapeHtml(json.optString("resume")))
            .append("</div>");
      }
      Progress(60);
      JSONObject solution = json.optJSONObject("solution");
      if (solution != null) {
        b.append("<h3>Solution</h3>");
        for (Iterator<String> it = solution.keys(); it.hasNext(); ) {
          String stepKey = it.next();
          JSONObject step = solution.optJSONObject(stepKey);
          b.append("<h4>").append(escapeHtml(stepKey.replace("_", " "))).append("</h4>")
              .append("<div class=\"step\">");
          if (step != null) {
            if (step.has("description")) {
              b.append("<div>").append(escapeHtml(step.optString("description"))).append("</div>");
            }
            for (String k : new String[] {"equation", "substitution", "calculation"}) {
              if (step.has(k)) {
                b.append("<div>").append(display(step.optString(k))).append("</div>");
              }
            }
          } else {
            b.append("<div>").append(escapeHtml(solution.optString(stepKey))).append("</div>");
          }
          b.append("</div>");
        }
      }
      b.append(RENDER_SCRIPT).append("</body></html>");
      Progress(100);
      HtmlGenerated(b.toString());
    } catch (Exception e) {
      Progress(100);
      if (loggingEnabled) {
        android.util.Log.e("LatexViewer", "GenerateLatexHtml", e);
      }
      OnError("Error generating HTML: " + e.getMessage());
    }
  }

  @SimpleFunction(description = "Makes an HTML page from text with LaTeX: lines that start "
      + "with $ or $$ are shown as math, the others as text. The page comes in HtmlGenerated.")
  public void GenerateHtmlFromLatex(String latexInput, float fontSize) {
    try {
      Progress(0);
      StringBuilder b = new StringBuilder(head(fontSize > 0 ? fontSize : this.fontSize,
          textColor, backgroundColor, textAlignment, null));
      String input = restoreEscapes(latexInput);
      if (isBareLatex(input.trim())) {
        b.append(body(input));
      } else {
        for (String line : input.split("\\r?\\n")) {
          String t = line.trim();
          if (t.isEmpty()) {
            continue;
          }
          if (t.startsWith("$")) {
            b.append("<div>").append(display(t)).append("</div>");
          } else {
            b.append("<p>").append(escapeHtml(t)).append("</p>");
          }
        }
      }
      b.append(RENDER_SCRIPT).append("</body></html>");
      Progress(100);
      HtmlGenerated(b.toString());
    } catch (Exception e) {
      Progress(100);
      OnError("Error generating HTML: " + e.getMessage());
    }
  }

  @SuppressLint("SetJavaScriptEnabled")
  @SimpleFunction(description = "Shows an HTML page in a WebViewer.")
  public void RenderHtmlContent(String page, WebViewer webViewer) {
    try {
      WebView v = (WebView) webViewer.getView();
      v.getSettings().setJavaScriptEnabled(true);
      v.loadDataWithBaseURL("file:///android_asset/", page, "text/html", "UTF-8", null);
    } catch (Exception e) {
      OnError("Error in RenderHtmlContent: " + e.getMessage());
    }
  }

  @SuppressLint("SetJavaScriptEnabled")
  @SimpleFunction(description = "Shows an HTML page inside an arrangement, in place of what it "
      + "holds.")
  public void RenderHtmlInContainer(String page, AndroidViewComponent container) {
    try {
      View view = container.getView();
      if (!(view instanceof ViewGroup)) {
        OnError("RenderHtmlInContainer needs an arrangement.");
        return;
      }
      ViewGroup group = (ViewGroup) view;
      group.removeAllViews();
      WebView v = new WebView(form);
      v.getSettings().setJavaScriptEnabled(true);
      v.setWebViewClient(new WebViewClient());
      group.addView(v, new ViewGroup.LayoutParams(ViewGroup.LayoutParams.MATCH_PARENT,
          ViewGroup.LayoutParams.MATCH_PARENT));
      v.loadDataWithBaseURL("file:///android_asset/", page, "text/html", "UTF-8", null);
    } catch (Exception e) {
      OnError("Error in RenderHtmlInContainer: " + e.getMessage());
    }
  }

  @SimpleFunction(description = "Removes what RenderHtmlInContainer put in an arrangement.")
  public void ClearContainer(AndroidViewComponent container) {
    View view = container.getView();
    if (view instanceof ViewGroup) {
      ((ViewGroup) view).removeAllViews();
      view.requestLayout();
    }
  }

  // ------------------------------------------------------------ Events

  @SimpleEvent(description = "The math was drawn. errors is how many formulas had mistakes.")
  public void Rendered(int errors) {
    EventDispatcher.dispatchEvent(this, "Rendered", errors);
  }

  @SimpleEvent(description = "Something went wrong, for example a formula with a mistake.")
  public void OnError(String message) {
    EventDispatcher.dispatchEvent(this, "OnError", message);
  }

  @SimpleEvent(description = "The HTML page made by GenerateLatexHtml or GenerateHtmlFromLatex.")
  public void HtmlGenerated(String html) {
    EventDispatcher.dispatchEvent(this, "HtmlGenerated", html);
  }

  @SimpleEvent(description = "How far GenerateLatexHtml or GenerateHtmlFromLatex got, 0 to 100.")
  public void Progress(int progress) {
    EventDispatcher.dispatchEvent(this, "Progress", progress);
  }
}
