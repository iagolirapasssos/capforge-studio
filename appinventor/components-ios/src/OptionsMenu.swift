// -*- mode: swift; swift-mode:basic-offset: 2; -*-
// Copyright 2026 CapForge Studio
// Released under the Apache License, Version 2.0
// http://www.apache.org/licenses/LICENSE-2.0

import Foundation
import UIKit

/// Adds items to the screen's title bar: action buttons and a menu button at the top right.
@objc open class OptionsMenu: NonvisibleComponent {
  fileprivate var _items = [String]()
  fileprivate var _actionCount: Int32 = 0
  fileprivate var _visible = true
  fileprivate var _buttons = [UIBarButtonItem]()

  @objc public override init(_ container: ComponentContainer) {
    super.init(container)
    DispatchQueue.main.async { [weak self] in
      self?.refresh()
    }
  }

  private func refresh() {
    guard let form = _form else {
      return
    }
    var others = form.navigationItem.rightBarButtonItems ?? []
    others.removeAll { item in _buttons.contains { $0 === item } }
    _buttons = []
    if _visible && !_items.isEmpty {
      let count = max(0, min(Int(_actionCount), _items.count))
      var menuActions = [UIAction]()
      for (offset, text) in _items.enumerated() {
        let index = offset + 1
        let action = UIAction(title: text) { [weak self] _ in
          self?.ItemSelected(Int32(index), text)
        }
        if offset < count {
          _buttons.append(UIBarButtonItem(title: text, image: nil, primaryAction: action,
                                          menu: nil))
        } else {
          menuActions.append(action)
        }
      }
      if !menuActions.isEmpty {
        let more = UIBarButtonItem(image: UIImage(systemName: "ellipsis.circle"),
                                   menu: UIMenu(title: "", children: menuActions))
        _buttons.insert(more, at: 0)
      }
    }
    form.navigationItem.rightBarButtonItems = _buttons + others
  }

  @objc open var ItemsFromString: String {
    get {
      return _items.joined(separator: ", ")
    }
    set(text) {
      _items = MenuSupport.items(from: text)
      refresh()
    }
  }

  @objc open var Items: [AnyObject] {
    get {
      return _items as [AnyObject]
    }
    set(list) {
      _items = MenuSupport.items(from: list)
      refresh()
    }
  }

  @objc open var ActionCount: Int32 {
    get {
      return _actionCount
    }
    set(count) {
      _actionCount = max(0, count)
      refresh()
    }
  }

  @objc open var Visible: Bool {
    get {
      return _visible
    }
    set(show) {
      _visible = show
      refresh()
    }
  }

  @objc open func AddItem(_ item: String) {
    let text = item.trimmingCharacters(in: .whitespacesAndNewlines)
    if !text.isEmpty {
      _items.append(text)
      refresh()
    }
  }

  @objc open func RemoveItem(_ item: String) {
    if let i = _items.firstIndex(of: item) {
      _items.remove(at: i)
      refresh()
    }
  }

  @objc open func Clear() {
    _items.removeAll()
    refresh()
  }

  @objc open func ItemSelected(_ index: Int32, _ item: String) {
    EventDispatcher.dispatchEvent(of: self, called: "ItemSelected",
                                  arguments: NSNumber(value: index), item as NSString)
  }
}
