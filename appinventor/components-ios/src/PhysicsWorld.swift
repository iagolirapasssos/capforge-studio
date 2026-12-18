// -*- mode: swift; swift-mode:basic-offset: 2; -*-
// Copyright 2026 CapForge Studio
// Released under the Apache License, Version 2.0

import UIKit

/// Simple 2D physics for the sprites of a Canvas: gravity, mass, bounciness, friction, collision
/// boxes, solid edges and the solid tiles of a TileMap. Mirrors the Android component.
open class PhysicsWorld: NonvisibleComponent, LifecycleDelegate {
  fileprivate static let dynamicBody = 0
  fileprivate static let staticBody = 1
  fileprivate static let kinematicBody = 2
  private static let slop = 0.5
  private static let correction = 0.8

  fileprivate class Body {
    weak var sprite: Sprite?
    var type = PhysicsWorld.dynamicBody
    var vx = 0.0, vy = 0.0
    var mass = 1.0, invMass = 1.0
    var bounciness = 0.3, friction = 0.2
    var circle = false
    var boxW = -1.0, boxH = -1.0, offX = 0.0, offY = 0.0
    var onGround = false

    init(_ sprite: Sprite?) {
      self.sprite = sprite
      self.circle = sprite is Ball
    }

    func w() -> Double { return boxW > 0 ? boxW : Double(sprite?.Width ?? 0) }
    func h() -> Double { return boxH > 0 ? boxH : Double(sprite?.Height ?? 0) }
    func cx() -> Double {
      guard let s = sprite else { return 0 }
      return Double(s._xLeft) + Double(s.Width) / 2 + offX
    }
    func cy() -> Double {
      guard let s = sprite else { return 0 }
      return Double(s._yTop) + Double(s.Height) / 2 + offY
    }
    func r() -> Double { return min(w(), h()) / 2 }

    func moveBy(_ dx: Double, _ dy: Double) {
      guard let s = sprite, dx != 0 || dy != 0 else { return }
      s.MoveTo(s.X + dx, s.Y + dy)
    }

    func setMass(_ m: Double) {
      mass = m > 0 ? m : 1
      invMass = type == PhysicsWorld.dynamicBody ? 1.0 / mass : 0
    }
  }

  fileprivate final class TileBody: Body {
    var x = 0.0, y = 0.0, tw = 0.0, th = 0.0

    init() {
      super.init(nil)
      type = PhysicsWorld.staticBody
      invMass = 0
      mass = 0
      bounciness = 0
      friction = 0.6
      circle = false
    }

    override func w() -> Double { return tw }
    override func h() -> Double { return th }
    override func cx() -> Double { return x + tw / 2 }
    override func cy() -> Double { return y + th / 2 }
    override func moveBy(_ dx: Double, _ dy: Double) { }
  }

  fileprivate final class MapInfo {
    weak var map: TileMap?
    var version = -1
    var rects = [(Double, Double, Double, Double)]()

    init(_ map: TileMap) {
      self.map = map
    }

    func refresh() {
      guard let map = map, version != map.version else { return }
      version = map.version
      rects.removeAll()
      let cols = map.columns, rows = map.rows, ts = Double(map.tileSize)
      guard cols > 0 && rows > 0 else { return }
      var used = [[Bool]](repeating: [Bool](repeating: false, count: cols), count: rows)
      for y in 0..<rows {
        for x in 0..<cols {
          if used[y][x] || !map.isSolid(map.charAt(x, y)) { continue }
          var x2 = x
          while x2 + 1 < cols && !used[y][x2 + 1] && map.isSolid(map.charAt(x2 + 1, y)) {
            x2 += 1
          }
          var y2 = y
          grow: while y2 + 1 < rows {
            for k in x...x2 {
              if used[y2 + 1][k] || !map.isSolid(map.charAt(k, y2 + 1)) { break grow }
            }
            y2 += 1
          }
          for yy in y...y2 {
            for xx in x...x2 { used[yy][xx] = true }
          }
          rects.append((Double(x) * ts, Double(y) * ts, Double(x2 - x + 1) * ts, Double(y2 - y + 1) * ts))
        }
      }
    }
  }

