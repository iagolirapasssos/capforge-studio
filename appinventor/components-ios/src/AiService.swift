// -*- mode: swift; swift-mode:basic-offset: 2; -*-
// Copyright 2026 CapForge Studio
// Released under the Apache License, Version 2.0
// http://www.apache.org/licenses/LICENSE-2.0

import Foundation

/// Talks to ChatGPT, Claude, Gemini and DeepSeek directly with the app's own key.
/// Shared by ChatBot and ImageBot. It mirrors the Android AiService.
public final class AiService {
  public static let chatgpt = "chatgpt"
  public static let claude = "claude"
  public static let gemini = "gemini"
  public static let deepseek = "deepseek"
  public static let providers = [chatgpt, claude, gemini, deepseek]

  static let anthropicVersion = "2026-10-21"
  static let timeout: TimeInterval = 180

  static let chatModelLists: [String: [String]] = [
    chatgpt: ["gpt-6.3-astra", "gpt-6-luna", "gpt-5.6-luna"],
    claude: ["claude-opus-5-5", "claude-sonnet-5-5", "claude-haiku-5-5", "claude-fable-5-2"],
    gemini: ["gemini-3.8-flash", "gemini-3.6-flash", "gemini-3.1-pro-preview",
             "gemini-3.5-flash-lite"],
    deepseek: ["deepseek-flash", "deepseek-v4-pro"]
  ]

  static let imageModelLists: [String: [String]] = [
    chatgpt: ["gpt-image-2.6-sunburst", "gpt-image-2.6-flare", "gpt-image-2.5-sunburst",
              "gpt-image-2.5-flare"],
    gemini: ["gemini-nano-banana-2.1", "gemini-nano-banana-3", "gemini-3.1-flash-image",
             "gemini-3-pro-image", "gemini-3.1-flash-lite-image"]
  ]

  public struct Failure: Error {
    public let code: Int32
    public let message: String
  }

  public struct Turn {
    public let fromUser: Bool
    public let text: String
  }

  public struct Picture {
    public let data: Data
    public let mime: String
    public let text: String
  }

  public static func normalize(_ provider: String) -> String {
    let p = provider.trimmingCharacters(in: .whitespaces).lowercased()
    switch p {
    case "openai", "gpt", "chatgpt", "":
      return chatgpt
    case "anthropic", "claude":
      return claude
    case "google", "gemini":
      return gemini
    case "deepseek":
      return deepseek
    default:
      return p
    }
  }

  public static func label(_ provider: String) -> String {
    switch normalize(provider) {
    case claude: return "Claude"
    case gemini: return "Gemini"
    case deepseek: return "DeepSeek"
    default: return "ChatGPT"
    }
  }

  public static func chatModels(_ provider: String) -> [String] {
    return chatModelLists[normalize(provider)] ?? chatModelLists[chatgpt]!
  }

  public static func imageModels(_ provider: String) -> [String] {
    return imageModelLists[normalize(provider) == gemini ? gemini : chatgpt]!
  }

  static func baseUrl(_ provider: String, _ custom: String) -> String {
    var b = custom.trimmingCharacters(in: .whitespaces)
    if !b.isEmpty && b != "DEFAULT" {
      while b.hasSuffix("/") {
        b.removeLast()
      }
      return b
    }
    switch normalize(provider) {
    case claude: return "https://api.anthropic.com"
    case gemini: return "https://generativelanguage.googleapis.com"
    case deepseek: return "https://api.deepseek.com"
    default: return "https://api.openai.com"
    }
  }

  // MARK: Chat

