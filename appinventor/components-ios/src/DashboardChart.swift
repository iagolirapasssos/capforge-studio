// -*- mode: swift; swift-mode:basic-offset: 2; -*-
// Copyright 2026 CapForge Studio
// Released under the Apache License, Version 2.0
// http://www.apache.org/licenses/LICENSE-2.0

import Foundation
import UIKit
import WebKit

/// A modern dashboard chart drawn offline in a web view. It mirrors the Android DashboardChart.
@objc open class DashboardChart: ViewComponent, AbstractMethodsForViewComponent {
  fileprivate class Relay: NSObject, WKScriptMessageHandler {
    weak var owner: DashboardChart?

    func userContentController(_ controller: WKUserContentController,
                               didReceive message: WKScriptMessage) {
      owner?.received(message.body)
    }
  }

  fileprivate let _relay = Relay()
  fileprivate var _view: WKWebView!
  fileprivate var _pageReady = false
  fileprivate var _pending = false

  fileprivate var _chartType = "Column"
  fileprivate var _title = ""
  fileprivate var _subtitle = ""
  fileprivate var _theme = "Light"
  fileprivate var _palette = "Modern"
  fileprivate var _showLegend = true
  fileprivate var _animated = true
  fileprivate var _decimals: Int32 = -1
  fileprivate var _prefix = ""
  fileprivate var _suffix = ""
  fileprivate var _minimum = ""
  fileprivate var _maximum = ""
  fileprivate var _centerLabel = "Total"
  fileprivate var _emptyText = ""

  fileprivate var _labels: [String] = []
  fileprivate var _seriesNames: [String] = []
  fileprivate var _seriesValues: [[Double]] = []
  fileprivate var _colors: [String] = []
  fileprivate var _kpi: [String: Any]? = nil

  @objc public override init(_ parent: ComponentContainer) {
    super.init(parent)
    super.setDelegate(self)
    let config = WKWebViewConfiguration()
    config.userContentController.add(_relay, name: "capforgeDash")
    _view = WKWebView(frame: .zero, configuration: config)
    _view.translatesAutoresizingMaskIntoConstraints = false
    _view.isOpaque = false
    _view.backgroundColor = .clear
    _view.scrollView.isScrollEnabled = false
    _relay.owner = self
    parent.add(self)
    Width = kLengthFillParent
    Height = 260
    _view.loadHTMLString(kDashboardHtml, baseURL: URL(string: "https://capforge.app/"))
  }

  deinit {
    _view?.configuration.userContentController.removeScriptMessageHandler(forName: "capforgeDash")
  }

  open override var view: UIView {
    return _view
  }

  // MARK: helpers

  fileprivate static func number(_ value: Any?) -> Double {
    if let n = value as? NSNumber {
      return n.doubleValue
    }
    guard let v = value else {
      return 0
    }
    let text = "\(v)".trimmingCharacters(in: .whitespacesAndNewlines)
      .replacingOccurrences(of: ",", with: ".")
    return Double(text) ?? 0
  }

  fileprivate static func numbers(_ list: YailList<AnyObject>) -> [Double] {
    var out: [Double] = []
    for v in list {
      out.append(number(v))
    }
    return out
  }

  fileprivate static func strings(_ list: YailList<AnyObject>) -> [String] {
    var out: [String] = []
    for v in list {
      out.append("\(v)")
    }
    return out
  }

  fileprivate func spec() -> [String: Any] {
    var o: [String: Any] = [
      "type": _chartType, "title": _title, "subtitle": _subtitle,
      "theme": _theme.lowercased(), "palette": _palette.lowercased(),
      "legend": _showLegend, "animate": _animated, "prefix": _prefix, "suffix": _suffix,
      "centerLabel": _centerLabel, "labels": _labels
    ]
    if _decimals >= 0 {
      o["decimals"] = Int(_decimals)
    }
    if !_minimum.trimmingCharacters(in: .whitespaces).isEmpty {
      o["min"] = DashboardChart.number(_minimum)
    }
    if !_maximum.trimmingCharacters(in: .whitespaces).isEmpty {
      o["max"] = DashboardChart.number(_maximum)
    }
    if !_emptyText.isEmpty {
      o["emptyText"] = _emptyText
    }
    var series: [[String: Any]] = []
    for (i, name) in _seriesNames.enumerated() {
      series.append(["name": name,
                     "values": _seriesValues[i].map { $0.isFinite ? $0 : 0 }])
    }
    o["series"] = series
    if !_colors.isEmpty {
      o["colors"] = _colors
    }
    if let kpi = _kpi {
      o["kpi"] = kpi
    }
    return o
  }

