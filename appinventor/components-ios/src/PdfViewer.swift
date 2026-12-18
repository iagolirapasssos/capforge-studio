// -*- mode: swift; swift-mode:basic-offset: 2; -*-
// Copyright 2026 CapForge Studio
// Released under the Apache License, Version 2.0
// http://www.apache.org/licenses/LICENSE-2.0

import Foundation
import PDFKit
import UIKit

/// Shows a PDF document inside the app with PDFKit. It mirrors the Android PdfViewer.
@objc open class PdfViewer: ViewComponent, AbstractMethodsForViewComponent {
  fileprivate let _view = PDFView()
  fileprivate var _source = ""
  fileprivate var _currentPage: Int32 = 0
  fileprivate var _backgroundColor: Int32 = Int32(bitPattern: 0xFFE5E7EB)
  fileprivate var _pageSpacing: Int32 = 8
  fileprivate var _zoomEnabled = true

  @objc public override init(_ parent: ComponentContainer) {
    super.init(parent)
    super.setDelegate(self)
    _view.translatesAutoresizingMaskIntoConstraints = false
    _view.autoScales = true
    _view.displayMode = .singlePageContinuous
    _view.displayDirection = .vertical
    _view.pageBreakMargins = UIEdgeInsets(top: 4, left: 0, bottom: 4, right: 0)
    _view.backgroundColor = argbToColor(_backgroundColor)
    NotificationCenter.default.addObserver(self, selector: #selector(pageChanged),
        name: .PDFViewPageChanged, object: _view)
    parent.add(self)
    Width = kLengthFillParent
    Height = kLengthFillParent
  }

  deinit {
    NotificationCenter.default.removeObserver(self)
  }

  open override var view: UIView {
    return _view
  }

  @objc fileprivate func pageChanged() {
    guard let doc = _view.document, let page = _view.currentPage else {
      return
    }
    let number = Int32(doc.index(for: page) + 1)
    if number != _currentPage {
      _currentPage = number
      PageChanged(number)
    }
  }

  fileprivate func show(_ doc: PDFDocument) {
    _view.document = doc
    _view.autoScales = true
    _currentPage = doc.pageCount > 0 ? 1 : 0
    DocumentLoaded(Int32(doc.pageCount))
  }

  @objc open var Source: String {
    get {
      return _source
    }
    set(path) {
      _source = path
      _view.document = nil
      _currentPage = 0
      if path.isEmpty {
        return
      }
      if path.hasPrefix("http://") || path.hasPrefix("https://") {
        guard let url = URL(string: path) else {
          ErrorOccurred("Could not open the PDF: the address is not valid.")
          return
        }
        let wanted = path
        URLSession.shared.dataTask(with: url) { data, _, error in
          DispatchQueue.main.async {
            if wanted != self._source {
              return
            }
            if let data = data, let doc = PDFDocument(data: data) {
              self.show(doc)
            } else {
              self.ErrorOccurred("Could not open the PDF: "
                  + (error?.localizedDescription ?? "the file is not a PDF."))
            }
          }
        }.resume()
        return
      }
      if let data = AssetManager.shared.dataFromPath(path: path),
         let doc = PDFDocument(data: data) {
        show(doc)
      } else {
        ErrorOccurred("Could not open the PDF: " + path)
      }
    }
  }

  @objc open var PageCount: Int32 {
    return Int32(_view.document?.pageCount ?? 0)
  }

  @objc open var CurrentPage: Int32 {
    return _currentPage
  }

  @objc open var BackgroundColor: Int32 {
    get {
      return _backgroundColor
    }
    set(argb) {
      _backgroundColor = argb
      _view.backgroundColor = argbToColor(argb)
    }
  }

  @objc open var PageSpacing: Int32 {
    get {
      return _pageSpacing
    }
    set(value) {
      _pageSpacing = max(0, value)
      let half = CGFloat(_pageSpacing) / 2
      _view.pageBreakMargins = UIEdgeInsets(top: half, left: 0, bottom: half, right: 0)
    }
  }

  @objc open var ZoomEnabled: Bool {
    get {
      return _zoomEnabled
    }
    set(enabled) {
      _zoomEnabled = enabled
      if enabled {
        _view.minScaleFactor = _view.scaleFactorForSizeToFit
        _view.maxScaleFactor = _view.scaleFactorForSizeToFit * 4
      } else {
        _view.autoScales = true
        _view.minScaleFactor = _view.scaleFactorForSizeToFit
        _view.maxScaleFactor = _view.scaleFactorForSizeToFit
      }
    }
  }

  @objc open var Zoom: Float {
    get {
      let fit = _view.scaleFactorForSizeToFit
      return fit > 0 ? Float(_view.scaleFactor / fit) : 1
    }
    set(value) {
      let fit = _view.scaleFactorForSizeToFit
      _view.scaleFactor = fit * CGFloat(min(4, max(1, value)))
    }
  }

  @objc open func GoToPage(_ page: Int32) {
    guard let doc = _view.document, doc.pageCount > 0 else {
      return
    }
    let index = Int(min(Int32(doc.pageCount), max(1, page))) - 1
    if let p = doc.page(at: index) {
      _view.go(to: p)
      pageChanged()
    }
  }

  @objc open func NextPage() {
    GoToPage(_currentPage + 1)
  }

  @objc open func PreviousPage() {
    GoToPage(_currentPage - 1)
  }

  @objc open func DocumentLoaded(_ pageCount: Int32) {
    EventDispatcher.dispatchEvent(of: self, called: "DocumentLoaded",
        arguments: pageCount as NSNumber)
  }

  @objc open func PageChanged(_ page: Int32) {
    EventDispatcher.dispatchEvent(of: self, called: "PageChanged", arguments: page as NSNumber)
  }

  @objc open func ErrorOccurred(_ message: String) {
    EventDispatcher.dispatchEvent(of: self, called: "ErrorOccurred",
        arguments: message as NSString)
  }
}
