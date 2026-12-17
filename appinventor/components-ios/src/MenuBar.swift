// -*- mode: swift; swift-mode:basic-offset: 2; -*-
// Copyright 2026 CapForge Studio
// Released under the Apache License, Version 2.0
// http://www.apache.org/licenses/LICENSE-2.0

import Foundation
import UIKit

/// A menu in the screen layout: a toolbar, tabs, a bottom navigation bar or chips.
@objc open class MenuBar: ViewComponent, AbstractMethodsForViewComponent {
  fileprivate let _view = MenuBarView()
  fileprivate var _items = [String]()
  fileprivate var _images = [String]()
  fileprivate var _style = "Tabs"
  fileprivate var _selected: Int32 = 1
  fileprivate var _background: Int32 = Int32(bitPattern: 0xFFFFFFFF)
  fileprivate var _textColor: Int32 = Int32(bitPattern: 0xFF475569)
  fileprivate var _selectedColor: Int32 = Int32(bitPattern: 0xFF4F46E5)
  fileprivate var _fontSize: Float = 14

  @objc public override init(_ parent: ComponentContainer) {
    super.init(parent)
    super.setDelegate(self)
    parent.add(self)
    Width = kLengthFillParent
    render()
  }

  open override var view: UIView {
    return _view
  }

  fileprivate func render() {
    _view.backgroundColor = argbToColor(_background)
    _view.build(items: _items, images: _images, style: _style, selected: Int(_selected),
                text: argbToColor(_textColor), selectedColor: argbToColor(_selectedColor),
                fontSize: CGFloat(_fontSize)) { [weak self] index in
      guard let self = self else {
        return
      }
      self._selected = Int32(index)
      self.render()
      self.ItemSelected(Int32(index), self._items[index - 1])
    }
  }

