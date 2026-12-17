// -*- mode: swift; swift-mode:basic-offset: 2; -*-
// Copyright 2026 CapForge Studio
// Released under the Apache License, Version 2.0
// http://www.apache.org/licenses/LICENSE-2.0

import Foundation
import UIKit

/**
 * Stores and retrieves values in a Firebase Realtime Database through Firebase's REST APIs, the
 * same way as the Android component: each tag holds its value as JSON text, DataChanged comes
 * from the database's stream of changes, and with ApiKey set the app signs in to Firebase
 * Authentication (custom token from FirebaseToken, or anonymous) so that the rules can check
 * auth.uid.
 */
@objc open class FirebaseDB: NonvisibleComponent, LifecycleDelegate, URLSessionDataDelegate {
  private static let prefsPrefix = "CapForgeFirebaseDB.refresh."
  private static let maxTransactionTries = 25

  private var _firebaseURL = ""
  private var _defaultURL: String? = nil
  private var _useDefault = true
  private var _developerBucket = ""
  private var _projectBucket = ""
  private var _firebaseToken = ""
  private var _apiKey = ""
  private var _persist = false
  private var _initialized = false

  // Firebase Authentication: authQueue lets one sign-in run at a time; stateLock guards the
  // fields below, so that the main thread never waits for a sign-in.
  private let authQueue = DispatchQueue(label: "capforge.firebasedb.auth")
  private let stateLock = NSLock()
  private var _idToken: String? = nil
  private var _idTokenExpiresAt = Date.distantPast
  private var _refreshToken: String? = nil
  private var _signInEpoch = 0
  private var _userId = ""

  private let workQueue = DispatchQueue(label: "capforge.firebasedb.work", attributes: .concurrent)

  // The stream of changes.
  private var _streamSession: URLSession? = nil
  private var _streamTask: URLSessionDataTask? = nil
  private var _streamGeneration = 0
  private var _streamBuffer = Data()
  private var _streamEvent: String? = nil
  private var _streamData = ""
  private var _streamBackoff: TimeInterval = 1

  @objc public override init(_ container: ComponentContainer) {
    super.init(container)
  }

  @objc open func Initialize() {
    _initialized = true
    resetListener()
  }

  @objc open func onDelete() {
    stopStream()
  }

  @objc open func onDestroy() {
    stopStream()
  }

  // MARK: Properties

  @objc open var FirebaseURL: String {
    get {
      return _useDefault ? "DEFAULT" : _firebaseURL
    }
    set(url) {
      if url == "DEFAULT" {
        _useDefault = true
        if let d = _defaultURL, d != _firebaseURL {
          _firebaseURL = d
          resetListener()
        }
      } else {
        _useDefault = false
        var u = url.trimmingCharacters(in: .whitespacesAndNewlines)
        if !u.isEmpty && !u.hasSuffix("/") {
          u += "/"
        }
        if u != _firebaseURL {
          _firebaseURL = u
          resetListener()
        }
      }
    }
  }

  @objc open var DeveloperBucket: String {
    get {
      return _developerBucket
    }
    set(bucket) {
      _developerBucket = bucket
      resetListener()
    }
  }

  @objc open var ProjectBucket: String {
    get {
      return _projectBucket
    }
    set(bucket) {
      if bucket != _projectBucket {
        _projectBucket = bucket
        resetListener()
      }
    }
  }

  @objc open var FirebaseToken: String {
    get {
      return _firebaseToken
    }
    set(token) {
      let t = token.trimmingCharacters(in: .whitespacesAndNewlines)
      if t != _firebaseToken {
        _firebaseToken = t
        forgetSignIn(false)
        resetListener()
      }
    }
  }

  @objc open var ApiKey: String {
    get {
      return _apiKey
    }
    set(key) {
      let k = key.trimmingCharacters(in: .whitespacesAndNewlines)
      if k != _apiKey {
        _apiKey = k
        forgetSignIn(false)
        resetListener()
      }
    }
  }

  @objc open var UserId: String {
    return withState { _userId }
  }

  private func withState<T>(_ body: () -> T) -> T {
    stateLock.lock()
    defer { stateLock.unlock() }
    return body()
  }

  @objc open var Persist: Bool {
    get {
      return _persist
    }
    set(value) {
      _persist = value
    }
  }

