// -*- mode: swift; swift-mode:basic-offset: 2; -*-
// Copyright 2016-2023 MIT, All rights reserved
// Released under the Apache License, Version 2.0
// http://www.apache.org/licenses/LICENSE-2.0

import Foundation

@objc public protocol AbstractMethodsForViewComponent: class {
  var view: UIView { get }
}

@objc open class ViewComponent: NSObject, VisibleComponent {
  fileprivate weak var _delegate: AbstractMethodsForViewComponent?
  @objc public weak var _container: ComponentContainer?
  @objc public var form: Form? {
    return _container?.form
  }

  fileprivate var _percentWidthHolder = kLengthUnknown
  fileprivate var _percentHeightHolder = kLengthUnknown
  internal var _lastSetWidth = kLengthPreferred
  internal var _lastSetHeight = kLengthPreferred

  fileprivate var _column = kDefaultRowColumn
  fileprivate var _row = kDefaultRowColumn

  private var _visible = true
  
  
  private var _left: Int = -1 //ComponentConstants.DEFAULT_X_Y  // Default invalid position
  private var _top: Int = -1   // Default invalid position
      

  // Properties that users will set via App Inventor
  @objc open var Left: Int {
    get {
      return _left
    }
    set {
      if _left != newValue {
          _left = newValue
          // Notify container to update position
        _container?.setChildNeedsLayout?(component:self)
      }
    }
  }
  
  @objc open var Top: Int {
    get {
      return _top
    }
    set {
      if _top != newValue {
          _top = newValue
          // Notify container to update position
          _container?.setChildNeedsLayout?(component:self)
      }
    }
  }

  // needs to be public for extensions
  @objc public init(_ parent: ComponentContainer) {
    self._container = parent
  }

  open func copy(with zone: NSZone? = nil) -> Any {
    return self
  }
  
  @objc internal func setDelegate(_ delegate: AbstractMethodsForViewComponent) {
    self._delegate = delegate
  }

  @objc open var view: UIView {
    get {
      return (_delegate?.view)!
    }
  }

  // CapForge: rounded corners, border and shadow for every visible component.
  private var _cornerRadius: Int32 = 0
  private var _borderWidth: Int32 = 0
  private var _borderColor: Int32 = Int32(bitPattern: 0xFF444444)
  private var _elevation: Int32 = 0
  private var _zIndex: Int32 = 0

  // CapForge: stacking order among the components of the same arrangement.
  @objc open var ZIndex: Int32 {
    get {
      return _zIndex
    }
    set(z) {
      _zIndex = z
      if _delegate != nil {
        view.layer.zPosition = CGFloat(z)
      }
    }
  }

  @objc open var CornerRadius: Int32 {
    get {
      return _cornerRadius
    }
    set(radius) {
      _cornerRadius = max(0, radius)
      applyDecoration()
    }
  }

  @objc open var BorderWidth: Int32 {
    get {
      return _borderWidth
    }
    set(width) {
      _borderWidth = max(0, width)
      applyDecoration()
    }
  }

  @objc open var BorderColor: Int32 {
    get {
      return _borderColor
    }
    set(color) {
      _borderColor = color
      applyDecoration()
    }
  }

  @objc open var Elevation: Int32 {
    get {
      return _elevation
    }
    set(depth) {
      _elevation = max(0, depth)
      applyDecoration()
    }
  }

  private func applyDecoration() {
    guard _delegate != nil else {
      return
    }
    let layer = view.layer
    layer.cornerRadius = CGFloat(_cornerRadius)
    layer.borderWidth = CGFloat(_borderWidth)
    layer.borderColor = argbToColor(_borderColor).cgColor
    if _elevation > 0 {
      layer.masksToBounds = false
      layer.shadowColor = UIColor.black.cgColor
      layer.shadowOpacity = 0.25
      layer.shadowRadius = CGFloat(_elevation)
      layer.shadowOffset = CGSize(width: 0, height: CGFloat(_elevation) / 2)
    } else {
      layer.shadowOpacity = 0
      view.clipsToBounds = _cornerRadius > 0
    }
  }

