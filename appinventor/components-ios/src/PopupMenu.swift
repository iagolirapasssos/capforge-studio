// -*- mode: swift; swift-mode:basic-offset: 2; -*-
// Copyright 2026 CapForge Studio
// Released under the Apache License, Version 2.0
// http://www.apache.org/licenses/LICENSE-2.0

import Foundation
import UIKit

/// A small menu that opens next to a component (an action sheet, a popover on the iPad).
@objc open class PopupMenu: NonvisibleComponent {
  fileprivate var _items = [String]()
  fileprivate var _title = ""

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

  @objc open func Show(_ component: ViewComponent) {
    if _items.isEmpty {
      return
    }
    let alert = UIAlertController(title: _title.isEmpty ? nil : _title, message: nil,
                                  preferredStyle: .actionSheet)
    for (offset, text) in _items.enumerated() {
      alert.addAction(UIAlertAction(title: text, style: .default) { [weak self] _ in
        self?.ItemSelected(Int32(offset + 1), text)
      })
    }
    alert.addAction(UIAlertAction(title: NSLocalizedString("Cancel", comment: ""),
                                  style: .cancel) { [weak self] _ in
      self?.Dismissed()
    })
    MenuSupport.present(alert, from: _form, anchor: component.view)
  }

  @objc open func ItemSelected(_ index: Int32, _ item: String) {
    EventDispatcher.dispatchEvent(of: self, called: "ItemSelected",
                                  arguments: NSNumber(value: index), item as NSString)
  }

  @objc open func Dismissed() {
    EventDispatcher.dispatchEvent(of: self, called: "Dismissed")
  }
}
