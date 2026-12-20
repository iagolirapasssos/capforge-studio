// -*- mode: swift; swift-mode:basic-offset: 2; -*-
// Copyright 2026 CapForge Studio
// Released under the Apache License, Version 2.0
// http://www.apache.org/licenses/LICENSE-2.0

import Foundation
import UIKit
import WebKit

/// Shows text with LaTeX math drawn by KaTeX. It mirrors the Android LatexViewer.
@objc open class LatexViewer: ViewComponent, AbstractMethodsForViewComponent, WKScriptMessageHandler {
  fileprivate var _view: WKWebView!
  fileprivate var _latex = ""
  fileprivate var _fontSize: Float = 16
  fileprivate var _textColor: Int32 = Int32(bitPattern: 0xFF000000)
  fileprivate var _backgroundColor: Int32 = Int32(bitPattern: 0xFFFFFFFF)
  fileprivate var _textAlignment = "Left"
  fileprivate var _scrollable = true
  fileprivate var _copyEnabled = true
  fileprivate var _html = ""

  fileprivate static let cdn = "https://cdn.jsdelivr.net/npm/katex@0.19.1/dist/"

  @objc public override init(_ parent: ComponentContainer) {
    super.init(parent)
    let config = WKWebViewConfiguration()
    config.userContentController.add(WeakLatexHandler(self), name: "capforgeLatex")
    _view = WKWebView(frame: .zero, configuration: config)
    _view.isOpaque = false
    _view.backgroundColor = .clear
    _view.translatesAutoresizingMaskIntoConstraints = false
    super.setDelegate(self)
    parent.add(self)
    Width = kLengthFillParent
    render()
  }

  open override var view: UIView {
    return _view
  }

  public func userContentController(_ c: WKUserContentController, didReceive message: WKScriptMessage) {
    guard let body = message.body as? [String: Any] else {
      return
    }
    if let errors = body["done"] as? Int {
      Rendered(Int32(errors))
    } else if let error = body["error"] as? String {
      OnError(error)
    }
  }

  fileprivate static func css(_ argb: Int32) -> String {
    let v = UInt32(bitPattern: argb)
    return String(format: "rgba(%d,%d,%d,%.3f)", (v >> 16) & 0xFF, (v >> 8) & 0xFF, v & 0xFF,
                  Double((v >> 24) & 0xFF) / 255.0)
  }

  fileprivate static func escape(_ s: String) -> String {
    return s.replacingOccurrences(of: "&", with: "&amp;").replacingOccurrences(of: "<", with: "&lt;")
      .replacingOccurrences(of: ">", with: "&gt;")
  }

  /// LaTeX commands that start with n, whose \n a text block turns into a line break.
  fileprivate static let nCommands: Set<String> = ["nabla", "natural", "ne", "nearrow", "neg",
    "negmedspace", "negthickspace", "negthinspace", "neq", "newline", "nexists", "ngeq", "ngeqq",
    "ngeqslant", "ngtr", "ni", "nleftarrow", "nLeftarrow", "nleftrightarrow", "nLeftrightarrow",
    "nleq", "nleqq", "nleqslant", "nless", "nmid", "nobreakspace", "nolimits", "nonumber",
    "normalsize", "not", "notag", "notin", "notni", "nparallel", "nprec", "npreceq",
    "nrightarrow", "nRightarrow", "nshortmid", "nshortparallel", "nsim", "nsubseteq",
    "nsubseteqq", "nsucc", "nsucceq", "nsupseteq", "nsupseteqq", "ntriangleleft",
    "ntrianglelefteq", "ntriangleright", "ntrianglerighteq", "nu", "nvdash", "nvDash", "nVdash",
    "nVDash", "nwarrow"]

  /// Puts back the backslashes a text block took: in blocks \n, \t and \r are a line break, a
  /// tab and a return, so \nabla, \times and \rho would lose their first letters.
  static func restoreEscapes(_ s: String) -> String {
    let u = Array(s.unicodeScalars)
    var out = String.UnicodeScalarView()
    var i = 0
    func isLetter(_ k: Int) -> Bool {
      return k < u.count && CharacterSet.letters.contains(u[k])
    }
    while i < u.count {
      let c = u[i]
      if (c == "\t" || c == "\r") && isLetter(i + 1) {
        out.append("\\")
        out.append(c == "\t" ? "t" : "r")
      } else if c == "\n" && isLetter(i + 1) {
        var j = i + 1
        while isLetter(j) { j += 1 }
        var w = "n"
        w.unicodeScalars.append(contentsOf: u[(i + 1)..<j])
        if nCommands.contains(w) {
          out.append("\\")
          out.append("n")
        } else {
          out.append(c)
        }
      } else {
        out.append(c)
      }
      i += 1
    }
    return String(out)
  }