  @objc open var DefaultURL: String {
    get {
      return _defaultURL ?? ""
    }
    set(url) {
      if url.isEmpty {
        _defaultURL = nil
        return
      }
      _defaultURL = url
      if _useDefault {
        _firebaseURL = url
        resetListener()
      }
    }
  }

  // MARK: Methods

  @objc open func ClearTag(_ tag: String) {
    guard let url = tagUrl(tag) else {
      return
    }
    workQueue.async {
      do {
        let r = try self.request("DELETE", url)
        if r.code >= 300 {
          self.reportError(self.errorText(r))
        }
      } catch {
        self.reportError("ClearTag: \(error.localizedDescription)")
      }
    }
  }

  @objc open func StoreValue(_ tag: String, _ valueToStore: AnyObject) {
    let json: String
    do {
      json = try getJsonRepresentation(valueToStore)
    } catch {
      reportError("Value failed to convert to JSON.")
      return
    }
    guard let url = tagUrl(tag) else {
      return
    }
    workQueue.async {
      do {
        let r = try self.request("PUT", url, body: FirebaseDB.quote(json))
        if r.code >= 300 {
          self.reportError(self.errorText(r))
        }
      } catch {
        self.reportError("StoreValue: \(error.localizedDescription)")
      }
    }
  }

  @objc open func GetValue(_ tag: String, _ valueIfTagNotThere: AnyObject) {
    let fallback = (try? getJsonRepresentation(valueIfTagNotThere)) ?? "\"\""
    guard let url = tagUrl(tag) else {
      return
    }
    workQueue.async {
      do {
        let r = try self.request("GET", url)
        if r.code >= 300 {
          self.reportError(self.errorText(r))
          return
        }
        let value = FirebaseDB.storedText(FirebaseDB.parse(r.body)) ?? fallback
        DispatchQueue.main.async {
          self.GotValue(tag, value as AnyObject)
        }
      } catch {
        self.reportError("GetValue: \(error.localizedDescription)")
      }
    }
  }

  @objc open func GetTagList() {
    guard let base = baseUrl() else {
      return
    }
    workQueue.async {
      do {
        let r = try self.request("GET", base + ".json", query: "shallow=true")
        if r.code >= 300 {
          self.reportError(self.errorText(r))
          return
        }
        var tags: [String] = []
        if let dict = FirebaseDB.parse(r.body) as? [String: Any] {
          tags = Array(dict.keys)
        }
        DispatchQueue.main.async {
          self.TagList(tags)
        }
      } catch {
        self.reportError("GetTagList: \(error.localizedDescription)")
      }
    }
  }

  @objc open func Unauthenticate() {
    forgetSignIn(true)
    resetListener()
  }

  @objc open func AppendValue(_ tag: String, _ valueToAdd: AnyObject) {
    guard let addJson = try? getJsonRepresentation(valueToAdd),
          let item = try? getObjectFromJson(addJson) else {
      reportError("Value failed to convert to JSON.")
      return
    }
    transaction(tag, whenDone: nil) { current in
      guard let current = current else {
        return (nil, "Previous value was empty.", nil)
      }
      guard let list = current as? NSArray else {
        return (nil, "You can only append to a list.", nil)
      }
      let next = NSMutableArray(array: list)
      next.add(item)
      guard let json = try? getJsonRepresentation(next) else {
        return (nil, "Could not convert value to JSON.", nil)
      }
      return (json, nil, nil)
    }
  }

  @objc open func RemoveFirst(_ tag: String) {
    transaction(tag, whenDone: { removed in
      self.FirstRemoved(removed ?? "" as AnyObject)
    }) { current in
      guard let current = current else {
        return (nil, "Previous value was empty.", nil)
      }
      guard let list = current as? NSArray else {
        return (nil, "You can only remove elements from a list.", nil)
      }
      if list.count == 0 {
        return (nil, "The list was empty", nil)
      }
      let next = NSMutableArray(array: list)
      let first = next[0] as AnyObject
      next.removeObject(at: 0)
      guard let json = try? getJsonRepresentation(next) else {
        return (nil, "Could not convert value to JSON.", nil)
      }
      var removed: AnyObject = first
      if let firstJson = try? getJsonRepresentation(first),
         let yail = try? getYailObjectFromJson(firstJson, true) {
        removed = yail
      }
      return (json, nil, removed)
    }
  }

