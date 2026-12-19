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
  fileprivate var _url = ""
  fileprivate var _pageStyle = "Scroll"
  fileprivate var _swipes: [UISwipeGestureRecognizer] = []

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

  @objc open var Url: String {
    get {
      return _url
    }
    set(value) {
      _url = value.trimmingCharacters(in: .whitespaces)
      if !_url.isEmpty {
        Source = _url
      }
    }
  }

  /// Scroll (a long list), Book (the page curls like paper) or Slide (swipe page by page).
  @objc open var PageStyle: String {
    get {
      return _pageStyle
    }
    set(value) {
      guard ["Scroll", "Book", "Slide"].contains(value) else {
        return
      }
      _pageStyle = value
      _swipes.forEach { _view.removeGestureRecognizer($0) }
      _swipes = []
      switch value {
      case "Slide":
        _view.displayMode = .singlePage
        _view.displayDirection = .horizontal
        _view.usePageViewController(true, withViewOptions: nil)
      case "Book":
        _view.usePageViewController(false, withViewOptions: nil)
        _view.displayMode = .singlePage
        _view.displayDirection = .horizontal
        for dir in [UISwipeGestureRecognizer.Direction.left, .right] {
          let g = UISwipeGestureRecognizer(target: self, action: #selector(swiped(_:)))
          g.direction = dir
          _view.addGestureRecognizer(g)
          _swipes.append(g)
        }
      default:
        _view.usePageViewController(false, withViewOptions: nil)
        _view.displayMode = .singlePageContinuous
        _view.displayDirection = .vertical
      }
      _view.autoScales = true
    }
  }

  @objc fileprivate func swiped(_ g: UISwipeGestureRecognizer) {
    turn(g.direction == .left ? 1 : -1)
  }

  /// Turns one page with the paper curl of iOS.
  fileprivate func turn(_ dir: Int32) {
    guard let doc = _view.document else {
      return
    }
    let target = _currentPage + dir
    guard target >= 1 && target <= Int32(doc.pageCount), let p = doc.page(at: Int(target) - 1) else {
      return
    }
    UIView.transition(with: _view, duration: 0.5,
        options: dir > 0 ? .transitionCurlUp : .transitionCurlDown,
        animations: { self._view.go(to: p) },
        completion: { _ in self.pageChanged() })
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
    if _pageStyle == "Book" && abs(Int32(index + 1) - _currentPage) == 1 {
      turn(Int32(index + 1) - _currentPage)
      return
    }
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
