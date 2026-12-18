// -*- mode: swift; swift-mode:basic-offset: 2; -*-
// Copyright 2026 CapForge Studio
// Released under the Apache License, Version 2.0
// http://www.apache.org/licenses/LICENSE-2.0
//
// Based on DynamicComponents by Francisco Iago Lira Passos.

import Foundation
import UIKit

/// Creates visible components while the app runs, the iOS side of DynamicComponents.
/// Components are made by class name (Button, Label, ...) inside an arrangement or the
/// screen, and their properties are set from a dictionary with the same values the
/// Designer uses: colors as "#RRGGBB", sizes as "fill", "auto", "50%" or pixels.
@objc open class DynamicComponents: NonvisibleComponent {
  private var _byId: [String: ViewComponent] = [:]
  private var _order: [String] = []

  @objc public override init(_ container: ComponentContainer) {
    super.init(container)
  }

  // MARK: Properties

  @objc open var Ids: YailList<AnyObject> {
    return YailList<AnyObject>(array: _order as [AnyObject])
  }

  @objc open var Count: Int32 {
    return Int32(_order.count)
  }

  // MARK: Events

  fileprivate var _includeComponents = ""

  /// Types to add to the app for Create. Every component is already in the iOS app.
  @objc open var IncludeComponents: String {
    get { return _includeComponents }
    set(v) { _includeComponents = v }
  }

  @objc open func Created(_ id: String, _ component: AnyObject, _ type: String) {
    EventDispatcher.dispatchEvent(of: self, called: "Created",
                                  arguments: id as NSString, component, type as NSString)
  }

  @objc open func Removed(_ id: String) {
    EventDispatcher.dispatchEvent(of: self, called: "Removed", arguments: id as NSString)
  }

  @objc open func ErrorOccurred(_ function: String, _ message: String) {
    EventDispatcher.dispatchEvent(of: self, called: "ErrorOccurred",
                                  arguments: function as NSString, message as NSString)
  }

  // MARK: Methods

  @objc open func Create(_ inContainer: AnyObject, _ type: String, _ id: String,
                         _ properties: YailDictionary) -> AnyObject {
    guard let container = inContainer as? ComponentContainer else {
      ErrorOccurred("Create", "The first argument must be an arrangement or the screen")
      return "" as NSString
    }
    let name = type.components(separatedBy: ".").last ?? type
    var newId = id.trimmingCharacters(in: .whitespaces)
    if newId.isEmpty {
      newId = "\(name)_\(_order.count + 1)"
    }
    if _byId[newId] != nil {
      ErrorOccurred("Create", "The id \(newId) is already in use")
      return "" as NSString
    }
    guard let made = DynamicComponents.make(name, in: container) else {
      ErrorOccurred("Create", "\(name) is not a visible component that can be created")
      return "" as NSString
    }
    _byId[newId] = made
    _order.append(newId)
    apply(properties, to: made, from: "Create")
    Created(newId, made, name)
    return made
  }

  @objc open func Copy(_ component: AnyObject, _ inContainer: AnyObject, _ id: String,
                       _ changes: YailDictionary) -> AnyObject {
    guard let source = component as? ViewComponent else {
      ErrorOccurred("Copy", "The first argument must be a visible component")
      return "" as NSString
    }
    let typeName = NSStringFromClass(type(of: source)).components(separatedBy: ".").last ?? ""
    let made = Create(inContainer, typeName, id, YailDictionary())
    guard let copy = made as? ViewComponent else {
      return made
    }
    for key in DynamicComponents.settableKeys(of: type(of: source)) {
      if let value = source.value(forKey: key) {
        copy.setValue(value, forKey: key)
      }
    }
    apply(changes, to: copy, from: "Copy")
    return copy
  }

  @objc open func PropertiesOf(_ type: String) -> YailDictionary {
    let result = YailDictionary()
    result["Width" as NSString] = "auto" as NSString
    result["Height" as NSString] = "auto" as NSString
    result["Visible" as NSString] = NSNumber(value: true)
    let name = type.components(separatedBy: ".").last ?? type
    if let cls = NSClassFromString("AIComponentKit.\(name)") {
      for key in DynamicComponents.settableKeys(of: cls) where key == "Text" {
        result[key as NSString] = "" as NSString
      }
    }
    return result
  }

  @objc open func SetProperties(_ component: AnyObject, _ properties: YailDictionary) {
    guard let target = component as? NSObject else {
      ErrorOccurred("SetProperties", "Not a component")
      return
    }
    apply(properties, to: target, from: "SetProperties")
  }

  @objc open func SetProperty(_ component: AnyObject, _ name: String, _ value: AnyObject) {
    guard let target = component as? NSObject else {
      ErrorOccurred("SetProperty", "Not a component")
      return
    }
    set(name, value, on: target, from: "SetProperty")
  }

