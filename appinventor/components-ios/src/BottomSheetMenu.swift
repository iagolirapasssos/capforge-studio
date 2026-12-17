// -*- mode: swift; swift-mode:basic-offset: 2; -*-
// Copyright 2026 CapForge Studio
// Released under the Apache License, Version 2.0
// http://www.apache.org/licenses/LICENSE-2.0

import Foundation
import UIKit

/// A menu that slides up from the bottom of the screen (an action sheet).
@objc open class BottomSheetMenu: NonvisibleComponent {
  fileprivate var _items = [String]()
  fileprivate var _title = ""
  fileprivate var _cancelText = "Cancel"
  fileprivate var _backgroundColor = Int32(bitPattern: Color.white.rawValue)
  fileprivate var _textColor = Int32(bitPattern: Color.black.rawValue)
  fileprivate var _fontSize: Float32 = 16
  fileprivate weak var _alert: UIAlertController?

  @objc public override init(_ container: ComponentContainer) {
    super.init(container)
  }

  @objc open var ItemsFromString: String {
    get {
      return _items.joined(separator: ", ")
    }
    set(text) {
      _items = MenuSupport.items(from: text)
    }
  }

  @objc open var Items: [AnyObject] {
    get {
      return _items as [AnyObject]
    }
    set(list) {
      _items = MenuSupport.items(from: list)
    }
  }

  @objc open var Title: String {
    get {
      return _title
    }
    set(text) {
      _title = text
    }
  }

  @objc open var CancelText: String {
    get {
      return _cancelText
    }
    set(text) {
      _cancelText = text
    }
  }

  /// Kept for the blocks; iOS draws its own action sheet.
  @objc open var BackgroundColor: Int32 {
    get {
      return _backgroundColor
    }
    set(argb) {
      _backgroundColor = argb
    }
  }

  /// The color of the items' texts.
  @objc open var TextColor: Int32 {
    get {
      return _textColor
    }
    set(argb) {
      _textColor = argb
    }
  }

  /// Kept for the blocks; iOS draws its own action sheet.
  @objc open var FontSize: Float32 {
    get {
      return _fontSize
    }
    set(size) {
      _fontSize = size > 0 ? size : 16
    }
  }

  @objc open func AddItem(_ item: String) {
    let text = item.trimmingCharacters(in: .whitespacesAndNewlines)
    if !text.isEmpty {
      _items.append(text)
    }
  }

  @objc open func RemoveItem(_ item: String) {
    if let i = _items.firstIndex(of: item) {
      _items.remove(at: i)
    }
  }

  @objc open func Clear() {
    _items.removeAll()
  }

  @objc open func Show() {
    Hide()
    let alert = UIAlertController(title: _title.isEmpty ? nil : _title, message: nil,
                                  preferredStyle: .actionSheet)
    for (offset, text) in _items.enumerated() {
      alert.addAction(UIAlertAction(title: text, style: .default) { [weak self] _ in
        self?.ItemSelected(Int32(offset + 1), text)
      })
    }
    let cancel = _cancelText.isEmpty ? NSLocalizedString("Cancel", comment: "") : _cancelText
    alert.addAction(UIAlertAction(title: cancel, style: .cancel) { [weak self] _ in
      self?.Canceled()
    })
    if _textColor != Int32(bitPattern: Color.black.rawValue) {
      alert.view.tintColor = argbToColor(_textColor)
    }
    _alert = alert
    MenuSupport.present(alert, from: _form, anchor: nil)
  }

  @objc open func Hide() {
    if let alert = _alert, alert.presentingViewController != nil {
      _alert = nil
      alert.dismiss(animated: true) { [weak self] in
        self?.Canceled()
      }
    }
  }

  @objc open func ItemSelected(_ index: Int32, _ item: String) {
    EventDispatcher.dispatchEvent(of: self, called: "ItemSelected",
                                  arguments: NSNumber(value: index), item as NSString)
  }

  @objc open func Canceled() {
    EventDispatcher.dispatchEvent(of: self, called: "Canceled")
  }
}
