// -*- mode: swift; swift-mode:basic-offset: 2; -*-
// Copyright 2026 CapForge Studio
// Released under the Apache License, Version 2.0
// http://www.apache.org/licenses/LICENSE-2.0

import Foundation
import UIKit
import Vision

/// What the Computer Vision components share on iOS: reads the picture, runs an Apple Vision
/// request on it off the main thread (on the phone, no server) and reports failures through
/// ErrorOccurred. Positions are pixels of the picture, from its top left corner, as on Android.
@objc open class VisionBase: NonvisibleComponent {
  fileprivate static let maxSide: CGFloat = 2048

  @objc public override init(_ container: ComponentContainer) {
    super.init(container)
  }

  @objc open func ErrorOccurred(_ message: String) {
    EventDispatcher.dispatchEvent(of: self, called: "ErrorOccurred", arguments: message as NSString)
  }

  fileprivate func fail(_ message: String) {
    DispatchQueue.main.async {
      self.ErrorOccurred(message)
    }
  }

  /// Loads the picture and runs the request on it; done runs on the main thread with the
  /// request's results and the picture's size in pixels.
  fileprivate func analyze(_ path: String, _ request: VNRequest,
                           _ done: @escaping ([Any], CGSize) -> Void) {
    if path.isEmpty {
      ErrorOccurred("Choose a picture first")
      return
    }
    guard let image = AssetManager.shared.imageFromPath(path: path) ?? UIImage(contentsOfFile: path),
          let cgImage = VisionBase.scaled(image) else {
      ErrorOccurred("Could not read the picture \(path)")
      return
    }
    let orientation = VisionBase.orientation(image.imageOrientation)
    var size = CGSize(width: cgImage.width, height: cgImage.height)
    switch orientation {
    case .left, .leftMirrored, .right, .rightMirrored:
      size = CGSize(width: size.height, height: size.width)
    default:
      break
    }
    DispatchQueue.global(qos: .userInitiated).async {
      do {
        let handler = VNImageRequestHandler(cgImage: cgImage, orientation: orientation, options: [:])
        try handler.perform([request])
        let results: [Any] = (request.results ?? []) as [Any]
        DispatchQueue.main.async {
          done(results, size)
        }
      } catch {
        self.fail("Could not analyze the picture: \(error.localizedDescription)")
      }
    }
  }

  fileprivate static func scaled(_ image: UIImage) -> CGImage? {
    guard let cg = image.cgImage else {
      return nil
    }
    let side = CGFloat(max(cg.width, cg.height))
    if side <= maxSide {
      return cg
    }
    let scale = maxSide / side
    let w = Int(CGFloat(cg.width) * scale)
    let h = Int(CGFloat(cg.height) * scale)
    guard let context = CGContext(data: nil, width: w, height: h, bitsPerComponent: 8,
                                  bytesPerRow: 0, space: CGColorSpaceCreateDeviceRGB(),
                                  bitmapInfo: CGImageAlphaInfo.premultipliedLast.rawValue) else {
      return cg
    }
    context.interpolationQuality = .high
    context.draw(cg, in: CGRect(x: 0, y: 0, width: w, height: h))
    return context.makeImage() ?? cg
  }

  fileprivate static func orientation(_ o: UIImage.Orientation) -> CGImagePropertyOrientation {
    switch o {
    case .up: return .up
    case .down: return .down
    case .left: return .left
    case .right: return .right
    case .upMirrored: return .upMirrored
    case .downMirrored: return .downMirrored
    case .leftMirrored: return .leftMirrored
    case .rightMirrored: return .rightMirrored
    @unknown default: return .up
    }
  }

  /// A dictionary with left, top, width and height in pixels, from Vision's normalized box
  /// (which starts at the bottom left).
  fileprivate static func box(_ r: CGRect, _ size: CGSize) -> YailDictionary {
    let d = YailDictionary()
    d["left" as NSString] = NSNumber(value: Int((r.minX * size.width).rounded()))
    d["top" as NSString] = NSNumber(value: Int(((1 - r.maxY) * size.height).rounded()))
    d["width" as NSString] = NSNumber(value: Int((r.width * size.width).rounded()))
    d["height" as NSString] = NSNumber(value: Int((r.height * size.height).rounded()))
    return d
  }

  fileprivate static func list(_ items: [AnyObject]) -> YailList<AnyObject> {
    let out = YailList<AnyObject>()
    for item in items {
      out.add(item)
    }
    return out
  }
}

/// Reads printed text in a picture with Apple Vision.
@objc open class TextRecognizer: VisionBase {
  @objc public override init(_ container: ComponentContainer) {
    super.init(container)
  }

  @objc open func Recognize(_ image: String) {
    let request = VNRecognizeTextRequest()
    request.recognitionLevel = .accurate
    request.usesLanguageCorrection = true
    if #available(iOS 16.0, *) {
      request.automaticallyDetectsLanguage = true
    } else {
      request.recognitionLanguages = ["pt-BR", "en-US", "es-ES", "fr-FR", "it-IT", "de-DE"]
    }
    analyze(image, request) { results, size in
      var lines = [String]()
      var blocks = [AnyObject]()
      for case let o as VNRecognizedTextObservation in results {
        guard let text = o.topCandidates(1).first?.string else {
          continue
        }
        lines.append(text)
        let d = VisionBase.box(o.boundingBox, size)
        d["text" as NSString] = text as NSString
        blocks.append(d)
      }
      self.TextRecognized(lines.joined(separator: "\n"), VisionBase.list(blocks))
    }
  }

  @objc open func TextRecognized(_ text: String, _ blocks: YailList<AnyObject>) {
    EventDispatcher.dispatchEvent(of: self, called: "TextRecognized",
                                  arguments: text as NSString, blocks)
  }
}

