// -*- mode: swift; swift-mode:basic-offset: 2; -*-
// Copyright 2026 CapForge Studio
// Released under the Apache License, Version 2.0

import UIKit

/// A grid of tiles drawn on a Canvas for building game levels. Mirrors the Android component.
open class TileMap: NonvisibleComponent {
  private static let empty: Character = "."

  private weak var _canvas: Canvas? = nil
  private var _tileSize: Int32 = 32
  private var _tilesText = ""
  private var _solidText = ""
  private var _visible = true
  private var _grid = [[Character]]()
  private var _columns = 0
  private var _sources = [Character: String]()
  private var _colors = [Character: CGColor]()
  private var _images = [Character: CGImage]()
  private var _solid = Set<Character>()
  private var _shown = [Int: CALayer]()
  private var _pool = [CALayer]()
  @objc var version = 0
  @objc let tileLayer = CALayer()

  @objc public override init(_ parent: ComponentContainer) {
    super.init(parent)
    tileLayer.zPosition = -1000
    tileLayer.masksToBounds = false
  }

  // MARK: Properties

  @objc open var Canvas: Canvas? {
    get {
      return _canvas
    }
    set(canvas) {
      _canvas?.removeTileMap(self)
      _canvas = canvas
      canvas?.addTileMap(self)
    }
  }

  @objc open var TileSize: Int32 {
    get {
      return _tileSize
    }
    set(size) {
      _tileSize = max(1, size)
      changed(clearAll: true)
    }
  }

  @objc open var Tiles: String {
    get {
      return _tilesText
    }
    set(tiles) {
      _tilesText = tiles
      _sources.removeAll()
      _colors.removeAll()
      _images.removeAll()
      for part in tiles.split(whereSeparator: { $0 == ";" || $0 == "\n" }) {
        guard let eq = part.firstIndex(of: "=") else {
          continue
        }
        let key = part[..<eq].trimmingCharacters(in: .whitespaces)
        let value = part[part.index(after: eq)...].trimmingCharacters(in: .whitespaces)
        guard key.count == 1, !value.isEmpty, let c = key.first else {
          continue
        }
        if let color = TileMap.parseColor(value) {
          _colors[c] = color
        } else {
          _sources[c] = value
        }
      }
      changed(clearAll: true)
    }
  }

  @objc open var SolidTiles: String {
    get {
      return _solidText
    }
    set(tiles) {
      _solidText = tiles
      _solid = Set(tiles.filter { !$0.isWhitespace && $0 != "," && $0 != ";" })
      version += 1
    }
  }

  @objc open var Map: String {
    get {
      return _grid.map { String($0) }.joined(separator: "\n")
    }
    set(map) {
      var rows = map.replacingOccurrences(of: "\r", with: "")
        .split(omittingEmptySubsequences: false, whereSeparator: { $0 == "\n" || $0 == "/" || $0 == "|" })
        .map { Array($0) }
      while let last = rows.last, last.allSatisfy({ $0 == " " }) {
        rows.removeLast()
      }
      _columns = rows.map { $0.count }.max() ?? 0
      _grid = rows.map { row in
        (0..<_columns).map { x in
          let c = x < row.count ? row[x] : TileMap.empty
          return c == " " ? TileMap.empty : c
        }
      }
      changed(clearAll: true)
    }
  }

  @objc open var Visible: Bool {
    get {
      return _visible
    }
    set(visible) {
      _visible = visible
      tileLayer.isHidden = !visible
    }
  }

  @objc open var Columns: Int32 {
    return Int32(_columns)
  }

  @objc open var Rows: Int32 {
    return Int32(_grid.count)
  }

  @objc open var MapWidth: Int32 {
    return Int32(_columns) * _tileSize
  }

  @objc open var MapHeight: Int32 {
    return Int32(_grid.count) * _tileSize
  }

  // MARK: Methods

  @objc open func GetTile(_ column: Int32, _ row: Int32) -> String {
    let c = charAt(Int(column) - 1, Int(row) - 1)
    return c == TileMap.empty ? "" : String(c)
  }

  @objc open func SetTile(_ column: Int32, _ row: Int32, _ tile: String) {
    let x = Int(column) - 1, y = Int(row) - 1
    guard y >= 0, y < _grid.count, x >= 0, x < _columns else {
      return
    }
    let c = tile.first ?? TileMap.empty
    _grid[y][x] = c == " " ? TileMap.empty : c
    changed(clearAll: false, column: x, row: y)
  }

  @objc open func TileAt(_ x: Double, _ y: Double) -> String {
    return GetTile(ColumnAt(x), RowAt(y))
  }

  @objc open func IsSolidAt(_ x: Double, _ y: Double) -> Bool {
    return isSolid(charAt(Int(ColumnAt(x)) - 1, Int(RowAt(y)) - 1))
  }

  @objc open func ColumnAt(_ x: Double) -> Int32 {
    return Int32(floor(x / Double(_tileSize))) + 1
  }

  @objc open func RowAt(_ y: Double) -> Int32 {
    return Int32(floor(y / Double(_tileSize))) + 1
  }

  @objc open func TileX(_ column: Int32) -> Int32 {
    return (column - 1) * _tileSize
  }

  @objc open func TileY(_ row: Int32) -> Int32 {
    return (row - 1) * _tileSize
  }

