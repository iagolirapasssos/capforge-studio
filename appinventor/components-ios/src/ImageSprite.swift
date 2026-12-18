// -*- mode: swift; swift-mode:basic-offset: 2; -*-
// Copyright 2018-2023 MIT, All rights reserved
// Released under the Apache License, Version 2.0
// http://www.apache.org/licenses/LICENSE-2.0

import UIKit

open class ImageSprite: Sprite {
  private let gifAnimationKey = "AppInventorGifAnimation"
  fileprivate var _picturePath = ""
  fileprivate var _rotates = true
  fileprivate var _image = UIImage()
  fileprivate var _gif: AnimatedGif? = nil
  fileprivate var _animated = true
  fileprivate var _width = kLengthPreferred
  fileprivate var _height = kLengthPreferred

  // Costumes: pictures shown one after the other, like the frames of an animation.
  fileprivate var _costumes = [String]()
  fileprivate var _costumeImages = [String: UIImage]()
  fileprivate var _costume = 0
  fileprivate var _costumeInterval: Int32 = 150
  fileprivate var _costumesPlaying = false
  fileprivate var _costumeTimer: Timer? = nil
  fileprivate var _flipHorizontal = false

  public override init(_ parent: ComponentContainer) {
    super.init(parent)
    Width = kLengthPreferred
    Height = kLengthPreferred
    DisplayLayer.transform = CATransform3DMakeRotation(HeadingRadians, 0, 0, 1.0)
  }

  // MARK: Properties
  @objc open var Picture: String {
    get {
      return _picturePath
    }
    set(path) {
      if let gif = AssetManager.shared.animatedGifFromPath(path: path), let image = gif.firstFrame {
        _gif = gif
        _image = image
        _picturePath = path
        self.DisplayLayer.contents = image.cgImage
        applyGifAnimation()
        if _lastSetHeight == kLengthPreferred {
          updateHeight()
        }
        if _lastSetWidth == kLengthPreferred {
          updateWidth()
        }
        registerChanges()
      } else if let image = AssetManager.shared.imageFromPath(path: path) {
        stopGifAnimation()
        _gif = nil
        _image = image
        _picturePath = path
        self.DisplayLayer.contents = image.cgImage
        if _lastSetHeight == kLengthPreferred {
          updateHeight()
        }
        if _lastSetWidth == kLengthPreferred {
          updateWidth()
        }
        registerChanges()
      }
    }
  }

  // MARK: Costumes

  private static func splitNames(_ names: String) -> [String] {
    return names.split(separator: ",")
      .map { $0.trimmingCharacters(in: .whitespacesAndNewlines) }
      .filter { !$0.isEmpty }
  }

  private func costumeImage(_ path: String) -> UIImage? {
    if let image = _costumeImages[path] {
      return image
    }
    if let image = AssetManager.shared.imageFromPath(path: path) {
      _costumeImages[path] = image
      return image
    }
    return nil
  }

  private func showCostume(_ index: Int) {
    guard !_costumes.isEmpty else {
      return
    }
    _costume = max(0, min(_costumes.count - 1, index))
    let path = _costumes[_costume]
    guard let image = costumeImage(path) else {
      return
    }
    stopGifAnimation()
    _gif = nil
    _image = image
    _picturePath = path
    CATransaction.begin()
    CATransaction.setDisableActions(true)
    DisplayLayer.contents = image.cgImage
    CATransaction.commit()
    if _lastSetHeight == kLengthPreferred {
      updateHeight()
    }
    if _lastSetWidth == kLengthPreferred {
      updateWidth()
    }
    registerChanges()
  }

  private func restartCostumeTimer() {
    _costumeTimer?.invalidate()
    _costumeTimer = nil
    guard _costumesPlaying && _costumes.count > 1 else {
      return
    }
    let interval = Double(max(16, _costumeInterval)) / 1000.0
    _costumeTimer = Timer.scheduledTimer(withTimeInterval: interval, repeats: true) { [weak self] _ in
      guard let self = self, !self._costumes.isEmpty else {
        return
      }
      self.showCostume((self._costume + 1) % self._costumes.count)
    }
  }

  @objc open var Costumes: String {
    get {
      return _costumes.joined(separator: ",")
    }
    set(names) {
      _costumes = ImageSprite.splitNames(names)
      _costumeImages.removeAll()
      if !_costumes.isEmpty {
        showCostume(0)
      }
      restartCostumeTimer()
    }
  }