  @objc open func GetProperty(_ component: AnyObject, _ name: String) -> AnyObject {
    guard let target = component as? NSObject,
          target.responds(to: NSSelectorFromString(name)) else {
      ErrorOccurred("GetProperty", "\(name) is not a property of this component")
      return "" as NSString
    }
    return (target.value(forKey: name) as AnyObject?) ?? ("" as NSString)
  }

  @objc open func CallMethod(_ component: AnyObject, _ method: String, _ arguments: YailList<AnyObject>) -> AnyObject {
    guard let target = component as? NSObject else {
      ErrorOccurred("CallMethod", "Not a component")
      return "" as NSString
    }
    if arguments.count == 0 && target.responds(to: NSSelectorFromString(method)) {
      return (target.perform(NSSelectorFromString(method))?.takeUnretainedValue()) ?? ("" as NSString)
    }
    // With arguments, the blocks runtime makes the call, so the arguments are converted to the
    // method's types the same way as in the any component blocks.
    let name = method.filter { $0.isLetter || $0.isNumber || $0 == "_" }
    guard !name.isEmpty else {
      ErrorOccurred("CallMethod", "\(method) is not a method of this component")
      return "" as NSString
    }
    let interpreter = SCMInterpreter.shared
    _callResult = "" as NSString
    interpreter.setValue(self, forSymbol: "dyncomp$self")
    interpreter.setValue(target, forSymbol: "dyncomp$target")
    interpreter.setValue(arguments, forSymbol: "dyncomp$args")
    interpreter.evalForm("(yail:invoke dyncomp$self 'DynamicCallResult (sanitize-component-data "
        + "(apply yail:invoke `(,dyncomp$target \(name) ,@(yail-list-contents dyncomp$args)))))")
    if let error = interpreter.exception {
      interpreter.clearException()
      ErrorOccurred("CallMethod", "\(method): \(error.reason ?? error.name.rawValue)")
      return "" as NSString
    }
    return _callResult
  }

  fileprivate var _callResult: AnyObject = "" as NSString

  /// Receives the value of a CallMethod from the blocks runtime. It is not a block.
  @objc open func DynamicCallResult(_ value: AnyObject?) {
    _callResult = value ?? ("" as NSString)
  }

  @objc open func GetComponent(_ id: String) -> AnyObject {
    return _byId[id] ?? ("" as NSString)
  }

  @objc open func GetId(_ component: AnyObject) -> String {
    for (id, made) in _byId where made === component {
      return id
    }
    return ""
  }

  @objc open func Exists(_ id: String) -> Bool {
    return _byId[id] != nil
  }

  @objc open func TypeOf(_ component: AnyObject) -> String {
    guard let target = component as? NSObject else {
      return ""
    }
    return NSStringFromClass(type(of: target)).components(separatedBy: ".").last ?? ""
  }

  @objc open func IdsIn(_ inContainer: AnyObject) -> YailList<AnyObject> {
    let ids = _order.filter { id in
      guard let made = _byId[id], let parent = made._container else {
        return false
      }
      return (parent as AnyObject) === inContainer
    }
    return YailList<AnyObject>(array: ids as [AnyObject])
  }

  @objc open func Move(_ component: AnyObject, _ inContainer: AnyObject) {
    guard let made = component as? ViewComponent, let container = inContainer as? ComponentContainer else {
      ErrorOccurred("Move", "Move needs a visible component and an arrangement")
      return
    }
    if let parent = made._container, (parent as AnyObject) === (container as AnyObject) {
      return
    }
    // Containers that can give a child back move the same component.
    if let parent = made._container, parent.removeChild != nil {
      parent.removeChild?(made)
      made._container = container
      container.add(made)
      if !made.Visible {
        container.setVisible(component: made, to: false)
      }
      made.onAttach()
      return
    }
    // Otherwise the old one is hidden and the component is made again with the same properties.
    let id = GetId(made)
    let typeName = TypeOf(made)
    guard let copy = DynamicComponents.make(typeName, in: container) else {
      ErrorOccurred("Move", "\(typeName) cannot be moved")
      return
    }
    for key in DynamicComponents.settableKeys(of: type(of: made)) {
      if let value = made.value(forKey: key) {
        copy.setValue(value, forKey: key)
      }
    }
    made.Visible = false
    if !id.isEmpty {
      _byId[id] = copy
    }
  }

  /// Takes the component out of its arrangement, or hides it where the arrangement can't.
  private func release(_ made: ViewComponent) {
    if let parent = made._container, parent.removeChild != nil {
      parent.removeChild?(made)
    } else {
      made.Visible = false
    }
  }

  @objc open func Remove(_ id: String) {
    guard let made = _byId[id] else {
      return
    }
    release(made)
    _byId.removeValue(forKey: id)
    _order.removeAll { $0 == id }
    Removed(id)
  }

  @objc open func RemoveComponent(_ component: AnyObject) {
    let id = GetId(component)
    if !id.isEmpty {
      Remove(id)
    } else if let made = component as? ViewComponent {
      release(made)
    }
  }

