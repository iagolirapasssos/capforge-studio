// -*- mode: swift; swift-mode:basic-offset: 2; -*-
// Copyright 2026 CapForge Studio
// Released under the Apache License, Version 2.0
// http://www.apache.org/licenses/LICENSE-2.0

import Foundation
import UIKit

/// A side menu (a drawer) that slides in from the left or the right edge of the screen.
@objc open class SideMenu: NonvisibleComponent {
  private static let duration: TimeInterval = 0.22

  fileprivate var _items = [String]()
  fileprivate var _title = ""
  fileprivate var _fromRight = false
  fileprivate var _widthPercent: Int32 = 75
  fileprivate var _backgroundColor = Int32(bitPattern: Color.white.rawValue)
  fileprivate var _textColor = Int32(bitPattern: Color.black.rawValue)
  fileprivate var _headerColor = Int32(bitPattern: 0xFF3F51B5)
  fileprivate var _headerTextColor = Int32(bitPattern: Color.white.rawValue)
  fileprivate var _fontSize: Float32 = 16

  fileprivate var _overlay: UIView?
  fileprivate var _panel: UIView?
  fileprivate var _dim: UIView?
  fileprivate var _open = false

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

  @objc open var FromRight: Bool {
    get {
      return _fromRight
    }
    set(right) {
      _fromRight = right
    }
  }

  @objc open var WidthPercent: Int32 {
    get {
      return _widthPercent
    }
    set(percent) {
      _widthPercent = max(20, min(100, percent))
    }
  }

  @objc open var BackgroundColor: Int32 {
    get {
      return _backgroundColor
    }
    set(argb) {
      _backgroundColor = argb
    }
  }

  @objc open var TextColor: Int32 {
    get {
      return _textColor
    }
    set(argb) {
      _textColor = argb
    }
  }

  @objc open var HeaderColor: Int32 {
    get {
      return _headerColor
    }
    set(argb) {
      _headerColor = argb
    }
  }

  @objc open var HeaderTextColor: Int32 {
    get {
      return _headerTextColor
    }
    set(argb) {
      _headerTextColor = argb
    }
  }

  @objc open var FontSize: Float32 {
    get {
      return _fontSize
    }
    set(size) {
      _fontSize = size > 0 ? size : 16
    }
  }

