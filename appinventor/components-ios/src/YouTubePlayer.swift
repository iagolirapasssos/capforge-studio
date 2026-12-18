// -*- mode: swift; swift-mode:basic-offset: 2; -*-
// Copyright 2026 CapForge Studio
// Released under the Apache License, Version 2.0
// http://www.apache.org/licenses/LICENSE-2.0

import Foundation
import UIKit
import WebKit

/// Plays YouTube videos inside the app with the YouTube IFrame Player API.
/// It mirrors the Android YouTubePlayer.
@objc open class YouTubePlayer: ViewComponent, AbstractMethodsForViewComponent {
  fileprivate static let origin = "https://capforge.app"

  fileprivate class Relay: NSObject, WKScriptMessageHandler {
    weak var owner: YouTubePlayer?

    func userContentController(_ controller: WKUserContentController,
                               didReceive message: WKScriptMessage) {
      owner?.received(message.body)
    }
  }

  fileprivate let _relay = Relay()
  fileprivate var _view: WKWebView!
  fileprivate var _videoId = ""
  fileprivate var _autoPlay = false
  fileprivate var _showControls = true
  fileprivate var _muted = false
  fileprivate var _loop = false
  fileprivate var _ready = false
  fileprivate var _currentTime: Double = 0
  fileprivate var _duration: Double = 0
  fileprivate var _state = "unstarted"

  @objc public override init(_ parent: ComponentContainer) {
    super.init(parent)
    super.setDelegate(self)
    let config = WKWebViewConfiguration()
    config.allowsInlineMediaPlayback = true
    config.mediaTypesRequiringUserActionForPlayback = []
    config.userContentController.add(_relay, name: "capforgeYT")
    _view = WKWebView(frame: .zero, configuration: config)
    _view.translatesAutoresizingMaskIntoConstraints = false
    _view.isOpaque = false
    _view.backgroundColor = .black
    _view.scrollView.isScrollEnabled = false
    _relay.owner = self
    parent.add(self)
    Width = kLengthFillParent
    Height = 220
    load()
  }

  deinit {
    _view?.configuration.userContentController.removeScriptMessageHandler(forName: "capforgeYT")
  }

  open override var view: UIView {
    return _view
  }

  /// Returns the 11-character video id found in a link, or the text itself.
  static func videoIdOf(_ text: String) -> String {
    let t = text.trimmingCharacters(in: .whitespacesAndNewlines)
    let pattern = "(?:v=|youtu\\.be/|embed/|shorts/|live/)([A-Za-z0-9_-]{11})"
    if let re = try? NSRegularExpression(pattern: pattern),
       let m = re.firstMatch(in: t, range: NSRange(t.startIndex..., in: t)),
       let r = Range(m.range(at: 1), in: t) {
      return String(t[r])
    }
    return t
  }

  fileprivate func js(_ s: String) -> String {
    return "'" + s.replacingOccurrences(of: "\\", with: "\\\\")
        .replacingOccurrences(of: "'", with: "\\'") + "'"
  }

  fileprivate func load() {
    _ready = false
    let loopVars = _loop && !_videoId.isEmpty ? ",loop:1,playlist:" + js(_videoId) : ""
    let post = "window.webkit.messageHandlers.capforgeYT.postMessage"
    let html = "<!DOCTYPE html><html><head><meta name=\"viewport\" content=\""
      + "width=device-width,initial-scale=1\"><style>html,body{margin:0;height:100%;"
      + "background:#000;overflow:hidden}#p{position:absolute;top:0;left:0;right:0;bottom:0;width:100%;"
      + "height:100%}</style></head><body><div id=\"p\"></div><script>"
      + "var player;function onYouTubeIframeAPIReady(){player=new YT.Player('p',{"
      + "width:'100%',height:'100%',videoId:" + js(_videoId) + ",playerVars:{autoplay:"
      + (_autoPlay ? "1" : "0") + ",controls:" + (_showControls ? "1" : "0") + ",mute:"
      + (_muted ? "1" : "0") + ",playsinline:1,rel:0,origin:" + js(YouTubePlayer.origin)
      + loopVars + "},events:{onReady:function(){" + post
      + "({t:'ready',d:player.getDuration()||0});setInterval(function(){try{" + post
      + "({t:'time',c:player.getCurrentTime()||0,d:player.getDuration()||0})}catch(e){}},500)},"
      + "onStateChange:function(e){" + post + "({t:'state',s:e.data})},"
      + "onError:function(e){" + post + "({t:'error',e:e.data})}}})}"
      + "</script><script src=\"https://www.youtube.com/iframe_api\"></script></body></html>"
    _view.loadHTMLString(html, baseURL: URL(string: YouTubePlayer.origin + "/"))
  }

