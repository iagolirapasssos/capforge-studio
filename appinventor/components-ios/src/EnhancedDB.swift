// -*- mode: swift; swift-mode:basic-offset: 2; -*-
// Copyright 2026 CapForge Studio
// Released under the Apache License, Version 2.0
// http://www.apache.org/licenses/LICENSE-2.0

import Foundation
import SQLite

/// A database on the phone with tables, JSON export and import. It mirrors the Android EnhancedDB.
open class EnhancedDB: NonvisibleComponent {
  fileprivate var _db: Connection?
  fileprivate var _databaseName = "EnhancedDB"
  fileprivate var _table = "data"

  public override init(_ parent: ComponentContainer) {
    super.init(parent)
  }

  fileprivate static func validTable(_ name: String) -> Bool {
    return name.range(of: "^[A-Za-z_][A-Za-z0-9_]{0,63}$", options: .regularExpression) != nil
  }

  fileprivate func quoted(_ name: String) -> String {
    return "\"" + name + "\""
  }

  fileprivate func db(_ function: String) -> Connection? {
    if let db = _db {
      return db
    }
    let path = _form?.application?.assetManager.pathForPrivateAsset(_databaseName + ".sqlite") ?? ""
    do {
      let db = try Connection(path)
      try db.run("CREATE TABLE IF NOT EXISTS \(quoted(_table)) (tag TEXT PRIMARY KEY, value TEXT)")
      _db = db
      return db
    } catch {
      ErrorOccurred(function, "Could not open the database: \(error.localizedDescription)")
      return nil
    }
  }

  fileprivate func fromJson(_ stored: String) -> AnyObject {
    if let v = try? getObjectFromJson(stored) {
      return v
    }
    return stored as NSString
  }

  // MARK: Properties

  @objc open var DatabaseName: String {
    get { return _databaseName }
    set(value) {
      var n = value.trimmingCharacters(in: .whitespaces)
      if n.hasSuffix(".db") {
        n = String(n.dropLast(3))
      }
      guard n.range(of: "^[A-Za-z0-9_.-]{1,80}$", options: .regularExpression) != nil else {
        ErrorOccurred("DatabaseName", "The database name can only have letters, digits, . _ and -.")
        return
      }
      if n != _databaseName {
        _databaseName = n
        _db = nil
      }
    }
  }

  @objc open var Table: String {
    get { return _table }
    set(value) {
      guard EnhancedDB.validTable(value) else {
        ErrorOccurred("Table", "The table name \"\(value)\" can only have letters, digits and _ and cannot start with a digit.")
        return
      }
      _table = value
      if let db = _db {
        _ = try? db.run("CREATE TABLE IF NOT EXISTS \(quoted(_table)) (tag TEXT PRIMARY KEY, value TEXT)")
      }
    }
  }

  // MARK: Methods

  @objc open func InitializeDB(_ dbName: String) {
    DatabaseName = dbName
    _ = db("InitializeDB")
  }

  @objc open func SetTable(_ tableName: String) {
    Table = tableName
  }

  @objc open func SetValue(_ tag: String, _ value: AnyObject) {
    guard let db = db("SetValue") else { return }
    do {
      let json = try getJsonRepresentation(value)
      try db.run("INSERT OR REPLACE INTO \(quoted(_table)) (tag, value) VALUES (?, ?)", tag, json)
    } catch {
      ErrorOccurred("SetValue", error.localizedDescription)
    }
  }

  @objc open func GetValue(_ tag: String, _ valueIfTagNotThere: AnyObject) -> AnyObject {
    guard let db = db("GetValue") else { return valueIfTagNotThere }
    do {
      for row in try db.prepare("SELECT value FROM \(quoted(_table)) WHERE tag = ?", tag) {
        if let s = row[0] as? String {
          return fromJson(s)
        }
      }
    } catch {
      ErrorOccurred("GetValue", error.localizedDescription)
    }
    return valueIfTagNotThere
  }

  @objc open func Exists(_ tag: String) -> Bool {
    guard let db = db("Exists") else { return false }
    let n = (try? db.scalar("SELECT COUNT(*) FROM \(quoted(_table)) WHERE tag = ?", tag)) as? Int64
    return (n ?? 0) > 0
  }