  public static func chat(provider: String, model: String, apiKey: String, system: String,
                          history: [Turn], question: String, image: Picture?, customUrl: String,
                          done: @escaping (Result<String, Failure>) -> Void) {
    let p = normalize(provider)
    let key = apiKey.trimmingCharacters(in: .whitespaces)
    if key.isEmpty {
      done(.failure(Failure(code: 401, message: "Set the ApiKey property to your \(label(p)) API key.")))
      return
    }
    let m = model.trimmingCharacters(in: .whitespaces).isEmpty ? chatModels(p)[0]
        : model.trimmingCharacters(in: .whitespaces)
    let base = baseUrl(p, customUrl)
    let sys = system.trimmingCharacters(in: .whitespacesAndNewlines)
    switch p {
    case claude:
      var messages: [[String: Any]] = history.map {
        ["role": $0.fromUser ? "user" : "assistant", "content": [["type": "text", "text": $0.text]]]
      }
      var content: [[String: Any]] = []
      if let image = image {
        content.append(["type": "image", "source": ["type": "base64", "media_type": image.mime,
                                                    "data": image.data.base64EncodedString()]])
      }
      content.append(["type": "text", "text": question])
      messages.append(["role": "user", "content": content])
      var body: [String: Any] = ["model": m, "max_tokens": 8192, "messages": messages]
      if !sys.isEmpty {
        body["system"] = system
      }
      var headers = ["x-api-key": key, "anthropic-version": anthropicVersion]
      if m.hasPrefix("claude-opus-5-5") || m.hasPrefix("claude-sonnet-5-5") || m.hasPrefix("claude-fable-5") {
        // If a safety check declines the request, Anthropic answers with a fitting model instead.
        body["fallbacks"] = "default"
        headers["anthropic-beta"] = "server-side-fallback-2026-07-01"
      }
      post(base + "/v1/messages", body, headers, done) { (res: [String: Any]) throws -> String in
        var out = ""
        for part in (res["content"] as? [[String: Any]]) ?? [] where part["type"] as? String == "text" {
          out += part["text"] as? String ?? ""
        }
        if out.isEmpty && res["stop_reason"] as? String == "refusal" {
          let why = (res["stop_details"] as? [String: Any])?["explanation"] as? String ?? ""
          throw Failure(code: 200, message: why.isEmpty ? "Claude declined this request." : why)
        }
        return out
      }
    case gemini:
      var contents: [[String: Any]] = history.map {
        ["role": $0.fromUser ? "user" : "model", "parts": [["text": $0.text]]]
      }
      var parts: [[String: Any]] = [["text": question]]
      if let image = image {
        parts.append(["inline_data": ["mime_type": image.mime, "data": image.data.base64EncodedString()]])
      }
      contents.append(["role": "user", "parts": parts])
      var body: [String: Any] = ["contents": contents]
      if !sys.isEmpty {
        body["systemInstruction"] = ["parts": [["text": system]]]
      }
      post(base + "/v1beta/models/\(enc(m)):generateContent", body, ["x-goog-api-key": key], done) { (res: [String: Any]) throws -> String in
        guard let candidates = res["candidates"] as? [[String: Any]], let first = candidates.first else {
          if let feedback = res["promptFeedback"] as? [String: Any] {
            throw Failure(code: 200, message: "Gemini blocked the request: \(feedback["blockReason"] ?? "")")
          }
          throw Failure(code: 200, message: "Gemini sent no answer.")
        }
        var out = ""
        let parts = ((first["content"] as? [String: Any])?["parts"] as? [[String: Any]]) ?? []
        for part in parts where (part["thought"] as? Bool) != true {
          out += part["text"] as? String ?? ""
        }
        return out
      }
    case deepseek:
      if image != nil {
        done(.failure(Failure(code: 400, message: "DeepSeek does not read images. Use ChatGPT, Claude or Gemini.")))
        return
      }
      var messages: [[String: Any]] = []
      if !sys.isEmpty {
        messages.append(["role": "system", "content": system])
      }
      messages += history.map { ["role": $0.fromUser ? "user" : "assistant", "content": $0.text] }
      messages.append(["role": "user", "content": question])
      post(base + "/chat/completions", ["model": m, "messages": messages],
           ["Authorization": "Bearer " + key], done) { (res: [String: Any]) throws -> String in
        let choices = res["choices"] as? [[String: Any]] ?? []
        return (choices.first?["message"] as? [String: Any])?["content"] as? String ?? ""
      }
    case chatgpt:
      var input: [[String: Any]] = history.map {
        ["role": $0.fromUser ? "user" : "assistant",
         "content": [["type": $0.fromUser ? "input_text" : "output_text", "text": $0.text]]]
      }
      var content: [[String: Any]] = [["type": "input_text", "text": question]]
      if let image = image {
        content.append(["type": "input_image",
                        "image_url": "data:\(image.mime);base64,\(image.data.base64EncodedString())"])
      }
      input.append(["role": "user", "content": content])
      var body: [String: Any] = ["model": m, "input": input, "store": false]
      if !sys.isEmpty {
        body["instructions"] = system
      }
      post(base + "/v1/responses", body, ["Authorization": "Bearer " + key], done) { (res: [String: Any]) throws -> String in
        if let direct = res["output_text"] as? String, !direct.isEmpty {
          return direct
        }
        var out = ""
        for item in (res["output"] as? [[String: Any]]) ?? [] where item["type"] as? String == "message" {
          for part in (item["content"] as? [[String: Any]]) ?? [] {
            if part["type"] as? String == "output_text" {
              out += part["text"] as? String ?? ""
            } else if part["type"] as? String == "refusal" {
              throw Failure(code: 200, message: part["refusal"] as? String ?? "The request was refused.")
            }
          }
        }
        return out
      }
    default:
      done(.failure(Failure(code: 400, message: "Unknown provider: \(provider). Use chatgpt, claude, gemini or deepseek.")))
    }
  }