  private var _bodies = [ObjectIdentifier: Body]()
  private var _order = [ObjectIdentifier]()
  private var _contacts = Set<String>()
  private var _tileContacts = Set<String>()
  private var _maps = [MapInfo]()
  private let _tileBody = TileBody()
  private var _enabled = true
  private var _gravityX = 0.0
  private var _gravityY = 9.8
  private var _pixelsPerMeter = 50.0
  private var _solidEdges = true
  private var _timer: Timer? = nil
  private var _lastTick = CACurrentMediaTime()

  @objc public override init(_ parent: ComponentContainer) {
    super.init(parent)
    start()
  }

  private func start() {
    guard _timer == nil else { return }
    _lastTick = CACurrentMediaTime()
    let timer = Timer(timeInterval: 1.0 / 60.0, repeats: true) { [weak self] _ in
      self?.tick()
    }
    RunLoop.main.add(timer, forMode: .common)
    _timer = timer
  }

  private func tick() {
    let now = CACurrentMediaTime()
    let dt = min(0.05, max(0.001, now - _lastTick))
    _lastTick = now
    if _enabled && !_bodies.isEmpty {
      step(dt / 2)
      step(dt / 2)
    }
  }

  @objc public func onDelete() {
    _timer?.invalidate()
    _timer = nil
  }

  @objc public func onDestroy() {
    _timer?.invalidate()
    _timer = nil
  }

  // MARK: Properties

  @objc open var Enabled: Bool {
    get { return _enabled }
    set(enabled) {
      _enabled = enabled
      _lastTick = CACurrentMediaTime()
    }
  }

  @objc open var GravityY: Double {
    get { return _gravityY }
    set(g) { _gravityY = g }
  }

  @objc open var GravityX: Double {
    get { return _gravityX }
    set(g) { _gravityX = g }
  }

  @objc open var PixelsPerMeter: Double {
    get { return _pixelsPerMeter }
    set(ppm) { _pixelsPerMeter = ppm > 0 ? ppm : 50 }
  }

  @objc open var SolidEdges: Bool {
    get { return _solidEdges }
    set(solid) { _solidEdges = solid }
  }

  // MARK: Methods

  private func body(_ sprite: Sprite) -> Body? {
    return _bodies[ObjectIdentifier(sprite)]
  }

  @objc open func AddBody(_ sprite: Sprite, _ bodyType: String) {
    let id = ObjectIdentifier(sprite)
    let b: Body
    if let existing = _bodies[id] {
      b = existing
    } else {
      b = Body(sprite)
      _bodies[id] = b
      _order.append(id)
    }
    let t = bodyType.trimmingCharacters(in: .whitespaces).lowercased()
    b.type = t.hasPrefix("s") ? PhysicsWorld.staticBody : t.hasPrefix("k") ? PhysicsWorld.kinematicBody : PhysicsWorld.dynamicBody
    b.setMass(b.mass)
    if b.type != PhysicsWorld.kinematicBody {
      b.vx = 0
      b.vy = 0
    }
    sprite.Speed = 0
  }

  @objc open func RemoveBody(_ sprite: Sprite) {
    let id = ObjectIdentifier(sprite)
    _bodies.removeValue(forKey: id)
    _order.removeAll(where: { $0 == id })
  }

  @objc open func Clear() {
    _bodies.removeAll()
    _order.removeAll()
    _contacts.removeAll()
    _tileContacts.removeAll()
  }

  @objc open func AddTileMap(_ tileMap: TileMap) {
    if !_maps.contains(where: { $0.map === tileMap }) {
      _maps.append(MapInfo(tileMap))
    }
  }

  @objc open func RemoveTileMap(_ tileMap: TileMap) {
    _maps.removeAll(where: { $0.map === tileMap })
  }

  @objc open func SetMass(_ sprite: Sprite, _ mass: Double) {
    body(sprite)?.setMass(mass)
  }

  @objc open func SetBounciness(_ sprite: Sprite, _ bounciness: Double) {
    body(sprite)?.bounciness = PhysicsWorld.clamp(bounciness, 0, 1)
  }

  @objc open func SetFriction(_ sprite: Sprite, _ friction: Double) {
    body(sprite)?.friction = PhysicsWorld.clamp(friction, 0, 1)
  }

