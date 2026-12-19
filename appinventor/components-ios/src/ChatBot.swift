// -*- mode: swift; swift-mode:basic-offset: 2; -*-
// Copyright 2023 MIT, All rights reserved
// Copyright 2026 CapForge Studio
// Released under the Apache License, Version 2.0
// http://www.apache.org/licenses/LICENSE-2.0

import Foundation
import UIKit

/// A chat window that talks to ChatGPT, Claude, Gemini or DeepSeek directly with the
/// app's own API key. It mirrors the Android ChatBot.
@objc open class ChatBot: ViewComponent, AbstractMethodsForViewComponent,
    UIImagePickerControllerDelegate, UINavigationControllerDelegate {
  fileprivate let _view = UIView()
  fileprivate let _scroll = UIScrollView()
  fileprivate let _stack = UIStackView()
  fileprivate let _inputRow = UIStackView()
  fileprivate let _field = UITextField()
  fileprivate let _send = UIButton(type: .system)
  fileprivate let _attach = UIButton(type: .system)
  fileprivate let _preview = UIImageView()
  fileprivate var _attached: UIImage?
  fileprivate var _typing: UIView?
  fileprivate var _lastDay: DateComponents?
  fileprivate var _showAttach = true
  fileprivate var _showTimes = true
  fileprivate var _copyEnabled = true
  fileprivate var _saveEnabled = true
  fileprivate var _copiedMessage = "Copied"
  fileprivate var _savedMessage = "Saved in the gallery"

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
    _attach.setTitle("+", for: .normal)
    _attach.titleLabel?.font = UIFont.systemFont(ofSize: 24)
    _attach.layer.cornerRadius = 20
    _attach.accessibilityLabel = "Send a picture"
    _attach.contentEdgeInsets = UIEdgeInsets(top: 4, left: 12, bottom: 6, right: 12)
    _attach.addTarget(self, action: #selector(attachTapped), for: .touchUpInside)
    _attach.setContentHuggingPriority(.required, for: .horizontal)
    _inputRow.addArrangedSubview(_attach)
    _inputRow.addArrangedSubview(_field)
    _inputRow.addArrangedSubview(_send)
    _view.addSubview(_inputRow)
    _preview.translatesAutoresizingMaskIntoConstraints = false
    _preview.contentMode = .scaleAspectFit
    _preview.isHidden = true
    _preview.isUserInteractionEnabled = true
    _preview.addGestureRecognizer(UITapGestureRecognizer(target: self, action: #selector(clearAttachment)))
    _view.addSubview(_preview)

    NSLayoutConstraint.activate([
      _scroll.topAnchor.constraint(equalTo: _view.topAnchor),
      _scroll.leadingAnchor.constraint(equalTo: _view.leadingAnchor),
      _scroll.trailingAnchor.constraint(equalTo: _view.trailingAnchor),
      _scroll.bottomAnchor.constraint(equalTo: _preview.topAnchor, constant: -4),
      _preview.leadingAnchor.constraint(equalTo: _view.leadingAnchor, constant: 12),
      _preview.bottomAnchor.constraint(equalTo: _inputRow.topAnchor, constant: -4),
      _preview.widthAnchor.constraint(lessThanOrEqualToConstant: 120),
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
    _attach.backgroundColor = UIColor(white: 0.5, alpha: 0.12)
    _attach.setTitleColor(argbToColor(_userBubble), for: .normal)
    _attach.isHidden = !_showAttach
    for row in _stack.arrangedSubviews {
      guard let fromUser = (row as? BubbleRow)?.fromUser, let label = (row as? BubbleRow)?.label else {
        continue
      }
      row.subviews.first?.backgroundColor = argbToColor(fromUser ? _userBubble : _botBubble)
      label.textColor = argbToColor(fromUser ? _userText : _botText)
      label.font = UIFont.systemFont(ofSize: CGFloat(_fontSize))
    }
  }

  fileprivate func smallLabel(_ text: String) -> UILabel {
    let l = UILabel()
    l.text = text
    l.font = UIFont.systemFont(ofSize: CGFloat(max(10, _fontSize * 0.7)))
    l.textColor = UIColor(white: 0.45, alpha: 0.8)
    l.textAlignment = .center
    return l
  }

  fileprivate func dateSeparator(_ now: Date) {
    let day = Calendar.current.dateComponents([.year, .month, .day], from: now)
    if day == _lastDay {
      return
    }
    _lastDay = day
    let f = DateFormatter()
    f.dateStyle = .long
    f.timeStyle = .none
    _stack.addArrangedSubview(smallLabel(f.string(from: now)))
  }

  @objc fileprivate func longPressText(_ g: UILongPressGestureRecognizer) {
    guard g.state == .began, _copyEnabled, let row = g.view?.superview as? BubbleRow,
          let text = row.label?.text else {
      return
    }
    CopyText(text)
  }

  @objc fileprivate func longPressImage(_ g: UILongPressGestureRecognizer) {
    guard g.state == .began, _saveEnabled, let image = (g.view as? UIImageView)?.image else {
      return
    }
    share(image)
  }

  /// The share sheet of iOS, where Save Image puts the picture in Photos.
  fileprivate func share(_ image: UIImage) {
    let sheet = UIActivityViewController(activityItems: [image], applicationActivities: nil)
    sheet.popoverPresentationController?.sourceView = _view
    sheet.completionWithItemsHandler = { _, done, _, _ in
      if done {
        self.ImageSaved("")
      }
    }
    form?.present(sheet, animated: true, completion: nil)
  }

  fileprivate func toast(_ text: String) {
    guard !text.isEmpty else {
      return
    }
    let l = UILabel()
    l.text = "  " + text + "  "
    l.textColor = .white
    l.backgroundColor = UIColor(white: 0.1, alpha: 0.85)
    l.layer.cornerRadius = 12
    l.clipsToBounds = true
    l.font = UIFont.systemFont(ofSize: 14)
    l.sizeToFit()
    l.center = CGPoint(x: _view.bounds.midX, y: _view.bounds.maxY - 90)
    _view.addSubview(l)
    UIView.animate(withDuration: 0.3, delay: 1.4, options: [], animations: { l.alpha = 0 },
                   completion: { _ in l.removeFromSuperview() })
  }

  fileprivate func addBubble(_ text: String, fromUser: Bool, image: UIImage? = nil) -> UIView {
    let now = Date()
    if _showTimes && text != "..." {
      dateSeparator(now)
    }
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
    let column = UIStackView()
    column.translatesAutoresizingMaskIntoConstraints = false
    column.axis = .vertical
    column.spacing = 4
    if let image = image {
      let iv = UIImageView(image: image)
      iv.contentMode = .scaleAspectFit
      iv.isUserInteractionEnabled = true
      iv.addGestureRecognizer(UILongPressGestureRecognizer(target: self, action: #selector(longPressImage(_:))))
      iv.heightAnchor.constraint(lessThanOrEqualToConstant: 220).isActive = true
      iv.widthAnchor.constraint(lessThanOrEqualToConstant: 220).isActive = true
      column.addArrangedSubview(iv)
    }
    if !text.isEmpty {
      column.addArrangedSubview(label)
    }
    if _showTimes && text != "..." {
      let f = DateFormatter()
      f.dateStyle = .none
      f.timeStyle = .short
      let time = smallLabel(f.string(from: now))
      time.textAlignment = fromUser ? .right : .left
      time.textColor = argbToColor(fromUser ? _userText : _botText).withAlphaComponent(0.7)
      column.addArrangedSubview(time)
    }
    bubble.addSubview(column)
    bubble.addGestureRecognizer(UILongPressGestureRecognizer(target: self, action: #selector(longPressText(_:))))
    row.addSubview(bubble)
    row.label = label
    NSLayoutConstraint.activate([
      column.topAnchor.constraint(equalTo: bubble.topAnchor, constant: 8),
      column.bottomAnchor.constraint(equalTo: bubble.bottomAnchor, constant: -8),
      column.leadingAnchor.constraint(equalTo: bubble.leadingAnchor, constant: 12),
      column.trailingAnchor.constraint(equalTo: bubble.trailingAnchor, constant: -12),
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
    if (text.isEmpty && _attached == nil) || _busy {
      return
    }
    _field.text = ""
    MessageSent(text)
    if let picture = _attached {
      clearAttachment()
      sendPicture(text.isEmpty ? "What is in this picture?" : text, picture)
      return
    }
    ask(text, image: nil)
  }

  fileprivate func sendPicture(_ question: String, _ picture: UIImage) {
    var image = picture
    let longest = max(image.size.width, image.size.height)
    if longest > 1024 {
      let scale = 1024 / longest
      let size = CGSize(width: image.size.width * scale, height: image.size.height * scale)
      UIGraphicsBeginImageContextWithOptions(size, true, 1)
      image.draw(in: CGRect(origin: .zero, size: size))
      image = UIGraphicsGetImageFromCurrentImageContext() ?? image
      UIGraphicsEndImageContext()
    }
    guard let data = image.jpegData(compressionQuality: 0.85) else {
      ErrorOccurred(400, "Unable to load the picture")
      return
    }
    ask(question, image: AiService.Picture(data: data, mime: "image/jpeg", text: ""), shown: image)
  }

  @objc fileprivate func attachTapped() {
    PickImage()
  }

  @objc fileprivate func clearAttachment() {
    _attached = nil
    _preview.image = nil
    _preview.isHidden = true
  }

  public func imagePickerController(_ picker: UIImagePickerController,
      didFinishPickingMediaWithInfo info: [UIImagePickerController.InfoKey: Any]) {
    picker.dismiss(animated: true, completion: nil)
    if let image = info[.originalImage] as? UIImage {
      _attached = image
      _preview.image = image
      _preview.isHidden = false
      _preview.heightAnchor.constraint(lessThanOrEqualToConstant: 72).isActive = true
      ImagePicked()
    }
  }

  public func imagePickerControllerDidCancel(_ picker: UIImagePickerController) {
    picker.dismiss(animated: true, completion: nil)
  }

  fileprivate func ask(_ question: String, image: AiService.Picture?, shown: UIImage? = nil) {
    _ = addBubble(question, fromUser: true, image: shown ?? (image == nil ? nil : UIImage(data: image!.data)))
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

  @objc open func PickImage() {
    let picker = UIImagePickerController()
    picker.delegate = self
    picker.sourceType = .photoLibrary
    form?.present(picker, animated: true, completion: nil)
  }

  @objc open func CopyText(_ text: String) {
    UIPasteboard.general.string = text
    toast(_copiedMessage)
    TextCopied(text)
  }

  @objc open func SaveImage(_ path: String) {
    guard let data = loadImageData(path as NSString), let image = UIImage(data: data) else {
      ErrorOccurred(400, "Could not read the picture.")
      return
    }
    share(image)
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
    _lastDay = nil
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
            _ = self.addBubble(picture.text, fromUser: false, image: UIImage(data: picture.data))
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

  @objc open func ImagePicked() {
    EventDispatcher.dispatchEvent(of: self, called: "ImagePicked")
  }

  @objc open func TextCopied(_ text: String) {
    EventDispatcher.dispatchEvent(of: self, called: "TextCopied", arguments: text as NSString)
  }

  @objc open func ImageSaved(_ path: String) {
    toast(_savedMessage)
    EventDispatcher.dispatchEvent(of: self, called: "ImageSaved", arguments: path as NSString)
  }

  @objc open func ErrorOccurred(_ responseCode: Int32, _ responseText: String) {
    if !EventDispatcher.dispatchEvent(of: self, called: "ErrorOccurred",
                                      arguments: responseCode as AnyObject, responseText as AnyObject) {
      form?.dispatchErrorOccurredEvent(self, "ErrorOccurred",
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

  @objc open var ShowAttachButton: Bool {
    get { return _showAttach }
    set(value) {
      _showAttach = value
      applyColors()
    }
  }

  @objc open var ShowTimestamps: Bool {
    get { return _showTimes }
    set(value) { _showTimes = value }
  }

  @objc open var CopyEnabled: Bool {
    get { return _copyEnabled }
    set(value) { _copyEnabled = value }
  }

  @objc open var SaveImagesEnabled: Bool {
    get { return _saveEnabled }
    set(value) { _saveEnabled = value }
  }

  @objc open var CopiedMessage: String {
    get { return _copiedMessage }
    set(value) { _copiedMessage = value }
  }

  @objc open var SavedMessage: String {
    get { return _savedMessage }
    set(value) { _savedMessage = value }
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
