// -*- mode: swift; swift-mode:basic-offset: 2; -*-
// Copyright 2026 CapForge Studio
// Released under the Apache License, Version 2.0
// http://www.apache.org/licenses/LICENSE-2.0

import Foundation
import UIKit
import CoreMotion
import os

/// Reads the phone's details for maintenance apps. Mirrors the Android DeviceInfo component.
open class DeviceInfo: NonvisibleComponent, LifecycleDelegate {
  private var _monitorBattery = true
  private var _keepScreenOn = false
  private var _hideBars = false
  private var _brightness: Int32 = -1
  private var lastLevel: Int32 = -1
  private var lastCharging = false
  private var observing = false

  @objc public override init(_ parent: ComponentContainer) {
    super.init(parent)
    startBattery()
  }

  // MARK: Device

  @objc open var Manufacturer: String { return "Apple" }
  @objc open var Brand: String { return "Apple" }

  @objc open var Model: String {
    var info = utsname()
    uname(&info)
    let mirror = Mirror(reflecting: info.machine)
    return mirror.children.reduce("") { (acc: String, e: Mirror.Child) -> String in
      guard let v = e.value as? Int8, v != 0 else {
        return acc
      }
      return acc + String(UnicodeScalar(UInt8(v)))
    }
  }

  @objc open var DeviceCode: String { return UIDevice.current.model }
  @objc open var Platform: String { return "ios" }
  @objc open var SystemVersion: String { return UIDevice.current.systemVersion }
  @objc open var ApiLevel: Int32 { return Int32(ProcessInfo.processInfo.operatingSystemVersion.majorVersion) }
  @objc open var SecurityPatch: String { return "" }

  @objc open var IsEmulator: Bool {
    #if targetEnvironment(simulator)
    return true
    #else
    return false
    #endif
  }

  @objc open var ProcessorCores: Int32 { return Int32(ProcessInfo.processInfo.processorCount) }
  @objc open var ProcessorArchitecture: String { return "arm64" }
  @objc open var UptimeSeconds: Int64 { return Int64(ProcessInfo.processInfo.systemUptime) }

  @objc open var Language: String {
    return Locale.preferredLanguages.first ?? Locale.current.identifier
  }

  @objc open var TimeZone: String { return NSTimeZone.local.identifier }

  // MARK: Battery

  @objc open var MonitorBattery: Bool {
    get { return _monitorBattery }
    set {
      _monitorBattery = newValue
      if newValue {
        startBattery()
      } else {
        stopBattery()
      }
    }
  }

  @objc open var BatteryLevel: Int32 {
    UIDevice.current.isBatteryMonitoringEnabled = true
    let l = UIDevice.current.batteryLevel
    return l < 0 ? 0 : Int32((l * 100).rounded())
  }

  @objc open var IsCharging: Bool {
    UIDevice.current.isBatteryMonitoringEnabled = true
    let s = UIDevice.current.batteryState
    return s == .charging || s == .full
  }

  @objc open var ChargingSource: String { return IsCharging ? "ac" : "none" }
  @objc open var BatteryTemperature: Double { return 0 }
  @objc open var BatteryVoltage: Double { return 0 }

  @objc open var BatteryHealth: String {
    switch ProcessInfo.processInfo.thermalState {
    case .serious, .critical: return "overheat"
    default: return "unknown"
    }
  }

  @objc open var BatteryTechnology: String { return "Li-ion" }
  @objc open var BatteryCycleCount: Int32 { return -1 }

  // MARK: Memory and storage

  @objc open var TotalMemoryMB: Int64 {
    return Int64(ProcessInfo.processInfo.physicalMemory / (1024 * 1024))
  }

  @objc open var AvailableMemoryMB: Int64 {
    return Int64(os_proc_available_memory() / (1024 * 1024))
  }

  @objc open var IsLowMemory: Bool {
    return AvailableMemoryMB < 200
  }

  @objc open var TotalStorageMB: Int64 {
    let attrs = try? FileManager.default.attributesOfFileSystem(forPath: NSHomeDirectory())
    return ((attrs?[.systemSize] as? NSNumber)?.int64Value ?? 0) / (1024 * 1024)
  }

  @objc open var FreeStorageMB: Int64 {
    let url = URL(fileURLWithPath: NSHomeDirectory())
    if let values = try? url.resourceValues(forKeys: [.volumeAvailableCapacityForImportantUsageKey]),
       let free = values.volumeAvailableCapacityForImportantUsage {
      return free / (1024 * 1024)
    }
    let attrs = try? FileManager.default.attributesOfFileSystem(forPath: NSHomeDirectory())
    return ((attrs?[.systemFreeSize] as? NSNumber)?.int64Value ?? 0) / (1024 * 1024)
  }

  // MARK: Screen

  @objc open var ScreenWidthPixels: Int32 { return Int32(UIScreen.main.nativeBounds.width) }
  @objc open var ScreenHeightPixels: Int32 { return Int32(UIScreen.main.nativeBounds.height) }
  @objc open var ScreenDpi: Int32 { return Int32(UIScreen.main.scale * 163) }