  @objc open var Costume: Int32 {
    get {
      return _costumes.isEmpty ? 0 : Int32(_costume + 1)
    }
    set(number) {
      showCostume(Int(number) - 1)
    }
  }

  @objc open var CostumeCount: Int32 {
    return Int32(_costumes.count)
  }

  @objc open var CostumeInterval: Int32 {
    get {
      return _costumeInterval
    }
    set(ms) {
      _costumeInterval = max(16, ms)
      restartCostumeTimer()
    }
  }

  @objc open var CostumesPlaying: Bool {
    get {
      return _costumesPlaying
    }
    set(playing) {
      _costumesPlaying = playing
      restartCostumeTimer()
    }
  }

  @objc open func NextCostume() {
    if !_costumes.isEmpty {
      showCostume((_costume + 1) % _costumes.count)
    }
  }

  @objc open func PlayCostumes(_ costumeNames: String, _ interval: Int32) {
    let next = ImageSprite.splitNames(costumeNames)
    let same = next == _costumes
    let wasPlaying = _costumesPlaying
    _costumeInterval = max(16, interval)
    if !same {
      _costumes = next
      showCostume(0)
    }
    _costumesPlaying = true
    if !same || !wasPlaying {
      restartCostumeTimer()
    }
  }

  @objc open func StopCostumes() {
    _costumesPlaying = false
    _costumeTimer?.invalidate()
    _costumeTimer = nil
  }

  @objc open var FlipHorizontal: Bool {
    get {
      return _flipHorizontal
    }
    set(flip) {
      _flipHorizontal = flip
      updateDisplayLayer()
    }
  }

  @objc open var Image: UIImage {
    get {
      return _image
    }
  }

  @objc open func setMarkOrigin(_ originString: String) {
    let parts = originString.split(",")
    if parts.count == 2 {
      guard let x = Double(parts[0]) else {
        return
      }
      guard let y = Double(parts[1]) else {
        return
      }
      U = x
      Y = y
    }
  }

  @objc open var OriginX: Double {
    get {
      U
    }
    set {
      U = newValue
    }
  }

  @objc open var OriginY: Double {
    get {
      V
    }
    set {
      V = newValue
    }
  }

  @objc open var Rotates: Bool {
    get {
      return _rotates
    }
    set(rotates) {
      if rotates != _rotates {
        _rotates = rotates
        updateDisplayLayer()
        registerChanges()
      }
    }
  }

  @objc open var Animated: Bool {
    get {
      return _gif != nil && DisplayLayer.animation(forKey: gifAnimationKey) != nil && DisplayLayer.speed != 0
    }
    set(animated) {
      _animated = animated
      guard _gif != nil else {
        return
      }
      if animated {
        resumeGifAnimation()
      } else {
        pauseGifAnimation()
      }
    }
  }

  @objc open func ResetAnimation() {
    guard _gif != nil else {
      return
    }
    let wasAnimating = Animated
    stopGifAnimation()
    self.DisplayLayer.contents = _image.cgImage
    if wasAnimating {
      applyGifAnimation()
    }
  }

  override open var Heading: CGFloat {
    get {
      return super.Heading
    }
    set(heading) {
      super.Heading = heading
      if _rotates {
        updateDisplayLayer()
        registerChanges()
      }
    }
  }

  override open var Width: Int32 {
    get {
      return _width
    }
    set(width) {
      _lastSetWidth = width
      updateWidth()
    }
  }

  override open var Height: Int32 {
    get {
      return _height
    }
    set(height) {
      _lastSetHeight = height
      updateHeight()
    }
  }

  //MARK: Methods
  override func updateHeight() {
    if !_canvas.canvasView.Drawn {
      return
    }
    let canvasHeight = _canvas.canvasView.bounds.height
    if _lastSetHeight == kLengthPreferred {
      _height = Int32(min(_image.size.height, canvasHeight))
    } else if _height == kLengthFillParent {
      _height = Int32(canvasHeight)
    } else {
      // pixels
      _height = _lastSetHeight
    }
    _yTop = yOriginToTop(yOrigin: yOrigin)
    updateDisplayLayer()
  }

  override func updateWidth() {
    if !_canvas.canvasView.Drawn {
      return
    }
    let canvasWidth = _canvas.canvasView.bounds.width
    if _lastSetWidth == kLengthPreferred {
      _width = Int32(min(_image.size.width, canvasWidth))
    } else if _lastSetWidth == kLengthFillParent {
      _width = Int32(canvasWidth)
    } else {
      _width = _lastSetWidth
    }
    _xLeft = xOriginToLeft(xOrigin: xOrigin)
    updateDisplayLayer()
  }

