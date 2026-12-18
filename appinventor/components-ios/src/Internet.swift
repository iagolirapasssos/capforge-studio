// -*- mode: swift; swift-mode:basic-offset: 2; -*-
// Copyright 2026 CapForge Studio
// Released under the Apache License, Version 2.0
// http://www.apache.org/licenses/LICENSE-2.0

import Foundation
import Network

/// Tells whether the phone is online and how. Mirrors the Android Internet component.
open class Internet: NonvisibleComponent, LifecycleDelegate {
  private var monitor: NWPathMonitor?
  private var path: NWPath?
  private var _monitorChanges = true
  private var lastConnected = false
  private var lastType = "none"
  private let queue = DispatchQueue(label: "capforge.internet")

  @objc public override init(_ parent: ComponentContainer) {
    super.init(parent)
    start()
  }

  // MARK: Properties

  @objc open var MonitorChanges: Bool {
    get { return _monitorChanges }
    set {
      _monitorChanges = newValue
    }
  }

  @objc open var IsConnected: Bool {
    return path?.status == .satisfied
  }

  @objc open var IsValidated: Bool {
    return path?.status == .satisfied
  }

  @objc open var ConnectionType: String {
    return kind(of: path)
  }

  @objc open var IsWifi: Bool {
    return ConnectionType == "wifi"
  }

  @objc open var IsMobile: Bool {
    return ConnectionType == "mobile"
  }

  @objc open var IsMetered: Bool {
    return path?.isExpensive ?? false
  }

  @objc open var IsRoaming: Bool {
    return false
  }

  @objc open var DownloadSpeedKbps: Int32 {
    return 0
  }

  @objc open var UploadSpeedKbps: Int32 {
    return 0
  }

  @objc open var WifiSignalLevel: Int32 {
    return 0
  }

  @objc open var WifiSignalStrength: Int32 {
    return 0
  }

  @objc open var OperatorName: String {
    return ""
  }

  // MARK: Methods

  @objc open func Ping(_ url: String) {
    let target = url.trimmingCharacters(in: .whitespaces).isEmpty ? "https://www.google.com"
        : url.trimmingCharacters(in: .whitespaces)
    guard let u = URL(string: target) else {
      PingResult(target, false, -1)
      return
    }
    var request = URLRequest(url: u)
    request.httpMethod = "HEAD"
    request.timeoutInterval = 10
    let start = Date()
    URLSession.shared.dataTask(with: request) { (_: Data?, response: URLResponse?, error: Error?) -> Void in
      let ok = error == nil && response != nil
      let ms = ok ? Int32(Date().timeIntervalSince(start) * 1000) : -1
      DispatchQueue.main.async {
        self.PingResult(target, ok, ms)
      }
    }.resume()
  }

  @objc open func CheckNow() {
    lastConnected = IsConnected
    lastType = ConnectionType
    ConnectionChanged(lastConnected, lastType)
  }

  // MARK: Events

  @objc open func ConnectionChanged(_ isConnected: Bool, _ connectionType: String) {
    EventDispatcher.dispatchEvent(of: self, called: "ConnectionChanged",
                                  arguments: isConnected as AnyObject, connectionType as AnyObject)
  }

  @objc open func PingResult(_ url: String, _ reachable: Bool, _ milliseconds: Int32) {
    EventDispatcher.dispatchEvent(of: self, called: "PingResult", arguments: url as AnyObject,
                                  reachable as AnyObject, milliseconds as AnyObject)
  }

  // MARK: Private

  private func kind(of path: NWPath?) -> String {
    guard let path = path, path.status == .satisfied else {
      return "none"
    }
    if path.usesInterfaceType(.other) && path.availableInterfaces.contains(where: { (i: NWInterface) -> Bool in
      return i.name.hasPrefix("utun") || i.name.hasPrefix("ipsec")
    }) {
      return "vpn"
    }
    if path.usesInterfaceType(.wifi) {
      return "wifi"
    }
    if path.usesInterfaceType(.cellular) {
      return "mobile"
    }
    if path.usesInterfaceType(.wiredEthernet) {
      return "ethernet"
    }
    return "other"
  }

  private func start() {
    if monitor != nil {
      return
    }
    let m = NWPathMonitor()
    m.pathUpdateHandler = { [weak self] (newPath: NWPath) -> Void in
      DispatchQueue.main.async {
        guard let self = self else {
          return
        }
        let first = self.path == nil
        self.path = newPath
        let now = self.IsConnected
        let kind = self.ConnectionType
        if first {
          self.lastConnected = now
          self.lastType = kind
        } else if self._monitorChanges && (now != self.lastConnected || kind != self.lastType) {
          self.lastConnected = now
          self.lastType = kind
          self.ConnectionChanged(now, kind)
        }
      }
    }
    m.start(queue: queue)
    monitor = m
  }

  @objc public func onDelete() {
    monitor?.cancel()
    monitor = nil
  }

  @objc public func onDestroy() {
    monitor?.cancel()
    monitor = nil
  }
}