  @objc open func GetAllKeys() -> [String] {
    guard let db = db("GetAllKeys") else { return [] }
    var keys = [String]()
    do {
      for row in try db.prepare("SELECT tag FROM \(quoted(_table)) ORDER BY tag") {
        if let k = row[0] as? String { keys.append(k) }
      }
    } catch {
      ErrorOccurred("GetAllKeys", error.localizedDescription)
    }
    return keys
  }

  @objc open func Count() -> Int32 {
    guard let db = db("Count") else { return 0 }
    let n = (try? db.scalar("SELECT COUNT(*) FROM \(quoted(_table))")) as? Int64
    return Int32(n ?? 0)
  }

  @objc open func Remove(_ tag: String) {
    guard let db = db("Remove") else { return }
    do {
      try db.run("DELETE FROM \(quoted(_table)) WHERE tag = ?", tag)
    } catch {
      ErrorOccurred("Remove", error.localizedDescription)
    }
  }

  @objc open func ClearDB() {
    guard let db = db("ClearDB") else { return }
    do {
      try db.run("DELETE FROM \(quoted(_table))")
    } catch {
      ErrorOccurred("ClearDB", error.localizedDescription)
    }
  }

  @objc open func GetTables() -> [String] {
    guard let db = db("GetTables") else { return [] }
    var names = [String]()
    do {
      for row in try db.prepare("SELECT name FROM sqlite_master WHERE type='table' AND name NOT LIKE 'sqlite_%' ORDER BY name") {
        if let n = row[0] as? String { names.append(n) }
      }
    } catch {
      ErrorOccurred("GetTables", error.localizedDescription)
    }
    return names
  }

  @objc open func DeleteTable(_ tableName: String) {
    guard EnhancedDB.validTable(tableName) else {
      ErrorOccurred("DeleteTable", "The table name \"\(tableName)\" is not valid.")
      return
    }
    guard let db = db("DeleteTable") else { return }
    do {
      try db.run("DROP TABLE IF EXISTS \(quoted(tableName))")
      if tableName == _table {
        try db.run("CREATE TABLE IF NOT EXISTS \(quoted(_table)) (tag TEXT PRIMARY KEY, value TEXT)")
      }
    } catch {
      ErrorOccurred("DeleteTable", error.localizedDescription)
    }
  }

  @objc open func ExportDB() -> String {
    guard let db = db("ExportDB") else { return "{}" }
    var out = [String: Any]()
    do {
      for row in try db.prepare("SELECT tag, value FROM \(quoted(_table))") {
        guard let k = row[0] as? String, let s = row[1] as? String else { continue }
        if let data = s.data(using: .utf8),
           let v = try? JSONSerialization.jsonObject(with: data, options: [.allowFragments]) {
          out[k] = v
        } else {
          out[k] = s
        }
      }
      let data = try JSONSerialization.data(withJSONObject: out, options: [.sortedKeys])
      return String(data: data, encoding: .utf8) ?? "{}"
    } catch {
      ErrorOccurred("ExportDB", error.localizedDescription)
      return "{}"
    }
  }

  @objc open func ImportDB(_ jsonData: String) -> Int32 {
    guard let db = db("ImportDB") else { return 0 }
    guard let data = jsonData.data(using: .utf8),
          let json = (try? JSONSerialization.jsonObject(with: data)) as? [String: Any] else {
      ErrorOccurred("ImportDB", "The text is not a JSON object.")
      return 0
    }
    var count: Int32 = 0
    do {
      try db.transaction {
        for (k, v) in json {
          let text: String
          if JSONSerialization.isValidJSONObject(v),
             let d = try? JSONSerialization.data(withJSONObject: v) {
            text = String(data: d, encoding: .utf8) ?? "\"\""
          } else if let s = v as? String,
                    let d = try? JSONSerialization.data(withJSONObject: [s]),
                    let arr = String(data: d, encoding: .utf8) {
            text = String(arr.dropFirst().dropLast())
          } else if v is NSNull {
            text = "null"
          } else {
            text = "\(v)"
          }
          try db.run("INSERT OR REPLACE INTO \(quoted(_table)) (tag, value) VALUES (?, ?)", k, text)
          count += 1
        }
      }
    } catch {
      ErrorOccurred("ImportDB", error.localizedDescription)
      return 0
    }
    return count
  }

  // MARK: Events

  @objc open func ErrorOccurred(_ function: String, _ message: String) {
    EventDispatcher.dispatchEvent(of: self, called: "ErrorOccurred",
                                  arguments: function as NSString, message as NSString)
  }
}
