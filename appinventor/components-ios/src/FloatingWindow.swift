// -*- mode: swift; swift-mode:basic-offset: 2; -*-
// Copyright 2026 CapForge Studio
// Released under the Apache License, Version 2.0

import Foundation
import UIKit

/// A draggable bubble and floating components. iOS does not let apps draw over other apps,
/// so here everything floats inside the app; the blocks are the same as on Android.
open class FloatingWindow: NonvisibleComponent {
  private final class Floater {
    weak var component: ViewComponent?
    weak var originalSuperview: UIView?
    let frame: UIView
    init(_ component: ViewComponent, _ frame: UIView) {
      self.component = component
      self.frame = frame
    }
  }

  private var _bubble: UIView?
  private var _floaters = [Floater]()
  private var _bubbleImage = ""
  private var _bubbleSize: Int32 = 56
  private var _bubbleColor: Int32 = Int32(bitPattern: 0xFF2563EB)
  private var _showInBackground = false
  private var _floatOutsideApp = true
  private var _snapToEdge = true

  @objc public override init(_ parent: ComponentContainer) {
    super.init(parent)
  }

  private var host: UIView? {
    return _form?.view
  }

  // MARK: Dragging

  private func makeDraggable(_ v: UIView) {
    let pan = UIPanGestureRecognizer(target: self, action: #selector(dragged(_:)))
    pan.cancelsTouchesInView = true
    v.addGestureRecognizer(pan)
  }

  @objc private func dragged(_ g: UIPanGestureRecognizer) {
    guard let v = g.view, let host = host else { return }
    let t = g.translation(in: host)
    v.center = CGPoint(x: v.center.x + t.x, y: v.center.y + t.y)
    g.setTranslation(.zero, in: host)
    if g.state == .ended || g.state == .cancelled {
      clamp(v, snap: _snapToEdge)
      let x = Int32(v.frame.origin.x), y = Int32(v.frame.origin.y)
      if v === _bubble {
        BubbleMoved(x, y)
      } else if let f = _floaters.first(where: { $0.frame === v }), let c = f.component {
        FloatingMoved(c, x, y)
      }
    }
  }

  private func clamp(_ v: UIView, snap: Bool) {
    guard let host = host else { return }
    let b = host.bounds.inset(by: host.safeAreaInsets)
    var o = v.frame.origin
    o.x = max(b.minX, min(o.x, b.maxX - v.frame.width))
    o.y = max(b.minY, min(o.y, b.maxY - v.frame.height))
    if snap {
      o.x = v.frame.midX < b.midX ? b.minX : b.maxX - v.frame.width
    }
    UIView.animate(withDuration: snap ? 0.2 : 0) { v.frame.origin = o }
  }

  // MARK: Properties

  @objc open var BubbleImage: String {
    get { return _bubbleImage }
    set { _bubbleImage = newValue }
  }

  @objc open var BubbleSize: Int32 {
    get { return _bubbleSize }
    set { _bubbleSize = max(24, newValue) }
  }

  @objc open var BubbleColor: Int32 {
    get { return _bubbleColor }
    set { _bubbleColor = newValue }
  }

  @objc open var ShowBubbleInBackground: Bool {
    get { return _showInBackground }
    set { _showInBackground = newValue }
  }

  @objc open var FloatOutsideApp: Bool {
    get { return _floatOutsideApp }
    set { _floatOutsideApp = newValue }
  }

  @objc open var SnapToEdge: Bool {
    get { return _snapToEdge }
    set { _snapToEdge = newValue }
  }

  /// iOS never lets apps draw over other apps.
  @objc open var CanDrawOverlays: Bool {
    return false
  }

  @objc open var BubbleVisible: Bool {
    return _bubble != nil
  }

  // MARK: Methods

  @objc open func RequestOverlayPermission() {
    OverlayPermissionChanged(false)
  }

  @objc open func ShowBubble() {
    HideBubble()
    guard let host = host else { return }
    let size = CGFloat(_bubbleSize)
    let b = UIView(frame: CGRect(x: host.bounds.width - size, y: host.bounds.height / 3,
                                 width: size, height: size))
    b.backgroundColor = argbToColor(_bubbleColor)
    b.layer.cornerRadius = size / 2
    b.layer.shadowColor = UIColor.black.cgColor
    b.layer.shadowOpacity = 0.3
    b.layer.shadowRadius = 6
    b.layer.shadowOffset = CGSize(width: 0, height: 3)
    if !_bubbleImage.isEmpty, let image = AssetManager.shared.imageFromPath(path: _bubbleImage) {
      let iv = UIImageView(image: image)
      iv.frame = b.bounds
      iv.contentMode = .scaleAspectFill
      iv.clipsToBounds = true
      iv.layer.cornerRadius = size / 2
      b.addSubview(iv)
    }
    b.addGestureRecognizer(UITapGestureRecognizer(target: self, action: #selector(bubbleTapped)))
    makeDraggable(b)
    host.addSubview(b)
    clamp(b, snap: false)
    _bubble = b
  }

  @objc private func bubbleTapped() {
    BubbleClick()
  }

  @objc open func HideBubble() {
    _bubble?.removeFromSuperview()
    _bubble = nil
  }

  @objc open func MoveBubble(_ x: Int32, _ y: Int32) {
    guard let b = _bubble else { return }
    b.frame.origin = CGPoint(x: CGFloat(x), y: CGFloat(y))
    clamp(b, snap: false)
  }

  @objc open func FloatComponent(_ component: ViewComponent, _ x: Int32, _ y: Int32,
                                 _ width: Int32, _ height: Int32) {
    guard let host = host, !IsFloating(component) else { return }
    let v = component.view
    let original = v.superview
    // Taking the component out of its arrangement keeps its place there for DockComponent.
    component.Visible = false
    v.removeFromSuperview()
    v.isHidden = false
    let frame = UIView()
    frame.backgroundColor = .white
    frame.layer.cornerRadius = 12
    frame.layer.shadowColor = UIColor.black.cgColor
    frame.layer.shadowOpacity = 0.25
    frame.layer.shadowRadius = 8
    frame.layer.shadowOffset = CGSize(width: 0, height: 4)
    v.translatesAutoresizingMaskIntoConstraints = false
    frame.addSubview(v)
    var constraints = [
      v.topAnchor.constraint(equalTo: frame.topAnchor),
      v.leadingAnchor.constraint(equalTo: frame.leadingAnchor),
      v.trailingAnchor.constraint(equalTo: frame.trailingAnchor),
      v.bottomAnchor.constraint(equalTo: frame.bottomAnchor)
    ]
    let fitting = v.systemLayoutSizeFitting(UIView.layoutFittingCompressedSize)
    let w = width > 0 ? CGFloat(width) : max(fitting.width, 80)
    let h = height > 0 ? CGFloat(height) : max(fitting.height, 40)
    constraints.append(v.widthAnchor.constraint(equalToConstant: w))
    constraints.append(v.heightAnchor.constraint(equalToConstant: h))
    NSLayoutConstraint.activate(constraints)
    frame.frame = CGRect(x: CGFloat(x), y: CGFloat(y), width: w, height: h)
    makeDraggable(frame)
    host.addSubview(frame)
    clamp(frame, snap: false)
    let f = Floater(component, frame)
    f.originalSuperview = original
    _floaters.append(f)
    if let b = _bubble { host.bringSubviewToFront(b) }
  }

  @objc open func DockComponent(_ component: ViewComponent) {
    guard let i = _floaters.firstIndex(where: { $0.component === component }) else { return }
    let f = _floaters.remove(at: i)
    let v = component.view
    v.removeFromSuperview()
    f.frame.removeFromSuperview()
    component.Visible = true
    if v.superview == nil, let original = f.originalSuperview {
      original.addSubview(v)
    }
  }

  @objc open func MoveFloating(_ component: ViewComponent, _ x: Int32, _ y: Int32) {
    guard let f = _floaters.first(where: { $0.component === component }) else { return }
    f.frame.frame.origin = CGPoint(x: CGFloat(x), y: CGFloat(y))
    clamp(f.frame, snap: false)
  }

  @objc open func IsFloating(_ component: ViewComponent) -> Bool {
    return _floaters.contains(where: { $0.component === component })
  }

  @objc open func BringAppToFront() {
    // The app is already in front whenever its blocks run on iOS.
  }

  // MARK: Events

  @objc open func BubbleClick() {
    EventDispatcher.dispatchEvent(of: self, called: "BubbleClick")
  }

  @objc open func BubbleMoved(_ x: Int32, _ y: Int32) {
    EventDispatcher.dispatchEvent(of: self, called: "BubbleMoved",
                                  arguments: NSNumber(value: x), NSNumber(value: y))
  }

  @objc open func FloatingMoved(_ component: ViewComponent, _ x: Int32, _ y: Int32) {
    EventDispatcher.dispatchEvent(of: self, called: "FloatingMoved",
                                  arguments: component, NSNumber(value: x), NSNumber(value: y))
  }

  @objc open func OverlayPermissionChanged(_ granted: Bool) {
    EventDispatcher.dispatchEvent(of: self, called: "OverlayPermissionChanged",
                                  arguments: NSNumber(value: granted))
  }
}