  @objc open func SetCollisionBox(_ sprite: Sprite, _ shape: String, _ width: Double, _ height: Double,
                                  _ offsetX: Double, _ offsetY: Double) {
    guard let b = body(sprite) else { return }
    b.circle = shape.trimmingCharacters(in: .whitespaces).lowercased().hasPrefix("c")
    b.boxW = width > 0 ? width : -1
    b.boxH = height > 0 ? height : -1
    b.offX = offsetX
    b.offY = offsetY
  }

  @objc open func SetVelocity(_ sprite: Sprite, _ vx: Double, _ vy: Double) {
    guard let b = body(sprite) else { return }
    b.vx = vx
    b.vy = vy
  }

  @objc open func ApplyImpulse(_ sprite: Sprite, _ x: Double, _ y: Double) {
    guard let b = body(sprite), b.type == PhysicsWorld.dynamicBody else { return }
    b.vx += x * b.invMass
    b.vy += y * b.invMass
  }

  @objc open func VelocityX(_ sprite: Sprite) -> Double {
    return body(sprite)?.vx ?? 0
  }

  @objc open func VelocityY(_ sprite: Sprite) -> Double {
    return body(sprite)?.vy ?? 0
  }

  @objc open func IsOnGround(_ sprite: Sprite) -> Bool {
    return body(sprite)?.onGround ?? false
  }

  @objc open func HasBody(_ sprite: Sprite) -> Bool {
    return body(sprite) != nil
  }

  // MARK: Events

  @objc open func Collision(_ spriteA: Sprite, _ spriteB: Sprite) {
    EventDispatcher.dispatchEvent(of: self, called: "Collision", arguments: spriteA, spriteB)
  }

  @objc open func TileTouched(_ sprite: Sprite, _ tileMap: TileMap, _ tile: String, _ column: Int32, _ row: Int32) {
    EventDispatcher.dispatchEvent(of: self, called: "TileTouched", arguments: sprite, tileMap,
                                  tile as NSString, column as NSNumber, row as NSNumber)
  }

  @objc open func HitEdge(_ sprite: Sprite, _ edge: Int32) {
    EventDispatcher.dispatchEvent(of: self, called: "HitEdge", arguments: sprite, edge as NSNumber)
  }

  // MARK: Simulation

  private static func clamp(_ v: Double, _ lo: Double, _ hi: Double) -> Double {
    return v < lo ? lo : v > hi ? hi : v
  }

  private func key(_ a: Body, _ b: Body) -> String {
    let ha = a.sprite.map { ObjectIdentifier($0).hashValue } ?? 0
    let hb = b.sprite.map { ObjectIdentifier($0).hashValue } ?? 0
    return ha < hb ? "\(ha):\(hb)" : "\(hb):\(ha)"
  }

  private func step(_ dt: Double) {
    // Forget bodies whose sprites are gone.
    _order.removeAll(where: { _bodies[$0]?.sprite == nil })
    _bodies = _bodies.filter { $0.value.sprite != nil }
    let list = _order.compactMap { _bodies[$0] }
    let gx = _gravityX * _pixelsPerMeter
    let gy = _gravityY * _pixelsPerMeter
    for b in list {
      b.onGround = false
      if b.type == PhysicsWorld.staticBody { continue }
      if b.type == PhysicsWorld.dynamicBody {
        b.vx += gx * dt
        b.vy += gy * dt
      }
      b.moveBy(b.vx * dt, b.vy * dt)
    }

    var now = Set<String>()
    var started = [(Body, Body)]()
    for i in 0..<list.count {
      let a = list[i]
      for j in (i + 1)..<max(i + 1, list.count) {
        let b = list[j]
        if a.invMass == 0 && b.invMass == 0 { continue }
        guard let sa = a.sprite, let sb = b.sprite, sa.Visible, sb.Visible, sa._canvas === sb._canvas else {
          continue
        }
        if resolve(a, b) {
          let k = key(a, b)
          now.insert(k)
          if !_contacts.contains(k) {
            started.append((a, b))
          }
        }
      }
    }
    _contacts = now

    var tiles = [(Sprite, TileMap, String, Int32, Int32)]()
    if !_maps.isEmpty {
      var nowTiles = Set<String>()
      _maps.removeAll(where: { $0.map == nil })
      for m in _maps { m.refresh() }
      for b in list {
        guard b.type != PhysicsWorld.staticBody, let s = b.sprite, s.Visible else { continue }
        for m in _maps {
          guard let map = m.map, map.canvas === s._canvas else { continue }
          collideWithMap(b, m)
          touchTiles(b, map, &nowTiles, &tiles)
        }
      }
      _tileContacts = nowTiles
    }

    var edges = [(Sprite, Int32)]()
    if _solidEdges {
      for b in list where b.type != PhysicsWorld.staticBody {
        let edge = edgeOf(b)
        if edge != 0, let s = b.sprite {
          edges.append((s, edge))
        }
      }
    }
    for (a, b) in started {
      if let sa = a.sprite, let sb = b.sprite {
        Collision(sa, sb)
      }
    }
    for (s, e) in edges {
      HitEdge(s, e)
    }
    for (s, map, t, c, r) in tiles {
      TileTouched(s, map, t, c, r)
    }
  }

