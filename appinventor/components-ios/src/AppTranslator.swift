// -*- mode: swift; swift-mode:basic-offset: 2; -*-
// Copyright 2026 CapForge Studio
// Released under the Apache License, Version 2.0

import Foundation

/// Translates the texts of the app's components (Text, Hint, Title, Message and list items)
/// while the app runs. Mirrors the Android component.
open class AppTranslator: NonvisibleComponent {
  private static let textProperties = ["Text", "Hint", "Message"]
  private static let listProperty = "ElementsFromString"

  private var _tables = [String: [String: String]]()
  private var _originals = NSMapTable<AnyObject, NSMutableDictionary>.weakToStrongObjects()
  private var _defaultLanguage = "pt"
  private var _language = "pt"
  private var _file = ""
  private var _followDevice = true

  @objc public override init(_ parent: ComponentContainer) {
    super.init(parent)
    DispatchQueue.main.async { [weak self] in
      guard let self = self, self._followDevice else { return }
      let device = self.DeviceLanguage
      if self.hasLanguage(device) && device != self._language {
        self.SetLanguage(device)
      }
    }
  }

  private static func norm(_ lang: String) -> String {
    return lang.trimmingCharacters(in: .whitespacesAndNewlines)
      .replacingOccurrences(of: "_", with: "-").lowercased()
  }

  private func table(_ lang: String) -> [String: String]? {
    let l = AppTranslator.norm(lang)
    if let t = _tables[l] { return t }
    if let dash = l.firstIndex(of: "-") { return _tables[String(l[..<dash])] }
    return nil
  }

  private func hasLanguage(_ lang: String) -> Bool {
    let l = AppTranslator.norm(lang)
    return l == _defaultLanguage || table(l) != nil
  }

  private func translate(_ text: String, _ t: [String: String]?) -> String {
    guard let t = t else { return text }
    return t[text] ?? t[text.trimmingCharacters(in: .whitespaces)] ?? text
  }

  private func saved(_ c: AnyObject) -> NSMutableDictionary {
    if let d = _originals.object(forKey: c) { return d }
    let d = NSMutableDictionary()
    _originals.setObject(d, forKey: c)
    return d
  }

  private func translateComponent(_ c: AnyObject, _ t: [String: String]?) {
    guard let obj = c as? NSObject else { return }
    let store = saved(c)
    for name in AppTranslator.textProperties + [AppTranslator.listProperty] {
      let setter = NSSelectorFromString("set\(name):")
      guard obj.responds(to: NSSelectorFromString(name)), obj.responds(to: setter) else { continue }
      if store[name] == nil {
        guard let current = obj.value(forKey: name) as? String else { continue }
        store[name] = current
      }
      guard let original = store[name] as? String else { continue }
      var value = translate(original, t)
      if name == AppTranslator.listProperty && !original.isEmpty {
        value = original.components(separatedBy: ",")
          .map { translate($0.trimmingCharacters(in: .whitespaces), t) }
          .joined(separator: ",")
      }
      obj.setValue(value, forKey: name)
    }
  }

  private func children(_ c: AnyObject) -> [Component] {
    if let f = c as? Form { return f.getChildren() }
    if let a = c as? HVArrangement { return a.getChildren() }
    if let a = c as? TableArrangement { return a.getChildren() }
    if let a = c as? AbsoluteArrangement { return a.getChildren() }
    return []
  }

  private func walk(_ c: AnyObject, _ t: [String: String]?) {
    if c !== self && !(c is Form) {
      translateComponent(c, t)
    }
    for child in children(c) {
      walk(child, t)
    }
  }

  private func addTable(_ lang: String, _ entries: [String: String]) {
    let l = AppTranslator.norm(lang)
    var t = _tables[l] ?? [:]
    for (k, v) in entries { t[k] = v }
    _tables[l] = t
  }

  private func loadJson(_ data: Data) throws {
    guard let root = try JSONSerialization.jsonObject(with: data) as? [String: Any] else {
      throw NSError(domain: "AppTranslator", code: 1,
                    userInfo: [NSLocalizedDescriptionKey: "the top level is not an object"])
    }
    for (lang, value) in root {
      guard let entries = value as? [String: Any] else { continue }
      var map = [String: String]()
      for (k, v) in entries { map[k] = "\(v)" }
      addTable(lang, map)
    }
  }

  // MARK: Properties

  @objc open var DefaultLanguage: String {
    get { return _defaultLanguage }
    set {
      let same = _language == _defaultLanguage
      let l = AppTranslator.norm(newValue)
      _defaultLanguage = l.isEmpty ? "pt" : l
      if same { _language = _defaultLanguage }
    }
  }

  @objc open var TranslationsFile: String {
    get { return _file }
    set {
      _file = newValue
      if newValue.isEmpty { return }
      guard let data = AssetManager.shared.dataFromPath(path: newValue) else {
        ErrorOccurred("Could not read the translations file.")
        return
      }
      do {
        try loadJson(data)
      } catch {
        ErrorOccurred("Could not read the translations file: \(error.localizedDescription)")
      }
    }
  }

  @objc open var FollowDeviceLanguage: Bool {
    get { return _followDevice }
    set { _followDevice = newValue }
  }

  @objc open var Language: String {
    return _language
  }

  @objc open var DeviceLanguage: String {
    return AppTranslator.norm(Locale.preferredLanguages.first ?? Locale.current.identifier)
  }

  @objc open var Languages: [String] {
    var all = [_defaultLanguage]
    for l in _tables.keys.sorted() where l != _defaultLanguage { all.append(l) }
    return all
  }

  // MARK: Methods

  @objc open func SetLanguage(_ lang: String) {
    let l = AppTranslator.norm(lang)
    let t: [String: String]? = l == _defaultLanguage ? nil : table(l)
    if t == nil && l != _defaultLanguage {
      ErrorOccurred("There are no translations for \(lang).")
      return
    }
    _language = l
    if let form = _form {
      walk(form, t)
      let store = saved(form)
      if store["Title"] == nil, let title = form.title { store["Title"] = title }
      if let original = store["Title"] as? String {
        form.title = translate(original, t)
      }
    }
    LanguageChanged(l)
  }

  @objc open func TranslateComponent(_ component: AnyObject) {
    let t: [String: String]? = _language == _defaultLanguage ? nil : table(_language)
    walk(component, t)
  }

  @objc open func Translate(_ text: String) -> String {
    return _language == _defaultLanguage ? text : translate(text, table(_language))
  }

  @objc open func AddTranslation(_ lang: String, _ original: String, _ translated: String) {
    addTable(lang, [original: translated])
  }

  @objc open func AddTranslations(_ lang: String, _ translations: YailDictionary) {
    var map = [String: String]()
    for (k, v) in translations { map["\(k)"] = "\(v)" }
    addTable(lang, map)
  }

  @objc open func LoadTranslations(_ json: String) {
    do {
      try loadJson(json.data(using: .utf8) ?? Data())
    } catch {
      ErrorOccurred("The translations are not valid JSON: \(error.localizedDescription)")
    }
  }

  // MARK: Events

  @objc open func LanguageChanged(_ language: String) {
    EventDispatcher.dispatchEvent(of: self, called: "LanguageChanged",
                                  arguments: language as AnyObject)
  }

  @objc open func ErrorOccurred(_ message: String) {
    EventDispatcher.dispatchEvent(of: self, called: "ErrorOccurred",
                                  arguments: message as AnyObject)
  }
}