  @objc open func FindTiles(_ tile: String) -> YailList<AnyObject> {
    var out = [AnyObject]()
    if let t = tile.first {
      for (y, row) in _grid.enumerated() {
        for (x, c) in row.enumerated() where c == t {
          out.append(YailList<AnyObject>(array: [(x + 1) as NSNumber, (y + 1) as NSNumber]))
        }
      }
    }
    return YailList<AnyObject>(array: out)
  }

  @objc open func CountTiles(_ tile: String) -> Int32 {
    guard let t = tile.first else {
      return 0
    }
    return Int32(_grid.reduce(0) { $0 + $1.filter { $0 == t }.count })
  }

  @objc open func ReplaceTiles(_ tile: String, _ newTile: String) {
    guard let from = tile.first else {
      return
    }
    let to = newTile.first ?? TileMap.empty
    _grid = _grid.map { row in row.map { $0 == from ? to : $0 } }
    changed(clearAll: true)
  }

  @objc open func LoadMapFile(_ fileName: String) {
    let path = AssetManager.shared.pathForExistingFileAsset(fileName)
    if !path.isEmpty, let text = try? String(contentsOfFile: path, encoding: .utf8) {
      Map = text
    } else {
      _form?.dispatchErrorOccurredEvent(self, "LoadMapFile", 2101, fileName)
    }
  }

  @objc open func FitWorldToMap() {
    _canvas?.WorldWidth = MapWidth
    _canvas?.WorldHeight = MapHeight
  }

  // MARK: Used by Canvas and PhysicsWorld

  var tileSize: Int {
    return Int(_tileSize)
  }

  var columns: Int {
    return _columns
  }

  var rows: Int {
    return _grid.count
  }

  var canvas: Canvas? {
    return _canvas
  }

  func charAt(_ x: Int, _ y: Int) -> Character {
    guard y >= 0, y < _grid.count, x >= 0, x < _columns else {
      return TileMap.empty
    }
    return _grid[y][x]
  }

  func isSolid(_ c: Character) -> Bool {
    return c != TileMap.empty && _solid.contains(c)
  }

  func isEmpty(_ c: Character) -> Bool {
    return c == TileMap.empty
  }

  private func changed(clearAll: Bool, column: Int = -1, row: Int = -1) {
    version += 1
    if clearAll {
      for (_, layer) in _shown {
        layer.removeFromSuperlayer()
        _pool.append(layer)
      }
      _shown.removeAll()
    } else if let layer = _shown[key(column, row)] {
      layer.removeFromSuperlayer()
      _pool.append(layer)
      _shown.removeValue(forKey: key(column, row))
    }
    refreshTiles()
  }

  private func key(_ x: Int, _ y: Int) -> Int {
    return y * 100000 + x
  }

  private static func parseColor(_ v: String) -> CGColor? {
    guard v.hasPrefix("#"), v.count == 7 || v.count == 9,
          let n = UInt64(v.dropFirst(), radix: 16) else {
      return nil
    }
    let a, r, g, b: CGFloat
    if v.count == 7 {
      a = 1
      r = CGFloat((n >> 16) & 0xFF) / 255
      g = CGFloat((n >> 8) & 0xFF) / 255
      b = CGFloat(n & 0xFF) / 255
    } else {
      a = CGFloat((n >> 24) & 0xFF) / 255
      r = CGFloat((n >> 16) & 0xFF) / 255
      g = CGFloat((n >> 8) & 0xFF) / 255
      b = CGFloat(n & 0xFF) / 255
    }
    return UIColor(red: r, green: g, blue: b, alpha: a).cgColor
  }

  private func image(for c: Character) -> CGImage? {
    if let img = _images[c] {
      return img
    }
    guard let path = _sources[c], let ui = AssetManager.shared.imageFromPath(path: path) else {
      return nil
    }
    _images[c] = ui.cgImage
    return ui.cgImage
  }

  /// Shows a layer for each tile inside the camera's view and recycles the others.
  @objc func refreshTiles() {
    guard let canvas = _canvas else {
      return
    }
    CATransaction.begin()
    CATransaction.setDisableActions(true)
    let ts = CGFloat(_tileSize)
    let camX = canvas.cameraX, camY = canvas.cameraY
    let x0 = max(0, Int(floor(camX / ts)))
    let y0 = max(0, Int(floor(camY / ts)))
    let x1 = min(_columns - 1, Int(floor((camX + canvas.visibleWidth) / ts)))
    let y1 = min(_grid.count - 1, Int(floor((camY + canvas.visibleHeight) / ts)))
    var wanted = Set<Int>()
    if x1 >= x0 && y1 >= y0 {
      for y in y0...y1 {
        for x in x0...x1 {
          let c = _grid[y][x]
          if c == TileMap.empty {
            continue
          }
          let color = _colors[c]
          let img = color == nil ? image(for: c) : nil
          if color == nil && img == nil {
            continue
          }
          let k = key(x, y)
          wanted.insert(k)
          if _shown[k] != nil {
            continue
          }
          let layer = _pool.popLast() ?? CALayer()
          layer.frame = CGRect(x: CGFloat(x) * ts, y: CGFloat(y) * ts, width: ts, height: ts)
          layer.backgroundColor = color
          layer.contents = img
          layer.contentsGravity = .resize
          layer.magnificationFilter = .nearest
          tileLayer.addSublayer(layer)
          _shown[k] = layer
        }
      }
    }
    for (k, layer) in _shown where !wanted.contains(k) {
      layer.removeFromSuperlayer()
      _pool.append(layer)
      _shown.removeValue(forKey: k)
    }
    CATransaction.commit()
  }
}