  @objc open var Visible: Bool {
    get {
      return _visible
    }
    set(visibility) {
      _visible = visibility
      guard let container = _container else {
        return
      }
      container.setVisible(component: self, to: visibility)
    }
  }

  open func onAttach() {
    guard Visible else {
      return
    }
    guard let container = _container else {
      return
    }
    container.setChildWidth(of: self, to: _lastSetWidth)
    container.setChildHeight(of: self, to: _lastSetHeight)
  }

  @objc open var Width: Int32 {
    get {
      view.layoutIfNeeded()
      return Int32(view.bounds.width)
    }
    set(width) {
      guard let container = _container else {
        return
      }
      if attachedToWindow {
        container.setChildWidth(of: self, to: width)
      }
      _lastSetWidth = width
    }
  }

  @objc open func setWidthPercent(_ toPercent: Int32) {
    if toPercent > 100 {
      Width = -1100
    } else if toPercent < 1 {
      Width = -1001
    } else {
      Width = -(1000 + toPercent)
    }
  }

  @objc open var Height: Int32 {
    get {
      view.layoutIfNeeded()
      return Int32(view.bounds.height)
    }
    set(height) {
      guard let container = _container else {
        return
      }
      if attachedToWindow {
        container.setChildHeight(of: self, to: height)
      }
      _lastSetHeight = height
    }
  }

  @objc open func setHeightPercent(_ toPercent: Int32) {
    if toPercent > 100 {
      Height = -1100
    } else if toPercent < 1 {
      Height = -1001
    } else {
      Height = -(1000 + toPercent)
    }
  }

  @objc open func setNestedViewHeight(nestedView: UIView, height: Int32, shouldAddConstraints: Bool){
    resetNestedViewConstraints(for: nestedView, width: _lastSetWidth, height: height, shouldAddConstraint: shouldAddConstraints)
  }

  @objc open func setNestedViewWidth(nestedView: UIView, width: Int32, shouldAddConstraints: Bool){
    resetNestedViewConstraints(for: nestedView, width: width, height: _lastSetHeight, shouldAddConstraint: shouldAddConstraints)
  }

  @objc open func resetNestedViewConstraints(for nestedView: UIView, width: Int32, height: Int32, shouldAddConstraint: Bool) {
    guard let form = form else {
      return
    }
    let constraintsToRemove = form.view.constraints.filter { constraint in
      if let vi = constraint.firstItem, type(of: vi) == type(of: view) {
        let tempView = vi as! UIView
        if tempView == nestedView || tempView == view {
          return true
        } else if let secondView = constraint.secondItem, type(of: secondView) == type(of: view) {
          let tempView2 = secondView as! UIView
          if tempView2 == nestedView || tempView2 == view{
            return true
          }
        }
      }
      return false
    }

    form.view.removeConstraints(constraintsToRemove)
    _lastSetHeight = height
    _lastSetWidth = width
    if attachedToWindow {
      _container?.setChildHeight(of: self, to: height)
      _container?.setChildWidth(of: self, to: width)
    }
    if shouldAddConstraint {
      nestedView.frame = view.bounds
      let topAnchor = nestedView.topAnchor.constraint(equalTo: view.topAnchor)
      let bottomAnchor = nestedView.bottomAnchor.constraint(equalTo: view.bottomAnchor)
      let leftAnchor = nestedView.leftAnchor.constraint(equalTo: view.leftAnchor)
      let rightAnchor = nestedView.rightAnchor.constraint(equalTo: view.rightAnchor)
      view.addConstraints([topAnchor, bottomAnchor, leftAnchor, rightAnchor])
    }
  }

  @objc open var Column: Int32 {
    get {
      return _column
    }
    set(column) {
      _column = column
    }
  }

  @objc open var Row: Int32 {
    get {
      return _row
    }
    set(row) {
      _row = row
    }
  }

  open var dispatchDelegate: HandlesEventDispatching? {
    get {
      return _container?.form?.dispatchDelegate
    }
  }

  open var attachedToWindow: Bool {
    return view.window != nil
  }
}