  @objc open var ScreenInches: Double {
    let w = Double(UIScreen.main.nativeBounds.width) / Double(ScreenDpi)
    let h = Double(UIScreen.main.nativeBounds.height) / Double(ScreenDpi)
    return ((w * w + h * h).squareRoot() * 10).rounded() / 10
  }

  @objc open var RefreshRate: Int32 { return Int32(UIScreen.main.maximumFramesPerSecond) }

  @objc open var KeepScreenOn: Bool {
    get { return _keepScreenOn }
    set {
      _keepScreenOn = newValue
      UIApplication.shared.isIdleTimerDisabled = newValue
    }
  }

  @objc open var ScreenBrightness: Int32 {
    get {
      return _brightness < 0 ? -1 : Int32((UIScreen.main.brightness * 100).rounded())
    }
    set {
      _brightness = newValue
      if newValue >= 0 {
        UIScreen.main.brightness = CGFloat(min(100, max(1, newValue))) / 100
      }
    }
  }

  @objc open var HideSystemBars: Bool {
    get { return _hideBars }
    set {
      _hideBars = newValue
      _form?.ShowStatusBar = !newValue
    }
  }

  // MARK: Methods

  @objc open func Sensors() -> [String] {
    var names: [String] = []
    let motion = CMMotionManager()
    if motion.isAccelerometerAvailable { names.append("Accelerometer") }
    if motion.isGyroAvailable { names.append("Gyroscope") }
    if motion.isMagnetometerAvailable { names.append("Magnetometer") }
    if CMAltimeter.isRelativeAltitudeAvailable() { names.append("Barometer") }
    if CMPedometer.isStepCountingAvailable() { names.append("Step counter") }
    names.append("Proximity")
    names.append("Ambient light")
    return names
  }

  @objc open func HasSensor(_ kind: String) -> Bool {
    let k = kind.trimmingCharacters(in: .whitespaces).lowercased()
    let motion = CMMotionManager()
    switch k {
    case "accelerometer": return motion.isAccelerometerAvailable
    case "gyroscope": return motion.isGyroAvailable
    case "magnetometer", "compass": return motion.isMagnetometerAvailable
    case "pressure", "barometer": return CMAltimeter.isRelativeAltitudeAvailable()
    case "stepcounter": return CMPedometer.isStepCountingAvailable()
    case "proximity", "light": return true
    default: return false
    }
  }

  @objc open func Report() -> String {
    var lines: [String] = []
    lines.append("Manufacturer: \(Manufacturer)")
    lines.append("Model: \(Model)")
    lines.append("System: iOS \(SystemVersion)")
    lines.append("Processor: \(ProcessorCores) cores, \(ProcessorArchitecture)")
    lines.append("Memory: \(AvailableMemoryMB) / \(TotalMemoryMB) MB free")
    lines.append("Storage: \(FreeStorageMB) / \(TotalStorageMB) MB free")
    lines.append("Battery: \(BatteryLevel)%\(IsCharging ? ", charging" : "")")
    lines.append("Screen: \(ScreenWidthPixels) x \(ScreenHeightPixels) px, \(ScreenDpi) dpi, \(ScreenInches) in, \(RefreshRate) Hz")
    lines.append("Uptime: \(UptimeSeconds / 3600) h \((UptimeSeconds / 60) % 60) min")
    lines.append("Language: \(Language), \(TimeZone)")
    return lines.joined(separator: "\n")
  }

  // MARK: Events

  @objc open func BatteryChanged(_ level: Int32, _ isCharging: Bool) {
    EventDispatcher.dispatchEvent(of: self, called: "BatteryChanged",
                                  arguments: level as AnyObject, isCharging as AnyObject)
  }

  // MARK: Private

  @objc private func batteryUpdated() {
    let level = BatteryLevel
    let charging = IsCharging
    if level != lastLevel || charging != lastCharging {
      lastLevel = level
      lastCharging = charging
      BatteryChanged(level, charging)
    }
  }

  private func startBattery() {
    if !_monitorBattery || observing {
      return
    }
    UIDevice.current.isBatteryMonitoringEnabled = true
    lastLevel = BatteryLevel
    lastCharging = IsCharging
    NotificationCenter.default.addObserver(self, selector: #selector(batteryUpdated),
        name: UIDevice.batteryLevelDidChangeNotification, object: nil)
    NotificationCenter.default.addObserver(self, selector: #selector(batteryUpdated),
        name: UIDevice.batteryStateDidChangeNotification, object: nil)
    observing = true
  }

  private func stopBattery() {
    if observing {
      NotificationCenter.default.removeObserver(self)
      observing = false
    }
  }

  @objc public func onResume() {
    startBattery()
  }

  @objc public func onPause() {
    stopBattery()
  }

  @objc public func onDelete() {
    stopBattery()
    if _keepScreenOn {
      UIApplication.shared.isIdleTimerDisabled = false
    }
  }

  @objc public func onDestroy() {
    stopBattery()
  }
}