  @objc open var IsOpen: Bool {
    return _open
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

  @objc open func Open() {
    guard !_open, let form = _form else {
      return
    }
    let host: UIView = form.navigationController?.view ?? form.view
    removeOverlay()

    let overlay = UIView(frame: host.bounds)
    overlay.autoresizingMask = [.flexibleWidth, .flexibleHeight]
    let dim = UIView(frame: overlay.bounds)
    dim.autoresizingMask = [.flexibleWidth, .flexibleHeight]
    dim.backgroundColor = UIColor.black.withAlphaComponent(0.43)
    dim.alpha = 0
    dim.addGestureRecognizer(UITapGestureRecognizer(target: self, action: #selector(dimTapped)))
    overlay.addSubview(dim)

    let width = host.bounds.width * CGFloat(_widthPercent) / 100
    let x = _fromRight ? host.bounds.width - width : 0
    let panel = UIView(frame: CGRect(x: x, y: 0, width: width, height: host.bounds.height))
    panel.autoresizingMask = [.flexibleHeight, _fromRight ? .flexibleLeftMargin : .flexibleRightMargin]
    panel.backgroundColor = argbToColor(_backgroundColor)
    panel.layer.shadowColor = UIColor.black.cgColor
    panel.layer.shadowOpacity = 0.3
    panel.layer.shadowRadius = 12

    let stack = UIStackView()
    stack.axis = .vertical
    stack.alignment = .fill
    stack.translatesAutoresizingMaskIntoConstraints = false

    var headerBottom = panel.safeAreaLayoutGuide.topAnchor
    if !_title.isEmpty {
      let header = UIView()
      header.backgroundColor = argbToColor(_headerColor)
      header.translatesAutoresizingMaskIntoConstraints = false
      let label = UILabel()
      label.text = _title
      label.numberOfLines = 0
      label.textColor = argbToColor(_headerTextColor)
      label.font = UIFont.boldSystemFont(ofSize: CGFloat(_fontSize + 4))
      label.translatesAutoresizingMaskIntoConstraints = false
      header.addSubview(label)
      panel.addSubview(header)
      NSLayoutConstraint.activate([
        header.topAnchor.constraint(equalTo: panel.topAnchor),
        header.leadingAnchor.constraint(equalTo: panel.leadingAnchor),
        header.trailingAnchor.constraint(equalTo: panel.trailingAnchor),
        label.topAnchor.constraint(equalTo: header.safeAreaLayoutGuide.topAnchor, constant: 24),
        label.leadingAnchor.constraint(equalTo: header.leadingAnchor, constant: 20),
        label.trailingAnchor.constraint(equalTo: header.trailingAnchor, constant: -20),
        label.bottomAnchor.constraint(equalTo: header.bottomAnchor, constant: -20)
      ])
      headerBottom = header.bottomAnchor
    }

    let scroll = UIScrollView()
    scroll.translatesAutoresizingMaskIntoConstraints = false
    panel.addSubview(scroll)
    scroll.addSubview(stack)
    NSLayoutConstraint.activate([
      scroll.topAnchor.constraint(equalTo: headerBottom, constant: 8),
      scroll.leadingAnchor.constraint(equalTo: panel.leadingAnchor),
      scroll.trailingAnchor.constraint(equalTo: panel.trailingAnchor),
      scroll.bottomAnchor.constraint(equalTo: panel.safeAreaLayoutGuide.bottomAnchor),
      stack.topAnchor.constraint(equalTo: scroll.contentLayoutGuide.topAnchor),
      stack.bottomAnchor.constraint(equalTo: scroll.contentLayoutGuide.bottomAnchor),
      stack.leadingAnchor.constraint(equalTo: scroll.frameLayoutGuide.leadingAnchor),
      stack.trailingAnchor.constraint(equalTo: scroll.frameLayoutGuide.trailingAnchor)
    ])

    for (offset, text) in _items.enumerated() {
      let button = UIButton(type: .system)
      button.setTitle(text, for: .normal)
      button.setTitleColor(argbToColor(_textColor), for: .normal)
      button.titleLabel?.font = UIFont.systemFont(ofSize: CGFloat(_fontSize))
      button.contentHorizontalAlignment = .leading
      button.contentEdgeInsets = UIEdgeInsets(top: 12, left: 20, bottom: 12, right: 20)
      button.tag = offset + 1
      button.heightAnchor.constraint(greaterThanOrEqualToConstant: 48).isActive = true
      button.addTarget(self, action: #selector(rowTapped(_:)), for: .touchUpInside)
      stack.addArrangedSubview(button)
    }

    overlay.addSubview(panel)
    host.addSubview(overlay)
    _overlay = overlay
    _panel = panel
    _dim = dim
    _open = true

    panel.transform = CGAffineTransform(translationX: _fromRight ? width : -width, y: 0)
    UIView.animate(withDuration: SideMenu.duration) {
      panel.transform = .identity
      dim.alpha = 1
    }
    Opened()
  }

  @objc open func Close() {
    guard _open else {
      return
    }
    _open = false
    let overlay = _overlay
    if let panel = _panel, let dim = _dim {
      let width = panel.bounds.width
      let right = _fromRight
      UIView.animate(withDuration: SideMenu.duration, animations: {
        panel.transform = CGAffineTransform(translationX: right ? width : -width, y: 0)
        dim.alpha = 0
      }, completion: { [weak self] _ in
        overlay?.removeFromSuperview()
        if self?._overlay === overlay {
          self?._overlay = nil
          self?._panel = nil
          self?._dim = nil
        }
      })
    } else {
      removeOverlay()
    }
    Closed()
  }

  @objc open func Toggle() {
    if _open {
      Close()
    } else {
      Open()
    }
  }

  private func removeOverlay() {
    _overlay?.removeFromSuperview()
    _overlay = nil
    _panel = nil
    _dim = nil
  }

  @objc private func dimTapped() {
    Close()
  }

  @objc private func rowTapped(_ sender: UIButton) {
    let index = sender.tag
    let text = index >= 1 && index <= _items.count ? _items[index - 1]
        : (sender.title(for: .normal) ?? "")
    Close()
    ItemSelected(Int32(index), text)
  }

  @objc open func ItemSelected(_ index: Int32, _ item: String) {
    EventDispatcher.dispatchEvent(of: self, called: "ItemSelected",
                                  arguments: NSNumber(value: index), item as NSString)
  }

  @objc open func Opened() {
    EventDispatcher.dispatchEvent(of: self, called: "Opened")
  }

  @objc open func Closed() {
    EventDispatcher.dispatchEvent(of: self, called: "Closed")
  }
}
