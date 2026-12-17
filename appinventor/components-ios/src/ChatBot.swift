// -*- mode: swift; swift-mode:basic-offset: 2; -*-
// Copyright 2023 MIT, All rights reserved
// Copyright 2026 CapForge Studio
// Released under the Apache License, Version 2.0
// http://www.apache.org/licenses/LICENSE-2.0

import Foundation
import UIKit

/// A chat window that talks to ChatGPT, Claude, Gemini or DeepSeek directly with the
/// app's own API key. It mirrors the Android ChatBot.
@objc open class ChatBot: ViewComponent, AbstractMethodsForViewComponent {
  fileprivate let _view = UIView()
  fileprivate let _scroll = UIScrollView()
  fileprivate let _stack = UIStackView()
  fileprivate let _inputRow = UIStackView()
  fileprivate let _field = UITextField()
  fileprivate let _send = UIButton(type: .system)
  fileprivate var _typing: UIView?

  fileprivate var _history = [AiService.Turn]()
  fileprivate var _generation = 0
  fileprivate var _busy = false

  fileprivate var _system = ""
  fileprivate var _apiKey = ""
  fileprivate var _provider = AiService.chatgpt
  fileprivate var _model = ""
  fileprivate var _serviceURL = "DEFAULT"
  fileprivate var _welcome = ""
  fileprivate var _fontSize: Float = 15
  fileprivate var _background: Int32 = Int32(bitPattern: 0xFFFFFFFF)
  fileprivate var _userBubble: Int32 = Int32(bitPattern: 0xFF4F46E5)
  fileprivate var _userText: Int32 = Int32(bitPattern: 0xFFFFFFFF)
  fileprivate var _botBubble: Int32 = Int32(bitPattern: 0xFFF1F5F9)
  fileprivate var _botText: Int32 = Int32(bitPattern: 0xFF0F172A)

  @objc public override init(_ parent: ComponentContainer) {
    super.init(parent)
    super.setDelegate(self)
    buildView()
    parent.add(self)
    Width = kLengthFillParent
    Height = kLengthFillParent
  }

  open override var view: UIView {
    return _view
  }