  override func updateDisplayLayer() {
    let d = DisplayLayer
    let xCenter = X + (0.5 - u) * Double(Width)
    let yCenter = Y + (0.5 - v) * Double(Height)
    CATransaction.begin()
    CATransaction.setAnimationDuration(0.0)
    var transform = _rotates ? CATransform3DMakeRotation(HeadingRadians, 0, 0, 1.0)
        : CATransform3DMakeRotation(0, 0, 0, 1.0)
    if _flipHorizontal {
      transform = CATransform3DScale(transform, -1, 1, 1)
    }
    DisplayLayer.transform = transform
    d.position = CGPoint(x: xCenter, y: yCenter)
    d.bounds = CGRect(x: xCenter, y: yCenter, width: CGFloat(Width), height: CGFloat(Height))
    CATransaction.commit()
  }

  override var centerVector: Vector2D {
    return rotate(vector: super.centerVector)
  }

  var extremityVectors: [Vector2D] {
    let deltas = [(0.0, 0.0), (1.0, 0.0), (1.0, 1.0), (0.0, 1.0)]
    return deltas.map { (dx, dy) in
      return self.rotate(vector: Vector2D(x: _xLeft + dx * Double(Width), y: _yTop + dy * Double(Height)))
    }
  }

  var normalAxes: [Vector2D] {
    var corners = extremityVectors
    let leftRightEdge = corners[0] - corners[1]
    let topDownEdge = corners[1] - corners[2]
    return [leftRightEdge.normalVector, topDownEdge.normalVector]
  }

  func getMinProjection(_ axis: Vector2D) -> Double {
    let corners = extremityVectors
    let starting: (vector: Vector2D?, d: Double) = (nil, Double.infinity)
    return corners.reduce(starting) { partialResult, v in
      let projMagnitude = Vector2D.dotProduct(axis, v)
      if projMagnitude < partialResult.d {
        return (vector: v, d: projMagnitude)
      } else {
        return partialResult
      }
    }.d
  }

  func getMaxProjection(_ axis: Vector2D) -> Double {
    let corners = extremityVectors
    let starting: (vector: Vector2D?, d: Double) = (nil, -Double.infinity)
    return corners.reduce(starting) { partialResult, v in
      let projMagnitude = Vector2D.dotProduct(axis, v)
      if projMagnitude > partialResult.d {
        return (vector: v, d: projMagnitude)
      } else {
        return partialResult
      }
    }.d
  }

  private func rotate(vector: Vector2D) -> Vector2D {
    if _rotates {
      let origin = Vector2D(x: xOrigin, y: yOrigin)
      var originToPoint = vector - origin
      originToPoint.rotate(radians: HeadingRadians)
      return origin + originToPoint
    } else {
      return vector
    }
  }

  private func applyGifAnimation() {
    guard let gif = _gif else {
      return
    }
    stopGifAnimation()
    let animation = CAKeyframeAnimation(keyPath: "contents")
    animation.values = gif.cgImages
    animation.keyTimes = gif.keyTimes
    animation.duration = gif.duration
    animation.calculationMode = .discrete
    animation.repeatCount = gif.loopCount == 0 ? .infinity : Float(gif.loopCount)
    animation.isRemovedOnCompletion = false
    DisplayLayer.add(animation, forKey: gifAnimationKey)
    if !_animated {
      pauseGifAnimation()
    }
  }

  private func pauseGifAnimation() {
    guard DisplayLayer.animation(forKey: gifAnimationKey) != nil, DisplayLayer.speed != 0 else {
      return
    }
    let pausedTime = DisplayLayer.convertTime(CACurrentMediaTime(), from: nil)
    DisplayLayer.speed = 0
    DisplayLayer.timeOffset = pausedTime
  }

  private func resumeGifAnimation() {
    guard DisplayLayer.animation(forKey: gifAnimationKey) != nil else {
      applyGifAnimation()
      return
    }
    let pausedTime = DisplayLayer.timeOffset
    DisplayLayer.speed = 1
    DisplayLayer.timeOffset = 0
    DisplayLayer.beginTime = 0
    let timeSincePause = DisplayLayer.convertTime(CACurrentMediaTime(), from: nil) - pausedTime
    DisplayLayer.beginTime = timeSincePause
  }

  private func stopGifAnimation() {
    DisplayLayer.removeAnimation(forKey: gifAnimationKey)
    DisplayLayer.speed = 1
    DisplayLayer.timeOffset = 0
    DisplayLayer.beginTime = 0
  }
}