  fileprivate func renderNow() {
    _pending = false
    guard _pageReady,
          let data = try? JSONSerialization.data(withJSONObject: spec()),
          let json = String(data: data, encoding: .utf8) else {
      return
    }
    _view.evaluateJavaScript("try{cf.render(" + json + ")}catch(e){}", completionHandler: nil)
  }

  fileprivate func refresh() {
    if !_pending {
      _pending = true
      DispatchQueue.main.async { [weak self] in
        self?.renderNow()
      }
    }
  }

  fileprivate func received(_ body: Any) {
    var msg: [String: Any]? = body as? [String: Any]
    if msg == nil, let text = body as? String, let data = text.data(using: .utf8) {
      msg = (try? JSONSerialization.jsonObject(with: data)) as? [String: Any]
    }
    guard let m = msg, let event = m["event"] as? String else {
      return
    }
    if event == "ready" {
      _pageReady = true
      renderNow()
    } else if event == "click" {
      ItemClick("\(m["series"] ?? "")", "\(m["label"] ?? "")",
                DashboardChart.number(m["value"]), Int32(DashboardChart.number(m["index"])))
    }
  }

  // MARK: properties

  @objc open var ChartType: String {
    get { return _chartType }
    set(v) { _chartType = v.isEmpty ? "Column" : v; refresh() }
  }

  @objc open var Title: String {
    get { return _title }
    set(v) { _title = v; refresh() }
  }

  @objc open var Subtitle: String {
    get { return _subtitle }
    set(v) { _subtitle = v; refresh() }
  }

  @objc open var Theme: String {
    get { return _theme }
    set(v) { _theme = v.lowercased() == "dark" ? "Dark" : "Light"; refresh() }
  }

  @objc open var Palette: String {
    get { return _palette }
    set(v) { _palette = v.isEmpty ? "Modern" : v; refresh() }
  }

  @objc open var ShowLegend: Bool {
    get { return _showLegend }
    set(v) { _showLegend = v; refresh() }
  }

  @objc open var Animated: Bool {
    get { return _animated }
    set(v) { _animated = v; refresh() }
  }

  @objc open var Decimals: Int32 {
    get { return _decimals }
    set(v) { _decimals = v; refresh() }
  }

  @objc open var Prefix: String {
    get { return _prefix }
    set(v) { _prefix = v; refresh() }
  }

  @objc open var Suffix: String {
    get { return _suffix }
    set(v) { _suffix = v; refresh() }
  }

  @objc open var Minimum: String {
    get { return _minimum }
    set(v) { _minimum = v; refresh() }
  }

  @objc open var Maximum: String {
    get { return _maximum }
    set(v) { _maximum = v; refresh() }
  }

  @objc open var CenterLabel: String {
    get { return _centerLabel }
    set(v) { _centerLabel = v; refresh() }
  }

  @objc open var EmptyText: String {
    get { return _emptyText }
    set(v) { _emptyText = v; refresh() }
  }

  @objc open var Labels: [String] {
    return _labels
  }

  @objc open var SeriesNames: [String] {
    return _seriesNames
  }

  // MARK: methods

  @objc open func SetData(_ labels: YailList<AnyObject>, _ values: YailList<AnyObject>) {
    _labels = DashboardChart.strings(labels)
    _seriesNames = [_title.isEmpty ? "Series 1" : _title]
    _seriesValues = [DashboardChart.numbers(values)]
    refresh()
  }

  @objc open func SetLabels(_ labels: YailList<AnyObject>) {
    _labels = DashboardChart.strings(labels)
    refresh()
  }