  // MARK: Pictures

  /// Every picture model, ChatGPT first, then Gemini.
  public static func allImageModels() -> [String] {
    return (imageModelLists[chatgpt] ?? []) + (imageModelLists[gemini] ?? [])
  }

  /// Works out which provider serves a picture model from its name.
  public static func imageProvider(_ model: String) -> String {
    let m = model.trimmingCharacters(in: .whitespaces).lowercased()
    if m.hasPrefix("gemini") || m.contains("banana") || m.hasPrefix("imagen") {
      return gemini
    }
    return chatgpt
  }

  public static func createImage(provider: String, model: String, apiKey: String, prompt: String,
                                 size: String, source: Picture?, mask: Picture? = nil,
                                 customUrl: String,
                                 done: @escaping (Result<Picture, Failure>) -> Void) {
    let p = normalize(provider)
    let key = apiKey.trimmingCharacters(in: .whitespaces)
    if key.isEmpty {
      done(.failure(Failure(code: 401, message: "Set the ApiKey property to your \(label(p)) API key.")))
      return
    }
    if p != chatgpt && p != gemini {
      done(.failure(Failure(code: 400, message: "\(label(p)) does not make pictures. Use chatgpt or gemini.")))
      return
    }
    let m = model.trimmingCharacters(in: .whitespaces).isEmpty ? imageModels(p)[0]
        : model.trimmingCharacters(in: .whitespaces)
    let base = baseUrl(p, customUrl)
    let s = size.trimmingCharacters(in: .whitespaces)
    if p == gemini {
      var parts: [[String: Any]] = [["text": prompt]]
      if let source = source {
        parts.append(["inline_data": ["mime_type": source.mime, "data": source.data.base64EncodedString()]])
      }
      var config: [String: Any] = ["responseModalities": ["TEXT", "IMAGE"]]
      if s.range(of: "^\\d+\\s*:\\s*\\d+$", options: .regularExpression) != nil {
        config["imageConfig"] = ["aspectRatio": s.replacingOccurrences(of: " ", with: "")]
      }
      let body: [String: Any] = ["contents": [["role": "user", "parts": parts]], "generationConfig": config]
      post(base + "/v1beta/models/\(enc(m)):generateContent", body, ["x-goog-api-key": key], done) { (res: [String: Any]) throws -> Picture in
        let first = (res["candidates"] as? [[String: Any]])?.first
        let parts = ((first?["content"] as? [String: Any])?["parts"] as? [[String: Any]]) ?? []
        var text = ""
        for part in parts where (part["thought"] as? Bool) != true {
          if let inline = (part["inlineData"] ?? part["inline_data"]) as? [String: Any],
             let b64 = inline["data"] as? String, let data = Data(base64Encoded: b64) {
            let mime = (inline["mimeType"] ?? inline["mime_type"]) as? String ?? "image/png"
            return Picture(data: data, mime: mime, text: text)
          }
          text += part["text"] as? String ?? ""
        }
        throw Failure(code: 200, message: text.isEmpty ? "Gemini sent no picture." : text)
      }
      return
    }
    let parse: ([String: Any]) throws -> Picture = { res in
      guard let first = (res["data"] as? [[String: Any]])?.first else {
        throw Failure(code: 200, message: "ChatGPT sent no picture.")
      }
      let revised = first["revised_prompt"] as? String ?? ""
      if let b64 = first["b64_json"] as? String, let data = Data(base64Encoded: b64) {
        return Picture(data: data, mime: "image/png", text: revised)
      }
      if let url = first["url"] as? String, let u = URL(string: url), let data = try? Data(contentsOf: u) {
        return Picture(data: data, mime: "image/png", text: revised)
      }
      throw Failure(code: 200, message: "ChatGPT sent no picture.")
    }
    if let source = source {
      var fields = [("model", m), ("prompt", prompt)]
      if !s.isEmpty && s.lowercased() != "auto" {
        fields.append(("size", s))
      }
      let boundary = "----CapForge\(UUID().uuidString)"
      var body = Data()
      for (name, value) in fields {
        body.append("--\(boundary)\r\nContent-Disposition: form-data; name=\"\(name)\"\r\n\r\n\(value)\r\n".data(using: .utf8)!)
      }
      let ext = source.mime.contains("jpeg") ? "jpg" : source.mime.contains("webp") ? "webp" : "png"
      body.append("--\(boundary)\r\nContent-Disposition: form-data; name=\"image[]\"; filename=\"image.\(ext)\"\r\nContent-Type: \(source.mime)\r\n\r\n".data(using: .utf8)!)
      body.append(source.data)
      if let mask = mask {
        body.append("\r\n--\(boundary)\r\nContent-Disposition: form-data; name=\"mask\"; filename=\"mask.png\"\r\nContent-Type: image/png\r\n\r\n".data(using: .utf8)!)
        body.append(mask.data)
      }
      body.append("\r\n--\(boundary)--\r\n".data(using: .utf8)!)
      send(base + "/v1/images/edits", method: "POST", contentType: "multipart/form-data; boundary=\(boundary)",
           body: body, headers: ["Authorization": "Bearer " + key], done: done, parse: parse)
    } else {
      var body: [String: Any] = ["model": m, "prompt": prompt, "n": 1]
      if !s.isEmpty && s.lowercased() != "auto" {
        body["size"] = s
      }
      post(base + "/v1/images/generations", body, ["Authorization": "Bearer " + key], done, parse)
    }
  }