  /// True for LaTeX written with no $, \( or \[ around it, like a formula pasted alone.
  static func isBareLatex(_ t: String) -> Bool {
    if t.contains("$") || t.contains("\\(") { return false }
    let u = Array(t.unicodeScalars)
    for k in 0..<u.count where u[k] == "\\" && k + 1 < u.count && u[k + 1] == "[" {
      if k == 0 || u[k - 1] != "\\" { return false }
    }
    return t.contains("\\") || t.contains("^") || t.contains("_")
  }

  /// Text with math, as on Android: a $$...$$ block may run over several lines, and bare LaTeX
  /// is one math block.
  static func body(_ text: String) -> String {
    let all = restoreEscapes(text).trimmingCharacters(in: .whitespacesAndNewlines)
    if all.isEmpty { return "" }
    if isBareLatex(all) { return "<div>$$" + escape(all) + "$$</div>" }
    var b = ""
    var open = ""
    for line in all.components(separatedBy: "\n") {
      let t = line.trimmingCharacters(in: .whitespacesAndNewlines)
      if !open.isEmpty {
        open += "\n" + t
      } else if t.isEmpty {
        continue
      } else {
        open = t
      }
      if (open.components(separatedBy: "$$").count - 1) % 2 == 0 {
        b += "<p>" + escape(open) + "</p>"
        open = ""
      }
    }
    if !open.isEmpty { b += "<p>" + escape(open) + "</p>" }
    return b
  }

  fileprivate func page(_ body: String) -> String {
    let c = LatexViewer.cdn
    return "<!DOCTYPE html><html><head><meta charset='UTF-8'>"
      + "<meta name='viewport' content='width=device-width, initial-scale=1.0'>"
      + "<link rel='stylesheet' href='\(c)katex.min.css'><script src='\(c)katex.min.js'></script>"
      + "<script src='\(c)contrib/auto-render.min.js'></script><style>html,body{margin:0;background:"
      + LatexViewer.css(_backgroundColor) + "}body{font-family:-apple-system,sans-serif;font-size:"
      + "\(_fontSize)px;line-height:1.6;color:" + LatexViewer.css(_textColor) + ";padding:8px 12px;"
      + "text-align:" + _textAlignment.lowercased() + ";"
      + (_copyEnabled ? "" : "-webkit-user-select:none;") + "}p{margin:6px 0}"
      + ".katex-display{overflow-x:auto;overflow-y:hidden}</style></head><body>" + body
      + "<script>(function(){var bad=0;function go(){if(!window.renderMathInElement){setTimeout(go,50);return;}"
      + "renderMathInElement(document.body,{throwOnError:false,delimiters:[{left:'$$',right:'$$',display:true},"
      + "{left:'\\\\[',right:'\\\\]',display:true},{left:'$',right:'$',display:false},"
      + "{left:'\\\\(',right:'\\\\)',display:false}],errorCallback:function(m){bad++;"
      + "window.webkit.messageHandlers.capforgeLatex.postMessage({error:String(m)});}});"
      + "window.webkit.messageHandlers.capforgeLatex.postMessage({done:bad});}go();})();</script>"
      + "</body></html>"
  }

  fileprivate func render() {
    let body = LatexViewer.body(_latex)
    _html = page(body)
    _view.scrollView.isScrollEnabled = _scrollable
    _view.loadHTMLString(_html, baseURL: nil)
  }

  @objc open var Latex: String {
    get { return _latex }
    set(v) { _latex = v; render() }
  }

  @objc open var FontSize: Float {
    get { return _fontSize }
    set(v) { _fontSize = v > 0 ? v : 16; render() }
  }

  @objc open var TextColor: Int32 {
    get { return _textColor }
    set(v) { _textColor = v; render() }
  }

  @objc open var BackgroundColor: Int32 {
    get { return _backgroundColor }
    set(v) { _backgroundColor = v; render() }
  }

  @objc open var TextAlignment: String {
    get { return _textAlignment }
    set(v) {
      if ["Left", "Center", "Right", "Justify"].contains(v) {
        _textAlignment = v
        render()
      }
    }
  }

  @objc open var Scrollable: Bool {
    get { return _scrollable }
    set(v) { _scrollable = v; render() }
  }

  @objc open var CopyEnabled: Bool {
    get { return _copyEnabled }
    set(v) { _copyEnabled = v; render() }
  }

  @objc open var Html: String {
    return _html
  }

  @objc open func ShowHtml(_ page: String) {
    _html = page
    _view.loadHTMLString(page, baseURL: nil)
  }

  @objc open func SetLoggingEnabled(_ enabled: Bool) {}