  @objc open func AddSeries(_ name: String, _ values: YailList<AnyObject>) {
    if let i = _seriesNames.firstIndex(of: name) {
      _seriesValues[i] = DashboardChart.numbers(values)
    } else {
      _seriesNames.append(name)
      _seriesValues.append(DashboardChart.numbers(values))
    }
    refresh()
  }

  @objc open func RemoveSeries(_ name: String) {
    if let i = _seriesNames.firstIndex(of: name) {
      _seriesNames.remove(at: i)
      _seriesValues.remove(at: i)
      refresh()
    }
  }

  @objc open func AddPoint(_ label: String, _ values: YailList<AnyObject>) {
    _labels.append(label)
    let v = DashboardChart.numbers(values)
    while _seriesNames.count < v.count {
      _seriesNames.append("Series \(_seriesNames.count + 1)")
      _seriesValues.append([Double](repeating: 0, count: _labels.count - 1))
    }
    for s in 0..<_seriesValues.count {
      _seriesValues[s].append(s < v.count ? v[s] : 0)
    }
    refresh()
  }

  @objc open func KeepLast(_ count: Int32) {
    let keep = max(0, Int(count))
    while _labels.count > keep {
      _labels.removeFirst()
      for s in 0..<_seriesValues.count where !_seriesValues[s].isEmpty {
        _seriesValues[s].removeFirst()
      }
    }
    refresh()
  }

  @objc open func SetDataFromDictionary(_ data: YailDictionary) {
    var labels: [String] = []
    var values: [Double] = []
    for (key, value) in data {
      labels.append("\(key)")
      values.append(DashboardChart.number(value))
    }
    _labels = labels
    _seriesNames = [_title.isEmpty ? "Series 1" : _title]
    _seriesValues = [values]
    refresh()
  }

  @objc open func LoadCSV(_ csv: String) {
    do {
      let table = try CsvUtil.fromCsvTable(csv)
      var rows: [[String]] = []
      for row in table {
        var cells: [String] = []
        for cell in (row as AnyObject as? NSArray) ?? [] {
          cells.append("\(cell)")
        }
        rows.append(cells)
      }
      guard let head = rows.first else {
        return
      }
      _labels = []
      _seriesNames = Array(head.dropFirst())
      _seriesValues = _seriesNames.map { _ in [Double]() }
      for row in rows.dropFirst() where !row.isEmpty {
        _labels.append(row[0])
        for c in 1..<max(head.count, 1) {
          _seriesValues[c - 1].append(c < row.count ? DashboardChart.number(row[c]) : 0)
        }
      }
      refresh()
    } catch {
      ErrorOccurred("The CSV could not be read: \(error)")
    }
  }

  @objc open func SetKPI(_ value: Double, _ label: String, _ change: Double) {
    var k: [String: Any] = ["value": value, "label": label]
    if change != 0 {
      k["change"] = change
    }
    _kpi = k
    refresh()
  }

  @objc open func SetColors(_ colorList: YailList<AnyObject>) {
    _colors = []
    for v in colorList {
      let argb = Int64(DashboardChart.number(v))
      let a = Double((argb >> 24) & 0xFF) / 255.0
      _colors.append(String(format: "rgba(%d,%d,%d,%.3f)", Int((argb >> 16) & 0xFF),
                            Int((argb >> 8) & 0xFF), Int(argb & 0xFF), a))
    }
    refresh()
  }

  @objc open func ClearData() {
    _labels = []
    _seriesNames = []
    _seriesValues = []
    _kpi = nil
    refresh()
  }

  // MARK: events

  @objc open func ItemClick(_ series: String, _ label: String, _ value: Double, _ index: Int32) {
    EventDispatcher.dispatchEvent(of: self, called: "ItemClick",
                                  arguments: series as NSString, label as NSString,
                                  value as AnyObject, index as AnyObject)
  }

  @objc open func ErrorOccurred(_ message: String) {
    EventDispatcher.dispatchEvent(of: self, called: "ErrorOccurred", arguments: message as NSString)
  }
}