  // MARK: Events

  @objc open func GotValue(_ tag: String, _ value: AnyObject) {
    EventDispatcher.dispatchEvent(of: self, called: "GotValue", arguments: tag as NSString,
                                  FirebaseDB.fromJson(value))
  }

  @objc open func DataChanged(_ tag: String, _ value: AnyObject) {
    EventDispatcher.dispatchEvent(of: self, called: "DataChanged", arguments: tag as NSString,
                                  FirebaseDB.fromJson(value))
  }

  @objc open func FirebaseError(_ message: String) {
    NSLog("FirebaseDB: \(message)")
    if !EventDispatcher.dispatchEvent(of: self, called: "FirebaseError",
                                      arguments: message as NSString) {
      Notifier.notices.addAlert(message, for: 3.5, backgroundColor: .darkGray,
                                textColor: .white)
    }
  }

  @objc open func TagList(_ value: [String]) {
    EventDispatcher.dispatchEvent(of: self, called: "TagList", arguments: value as NSArray)
  }

  @objc open func FirstRemoved(_ value: AnyObject) {
    EventDispatcher.dispatchEvent(of: self, called: "FirstRemoved", arguments: value)
  }

  // MARK: Paths

  private func baseUrl() -> String? {
    if !_initialized {
      FirebaseError("FirebaseDB is not ready yet.")
      return nil
    }
    var url = _firebaseURL.trimmingCharacters(in: .whitespacesAndNewlines)
    if url.isEmpty || url == "/" {
      FirebaseError("FirebaseURL is empty. Set FirebaseURL to your own Firebase Realtime "
                    + "Database in the Designer.")
      return nil
    }
    if !url.lowercased().hasPrefix("https://") {
      FirebaseError("FirebaseURL must start with https:// so that data is sent encrypted.")
      return nil
    }
    if url.hasSuffix("/") {
      url.removeLast()
    }
    if _useDefault {
      url += FirebaseDB.path("developers/" + _developerBucket)
    }
    url += FirebaseDB.path(_projectBucket)
    return url
  }

  private func tagUrl(_ tag: String) -> String? {
    guard let base = baseUrl() else {
      return nil
    }
    if tag.trimmingCharacters(in: .whitespacesAndNewlines).isEmpty {
      FirebaseError("The tag is empty.")
      return nil
    }
    return base + FirebaseDB.path(tag) + ".json"
  }

  private static func path(_ p: String) -> String {
    var out = ""
    for part in p.split(separator: "/") where !part.isEmpty {
      out += "/" + encode(String(part))
    }
    return out
  }

  private static let unreserved: CharacterSet = {
    var set = CharacterSet.alphanumerics
    set.insert(charactersIn: "-._~")
    return set
  }()

  private static func encode(_ s: String) -> String {
    return s.addingPercentEncoding(withAllowedCharacters: unreserved) ?? s
  }

  // MARK: Requests

  private struct Response {
    var code: Int
    var body: Data
    var etag: String?
  }

  private struct FirebaseFailure: LocalizedError {
    let message: String
    var errorDescription: String? { return message }
  }

  /// Runs one request and waits for it. Never call this on the main thread.
  private static func perform(_ req: URLRequest) throws -> Response {
    let sem = DispatchSemaphore(value: 0)
    var out = Response(code: 0, body: Data(), etag: nil)
    var failure: Error? = nil
    URLSession.shared.dataTask(with: req) { data, resp, err in
      if let http = resp as? HTTPURLResponse {
        out.code = http.statusCode
        out.etag = http.allHeaderFields["ETag"] as? String
          ?? http.allHeaderFields["Etag"] as? String
      }
      out.body = data ?? Data()
      failure = err
      sem.signal()
    }.resume()
    sem.wait()
    if let failure = failure {
      throw failure
    }
    return out
  }

  private func request(_ method: String, _ url: String, body: String? = nil,
                       query: String? = nil, wantEtag: Bool = false,
                       ifMatch: String? = nil) throws -> Response {
    var r = try send(method, url, body: body, query: query, wantEtag: wantEtag, ifMatch: ifMatch)
    if r.code == 401 && !_apiKey.isEmpty {
      withState { _idToken = nil }
      r = try send(method, url, body: body, query: query, wantEtag: wantEtag, ifMatch: ifMatch)
    }
    return r
  }

