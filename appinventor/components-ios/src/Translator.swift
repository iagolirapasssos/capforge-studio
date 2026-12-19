// -*- mode: swift; swift-mode:basic-offset: 2; -*-
// 2023 MIT, All rights reserved
// Released under the Apache License, Version 2.0
// http://www.apache.org/licenses/LICENSE-2.0

import Foundation
import Base58Swift

public let TRANSLATOR_SERVICE_URL = "https://tr.appinventor.mit.edu/tr/v1"

@objc open class Translator: NonvisibleComponent, URLSessionDelegate {
  private static let _rootCerts = [readCert("comodo_root")!, readCert("dst_root_x3")!] as NSArray
  private var _urlSession: URLSession! = nil
  private var _apiKey = ""
  private var _provider = "MyMemory"
  private var _email = ""

  public override init(_ container: ComponentContainer) {
    super.init(container)
    _urlSession = URLSession(configuration: URLSessionConfiguration.default, delegate: self,
                             delegateQueue: nil)
  }

  // MARK: Properties

  @objc open var ApiKey: String {
    get {
      return _apiKey
    }
    set {
      _apiKey = newValue
    }
  }

  /// MyMemory (free, no key) or MIT (needs ApiKey).
  @objc open var Provider: String {
    get {
      return _provider
    }
    set {
      if newValue == "MyMemory" || newValue == "MIT" {
        _provider = newValue
      }
    }
  }

  @objc open var Email: String {
    get {
      return _email
    }
    set {
      _email = newValue.trimmingCharacters(in: .whitespaces)
    }
  }

  /// Free translations from MyMemory, as on Android.
  private func myMemory(_ src: String, _ target: String, _ text: String) {
    var c = URLComponents(string: "https://api.mymemory.translated.net/get")!
    c.queryItems = [URLQueryItem(name: "q", value: text),
                    URLQueryItem(name: "langpair", value: (src == "auto" ? "Autodetect" : src) + "|" + target)]
    if !_email.isEmpty {
      c.queryItems?.append(URLQueryItem(name: "de", value: _email))
    }
    guard let url = c.url else {
      GotTranslation(400, "Error Fetching Translation")
      return
    }
    URLSession.shared.dataTask(with: url) { data, response, error in
      guard let data = data,
            let json = (try? JSONSerialization.jsonObject(with: data)) as? [String: Any] else {
        self.GotTranslation(400, "Error Fetching Translation: " + (error?.localizedDescription ?? ""))
        return
      }
      let status = (json["responseStatus"] as? Int) ?? Int((json["responseStatus"] as? String) ?? "") ?? 400
      let translated = ((json["responseData"] as? [String: Any])?["translatedText"] as? String) ?? ""
      if status == 200 {
        self.GotTranslation(200, translated)
      } else {
        self.GotTranslation(Int32(status), (json["responseDetails"] as? String) ?? translated)
      }
    }.resume()
  }

  // MARK: Methods

  @objc open func RequestTranslation(_ languageToTranslateTo: String, _ textToTranslate: String) {
    if _provider != "MIT" || _apiKey.isEmpty {
      let parts = languageToTranslateTo.split("-")
      if parts.count == 2 {
        myMemory(String(parts[0]), String(parts[1]), textToTranslate)
      } else {
        myMemory("auto", languageToTranslateTo, textToTranslate)
      }
      return
    }
    guard let url = URL(string: TRANSLATOR_SERVICE_URL) else {
      showAlert(message: "Unable to parse translator service URL")
      return
    }
    guard let decodedTokenBytes = Base58.base58Decode(_apiKey) else {
      showAlert(message: "Unable to decode api key")
      return
    }
    let languages = languageToTranslateTo.split("-")
    guard languages.count <= 2 else {
      DispatchQueue.main.async {
        self.GotTranslation(400, "More than two languages provided")
      }
      return
    }
    var srcLanguage = "auto"
    var targetLanguage = languageToTranslateTo
    if languages.count == 2 {
      srcLanguage = languages[0]
      targetLanguage = languages[1]
    }
    let decodedToken = Data(decodedTokenBytes)
    do {
      let parsedToken = try Token(serializedData: decodedToken)
      let body = Request.with {
        $0.token = parsedToken
        $0.totranslate = textToTranslate
        $0.sourcelanguage = srcLanguage
        $0.targetlanguage = targetLanguage
      }
      var request = URLRequest(url: url)
      request.httpMethod = "POST"
      request.httpBody = try body.serializedData()
      let task = _urlSession.dataTask(with: request) { data, response, error in
        DispatchQueue.main.async {
          if let response = response as? HTTPURLResponse, let data = data {
            var content: String? = nil
            if response.statusCode == 200 {
              let resp = try? Response(serializedData: data)
              content = resp?.translated
            } else {
              content = String(data: data, encoding: .utf8) ?? "Unable to decode error message"
            }
            self.GotTranslation(Int32(response.statusCode), content ?? "")
          } else if let error = error {
            print("Error in Translator API call \(error)")
          } else {
            print("Unknown path")
          }
        }
      }
      task.priority = 1.0
      task.resume()
    } catch {
      print("Error in translation: \(error)")
    }
  }

  // MARK: Events

  @objc open func GotTranslation(_ responseCode: Int32, _ translation: String) {
    DispatchQueue.main.async {
      EventDispatcher.dispatchEvent(of: self, called: "GotTranslation",
                                    arguments: responseCode as AnyObject, translation as NSString)
    }
  }

  // MARK: URLSessionDelegate Implementation

  public func urlSession(_ session: URLSession, didReceive challenge: URLAuthenticationChallenge,
                         completionHandler: @escaping (URLSession.AuthChallengeDisposition, URLCredential?) -> Void) {
    guard challenge.protectionSpace.authenticationMethod == NSURLAuthenticationMethodServerTrust else {
      completionHandler(URLSession.AuthChallengeDisposition.performDefaultHandling, nil)
      return
    }
    guard challenge.protectionSpace.host == "tr.appinventor.mit.edu" else {
      completionHandler(URLSession.AuthChallengeDisposition.performDefaultHandling, nil)
      return
    }
    guard let trust = challenge.protectionSpace.serverTrust else {
      completionHandler(URLSession.AuthChallengeDisposition.performDefaultHandling, nil)
      return
    }
    SecTrustSetAnchorCertificates(trust, Translator._rootCerts)
    let credential = URLCredential(trust: trust)
    completionHandler(URLSession.AuthChallengeDisposition.useCredential, credential)
  }

}