  fileprivate func buildView() {
    _view.backgroundColor = argbToColor(_background)
    _view.clipsToBounds = true
    _scroll.translatesAutoresizingMaskIntoConstraints = false
    _stack.translatesAutoresizingMaskIntoConstraints = false
    _stack.axis = .vertical
    _stack.spacing = 6
    _scroll.addSubview(_stack)
    _view.addSubview(_scroll)

    _inputRow.translatesAutoresizingMaskIntoConstraints = false
    _inputRow.axis = .horizontal
    _inputRow.spacing = 6
    _field.placeholder = "Type a message"
    _field.borderStyle = .none
    _field.layer.cornerRadius = 20
    _field.layer.borderWidth = 1
    _field.layer.borderColor = UIColor(white: 0.6, alpha: 0.5).cgColor
    _field.leftView = UIView(frame: CGRect(x: 0, y: 0, width: 14, height: 1))
    _field.leftViewMode = .always
    _field.returnKeyType = .send
    _field.addTarget(self, action: #selector(sendTapped), for: .editingDidEndOnExit)
    _send.setTitle("Send", for: .normal)
    _send.layer.cornerRadius = 20
    _send.contentEdgeInsets = UIEdgeInsets(top: 8, left: 16, bottom: 8, right: 16)
    _send.addTarget(self, action: #selector(sendTapped), for: .touchUpInside)
    _send.setContentHuggingPriority(.required, for: .horizontal)
    _inputRow.addArrangedSubview(_field)
    _inputRow.addArrangedSubview(_send)
    _view.addSubview(_inputRow)

    NSLayoutConstraint.activate([
      _scroll.topAnchor.constraint(equalTo: _view.topAnchor),
      _scroll.leadingAnchor.constraint(equalTo: _view.leadingAnchor),
      _scroll.trailingAnchor.constraint(equalTo: _view.trailingAnchor),
      _scroll.bottomAnchor.constraint(equalTo: _inputRow.topAnchor, constant: -6),
      _stack.topAnchor.constraint(equalTo: _scroll.contentLayoutGuide.topAnchor, constant: 8),
      _stack.bottomAnchor.constraint(equalTo: _scroll.contentLayoutGuide.bottomAnchor, constant: -8),
      _stack.leadingAnchor.constraint(equalTo: _scroll.frameLayoutGuide.leadingAnchor, constant: 8),
      _stack.trailingAnchor.constraint(equalTo: _scroll.frameLayoutGuide.trailingAnchor, constant: -8),
      _inputRow.leadingAnchor.constraint(equalTo: _view.leadingAnchor, constant: 8),
      _inputRow.trailingAnchor.constraint(equalTo: _view.trailingAnchor, constant: -8),
      _inputRow.bottomAnchor.constraint(equalTo: _view.bottomAnchor, constant: -6),
      _field.heightAnchor.constraint(greaterThanOrEqualToConstant: 40)
    ])
    applyColors()
  }

  fileprivate func applyColors() {
    _view.backgroundColor = argbToColor(_background)
    _send.backgroundColor = argbToColor(_userBubble)
    _send.setTitleColor(argbToColor(_userText), for: .normal)
    _field.font = UIFont.systemFont(ofSize: CGFloat(_fontSize))
    _send.titleLabel?.font = UIFont.boldSystemFont(ofSize: CGFloat(_fontSize))
    for row in _stack.arrangedSubviews {
      guard let fromUser = (row as? BubbleRow)?.fromUser, let label = (row as? BubbleRow)?.label else {
        continue
      }
      label.superview?.backgroundColor = argbToColor(fromUser ? _userBubble : _botBubble)
      label.textColor = argbToColor(fromUser ? _userText : _botText)
      label.font = UIFont.systemFont(ofSize: CGFloat(_fontSize))
    }
  }

  fileprivate func addBubble(_ text: String, fromUser: Bool) -> UIView {
    let row = BubbleRow(fromUser: fromUser)
    let bubble = UIView()
    bubble.translatesAutoresizingMaskIntoConstraints = false
    bubble.layer.cornerRadius = 16
    bubble.backgroundColor = argbToColor(fromUser ? _userBubble : _botBubble)
    let label = UILabel()
    label.translatesAutoresizingMaskIntoConstraints = false
    label.numberOfLines = 0
    label.text = text
    label.font = UIFont.systemFont(ofSize: CGFloat(_fontSize))
    label.textColor = argbToColor(fromUser ? _userText : _botText)
    bubble.addSubview(label)
    row.addSubview(bubble)
    row.label = label
    NSLayoutConstraint.activate([
      label.topAnchor.constraint(equalTo: bubble.topAnchor, constant: 8),
      label.bottomAnchor.constraint(equalTo: bubble.bottomAnchor, constant: -8),
      label.leadingAnchor.constraint(equalTo: bubble.leadingAnchor, constant: 12),
      label.trailingAnchor.constraint(equalTo: bubble.trailingAnchor, constant: -12),
      bubble.topAnchor.constraint(equalTo: row.topAnchor),
      bubble.bottomAnchor.constraint(equalTo: row.bottomAnchor),
      bubble.widthAnchor.constraint(lessThanOrEqualTo: row.widthAnchor, multiplier: 0.78),
      fromUser ? bubble.trailingAnchor.constraint(equalTo: row.trailingAnchor)
               : bubble.leadingAnchor.constraint(equalTo: row.leadingAnchor)
    ])
    _stack.addArrangedSubview(row)
    scrollToEnd()
    return row
  }

  fileprivate func scrollToEnd() {
    DispatchQueue.main.async {
      self._view.layoutIfNeeded()
      let bottom = self._scroll.contentSize.height - self._scroll.bounds.height
      if bottom > 0 {
        self._scroll.setContentOffset(CGPoint(x: 0, y: bottom), animated: true)
      }
    }
  }

  fileprivate func showTyping(_ on: Bool) {
    _typing?.removeFromSuperview()
    _typing = on ? addBubble("...", fromUser: false) : nil
  }

  @objc fileprivate func sendTapped() {
    let text = (_field.text ?? "").trimmingCharacters(in: .whitespacesAndNewlines)
    if text.isEmpty || _busy {
      return
    }
    _field.text = ""
    MessageSent(text)
    ask(text, image: nil)
  }

  fileprivate func ask(_ question: String, image: AiService.Picture?) {
    _ = addBubble(image == nil ? question : question + " [image]", fromUser: true)
    _busy = true
    showTyping(true)
    let generation = _generation
    let history = _history
    AiService.chat(provider: _provider, model: _model, apiKey: _apiKey, system: _system,
                   history: history, question: question, image: image,
                   customUrl: _serviceURL) { result in
      DispatchQueue.main.async {
        guard generation == self._generation else {
          return
        }
        self._busy = false
        self.showTyping(false)
        switch result {
        case .success(let answer):
          self._history.append(AiService.Turn(fromUser: true,
                                              text: image == nil ? question : question + " [image]"))
          self._history.append(AiService.Turn(fromUser: false, text: answer))
          if self._history.count > 40 {
            self._history.removeFirst(self._history.count - 40)
          }
          _ = self.addBubble(answer, fromUser: false)
          self.GotResponse(answer)
        case .failure(let failure):
          self.ErrorOccurred(failure.code, failure.message)
        }
      }
    }
  }

  // MARK: Methods

  @objc open func Converse(_ question: String) {
    ask(question, image: nil)
  }

  @objc open func ConverseWithImage(_ question: String, _ source: AnyObject) {
    guard let data = loadImageData(source, resize: 1024) else {
      ErrorOccurred(400, "Unable to load the picture")
      return
    }
    ask(question, image: AiService.Picture(data: data, mime: "image/png", text: ""))
  }

  @objc open func AddMessage(_ text: String, _ fromUser: Bool) {
    _ = addBubble(text, fromUser: fromUser)
  }

  @objc open func Send() {
    sendTapped()
  }

  @objc open func ResetConversation() {
    _generation += 1
    _busy = false
    _history.removeAll()
    _typing = nil
    for row in _stack.arrangedSubviews {
      row.removeFromSuperview()
    }
    if !_welcome.isEmpty {
      _ = addBubble(_welcome, fromUser: false)
    }
  }

  @objc open func CreateImage(_ description: String) {
    _busy = true
    showTyping(true)
    AiService.createImage(provider: _provider, model: "", apiKey: _apiKey, prompt: description,
                          size: "", source: nil, customUrl: _serviceURL) { result in
      DispatchQueue.main.async {
        self._busy = false
        self.showTyping(false)
        switch result {
        case .success(let picture):
          do {
            let path = try saveImage(picture.data, picture.mime.contains("jpeg") ? "jpg" : "png")
            self.GotResponseWithImage(picture.text, path)
          } catch {
            self.ErrorOccurred(0, "Could not save the picture: \(error.localizedDescription)")
          }
        case .failure(let failure):
          self.ErrorOccurred(failure.code, failure.message)
        }
      }
    }
  }

  @objc open func GetModels() {
    AiService.listModels(provider: _provider, apiKey: _apiKey, customUrl: _serviceURL) { result in
      DispatchQueue.main.async {
        switch result {
        case .success(let models):
          self.GotModels(models)
        case .failure(let failure):
          self.ErrorOccurred(failure.code, failure.message)
        }
      }
    }
  }

  @objc open func GetProviders() {
    GotProviders(AiService.providers)
  }

  @objc open func SuggestedModels(_ provider: String) -> [String] {
    return AiService.chatModels(provider)
  }

  // MARK: Events

  @objc open func GotResponse(_ responseText: String) {
    EventDispatcher.dispatchEvent(of: self, called: "GotResponse", arguments: responseText as NSString)
  }

  @objc open func GotResponseWithImage(_ responseText: String, _ fileName: String) {
    EventDispatcher.dispatchEvent(of: self, called: "GotResponseWithImage",
                                  arguments: responseText as NSString, fileName as NSString)
  }

  @objc open func MessageSent(_ text: String) {
    EventDispatcher.dispatchEvent(of: self, called: "MessageSent", arguments: text as NSString)
  }

  @objc open func GotModels(_ models: [String]) {
    EventDispatcher.dispatchEvent(of: self, called: "GotModels", arguments: models as NSArray)
  }

  @objc open func GotProviders(_ providers: [String]) {
    EventDispatcher.dispatchEvent(of: self, called: "GotProviders", arguments: providers as NSArray)
  }

  @objc open func ErrorOccurred(_ responseCode: Int32, _ responseText: String) {
    if !EventDispatcher.dispatchEvent(of: self, called: "ErrorOccurred",
                                      arguments: responseCode as AnyObject, responseText as AnyObject) {
      _form?.dispatchErrorOccurredEvent(self, "ErrorOccurred",
          ErrorMessage.ERROR_CHATBOT_ERROR, responseCode as AnyObject, responseText as AnyObject)
    }
  }

  // MARK: Properties

  @objc open var System: String {
    get { return _system }
    set(value) {
      _system = value
      ResetConversation()
    }
  }

  @objc open var ApiKey: String {
    get { return _apiKey }
    set(value) { _apiKey = value.trimmingCharacters(in: .whitespaces) }
  }

  @objc open var Provider: String {
    get { return _provider }
    set(value) { _provider = AiService.normalize(value) }
  }

  @objc open var Model: String {
    get { return _model }
    set(value) { _model = value.trimmingCharacters(in: .whitespaces) }
  }

  @objc open var ServiceURL: String {
    get { return _serviceURL }
    set(value) {
      let v = value.trimmingCharacters(in: .whitespaces)
      _serviceURL = v.isEmpty ? "DEFAULT" : v
    }
  }

  @objc open var WelcomeMessage: String {
    get { return _welcome }
    set(value) {
      _welcome = value
      if _history.isEmpty && !_busy {
        for row in _stack.arrangedSubviews {
          row.removeFromSuperview()
        }
        if !value.isEmpty {
          _ = addBubble(value, fromUser: false)
        }
      }
    }
  }

  @objc open var Hint: String {
    get { return _field.placeholder ?? "" }
    set(value) { _field.placeholder = value }
  }

  @objc open var SendButtonText: String {
    get { return _send.title(for: .normal) ?? "" }
    set(value) { _send.setTitle(value, for: .normal) }
  }

  @objc open var ShowInput: Bool {
    get { return !_inputRow.isHidden }
    set(value) { _inputRow.isHidden = !value }
  }

  @objc open var FontSize: Float {
    get { return _fontSize }
    set(value) {
      _fontSize = value > 0 ? value : 15
      applyColors()
    }
  }

  @objc open var BackgroundColor: Int32 {
    get { return _background }
    set(value) {
      _background = value
      applyColors()
    }
  }

  @objc open var UserBubbleColor: Int32 {
    get { return _userBubble }
    set(value) {
      _userBubble = value
      applyColors()
    }
  }

  @objc open var UserTextColor: Int32 {
    get { return _userText }
    set(value) {
      _userText = value
      applyColors()
    }
  }

  @objc open var BotBubbleColor: Int32 {
    get { return _botBubble }
    set(value) {
      _botBubble = value
      applyColors()
    }
  }

  @objc open var BotTextColor: Int32 {
    get { return _botText }
    set(value) {
      _botText = value
      applyColors()
    }
  }

  @objc open var Busy: Bool {
    return _busy
  }

  @objc open var Conversation: [[String]] {
    return _history.map { [$0.fromUser ? "user" : "assistant", $0.text] }
  }
}

/// One line of the chat; remembers who wrote it so colors can be changed later.
fileprivate final class BubbleRow: UIView {
  let fromUser: Bool
  weak var label: UILabel?

  init(fromUser: Bool) {
    self.fromUser = fromUser
    super.init(frame: .zero)
  }

  required init?(coder: NSCoder) {
    fatalError("init(coder:) has not been implemented")
  }
}