  fileprivate func display(_ expr: String) -> String {
    var e = LatexViewer.restoreEscapes(expr).trimmingCharacters(in: .whitespaces)
    for d in ["$$$", "$$", "$"] where e.hasPrefix(d) && e.hasSuffix(d) && e.count >= 2 * d.count {
      e = String(e.dropFirst(d.count).dropLast(d.count)).trimmingCharacters(in: .whitespaces)
      break
    }
    return e.isEmpty ? "" : "$$" + LatexViewer.escape(e) + "$$"
  }

  @objc open func GenerateLatexHtml(_ jsonInput: String, _ fontSize: Float) {
    Progress(0)
    guard let data = jsonInput.data(using: .utf8),
          let json = (try? JSONSerialization.jsonObject(with: data)) as? [String: Any] else {
      Progress(100)
      OnError("Error generating HTML: the JSON is not valid.")
      return
    }
    var b = ""
    if let params = json["parameters"] as? [String: Any] {
      b += "<h3>Parameters</h3>"
      for (k, v) in params {
        b += "<div>" + display("\(k) = \(v)") + "</div>"
      }
    }
    if let q = json["question"] {
      b += "<h3>Question</h3><div>" + LatexViewer.escape("\(q)") + "</div>"
    }
    if let r = json["resume"] {
      b += "<div style='background:rgba(127,127,127,.12);padding:12px;border-radius:8px'>"
        + LatexViewer.escape("\(r)") + "</div>"
    }
    if let sol = json["solution"] as? [String: Any] {
      b += "<h3>Solution</h3>"
      for (k, v) in sol {
        b += "<h4>" + LatexViewer.escape(k.replacingOccurrences(of: "_", with: " ")) + "</h4>"
        if let step = v as? [String: Any] {
          if let d = step["description"] {
            b += "<div>" + LatexViewer.escape("\(d)") + "</div>"
          }
          for key in ["equation", "substitution", "calculation"] {
            if let x = step[key] {
              b += "<div>" + display("\(x)") + "</div>"
            }
          }
        } else {
          b += "<div>" + LatexViewer.escape("\(v)") + "</div>"
        }
      }
    }
    let old = _fontSize
    if fontSize > 0 { _fontSize = fontSize }
    let html = page(b)
    _fontSize = old
    Progress(100)
    HtmlGenerated(html)
  }

  @objc open func GenerateHtmlFromLatex(_ latexInput: String, _ fontSize: Float) {
    Progress(0)
    var b = ""
    let input = LatexViewer.restoreEscapes(latexInput)
    if LatexViewer.isBareLatex(input.trimmingCharacters(in: .whitespacesAndNewlines)) {
      b = LatexViewer.body(input)
    }
    for line in (b.isEmpty ? input : "").components(separatedBy: .newlines) {
      let t = line.trimmingCharacters(in: .whitespaces)
      if t.isEmpty { continue }
      b += t.hasPrefix("$") ? "<div>" + display(t) + "</div>" : "<p>" + LatexViewer.escape(t) + "</p>"
    }
    let old = _fontSize
    if fontSize > 0 { _fontSize = fontSize }
    let html = page(b)
    _fontSize = old
    Progress(100)
    HtmlGenerated(html)
  }

  @objc open func RenderHtmlContent(_ page: String, _ webViewer: WebViewer) {
    if let web = webViewer.view as? WKWebView {
      web.loadHTMLString(page, baseURL: nil)
    } else {
      OnError("Error in RenderHtmlContent: no web view.")
    }
  }

  @objc open func RenderHtmlInContainer(_ page: String, _ container: ViewComponent) {
    OnError("RenderHtmlInContainer works on Android only. Use a LatexViewer or a WebViewer.")
  }

  @objc open func ClearContainer(_ container: ViewComponent) {}

  @objc open func Rendered(_ errors: Int32) {
    EventDispatcher.dispatchEvent(of: self, called: "Rendered", arguments: errors as NSNumber)
  }

  @objc open func OnError(_ message: String) {
    EventDispatcher.dispatchEvent(of: self, called: "OnError", arguments: message as NSString)
  }

  @objc open func HtmlGenerated(_ html: String) {
    EventDispatcher.dispatchEvent(of: self, called: "HtmlGenerated", arguments: html as NSString)
  }

  @objc open func Progress(_ progress: Int32) {
    EventDispatcher.dispatchEvent(of: self, called: "Progress", arguments: progress as NSNumber)
  }
}

/// Keeps the web view from holding the component forever.
fileprivate class WeakLatexHandler: NSObject, WKScriptMessageHandler {
  weak var target: WKScriptMessageHandler?
  init(_ target: WKScriptMessageHandler) { self.target = target }
  func userContentController(_ c: WKUserContentController, didReceive m: WKScriptMessage) {
    target?.userContentController(c, didReceive: m)
  }
}