  // MARK: Models

  public static func listModels(provider: String, apiKey: String, customUrl: String,
                                done: @escaping (Result<[String], Failure>) -> Void) {
    let p = normalize(provider)
    let key = apiKey.trimmingCharacters(in: .whitespaces)
    if key.isEmpty {
      done(.success(chatModels(p)))
      return
    }
    let base = baseUrl(p, customUrl)
    let ids: ([String: Any]) throws -> [String] = { res in
      return ((res["data"] as? [[String: Any]]) ?? []).compactMap { $0["id"] as? String }
    }
    switch p {
    case claude:
      send(base + "/v1/models?limit=100", method: "GET", contentType: nil, body: nil,
           headers: ["x-api-key": key, "anthropic-version": anthropicVersion], done: done, parse: ids)
    case gemini:
      send(base + "/v1beta/models?pageSize=200", method: "GET", contentType: nil, body: nil,
           headers: ["x-goog-api-key": key], done: done) { (res: [String: Any]) throws -> [String] in
        return ((res["models"] as? [[String: Any]]) ?? []).compactMap { m -> String? in
          guard let name = m["name"] as? String else {
            return nil
          }
          return name.hasPrefix("models/") ? String(name.dropFirst(7)) : name
        }
      }
    case deepseek:
      send(base + "/models", method: "GET", contentType: nil, body: nil,
           headers: ["Authorization": "Bearer " + key], done: done, parse: ids)
    default:
      send(base + "/v1/models", method: "GET", contentType: nil, body: nil,
           headers: ["Authorization": "Bearer " + key], done: done, parse: ids)
    }
  }

