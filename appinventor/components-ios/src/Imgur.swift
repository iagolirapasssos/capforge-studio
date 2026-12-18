// -*- mode: swift; swift-mode:basic-offset: 2; -*-
// Copyright 2024-2026 Francisco Iago Lira Passos. MIT License.
// Native port of iagolirapasssos/imgur-app-inventor-extension for CapForge Studio.

import Foundation

/// Uploads pictures to Imgur and gives back their public link. Mirrors the Android component.
open class Imgur: NonvisibleComponent {
  private static let api = "https://api.imgur.com/3/"
  private static let boundary = "----CapForgeImgur7MA4YWxkTrZu0gW"

  private var _clientId = ""
  private var _accessToken = ""
  private var _busy = false
  private var _lastLink = ""

  @objc public override init(_ parent: ComponentContainer) {
    super.init(parent)
  }

  // MARK: Properties

  @objc open var ClientId: String {
    get { return _clientId }
    set { _clientId = newValue.trimmingCharacters(in: .whitespacesAndNewlines) }
  }

  @objc open var AccessToken: String {
    get { return _accessToken }
    set { _accessToken = newValue.trimmingCharacters(in: .whitespacesAndNewlines) }
  }

  @objc open var Busy: Bool {
    return _busy
  }

  @objc open var LastLink: String {
    return _lastLink
  }

  // MARK: Methods

  @objc open func UploadImage(_ path: String, _ title: String, _ description: String) {
    guard ready("UploadImage") else { return }
    guard let data = AssetManager.shared.dataFromPath(path: path) else {
      ErrorOccurred("UploadImage", "Could not read the picture at \(path)")
      return
    }
    var body = Data()
    field(&body, "type", "file")
    if !title.isEmpty { field(&body, "title", title) }
    if !description.isEmpty { field(&body, "description", description) }
    let name = (path as NSString).lastPathComponent.isEmpty ? "image.png" : (path as NSString).lastPathComponent
    body.append("--\(Imgur.boundary)\r\n".data(using: .utf8)!)
    body.append("Content-Disposition: form-data; name=\"image\"; filename=\"\(name)\"\r\n".data(using: .utf8)!)
    body.append("Content-Type: application/octet-stream\r\n\r\n".data(using: .utf8)!)
    body.append(data)
    body.append("\r\n--\(Imgur.boundary)--\r\n".data(using: .utf8)!)
    request("POST", Imgur.api + "image", body, "multipart/form-data; boundary=\(Imgur.boundary)",
            method: "UploadImage") { json in self.reportUpload(json) }
  }

  @objc open func UploadImageFromUrl(_ url: String, _ title: String, _ description: String) {
    guard ready("UploadImageFromUrl") else { return }
    let text = "type=url&image=\(enc(url))&title=\(enc(title))&description=\(enc(description))"
    request("POST", Imgur.api + "image", text.data(using: .utf8), "application/x-www-form-urlencoded",
            method: "UploadImageFromUrl") { json in self.reportUpload(json) }
  }

  @objc open func DeleteImage(_ deleteHashOrId: String) {
    guard ready("DeleteImage") else { return }
    request("DELETE", Imgur.api + "image/" + enc(deleteHashOrId), nil, nil, method: "DeleteImage") { json in
      self.ImageDeleted(deleteHashOrId, (json["success"] as? Bool) ?? false)
    }
  }

  @objc open func GetImageInfo(_ imageId: String) {
    guard ready("GetImageInfo") else { return }
    request("GET", Imgur.api + "image/" + enc(imageId), nil, nil, method: "GetImageInfo") { json in
      guard let d = json["data"] as? [String: Any] else {
        self.ErrorOccurred("GetImageInfo", "Imgur sent no data")
        return
      }
      self.ImageInfoReceived(d["id"] as? String ?? "", d["link"] as? String ?? "",
                             d["title"] as? String ?? "", d["description"] as? String ?? "",
                             Int32(d["width"] as? Int ?? 0), Int32(d["height"] as? Int ?? 0),
                             Int32(d["views"] as? Int ?? 0), self.jsonText(json))
    }
  }

  // MARK: Events