  private func send(_ method: String, _ url: String, body: String?, query: String?,
                    wantEtag: Bool, ifMatch: String?) throws -> Response {
    var full = url
    var sep = "?"
    if let auth = try authToken(), !auth.isEmpty {
      full += sep + "auth=" + FirebaseDB.encode(auth)
      sep = "&"
    }
    if let query = query {
      full += sep + query
    }
    guard let u = URL(string: full) else {
      throw FirebaseFailure(message: "FirebaseURL is not a valid address.")
    }
    var req = URLRequest(url: u, timeoutInterval: 20)
    req.httpMethod = method
    req.setValue("application/json", forHTTPHeaderField: "Accept")
    if wantEtag {
      req.setValue("true", forHTTPHeaderField: "X-Firebase-ETag")
    }
    if let ifMatch = ifMatch {
      req.setValue(ifMatch, forHTTPHeaderField: "if-match")
    }
    if let body = body {
      req.httpBody = body.data(using: .utf8)
      req.setValue("application/json; charset=utf-8", forHTTPHeaderField: "Content-Type")
    }
    return try FirebaseDB.perform(req)
  }

  private static func parse(_ data: Data) -> Any? {
    if data.isEmpty {
      return nil
    }
    guard let v = try? JSONSerialization.jsonObject(with: data, options: [.fragmentsAllowed]) else {
      return String(data: data, encoding: .utf8)
    }
    return v is NSNull ? nil : v
  }

  /// The value of a node as the JSON text that the events decode, or nil when there is none.
  private static func storedText(_ v: Any?) -> String? {
    guard let v = v, !(v is NSNull) else {
      return nil
    }
    if let s = v as? String {
      return s
    }
    if let data = try? JSONSerialization.data(withJSONObject: v, options: [.fragmentsAllowed]) {
      return String(data: data, encoding: .utf8)
    }
    return "\(v)"
  }

  private static func quote(_ text: String) -> String {
    if let data = try? JSONSerialization.data(withJSONObject: text, options: [.fragmentsAllowed]),
       let s = String(data: data, encoding: .utf8) {
      return s
    }
    return "\"\""
  }

  private static func fromJson(_ value: AnyObject) -> AnyObject {
    if let s = value as? String {
      if let v = try? getYailObjectFromJson(s, true) {
        return v
      }
      return s as NSString
    }
    return value
  }

  private func errorText(_ r: Response) -> String {
    if let o = FirebaseDB.parse(r.body) as? [String: Any], let e = o["error"] as? String {
      return "Firebase: " + e
    }
    if r.code == 401 {
      return "Firebase: Permission denied. Check FirebaseToken, ApiKey and the database rules."
    }
    return "Firebase error \(r.code)"
  }

  private func reportError(_ message: String) {
    DispatchQueue.main.async {
      self.FirebaseError(message)
    }
  }

  // MARK: Atomic changes (ETag + if-match)

  /// change gets the current value (Foundation objects) and returns the new JSON text, or an
  /// error, and an optional value for whenDone.
  private func transaction(_ tag: String, whenDone: ((AnyObject?) -> Void)?,
                           change: @escaping (Any?) -> (String?, String?, AnyObject?)) {
    guard let url = tagUrl(tag) else {
      return
    }
    workQueue.async {
      do {
        for _ in 0..<FirebaseDB.maxTransactionTries {
          let g = try self.request("GET", url, wantEtag: true)
          if g.code >= 300 {
            self.reportError(self.errorText(g))
            return
          }
          var current: Any? = nil
          if let text = FirebaseDB.storedText(FirebaseDB.parse(g.body)) {
            guard let v = try? getObjectFromJson(text) else {
              self.reportError("Invalid JSON object in database.")
              return
            }
            current = v
          }
          let (next, err, extra) = change(current)
          guard let nextJson = next else {
            self.reportError(err ?? "The change was not made.")
            return
          }
          let p = try self.request("PUT", url, body: FirebaseDB.quote(nextJson),
                                   ifMatch: g.etag ?? "null_etag")
          if p.code == 412 {
            continue
          }
          if p.code >= 300 {
            self.reportError(self.errorText(p))
            return
          }
          if let whenDone = whenDone {
            DispatchQueue.main.async {
              whenDone(extra)
            }
          }
          return
        }
        self.reportError("The value under \(tag) kept changing; try again.")
      } catch {
        self.reportError(error.localizedDescription)
      }
    }
  }