  // MARK: HTTP

  static func enc(_ s: String) -> String {
    return s.addingPercentEncoding(withAllowedCharacters: .urlPathAllowed) ?? s
  }

  static func post<T>(_ url: String, _ body: [String: Any], _ headers: [String: String],
                      _ done: @escaping (Result<T, Failure>) -> Void,
                      _ parse: @escaping ([String: Any]) throws -> T) {
    guard let data = try? JSONSerialization.data(withJSONObject: body) else {
      done(.failure(Failure(code: 0, message: "Could not build the request.")))
      return
    }
    send(url, method: "POST", contentType: "application/json", body: data, headers: headers,
         done: done, parse: parse)
  }

  static func send<T>(_ url: String, method: String, contentType: String?, body: Data?,
                      headers: [String: String], done: @escaping (Result<T, Failure>) -> Void,
                      parse: @escaping ([String: Any]) throws -> T) {
    guard let u = URL(string: url) else {
      done(.failure(Failure(code: 0, message: "Bad address: \(url)")))
      return
    }
    var request = URLRequest(url: u, timeoutInterval: timeout)
    request.httpMethod = method
    request.setValue("application/json", forHTTPHeaderField: "Accept")
    if let contentType = contentType {
      request.setValue(contentType, forHTTPHeaderField: "Content-Type")
    }
    for (k, v) in headers {
      request.setValue(v, forHTTPHeaderField: k)
    }
    request.httpBody = body
    URLSession.shared.dataTask(with: request) { data, response, error in
      if let error = error {
        done(.failure(Failure(code: 0, message: "Network error: \(error.localizedDescription)")))
        return
      }
      let code = (response as? HTTPURLResponse)?.statusCode ?? 0
      let text = data.flatMap { String(data: $0, encoding: .utf8) } ?? ""
      if code >= 400 {
        done(.failure(Failure(code: Int32(code), message: errorMessage(code, text))))
        return
      }
      guard let data = data,
            let json = (try? JSONSerialization.jsonObject(with: data)) as? [String: Any] else {
        done(.failure(Failure(code: 0, message: "Unexpected answer: \(String(text.prefix(200)))")))
        return
      }
      do {
        done(.success(try parse(json)))
      } catch let failure as Failure {
        done(.failure(failure))
      } catch {
        done(.failure(Failure(code: 0, message: error.localizedDescription)))
      }
    }.resume()
  }

  static func errorMessage(_ code: Int, _ text: String) -> String {
    var message = text
    if let data = text.data(using: .utf8),
       let json = (try? JSONSerialization.jsonObject(with: data)) as? [String: Any] {
      if let err = json["error"] as? [String: Any], let m = err["message"] as? String {
        message = m
      } else if let err = json["error"] as? String {
        message = err
      }
    }
    message = String(message.prefix(500))
    switch code {
    case 401, 403:
      return "The API key was refused (\(code)): \(message)"
    case 429:
      return "Too many requests or no credit left (429): \(message)"
    default:
      return "Error \(code): \(message)"
    }
  }
}