  @objc open func RemoveAll() {
    for id in _order {
      Remove(id)
    }
  }

  // MARK: Helpers

  /// Makes the component through the Objective-C runtime, the way the blocks
  /// interpreter does, so every visible component of AIComponentKit works.
  private static func make(_ name: String, in container: ComponentContainer) -> ViewComponent? {
    guard let cls = NSClassFromString("AIComponentKit.\(name)") ?? NSClassFromString(name),
          cls is ViewComponent.Type,
          let meta = cls as? NSObject.Type else {
      return nil
    }
    let initSel = NSSelectorFromString("init:")
    guard meta.instancesRespond(to: initSel) else {
      return nil
    }
    guard let allocated = (cls as AnyObject).perform(NSSelectorFromString("alloc"))?
            .takeUnretainedValue() as? NSObject else {
      return nil
    }
    let made = allocated.perform(initSel, with: container)?.takeRetainedValue()
    return made as? ViewComponent
  }

  private static func settableKeys(of cls: AnyClass) -> [String] {
    var keys: [String] = []
    var current: AnyClass? = cls
    while let c = current, c != NSObject.self {
      var count: UInt32 = 0
      if let list = class_copyPropertyList(c, &count) {
        for i in 0..<Int(count) {
          let key = String(cString: property_getName(list[i]))
          let attrs = property_getAttributes(list[i]).map { String(cString: $0) } ?? ""
          if let first = key.first, first.isUppercase, !attrs.contains(",R"),
             !keys.contains(key), key != "Width", key != "Height" {
            keys.append(key)
          }
        }
        free(list)
      }
      current = class_getSuperclass(c)
    }
    return keys + ["Width", "Height"]
  }

  private func apply(_ properties: YailDictionary, to target: NSObject, from function: String) {
    for case let (key as String, value) in properties {
      set(key, value as AnyObject, on: target, from: function)
    }
  }

  private func set(_ name: String, _ value: AnyObject, on target: NSObject, from function: String) {
    let setter = NSSelectorFromString("set\(name):")
    guard target.responds(to: setter) else {
      ErrorOccurred(function, "\(name) is not a property of \(TypeOf(target))")
      return
    }
    var attrs = ""
    var cls: AnyClass? = type(of: target)
    while let c = cls, attrs.isEmpty {
      if let prop = class_getProperty(c, name), let a = property_getAttributes(prop) {
        attrs = String(cString: a)
      }
      cls = class_getSuperclass(c)
    }
    let code = attrs.dropFirst().first ?? "@"
    let text = (value as? String) ?? (value as? NSNumber)?.stringValue ?? ""
    switch code {
    case "i", "s", "l", "q", "I", "S", "L", "Q":
      if name.hasSuffix("Color") || name == "Color" {
        guard let color = DynamicComponents.color(value) else {
          ErrorOccurred(function, "\(name) needs a color like #FF0000")
          return
        }
        target.setValue(NSNumber(value: color), forKey: name)
      } else if name == "Width" || name == "Height" {
        target.setValue(NSNumber(value: DynamicComponents.length(text)), forKey: name)
      } else {
        target.setValue(NSNumber(value: Int32(Double(text) ?? 0)), forKey: name)
      }
    case "f", "d":
      target.setValue(NSNumber(value: Double(text) ?? 0), forKey: name)
    case "B", "c":
      let flag = (value as? Bool) ?? ["true", "1", "yes"].contains(text.lowercased())
      target.setValue(NSNumber(value: flag), forKey: name)
    default:
      if attrs.contains("NSString") {
        target.setValue(text as NSString, forKey: name)
      } else {
        target.setValue(value, forKey: name)
      }
    }
  }

  private static func color(_ value: AnyObject) -> Int32? {
    if let number = value as? NSNumber {
      return number.int32Value
    }
    guard var text = (value as? String)?.trimmingCharacters(in: .whitespaces).uppercased() else {
      return nil
    }
    if text.hasPrefix("#") {
      text.removeFirst()
    } else if text.hasPrefix("&H") {
      text.removeFirst(2)
    }
    if text.count == 3 {
      text = text.map { "\($0)\($0)" }.joined()
    }
    if text.count == 6 {
      text = "FF" + text
    }
    guard text.count == 8, let raw = UInt32(text, radix: 16) else {
      return nil
    }
    return Int32(bitPattern: raw)
  }

  private static func length(_ text: String) -> Int32 {
    let t = text.trimmingCharacters(in: .whitespaces).lowercased()
    if t == "fill" || t == "fill parent" || t == "fillparent" {
      return -2
    }
    if t.isEmpty || t == "auto" || t == "automatic" {
      return -1
    }
    if t.hasSuffix("%"), let p = Double(t.dropLast()) {
      return Int32(-1000 - Int(p))
    }
    let digits = t.hasSuffix("px") ? String(t.dropLast(2)) : t
    return Int32(Double(digits) ?? -1)
  }
}