  @objc open func ImageUploaded(_ link: String, _ imageId: String, _ deleteHash: String, _ response: String) {
    EventDispatcher.dispatchEvent(of: self, called: "ImageUploaded", arguments: link as AnyObject,
                                  imageId as AnyObject, deleteHash as AnyObject, response as AnyObject)
  }

  @objc open func ImageDeleted(_ deleteHash: String, _ success: Bool) {
    EventDispatcher.dispatchEvent(of: self, called: "ImageDeleted", arguments: deleteHash as AnyObject,
                                  success as AnyObject)
  }

  @objc open func ImageInfoReceived(_ imageId: String, _ link: String, _ title: String, _ description: String,
                                    _ width: Int32, _ height: Int32, _ views: Int32, _ response: String) {
    EventDispatcher.dispatchEvent(of: self, called: "ImageInfoReceived", arguments: imageId as AnyObject,
                                  link as AnyObject, title as AnyObject, description as AnyObject,
                                  width as AnyObject, height as AnyObject, views as AnyObject,
                                  response as AnyObject)
  }

  @objc open func ErrorOccurred(_ method: String, _ message: String) {
    EventDispatcher.dispatchEvent(of: self, called: "ErrorOccurred", arguments: method as AnyObject,
                                  message as AnyObject)
  }

  // MARK: Helpers

  private func ready(_ method: String) -> Bool {
    if _clientId.isEmpty && _accessToken.isEmpty {
      ErrorOccurred(method, "Set ClientId (or AccessToken) first.")
      return false
    }
    if _busy {
      ErrorOccurred(method, "Imgur is still busy with the last request.")
      return false
    }
    return true
  }

  private func reportUpload(_ json: [String: Any]) {
    guard let d = json["data"] as? [String: Any], let link = d["link"] as? String, !link.isEmpty else {
      ErrorOccurred("UploadImage", "Imgur sent no link")
      return
    }
    _lastLink = link
    ImageUploaded(link, d["id"] as? String ?? "", d["deletehash"] as? String ?? "", jsonText(json))
  }

  private func field(_ body: inout Data, _ name: String, _ value: String) {
    body.append("--\(Imgur.boundary)\r\nContent-Disposition: form-data; name=\"\(name)\"\r\n\r\n\(value)\r\n"
      .data(using: .utf8)!)
  }

  private func enc(_ s: String) -> String {
    var allowed = CharacterSet.alphanumerics
    allowed.insert(charactersIn: "-._~")
    return s.addingPercentEncoding(withAllowedCharacters: allowed) ?? ""
  }

  private func jsonText(_ json: [String: Any]) -> String {
    guard let data = try? JSONSerialization.data(withJSONObject: json) else { return "" }
    return String(data: data, encoding: .utf8) ?? ""
  }

  private func request(_ verb: String, _ url: String, _ body: Data?, _ contentType: String?,
                       method: String, done: @escaping ([String: Any]) -> Void) {
    guard let u = URL(string: url) else {
      ErrorOccurred(method, "Bad address")
      return
    }
    var req = URLRequest(url: u, timeoutInterval: 60)
    req.httpMethod = verb
    req.setValue(_accessToken.isEmpty ? "Client-ID \(_clientId)" : "Bearer \(_accessToken)",
                 forHTTPHeaderField: "Authorization")
    req.setValue("application/json", forHTTPHeaderField: "Accept")
    if let body = body {
      req.httpBody = body
      req.setValue(contentType, forHTTPHeaderField: "Content-Type")
    }
    _busy = true
    URLSession.shared.dataTask(with: req) { data, response, error in
      let code = (response as? HTTPURLResponse)?.statusCode ?? 0
      let json = (data.flatMap { try? JSONSerialization.jsonObject(with: $0) } as? [String: Any]) ?? [:]
      DispatchQueue.main.async {
        self._busy = false
        if let error = error {
          self.ErrorOccurred(method, error.localizedDescription)
        } else if code >= 400 {
          let detail = (json["data"] as? [String: Any])?["error"].map { ": \($0)" } ?? ""
          self.ErrorOccurred(method, "Imgur answered \(code)\(detail)")
        } else {
          done(json)
        }
      }
    }.resume()
  }
}