  private func collideWithMap(_ b: Body, _ m: MapInfo) {
    let hw = (b.circle ? b.r() : b.w() / 2) + 1
    let hh = (b.circle ? b.r() : b.h() / 2) + 1
    let left = b.cx() - hw, right = b.cx() + hw, top = b.cy() - hh, bottom = b.cy() + hh
    for r in m.rects {
      if r.0 > right || r.0 + r.2 < left || r.1 > bottom || r.1 + r.3 < top { continue }
      _tileBody.x = r.0
      _tileBody.y = r.1
      _tileBody.tw = r.2
      _tileBody.th = r.3
      _ = resolve(b, _tileBody)
    }
  }

  private func touchTiles(_ b: Body, _ map: TileMap, _ nowTiles: inout Set<String>,
                          _ out: inout [(Sprite, TileMap, String, Int32, Int32)]) {
    guard let s = b.sprite else { return }
    let ts = Double(map.tileSize)
    let hw = (b.circle ? b.r() : b.w() / 2) + 1
    let hh = (b.circle ? b.r() : b.h() / 2) + 1
    let x0 = Int(floor((b.cx() - hw) / ts)), x1 = Int(floor((b.cx() + hw) / ts))
    let y0 = Int(floor((b.cy() - hh) / ts)), y1 = Int(floor((b.cy() + hh) / ts))
    let sid = ObjectIdentifier(s).hashValue
    let mid = ObjectIdentifier(map).hashValue
    guard x1 >= x0, y1 >= y0 else { return }
    for y in y0...y1 {
      for x in x0...x1 {
        let c = map.charAt(x, y)
        if map.isEmpty(c) { continue }
        let k = "\(sid):\(mid):\(x):\(y):\(c)"
        nowTiles.insert(k)
        if !_tileContacts.contains(k) {
          out.append((s, map, String(c), Int32(x + 1), Int32(y + 1)))
        }
      }
    }
  }

  /// Keeps a body inside its world. Returns the edge it hit hard enough, or 0.
  private func edgeOf(_ b: Body) -> Int32 {
    guard let canvas = b.sprite?._canvas else { return 0 }
    let cw = Double(canvas.worldWidth)
    let ch = Double(canvas.worldHeight)
    if cw <= 0 || ch <= 0 { return 0 }
    let hw = b.circle ? b.r() : b.w() / 2
    let hh = b.circle ? b.r() : b.h() / 2
    let cx = b.cx(), cy = b.cy()
    var hit: Int32 = 0
    let e = b.bounciness
    if cx - hw < 0 {
      b.moveBy(hw - cx, 0)
      if b.vx < 0 { hit = b.vx < -20 ? -3 : hit; b.vx = -b.vx * e; b.vy *= 1 - b.friction * 0.1 }
    } else if cx + hw > cw {
      b.moveBy(cw - (cx + hw), 0)
      if b.vx > 0 { hit = b.vx > 20 ? 3 : hit; b.vx = -b.vx * e; b.vy *= 1 - b.friction * 0.1 }
    }
    if cy - hh < 0 {
      b.moveBy(0, hh - cy)
      if b.vy < 0 { hit = b.vy < -20 ? 1 : hit; b.vy = -b.vy * e; b.vx *= 1 - b.friction * 0.1 }
    } else if cy + hh > ch {
      b.moveBy(0, ch - (cy + hh))
      b.onGround = true
      if b.vy > 0 {
        hit = b.vy > 20 ? -1 : hit
        b.vy = b.vy * e > 15 ? -b.vy * e : 0
        b.vx *= 1 - b.friction * 0.1
      }
    }
    return hit
  }

