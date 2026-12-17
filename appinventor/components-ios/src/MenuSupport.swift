// -*- mode: swift; swift-mode:basic-offset: 2; -*-
// Copyright 2026 CapForge Studio
// Released under the Apache License, Version 2.0
// http://www.apache.org/licenses/LICENSE-2.0

import Foundation
import UIKit

/// Helpers shared by the components in the Menus category.
enum MenuSupport {
  /// Splits "A, B, C" into its non-empty items.
  static func items(from text: String) -> [String] {
    return text.split(separator: ",")
      .map { $0.trimmingCharacters(in: .whitespacesAndNewlines) }
      .filter { !$0.isEmpty }
  }

  /// Takes the texts of a list from the blocks.
  static func items(from list: [AnyObject]) -> [String] {
    return list.toStringArray()
      .map { $0.trimmingCharacters(in: .whitespacesAndNewlines) }
      .filter { !$0.isEmpty }
  }

  /// Presents an action sheet, anchored to a view on the iPad.
  static func present(_ alert: UIAlertController, from form: Form?, anchor: UIView?) {
    guard let form = form else {
      return
    }
    if let popover = alert.popoverPresentationController {
      if let anchor = anchor {
        popover.sourceView = anchor
        popover.sourceRect = anchor.bounds
      } else {
        popover.sourceView = form.view
        popover.sourceRect = CGRect(x: form.view.bounds.midX, y: form.view.bounds.maxY - 1,
                                    width: 1, height: 1)
        popover.permittedArrowDirections = []
      }
    }
    var top: UIViewController = form
    while let presented = top.presentedViewController {
      top = presented
    }
    top.present(alert, animated: true)
  }
}