  // MARK: Stream of changes (Server-Sent Events)

  private func resetListener() {
    if !_initialized {
      return
    }
    stopStream()
    guard let base = baseUrl() else {
      return
    }
    _streamBackoff = 1
    openStream(base + ".json", generation: _streamGeneration)
  }

  private func stopStream() {
    _streamGeneration += 1
    _streamTask?.cancel()
    _streamTask = nil
    _streamSession?.invalidateAndCancel()
    _streamSession = nil
  }

  private func openStream(_ url: String, generation: Int) {
    workQueue.async {
      let auth: String?
      do {
        auth = try self.authToken()
      } catch {
        DispatchQueue.main.async {
          guard generation == self._streamGeneration else {
            return
          }
          self.FirebaseError(error.localizedDescription)
          self.retryStream(url, generation: generation)
        }
        return
      }
      DispatchQueue.main.async {
        guard generation == self._streamGeneration else {
          return
        }
        var full = url
        if let auth = auth, !auth.isEmpty {
          full += "?auth=" + FirebaseDB.encode(auth)
        }
        guard let u = URL(string: full) else {
          self.FirebaseError("FirebaseURL is not a valid address.")
          return
        }
        var req = URLRequest(url: u)
        req.setValue("text/event-stream", forHTTPHeaderField: "Accept")
        let config = URLSessionConfiguration.default
        // Firebase sends a keep-alive every 30 seconds while the stream is open.
        config.timeoutIntervalForRequest = 75
        config.timeoutIntervalForResource = 7 * 24 * 3600
        let session = URLSession(configuration: config, delegate: self, delegateQueue: .main)
        self._streamSession = session
        self._streamBuffer = Data()
        self._streamEvent = nil
        self._streamData = ""
        let task = session.dataTask(with: req)
        self._streamTask = task
        task.resume()
      }
    }
  }

  private func retryStream(_ url: String, generation: Int) {
    let delay = _streamBackoff
    _streamBackoff = min(_streamBackoff * 2, 30)
    DispatchQueue.main.asyncAfter(deadline: .now() + delay) {
      if generation == self._streamGeneration {
        self.openStream(url, generation: generation)
      }
    }
  }

  open func urlSession(_ session: URLSession, task: URLSessionTask,
                       willPerformHTTPRedirection response: HTTPURLResponse,
                       newRequest request: URLRequest,
                       completionHandler: @escaping (URLRequest?) -> Void) {
    var next = request
    next.setValue("text/event-stream", forHTTPHeaderField: "Accept")
    completionHandler(next)
  }

  open func urlSession(_ session: URLSession, dataTask: URLSessionDataTask,
                       didReceive response: URLResponse,
                       completionHandler: @escaping (URLSession.ResponseDisposition) -> Void) {
    guard dataTask === _streamTask, let http = response as? HTTPURLResponse else {
      completionHandler(.cancel)
      return
    }
    if http.statusCode >= 300 {
      if http.statusCode == 401 && !_apiKey.isEmpty {
        withState { _idToken = nil }
        completionHandler(.cancel)   // didCompleteWithError opens the stream again.
      } else {
        FirebaseError("Firebase error \(http.statusCode) while listening for changes. "
                      + "Check FirebaseToken, ApiKey and the database rules.")
        stopStream()
        completionHandler(.cancel)
      }
      return
    }
    _streamBackoff = 1
    completionHandler(.allow)
  }

  open func urlSession(_ session: URLSession, dataTask: URLSessionDataTask,
                       didReceive data: Data) {
    guard dataTask === _streamTask else {
      return
    }
    _streamBuffer.append(data)
    while let nl = _streamBuffer.firstIndex(of: 0x0A) {
      var lineData = _streamBuffer.subdata(in: _streamBuffer.startIndex..<nl)
      _streamBuffer.removeSubrange(_streamBuffer.startIndex...nl)
      if lineData.last == 0x0D {
        lineData.removeLast()
      }
      let line = String(data: lineData, encoding: .utf8) ?? ""
      if line.isEmpty {
        if let event = _streamEvent {
          let generation = _streamGeneration
          handleEvent(event, _streamData, generation: generation)
          if generation != _streamGeneration {
            return
          }
        }
        _streamEvent = nil
        _streamData = ""
      } else if line.hasPrefix("event:") {
        _streamEvent = String(line.dropFirst(6)).trimmingCharacters(in: .whitespaces)
      } else if line.hasPrefix("data:") {
        if !_streamData.isEmpty {
          _streamData += "\n"
        }
        _streamData += String(line.dropFirst(5)).trimmingCharacters(in: .whitespaces)
      }
    }
  }