  /// Finds and fixes the overlap of two bodies. Returns true when they touch.
  private func resolve(_ a: Body, _ b: Body) -> Bool {
    let ax = a.cx(), ay = a.cy(), bx = b.cx(), by = b.cy()
    var nx = 0.0, ny = 0.0, pen = 0.0
    if a.circle && b.circle {
      let dx = bx - ax, dy = by - ay
      let rs = a.r() + b.r()
      let d2 = dx * dx + dy * dy
      if d2 >= rs * rs { return false }
      let d = sqrt(d2)
      if d < 1e-6 { nx = 0; ny = 1; pen = rs } else { nx = dx / d; ny = dy / d; pen = rs - d }
    } else if !a.circle && !b.circle {
      let ox = (a.w() + b.w()) / 2 - abs(bx - ax)
      let oy = (a.h() + b.h()) / 2 - abs(by - ay)
      if ox <= 0 || oy <= 0 { return false }
      if ox < oy { nx = bx >= ax ? 1 : -1; ny = 0; pen = ox } else { nx = 0; ny = by >= ay ? 1 : -1; pen = oy }
    } else {
      let flip = !a.circle
      let c = flip ? b : a, q = flip ? a : b
      let cx = c.cx(), cy = c.cy(), qx = q.cx(), qy = q.cy()
      let hw = q.w() / 2, hh = q.h() / 2
      let px = PhysicsWorld.clamp(cx, qx - hw, qx + hw)
      let py = PhysicsWorld.clamp(cy, qy - hh, qy + hh)
      let dx = cx - px, dy = cy - py
      let d2 = dx * dx + dy * dy
      let r = c.r()
      if d2 > r * r { return false }
      var nqx = 0.0, nqy = 0.0
      if d2 > 1e-9 {
        let d = sqrt(d2)
        nqx = dx / d; nqy = dy / d; pen = r - d
      } else {
        let left = cx - (qx - hw), right = qx + hw - cx
        let top = cy - (qy - hh), bottom = qy + hh - cy
        let m = min(min(left, right), min(top, bottom))
        if m == left { nqx = -1 } else if m == right { nqx = 1 } else if m == top { nqy = -1 } else { nqy = 1 }
        pen = r + m
      }
      if flip { nx = nqx; ny = nqy } else { nx = -nqx; ny = -nqy }
    }

    let inv = a.invMass + b.invMass
    if ny > 0.5 { a.onGround = true } else if ny < -0.5 { b.onGround = true }
    if inv == 0 { return true }
    let corr = max(pen - PhysicsWorld.slop, 0) / inv * PhysicsWorld.correction
    a.moveBy(-nx * corr * a.invMass, -ny * corr * a.invMass)
    b.moveBy(nx * corr * b.invMass, ny * corr * b.invMass)

    var rvx = b.vx - a.vx, rvy = b.vy - a.vy
    let vn = rvx * nx + rvy * ny
    if vn > 0 { return true }
    var e = min(a.bounciness, b.bounciness)
    if -vn < 30 { e = 0 }
    let j = -(1 + e) * vn / inv
    a.vx -= j * nx * a.invMass; a.vy -= j * ny * a.invMass
    b.vx += j * nx * b.invMass; b.vy += j * ny * b.invMass

    rvx = b.vx - a.vx; rvy = b.vy - a.vy
    var tx = rvx - (rvx * nx + rvy * ny) * nx
    var ty = rvy - (rvx * nx + rvy * ny) * ny
    let tl = sqrt(tx * tx + ty * ty)
    if tl > 1e-6 {
      tx /= tl; ty /= tl
      var jt = -(rvx * tx + rvy * ty) / inv
      let mu = sqrt(a.friction * b.friction)
      jt = PhysicsWorld.clamp(jt, -j * mu, j * mu)
      a.vx -= jt * tx * a.invMass; a.vy -= jt * ty * a.invMass
      b.vx += jt * tx * b.invMass; b.vy += jt * ty * b.invMass
    }
    return true
  }
}