  fileprivate func run(_ code: String) {
    _view.evaluateJavaScript("try{" + code + "}catch(e){}", completionHandler: nil)
  }

  fileprivate func received(_ body: Any) {
    guard let msg = body as? [String: Any], let type = msg["t"] as? String else {
      return
    }
    switch type {
    case "ready":
      _ready = true
      _duration = (msg["d"] as? NSNumber)?.doubleValue ?? 0
      Ready()
    case "time":
      _currentTime = (msg["c"] as? NSNumber)?.doubleValue ?? 0
      _duration = (msg["d"] as? NSNumber)?.doubleValue ?? 0
    case "state":
      let code = (msg["s"] as? NSNumber)?.intValue ?? -1
      let names = [0: "ended", 1: "playing", 2: "paused", 3: "buffering", 5: "cued"]
      _state = names[code] ?? "unstarted"
      StateChanged(_state)
      if code == 0 {
        VideoEnded()
      }
    case "error":
      let code = (msg["e"] as? NSNumber)?.int32Value ?? 0
      let message: String
      switch code {
      case 2: message = "The video id is not valid."
      case 5: message = "The video cannot play in this player."
      case 100: message = "The video was not found or is private."
      case 101, 150: message = "The owner does not allow this video in other apps."
      default: message = "The video could not play (error \(code))."
      }
      ErrorOccurred(code, message)
    default:
      break
    }
  }

  @objc open var VideoId: String {
    get {
      return _videoId
    }
    set(id) {
      _videoId = YouTubePlayer.videoIdOf(id)
      load()
    }
  }

  @objc open var AutoPlay: Bool {
    get {
      return _autoPlay
    }
    set(value) {
      _autoPlay = value
      load()
    }
  }

  @objc open var ShowControls: Bool {
    get {
      return _showControls
    }
    set(value) {
      _showControls = value
      load()
    }
  }

  @objc open var Muted: Bool {
    get {
      return _muted
    }
    set(value) {
      _muted = value
      if _ready {
        run(value ? "player.mute()" : "player.unMute()")
      } else {
        load()
      }
    }
  }

  @objc open var Loop: Bool {
    get {
      return _loop
    }
    set(value) {
      _loop = value
      load()
    }
  }

  @objc open var CurrentTime: Double {
    return _currentTime
  }

  @objc open var Duration: Double {
    return _duration
  }

  @objc open var State: String {
    return _state
  }

  @objc open func Play() {
    run("player.playVideo()")
  }

  @objc open func Pause() {
    run("player.pauseVideo()")
  }

  @objc open func Stop() {
    run("player.stopVideo()")
  }

  @objc open func SeekTo(_ seconds: Double) {
    run("player.seekTo(\(max(0, seconds)),true)")
  }

  @objc open func SetVolume(_ volume: Int32) {
    run("player.setVolume(\(min(100, max(0, volume))))")
  }

  @objc open func LoadVideo(_ idOrLink: String) {
    _videoId = YouTubePlayer.videoIdOf(idOrLink)
    if _ready {
      run("player.loadVideoById(" + js(_videoId) + ")")
    } else {
      load()
    }
  }

  @objc open func CueVideo(_ idOrLink: String) {
    _videoId = YouTubePlayer.videoIdOf(idOrLink)
    if _ready {
      run("player.cueVideoById(" + js(_videoId) + ")")
    } else {
      load()
    }
  }

  @objc open func Ready() {
    EventDispatcher.dispatchEvent(of: self, called: "Ready")
  }

  @objc open func StateChanged(_ state: String) {
    EventDispatcher.dispatchEvent(of: self, called: "StateChanged", arguments: state as NSString)
  }

  @objc open func VideoEnded() {
    EventDispatcher.dispatchEvent(of: self, called: "VideoEnded")
  }

  @objc open func ErrorOccurred(_ code: Int32, _ message: String) {
    EventDispatcher.dispatchEvent(of: self, called: "ErrorOccurred",
        arguments: code as NSNumber, message as NSString)
  }
}