  open func urlSession(_ session: URLSession, task: URLSessionTask,
                       didCompleteWithError error: Error?) {
    guard task === _streamTask else {
      return
    }
    let generation = _streamGeneration
    _streamTask = nil
    session.finishTasksAndInvalidate()
    _streamSession = nil
    if let url = task.originalRequest?.url, var parts = URLComponents(url: url,
        resolvingAgainstBaseURL: false) {
      parts.query = nil
      if let base = parts.url?.absoluteString {
        retryStream(base, generation: generation)
      }
    }
  }

  private func handleEvent(_ event: String, _ data: String, generation: Int) {
    switch event {
    case "keep-alive":
      return
    case "cancel":
      FirebaseError("Firebase stopped sending changes: "
                    + (data.isEmpty || data == "null" ? "permission denied" : data)
                    + ". Check the database rules.")
      stopStream()
      return
    case "auth_revoked":
      withState { _idToken = nil }
      _streamTask?.cancel()        // didCompleteWithError opens it again with a new token.
      return
    case "put", "patch":
      break
    default:
      return
    }
    guard let msg = FirebaseDB.parse(data.data(using: .utf8) ?? Data()) as? [String: Any] else {
      return
    }
    let path = msg["path"] as? String ?? "/"
    var value: Any? = msg["data"]
    if value is NSNull {
      value = nil
    }
    let parts = path.split(separator: "/").map(String.init).filter { !$0.isEmpty }
    if parts.isEmpty {
      if let all = value as? [String: Any] {
        for (tag, v) in all {
          fireChanged(tag, v, generation: generation)
        }
      }
    } else if parts.count == 1 {
      fireChanged(parts[0], value, generation: generation)
    } else {
      // Something inside a tag changed: send the whole tag, as the Android component does.
      let tag = parts[0]
      guard let url = tagUrl(tag) else {
        return
      }
      workQueue.async {
        if let r = try? self.request("GET", url), r.code < 300 {
          let v = FirebaseDB.parse(r.body)
          DispatchQueue.main.async {
            self.fireChanged(tag, v, generation: generation)
          }
        }
      }
    }
  }

  private func fireChanged(_ tag: String, _ value: Any?, generation: Int) {
    guard generation == _streamGeneration, let text = FirebaseDB.storedText(value) else {
      return
    }
    DataChanged(tag, text as NSString)
  }

  // MARK: Firebase Authentication (REST)

  /// The token to send as "auth", signing in first when ApiKey is set. Not on the main thread.
  private func authToken() throws -> String? {
    let apiKey = _apiKey
    let customToken = _firebaseToken
    if apiKey.isEmpty {
      return customToken.isEmpty ? nil : customToken
    }
    return try authQueue.sync { () throws -> String? in
      let key = FirebaseDB.prefsKey(apiKey, customToken)
      let (cached, epoch, saved): (String?, Int, String?) = withState {
        if let id = _idToken, Date() < _idTokenExpiresAt.addingTimeInterval(-60) {
          return (id, _signInEpoch, nil)
        }
        if _refreshToken == nil {
          _refreshToken = UserDefaults.standard.string(forKey: key)
        }
        return (nil, _signInEpoch, _refreshToken)
      }
      if let id = cached {
        return id
      }
      if let refresh = saved {
        let body = "grant_type=refresh_token&refresh_token=" + FirebaseDB.encode(refresh)
        if let r = try? FirebaseDB.post("https://securetoken.googleapis.com/v1/token?key="
                                        + FirebaseDB.encode(apiKey), body,
                                        "application/x-www-form-urlencoded"),
           let id = r["id_token"] as? String {
          useTokens(id, r["refresh_token"] as? String ?? refresh, r["expires_in"],
                    r["user_id"] as? String, epoch: epoch, key: key)
          return id
        }
        withState { if epoch == _signInEpoch { _refreshToken = nil } }
      }
      var req: [String: Any] = ["returnSecureToken": true]
      let url: String
      if !customToken.isEmpty {
        req["token"] = customToken
        url = "https://identitytoolkit.googleapis.com/v1/accounts:signInWithCustomToken?key="
          + FirebaseDB.encode(apiKey)
      } else {
        url = "https://identitytoolkit.googleapis.com/v1/accounts:signUp?key="
          + FirebaseDB.encode(apiKey)
      }
      let data = try JSONSerialization.data(withJSONObject: req)
      let r = try FirebaseDB.post(url, String(data: data, encoding: .utf8) ?? "{}",
                                  "application/json; charset=utf-8")
      guard let id = r["idToken"] as? String, let refresh = r["refreshToken"] as? String else {
        throw FirebaseFailure(message: "Firebase sign-in answered in an unexpected way.")
      }
      useTokens(id, refresh, r["expiresIn"], r["localId"] as? String, epoch: epoch, key: key)
      return id
    }
  }

