// -*- mode: swift; swift-mode:basic-offset: 2; -*-
// Copyright 2026 CapForge Studio
// Released under the Apache License, Version 2.0
// http://www.apache.org/licenses/LICENSE-2.0

import Foundation
import UIKit

/// A card: a vertical arrangement with rounded corners, a shadow and an optional border.
/// It mirrors the Android CardView. CornerRadius, Elevation, BorderWidth and BorderColor
/// come from ViewComponent. The arrangement sits inside a card view that draws
/// the corners, the shadow and the padding.
@objc open class CardView: HVArrangement {
  fileprivate let _card = UIView()
  fileprivate var _wired = false
  fileprivate var _insets = [NSLayoutConstraint]()
  fileprivate var _cardColor: Int32 = Int32(bitPattern: 0xFFFFFFFF)
  fileprivate var _padding: Int32 = 12

  @objc public init(_ parent: ComponentContainer) {
    super.init(parent, orientation: .vertical, scrollable: false)
    wire()
    applyStyle()
    CornerRadius = 16
    Elevation = 4
  }

  open override var view: UIView {
    get {
      wire()
      return _card
    }
  }

  fileprivate func wire() {
    if _wired {
      return
    }
    _wired = true
    let inner = super.view
    _card.translatesAutoresizingMaskIntoConstraints = false
    inner.translatesAutoresizingMaskIntoConstraints = false
    inner.backgroundColor = nil
    _card.addSubview(inner)
    let p = CGFloat(_padding)
    _insets = [
      inner.leadingAnchor.constraint(equalTo: _card.leadingAnchor, constant: p),
      _card.trailingAnchor.constraint(equalTo: inner.trailingAnchor, constant: p),
      inner.topAnchor.constraint(equalTo: _card.topAnchor, constant: p),
      _card.bottomAnchor.constraint(equalTo: inner.bottomAnchor, constant: p)
    ]
    NSLayoutConstraint.activate(_insets)
  }

  fileprivate func applyStyle() {
    _card.backgroundColor = argbToColor(_cardColor)
    for c in _insets {
      c.constant = CGFloat(_padding)
    }
    _card.setNeedsLayout()
  }

  @objc open override var BackgroundColor: Int32 {
    get {
      return _cardColor
    }
    set(argb) {
      _cardColor = argb == Color.default.int32 ? Int32(bitPattern: 0xFFFFFFFF) : argb
      super.BackgroundColor = Color.default.int32
      applyStyle()
    }
  }

  @objc open var Padding: Int32 {
    get {
      return _padding
    }
    set(value) {
      _padding = max(0, value)
      applyStyle()
    }
  }
}
