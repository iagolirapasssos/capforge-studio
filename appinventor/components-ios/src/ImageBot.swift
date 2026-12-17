// -*- mode: swift; swift-mode:basic-offset: 2; -*-
// Copyright 2023 MIT, All rights reserved
// Released under the Apache License, Version 2.0
// http://www.apache.org/licenses/LICENSE-2.0

import Foundation

let kSaveFileError: Int32 = -2
let kUnableToLoadSourceError: Int32 = -3
let kNoResponseError: Int32 = -4

open class ImageBot: NonvisibleComponent {
  public static let sRGB: CGColorSpace! = CGColorSpace(name: CGColorSpace.sRGB)
  public static let context = CIContext(options: [CIContextOption.outputColorSpace : NSNull()])

  private var _apiKey = ""
  private var _model = "gpt-image-2.6-sunburst"
  private var _size = "auto"
  private var _serviceUrl = ""
  private var _busy = false
  private var _lastText = ""

  @objc public override init(_ parent: ComponentContainer) {
    super.init(parent)
  }

  // MARK: Properties

  @objc open var ApiKey: String {
    get { return _apiKey }
    set { _apiKey = newValue.trimmingCharacters(in: .whitespaces) }
  }

  @objc open var Model: String {
    get { return _model }
    set {
      let m = newValue.trimmingCharacters(in: .whitespaces)
      _model = m.isEmpty ? AiService.allImageModels()[0] : m
    }
  }

  @objc open var Provider: String {
    return AiService.imageProvider(_model)
  }

  @objc open var Size: String {
    get { return _size }
    set {
      var s = newValue.trimmingCharacters(in: .whitespaces)
      if let n = Int(s) {
        // Projects from before version 3 kept a number such as 256 or 512.
        s = n > 1024 ? "1536x1024" : "1024x1024"
      }
      _size = s.isEmpty ? "auto" : s
    }
  }

  @objc open var ServiceURL: String {
    get { return _serviceUrl }
    set { _serviceUrl = newValue.trimmingCharacters(in: .whitespaces) }
  }

  @objc open var InvertMask: Bool = true

  @objc open var Busy: Bool {
    return _busy
  }

  @objc open var ResponseText: String {
    return _lastText
  }

  // MARK: Methods

  @objc open func CreateImage(_ description: String) {
    run(description, nil, nil, edit: false)
  }

  @objc open func EditImage(_ source: AnyObject, _ description: String) {
    guard let sourceData = loadImageData(source) else {
      ErrorOccurred(kUnableToLoadSourceError, "EditImage could not read the source picture.")
      return
    }
    run(description, AiService.Picture(data: sourceData, mime: "image/png", text: ""), nil, edit: true)
  }

  @objc open func EditImageWithMask(_ imageSource: AnyObject, _ maskSource: AnyObject, _ prompt: String) {
    guard let image = loadImage(imageSource), let sourceData = loadImageData(imageSource),
          let maskData = loadMaskData(maskSource, image.extent.size) else {
      ErrorOccurred(kUnableToLoadSourceError, "EditImageWithMask could not read the picture or the mask.")
      return
    }
    run(prompt, AiService.Picture(data: sourceData, mime: "image/png", text: ""),
        AiService.Picture(data: maskData, mime: "image/png", text: ""), edit: true)
  }

  @objc open func ImageModels() -> [String] {
    return AiService.allImageModels()
  }

  // MARK: Events

  @objc open func ErrorOccurred(_ responseCode: Int32, _ responseText: String) {
    DispatchQueue.main.async {
      if !EventDispatcher.dispatchEvent(of: self, called: "ErrorOccurred",
                                        arguments: responseCode as AnyObject,
                                        responseText as AnyObject) {
        self._form?.dispatchErrorOccurredEvent(self, "ErrorOccurred",
            ErrorMessage.ERROR_IMAGEBOT_ERROR, responseCode as AnyObject, responseText as AnyObject)
      }
    }
  }

  @objc open func ImageCreated(_ fileName: String) {
    DispatchQueue.main.async {
      EventDispatcher.dispatchEvent(of: self, called: "ImageCreated", arguments: fileName as AnyObject)
    }
  }

  @objc open func ImageEdited(_ fileName: String) {
    DispatchQueue.main.async {
      EventDispatcher.dispatchEvent(of: self, called: "ImageEdited", arguments: fileName as AnyObject)
    }
  }

  // MARK: Private implementation