  private func useTokens(_ id: String, _ refresh: String, _ expiresIn: Any?, _ uid: String?,
                         epoch: Int, key: String) {
    stateLock.lock()
    defer { stateLock.unlock() }
    guard epoch == _signInEpoch else {
      return      // The properties changed while signing in: keep nothing.
    }
    var seconds: Double = 3600
    if let s = expiresIn as? String, let d = Double(s) {
      seconds = d
    } else if let n = expiresIn as? NSNumber {
      seconds = n.doubleValue
    }
    _idToken = id
    _refreshToken = refresh
    _idTokenExpiresAt = Date().addingTimeInterval(seconds)
    var user = uid ?? ""
    if user.isEmpty {
      user = FirebaseDB.subject(of: id)
    }
    _userId = user
    UserDefaults.standard.set(refresh, forKey: key)
  }

  private func forgetSignIn(_ saved: Bool) {
    let key = FirebaseDB.prefsKey(_apiKey, _firebaseToken)
    withState {
      _signInEpoch += 1
      if saved && !_apiKey.isEmpty {
        UserDefaults.standard.removeObject(forKey: key)
      }
      _idToken = nil
      _refreshToken = nil
      _idTokenExpiresAt = Date.distantPast
      _userId = ""
    }
  }

  private static func prefsKey(_ apiKey: String, _ token: String) -> String {
    // A stable hash (Swift's own hashValue changes between runs).
    var h: UInt64 = 5381
    for b in token.utf8 {
      h = (h &* 33) &+ UInt64(b)
    }
    return prefsPrefix + apiKey + "." + String(h, radix: 16)
  }

  private static func subject(of jwt: String) -> String {
    let parts = jwt.split(separator: ".")
    guard parts.count > 1 else {
      return ""
    }
    var b64 = String(parts[1]).replacingOccurrences(of: "-", with: "+")
      .replacingOccurrences(of: "_", with: "/")
    while b64.count % 4 != 0 {
      b64 += "="
    }
    guard let data = Data(base64Encoded: b64),
          let o = try? JSONSerialization.jsonObject(with: data) as? [String: Any] else {
      return ""
    }
    return o["user_id"] as? String ?? o["sub"] as? String ?? ""
  }

  private static func post(_ url: String, _ body: String, _ type: String) throws -> [String: Any] {
    guard let u = URL(string: url) else {
      throw FirebaseFailure(message: "ApiKey is not valid.")
    }
    var req = URLRequest(url: u, timeoutInterval: 20)
    req.httpMethod = "POST"
    req.httpBody = body.data(using: .utf8)
    req.setValue(type, forHTTPHeaderField: "Content-Type")
    let r = try perform(req)
    let obj = (try? JSONSerialization.jsonObject(with: r.body)) as? [String: Any] ?? [:]
    if r.code >= 300 {
      var why = (obj["error"] as? [String: Any])?["message"] as? String
        ?? String(data: r.body, encoding: .utf8) ?? "error \(r.code)"
      if why.contains("ADMIN_ONLY_OPERATION") || why.contains("OPERATION_NOT_ALLOWED") {
        why += " (turn on Anonymous sign-in in Firebase Authentication, or set FirebaseToken "
          + "to a custom token)"
      }
      throw FirebaseFailure(message: "Firebase sign-in failed: " + why)
    }
    return obj
  }
}
