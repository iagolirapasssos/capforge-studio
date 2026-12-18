// -*- mode: swift; swift-mode:basic-offset: 2; -*-
// Copyright 2026 CapForge Studio
// Released under the Apache License, Version 2.0

import UIKit

/// A picture of scenery drawn behind the tiles and sprites of a Canvas. It moves by the camera
/// times ScrollFactor, so far layers move slowly and near layers fast. Mirrors the Android
/// component.
open class ParallaxLayer: NonvisibleComponent {
  private weak var _canvas: Canvas? = nil
  private var _picture = ""
  private var _image: UIImage? = nil
  private var _scaled: UIImage? = nil
  private var _scaledHeight = CGFloat(0)
  private var _scrollFactor = 0.5
  private var _scrollFactorY = 0.0
  private var _top: Int32 = 0
  private var _height: Int32 = 0
  private var _repeatX = true
  private var _repeatY = false
  private var _driftSpeed = 0.0
  private var _driftOffset = 0.0
  private var _lastDrift: CFTimeInterval = 0
  private var _opacity = 1.0
  private var _visible = true
  private var _link: CADisplayLink? = nil
  @objc let layer = CALayer()

  @objc public override init(_ parent: ComponentContainer) {
    super.init(parent)
    layer.masksToBounds = false
    layer.anchorPoint = .zero
  }

  deinit {
    _link?.invalidate()
  }

  // MARK: Properties

  @objc open var Canvas: Canvas? {
    get {
      return _canvas
    }
    set(canvas) {
      _canvas?.removeParallaxLayer(self)
      _canvas = canvas
      canvas?.addParallaxLayer(self)
    }
  }

  @objc open var Picture: String {
    get {
      return _picture
    }
    set(path) {
      _picture = path
      _image = path.isEmpty ? nil : AssetManager.shared.imageFromPath(path: path)
      _scaled = nil
      refresh()
    }
  }

  @objc open var ScrollFactor: Double {
    get {
      return _scrollFactor
    }
    set(factor) {
      _scrollFactor = factor
      _canvas?.sortParallaxLayers()
    }
  }

  @objc open var ScrollFactorY: Double {
    get {
      return _scrollFactorY
    }
    set(factor) {
      _scrollFactorY = factor
      refresh()
    }
  }

  @objc open var Top: Int32 {
    get {
      return _top
    }
    set(top) {
      _top = top
      refresh()
    }
  }

  @objc open var Height: Int32 {
    get {
      return _height
    }
    set(height) {
      _height = max(0, height)
      _scaled = nil
      refresh()
    }
  }

  @objc open var RepeatX: Bool {
    get {
      return _repeatX
    }
    set(rep) {
      _repeatX = rep
      refresh()
    }
  }

  @objc open var RepeatY: Bool {
    get {
      return _repeatY
    }
    set(rep) {
      _repeatY = rep
      refresh()
    }
  }

  @objc open var DriftSpeed: Double {
    get {
      return _driftSpeed
    }
    set(speed) {
      _driftSpeed = speed
      _lastDrift = 0
      updateLink()
      refresh()
    }
  }

  @objc open var Opacity: Double {
    get {
      return _opacity
    }
    set(opacity) {
      _opacity = max(0, min(1, opacity))
      refresh()
    }
  }

  @objc open var Visible: Bool {
    get {
      return _visible
    }
    set(visible) {
      _visible = visible
      updateLink()
      refresh()
    }
  }

  // MARK: Methods

  @objc open func ResetDrift() {
    _driftOffset = 0
    _lastDrift = 0
    refresh()
  }

  // MARK: Drawing

  private func updateLink() {
    let wanted = _driftSpeed != 0 && _visible && _canvas != nil
    if wanted && _link == nil {
      let link = CADisplayLink(target: self, selector: #selector(onFrame))
      link.add(to: .main, forMode: .common)
      _link = link
    } else if !wanted, let link = _link {
      link.invalidate()
      _link = nil
    }
  }

  @objc private func onFrame(_ link: CADisplayLink) {
    if _lastDrift != 0 {
      _driftOffset += _driftSpeed * (link.timestamp - _lastDrift)
    }
    _lastDrift = link.timestamp
    refresh()
  }

  private func scaledImage(height: CGFloat) -> UIImage? {
    guard let image = _image, image.size.height > 0 else {
      return nil
    }
    if let s = _scaled, _scaledHeight == height {
      return s
    }
    let width = max(1, round(image.size.width * height / image.size.height))
    let format = UIGraphicsImageRendererFormat.default()
    let renderer = UIGraphicsImageRenderer(size: CGSize(width: width, height: height),
                                           format: format)
    let s = renderer.image { _ in
      image.draw(in: CGRect(x: 0, y: 0, width: width, height: height))
    }
    _scaled = s
    _scaledHeight = height
    return s
  }

  /// Moves the layer for the camera of its canvas. The canvas calls this when the camera moves.
  @objc func refresh() {
    guard let canvas = _canvas else {
      return
    }
    CATransaction.begin()
    CATransaction.setDisableActions(true)
    defer { CATransaction.commit() }
    let viewW = canvas.visibleWidth, viewH = canvas.visibleHeight
    guard _visible, _opacity > 0, viewW > 0, viewH > 0,
          let image = scaledImage(height: _height > 0 ? CGFloat(_height) : viewH) else {
      layer.isHidden = true
      return
    }
    layer.isHidden = false
    layer.opacity = Float(_opacity)
    let w = image.size.width, h = image.size.height
    let x = -canvas.cameraX * CGFloat(_scrollFactor) + CGFloat(_driftOffset)
    let y = CGFloat(_top) - canvas.cameraY * CGFloat(_scrollFactorY)
    var x0 = x, y0 = y
    if _repeatX {
      x0 = x.truncatingRemainder(dividingBy: w)
      if x0 > 0 {
        x0 -= w
      }
    }
    if _repeatY {
      y0 = y.truncatingRemainder(dividingBy: h)
      if y0 > 0 {
        y0 -= h
      }
    }
    let width = _repeatX ? viewW - x0 + w : w
    let height = _repeatY ? viewH - y0 + h : h
    layer.frame = CGRect(x: x0, y: y0, width: width, height: height)
    if _repeatX || _repeatY {
      layer.contents = nil
      layer.backgroundColor = UIColor(patternImage: image).cgColor
    } else {
      layer.backgroundColor = nil
      layer.contents = image.cgImage
    }
  }

  @objc func attached() {
    updateLink()
    refresh()
  }

  @objc func detached() {
    _link?.invalidate()
    _link = nil
  }
}
