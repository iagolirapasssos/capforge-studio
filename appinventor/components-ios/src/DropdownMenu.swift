// -*- mode: swift; swift-mode:basic-offset: 2; -*-
// Copyright 2026 CapForge Studio
// Released under the Apache License, Version 2.0
// http://www.apache.org/licenses/LICENSE-2.0

import Foundation
import UIKit

/// A button in the layout that opens a list of choices under it.
@objc open class DropdownMenu: ViewComponent, AbstractMethodsForViewComponent {
  fileprivate let _button = UIButton(type: .system)
  fileprivate var _items = [String]()
  fileprivate var _text = "Menu"
  fileprivate var _selection = ""
  fileprivate var _selectionIndex: Int32 = 0
  fileprivate var _showSelection = true
  fileprivate var _background: Int32 = Int32(bitPattern: 0xFFEEF2FF)
  fileprivate var _textColor: Int32 = Int32(bitPattern: 0xFF4F46E5)
  fileprivate var _fontSize: Float = 14
  fileprivate var _enabled = true

  @objc public override init(_ parent: ComponentContainer) {
    super.init(parent)
    super.setDelegate(self)
    _button.showsMenuAsPrimaryAction = true
    parent.add(self)
    render()
  }

  open override var view: UIView {
    return _button
  }

  fileprivate func render() {
    let label = _showSelection && !_selection.isEmpty ? _selection : _text
    var config = UIButton.Configuration.filled()
    config.title = label
    config.image = UIImage(systemName: "chevron.down")
    config.imagePlacement = .trailing
    config.imagePadding = 8
    config.preferredSymbolConfigurationForImage =
      UIImage.SymbolConfiguration(pointSize: CGFloat(_fontSize) - 2)
    config.baseBackgroundColor = argbToColor(_background)
    config.baseForegroundColor = argbToColor(_textColor)
    config.cornerStyle = .medium
    config.background.strokeColor = argbToColor(_textColor).withAlphaComponent(0.27)
    config.background.strokeWidth = 1
    config.contentInsets = NSDirectionalEdgeInsets(top: 10, leading: 14, bottom: 10, trailing: 14)
    let size = CGFloat(_fontSize)
    config.titleTextAttributesTransformer = UIConfigurationTextAttributesTransformer { attrs in
      var a = attrs
      a.font = UIFont.systemFont(ofSize: size, weight: .medium)
      return a
    }
    _button.configuration = config
    _button.isEnabled = _enabled
    _button.alpha = _enabled ? 1 : 0.5
    let actions = _items.enumerated().map { (offset, item) -> UIAction in
      UIAction(title: item, state: Int32(offset + 1) == _selectionIndex ? .on : .off) {
        [weak self] _ in
        guard let self = self else {
          return
        }
        self._selectionIndex = Int32(offset + 1)
        self._selection = item
        self.render()
        self.ItemSelected(Int32(offset + 1), item)
      }
    }
    _button.menu = UIMenu(title: "", children: actions)
  }

  @objc open func Open() {
    // iOS opens a button menu only from a tap, so this shows the choices as a sheet.
    if !_enabled || _items.isEmpty {
      return
    }
    let alert = UIAlertController(title: nil, message: nil, preferredStyle: .actionSheet)
    for (offset, item) in _items.enumerated() {
      alert.addAction(UIAlertAction(title: item, style: .default) { [weak self] _ in
        guard let self = self else {
          return
        }
        self._selectionIndex = Int32(offset + 1)
        self._selection = item
        self.render()
        self.ItemSelected(Int32(offset + 1), item)
      })
    }
    alert.addAction(UIAlertAction(title: NSLocalizedString("Cancel", comment: ""),
                                  style: .cancel))
    MenuSupport.present(alert, from: _container?.form, anchor: _button)
  }

  @objc open var Text: String {
    get {
      return _text
    }
    set(value) {
      _text = value
      render()
    }
  }

  @objc open var ItemsFromString: String {
    get {
      return _items.joined(separator: ", ")
    }
    set(text) {
      _items = MenuSupport.items(from: text)
      render()
    }
  }

  @objc open var Items: [AnyObject] {
    get {
      return _items as [AnyObject]
    }
    set(list) {
      _items = MenuSupport.items(from: list)
      render()
    }
  }

  @objc open var ShowSelection: Bool {
    get {
      return _showSelection
    }
    set(show) {
      _showSelection = show
      render()
    }
  }

  @objc open var Selection: String {
    return _selection
  }

  @objc open var SelectionIndex: Int32 {
    get {
      return _selectionIndex
    }
    set(index) {
      if index >= 1 && Int(index) <= _items.count {
        _selectionIndex = index
        _selection = _items[Int(index) - 1]
      } else {
        _selectionIndex = 0
        _selection = ""
      }
      render()
    }
  }

  @objc open var Enabled: Bool {
    get {
      return _enabled
    }
    set(value) {
      _enabled = value
      render()
    }
  }

  @objc open var BackgroundColor: Int32 {
    get {
      return _background
    }
    set(argb) {
      _background = argb
      render()
    }
  }

  @objc open var TextColor: Int32 {
    get {
      return _textColor
    }
    set(argb) {
      _textColor = argb
      render()
    }
  }

  @objc open var FontSize: Float {
    get {
      return _fontSize
    }
    set(size) {
      _fontSize = size > 0 ? size : 14
      render()
    }
  }

  @objc open func AddItem(_ item: String) {
    let text = item.trimmingCharacters(in: .whitespacesAndNewlines)
    if !text.isEmpty {
      _items.append(text)
      render()
    }
  }

  @objc open func RemoveItem(_ item: String) {
    if let i = _items.firstIndex(of: item) {
      _items.remove(at: i)
      render()
    }
  }

  @objc open func Clear() {
    _items.removeAll()
    _selection = ""
    _selectionIndex = 0
    render()
  }

  @objc open func ItemSelected(_ index: Int32, _ item: String) {
    EventDispatcher.dispatchEvent(of: self, called: "ItemSelected",
                                  arguments: NSNumber(value: index), item as NSString)
  }
}