  private func run(_ prompt: String, _ source: AiService.Picture?, _ mask: AiService.Picture?, edit: Bool) {
    _busy = true
    let model = _model
    AiService.createImage(provider: AiService.imageProvider(model), model: model, apiKey: _apiKey,
                          prompt: prompt, size: _size, source: source, mask: mask,
                          customUrl: _serviceUrl) { (result: Result<AiService.Picture, AiService.Failure>) -> Void in
      DispatchQueue.main.async {
        self._busy = false
        switch result {
        case .success(let picture):
          self._lastText = picture.text
          do {
            let ext = picture.mime.contains("jpeg") ? "jpg" : picture.mime.contains("webp") ? "webp" : "png"
            let path = try saveImage(picture.data, ext)
            if edit {
              self.ImageEdited(path)
            } else {
              self.ImageCreated(path)
            }
          } catch {
            self.ErrorOccurred(kSaveFileError, "Could not save the picture: \(error)")
          }
        case .failure(let failure):
          self.ErrorOccurred(failure.code, failure.message)
        }
      }
    }
  }

  func loadMaskData(_ source: AnyObject, _ size: CGSize) -> Data? {
    guard let bitmap = loadImage(source) else {
      return nil
    }
    var output = bitmap
    if InvertMask {
      let filter = CIFilter(name: "CIColorMatrix", parameters: [
        "inputImage": bitmap,
        "inputRVector": CIVector(x: 1.0, y: 0.0, z: 0.0, w: 0.0),
        "inputGVector": CIVector(x: 0.0, y: 1.0, z: 0.0, w: 0.0),
        "inputBVector": CIVector(x: 0.0, y: 0.0, z: 1.0, w: 0.0),
        "inputAVector": CIVector(x: 0.0, y: 0.0, z: 0.0, w: -1.0),
        "inputBiasVector": CIVector(x: 0.0, y: 0.0, z: 0.0, w: 1.0)
      ])
      guard let inverted = filter?.outputImage?.cropped(to: bitmap.extent) else {
        return nil
      }
      output = inverted
    }
    let image = UIImage(ciImage: output)
    let format = UIGraphicsImageRendererFormat()
    format.scale = 1.0
    return UIGraphicsImageRenderer(size: size, format: format).pngData { (context: UIGraphicsImageRendererContext) -> Void in
      image.draw(in: CGRect(origin: .zero, size: size), blendMode: .copy, alpha: 1.0)
    }
  }
}

extension Canvas {
  var ciImage: CIImage? {
    let uiImage = UIGraphicsImageRenderer(size: self.canvasView.bounds.size).image { context in
      self.canvasView.layer.render(in: context.cgContext)
    }
    return uiImage.ciImage ?? CIImage(image: uiImage)
  }
}

#if DEBUG
extension CIImage {
  func base64png(_ size: CGFloat) -> String {
    let rectSize = CGSize(width: size, height: size)
    let format = UIGraphicsImageRendererFormat()
    format.scale = 1.0
    let result = UIGraphicsImageRenderer(size: rectSize, format: format).pngData { context in
      UIImage(ciImage: self).draw(in: CGRect(origin: .zero, size: rectSize))
    }
    return result.base64EncodedString()
  }
}
#endif


func loadImageData(_ source: AnyObject, resize: Int? = nil) -> Data? {
  guard let bitmap = loadImage(source) else {
    return nil
  }
  if let resize = resize {
    let filter = CIFilter(name: "CILanczosScaleTransform")!
    let targetSize = CGSize(width: CGFloat(resize), height: CGFloat(resize))
    let scale = targetSize.height / bitmap.extent.height
    let aspectRatio = targetSize.width / (bitmap.extent.width * scale)
    filter.setValue(bitmap, forKey: kCIInputImageKey)
    filter.setValue(scale, forKey: kCIInputScaleKey)
    filter.setValue(aspectRatio, forKey: kCIInputAspectRatioKey)
    if let resizedImage = filter.outputImage {
      return ImageBot.context.pngRepresentation(of: resizedImage, format: .ARGB8, colorSpace: ImageBot.sRGB)
    }
  }
  return ImageBot.context.pngRepresentation(of: bitmap, format: .ARGB8, colorSpace: ImageBot.sRGB)
}

func loadImage(_ source: AnyObject) -> CIImage? {
  if let canvas = source as? Canvas {
    return canvas.ciImage
  } else if let image = source as? Image {
    guard let uiImage = (image.view as? UIImageView)?.image else {
      return nil
    }
    return CIImage(image: uiImage)
  } else if let path = source as? String {
    let resolvedPath = AssetManager.shared.pathForExistingFileAsset(path)
    if !resolvedPath.isEmpty, let image = AssetManager.shared.imageFromPath(path: resolvedPath) {
      return CIImage(image: image)
    }
  }
  return nil
}

/**
 * Save the contents of a Data object into a file, by default assumes PNG.
 *
 * - Parameter content: Image data to be written to disk
 * - Parameter ext: The file extension to use. Default: "png"
 * - Returns: String containing a path to the image
 */
func saveImage(_ content: Data, _ ext: String = "png") throws -> String {
  let destination = try FileUtil.getPictureFile(ext)
  let url = URL(fileURLWithPath: destination)
  try content.write(to: url)
  return destination
}