  @objc open var Style: String {
    get {
      return _style
    }
    set(value) {
      if ["Toolbar", "Tabs", "BottomNavigation", "Chips"].contains(value) {
        _style = value
        render()
      }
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

  @objc open var Images: String {
    get {
      return _images.joined(separator: ",")
    }
    set(text) {
      _images = MenuSupport.items(from: text)
      render()
    }
  }

  @objc open var SelectionIndex: Int32 {
    get {
      return _selected
    }
    set(index) {
      _selected = index
      render()
    }
  }

  @objc open var Selection: String {
    let i = Int(_selected)
    return i >= 1 && i <= _items.count ? _items[i - 1] : ""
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

  @objc open var SelectedColor: Int32 {
    get {
      return _selectedColor
    }
    set(argb) {
      _selectedColor = argb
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
    render()
  }

  @objc open func ItemSelected(_ index: Int32, _ item: String) {
    EventDispatcher.dispatchEvent(of: self, called: "ItemSelected",
                                  arguments: NSNumber(value: index), item as NSString)
  }
}

/// Draws the items of a MenuBar.
class MenuBarView: UIView {
  private let scroll = UIScrollView()
  private let stack = UIStackView()
  private var onTap: ((Int) -> Void)?
  private var barHeight: CGFloat = 48

  override init(frame: CGRect) {
    super.init(frame: frame)
    scroll.showsHorizontalScrollIndicator = false
    scroll.translatesAutoresizingMaskIntoConstraints = false
    stack.translatesAutoresizingMaskIntoConstraints = false
    stack.axis = .horizontal
    stack.alignment = .center
    addSubview(scroll)
    scroll.addSubview(stack)
    NSLayoutConstraint.activate([
      scroll.leadingAnchor.constraint(equalTo: leadingAnchor),
      scroll.trailingAnchor.constraint(equalTo: trailingAnchor),
      scroll.topAnchor.constraint(equalTo: topAnchor),
      scroll.bottomAnchor.constraint(equalTo: bottomAnchor),
      stack.leadingAnchor.constraint(equalTo: scroll.contentLayoutGuide.leadingAnchor, constant: 4),
      stack.trailingAnchor.constraint(equalTo: scroll.contentLayoutGuide.trailingAnchor, constant: -4),
      stack.topAnchor.constraint(equalTo: scroll.contentLayoutGuide.topAnchor),
      stack.bottomAnchor.constraint(equalTo: scroll.contentLayoutGuide.bottomAnchor),
      stack.heightAnchor.constraint(equalTo: scroll.frameLayoutGuide.heightAnchor)
    ])
  }

  required init?(coder: NSCoder) {
    fatalError("init(coder:) has not been implemented")
  }

  override var intrinsicContentSize: CGSize {
    return CGSize(width: UIView.noIntrinsicMetric, height: barHeight)
  }

  private var widthConstraint: NSLayoutConstraint?

  func build(items: [String], images: [String], style: String, selected: Int, text: UIColor,
             selectedColor: UIColor, fontSize: CGFloat, onTap: @escaping (Int) -> Void) {
    self.onTap = onTap
    stack.arrangedSubviews.forEach { $0.removeFromSuperview() }
    let bottom = style == "BottomNavigation"
    let chips = style == "Chips"
    barHeight = bottom ? 60 : (chips ? 52 : 48)
    stack.spacing = chips ? 8 : 0
    stack.distribution = bottom ? .fillEqually : .fill
    widthConstraint?.isActive = false
    widthConstraint = bottom
      ? stack.widthAnchor.constraint(equalTo: scroll.frameLayoutGuide.widthAnchor, constant: -8)
      : nil
    widthConstraint?.isActive = true
    for (offset, item) in items.enumerated() {
      let index = offset + 1
      let on = index == selected
      let color = on ? selectedColor : text
      let button = UIButton(type: .system)
      var config = UIButton.Configuration.plain()
      config.title = item
      config.baseForegroundColor = color
      config.titleTextAttributesTransformer = UIConfigurationTextAttributesTransformer { attrs in
        var a = attrs
        a.font = UIFont.systemFont(ofSize: bottom ? fontSize - 2 : fontSize,
                                   weight: on ? .semibold : .regular)
        return a
      }
      if offset < images.count, let image = AssetManager.shared.imageFromPath(path: images[offset]) {
        let size: CGFloat = 24
        let scaled = UIGraphicsImageRenderer(size: CGSize(width: size, height: size)).image { _ in
          image.draw(in: CGRect(x: 0, y: 0, width: size, height: size))
        }
        config.image = scaled.withRenderingMode(.alwaysTemplate)
        config.imagePlacement = bottom ? .top : .leading
        config.imagePadding = bottom ? 2 : 6
      }
      if chips {
        config.cornerStyle = .capsule
        config.background.strokeColor = on ? selectedColor : text.withAlphaComponent(0.35)
        config.background.strokeWidth = 1
        config.background.backgroundColor = on ? selectedColor.withAlphaComponent(0.15) : .clear
        config.contentInsets = NSDirectionalEdgeInsets(top: 6, leading: 14, bottom: 6, trailing: 14)
      } else {
        config.contentInsets = NSDirectionalEdgeInsets(top: 10, leading: 14, bottom: 10, trailing: 14)
      }
      button.configuration = config
      button.accessibilityLabel = item
      button.tag = index
      button.addTarget(self, action: #selector(tapped(_:)), for: .touchUpInside)
      if style == "Tabs" && on {
        let line = UIView()
        line.backgroundColor = selectedColor
        line.translatesAutoresizingMaskIntoConstraints = false
        button.addSubview(line)
        NSLayoutConstraint.activate([
          line.leadingAnchor.constraint(equalTo: button.leadingAnchor),
          line.trailingAnchor.constraint(equalTo: button.trailingAnchor),
          line.bottomAnchor.constraint(equalTo: button.bottomAnchor),
          line.heightAnchor.constraint(equalToConstant: 3)
        ])
      }
      stack.addArrangedSubview(button)
    }
    invalidateIntrinsicContentSize()
  }

  @objc private func tapped(_ sender: UIButton) {
    onTap?(sender.tag)
  }
}