/// Finds faces in a picture with Apple Vision. Vision gives no smile or eye values, so those
/// are -1.
@objc open class FaceDetector: VisionBase {
  fileprivate var _accurate = false

  @objc public override init(_ container: ComponentContainer) {
    super.init(container)
  }

  @objc open var Accurate: Bool {
    get {
      return _accurate
    }
    set(accurate) {
      _accurate = accurate
    }
  }

  @objc open func Detect(_ image: String) {
    // Apple Vision has a single face mode, so Accurate changes nothing on iOS.
    let request = VNDetectFaceRectanglesRequest()
    analyze(image, request) { results, size in
      var faces = [AnyObject]()
      for case let o as VNFaceObservation in results {
        let d = VisionBase.box(o.boundingBox, size)
        d["smiling" as NSString] = NSNumber(value: -1)
        d["leftEyeOpen" as NSString] = NSNumber(value: -1)
        d["rightEyeOpen" as NSString] = NSNumber(value: -1)
        let yaw = o.yaw?.doubleValue ?? 0
        let roll = o.roll?.doubleValue ?? 0
        d["headTurn" as NSString] = NSNumber(value: (yaw * 180 / Double.pi).rounded())
        d["headTilt" as NSString] = NSNumber(value: (roll * 180 / Double.pi).rounded())
        faces.append(d)
      }
      self.FacesDetected(Int32(faces.count), VisionBase.list(faces))
    }
  }

  @objc open func FacesDetected(_ count: Int32, _ faces: YailList<AnyObject>) {
    EventDispatcher.dispatchEvent(of: self, called: "FacesDetected",
                                  arguments: NSNumber(value: count), faces)
  }
}

/// Reads QR codes and barcodes in a picture with Apple Vision.
@objc open class BarcodeDetector: VisionBase {
  @objc public override init(_ container: ComponentContainer) {
    super.init(container)
  }

  fileprivate static func format(_ s: VNBarcodeSymbology) -> String {
    switch s {
    case .qr, .microQR: return "QR_CODE"
    case .ean13: return "EAN_13"
    case .ean8: return "EAN_8"
    case .upce: return "UPC_E"
    case .code128: return "CODE_128"
    case .code39, .code39Checksum, .code39FullASCII, .code39FullASCIIChecksum: return "CODE_39"
    case .code93, .code93i: return "CODE_93"
    case .codabar: return "CODABAR"
    case .itf14, .i2of5, .i2of5Checksum: return "ITF"
    case .dataMatrix: return "DATA_MATRIX"
    case .pdf417, .microPDF417: return "PDF417"
    case .aztec: return "AZTEC"
    default: return "UNKNOWN"
    }
  }

  @objc open func Detect(_ image: String) {
    let request = VNDetectBarcodesRequest()
    analyze(image, request) { results, size in
      var values = [AnyObject]()
      var formats = [AnyObject]()
      var codes = [AnyObject]()
      for case let o as VNBarcodeObservation in results {
        let value = o.payloadStringValue ?? ""
        let format = BarcodeDetector.format(o.symbology)
        values.append(value as NSString)
        formats.append(format as NSString)
        let d = VisionBase.box(o.boundingBox, size)
        d["value" as NSString] = value as NSString
        d["format" as NSString] = format as NSString
        codes.append(d)
      }
      self.BarcodesDetected(VisionBase.list(values), VisionBase.list(formats),
                            VisionBase.list(codes))
    }
  }

  @objc open func BarcodesDetected(_ values: YailList<AnyObject>, _ formats: YailList<AnyObject>,
                                   _ codes: YailList<AnyObject>) {
    EventDispatcher.dispatchEvent(of: self, called: "BarcodesDetected",
                                  arguments: values, formats, codes)
  }
}

/// Says what is in a picture with Apple Vision's image classifier.
@objc open class ImageLabeler: VisionBase {
  fileprivate var _minConfidence: Float = 0.5
  fileprivate var _maxResults: Int32 = 5

  @objc public override init(_ container: ComponentContainer) {
    super.init(container)
  }

  @objc open var MinConfidence: Float {
    get {
      return _minConfidence
    }
    set(confidence) {
      _minConfidence = max(0, min(1, confidence))
    }
  }

  @objc open var MaxResults: Int32 {
    get {
      return _maxResults
    }
    set(count) {
      _maxResults = max(0, count)
    }
  }

  @objc open func Label(_ image: String) {
    let request = VNClassifyImageRequest()
    let minimum = _minConfidence
    let most = Int(_maxResults)
    analyze(image, request) { results, _ in
      var found = [(String, Float)]()
      for case let o as VNClassificationObservation in results where o.confidence >= minimum {
        found.append((o.identifier.replacingOccurrences(of: "_", with: " "), o.confidence))
      }
      found.sort { $0.1 > $1.1 }
      if most > 0 && found.count > most {
        found = Array(found.prefix(most))
      }
      let labels = found.map { $0.0 as NSString as AnyObject }
      let confidences = found.map {
        NSNumber(value: (Double($0.1) * 1000).rounded() / 1000) as AnyObject
      }
      self.LabelsReceived(VisionBase.list(labels), VisionBase.list(confidences))
    }
  }

  @objc open func LabelsReceived(_ labels: YailList<AnyObject>, _ confidences: YailList<AnyObject>) {
    EventDispatcher.dispatchEvent(of: self, called: "LabelsReceived",
                                  arguments: labels, confidences)
  }
}
