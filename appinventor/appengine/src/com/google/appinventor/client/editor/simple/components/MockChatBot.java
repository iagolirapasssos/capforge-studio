// -*- mode: java; c-basic-offset: 2; -*-
// Copyright 2023 MIT, All rights reserved
// Copyright 2026 CapForge Studio
// Released under the Apache License, Version 2.0
// http://www.apache.org/licenses/LICENSE-2.0

package com.google.appinventor.client.editor.simple.components;

import static com.google.appinventor.client.Ode.MESSAGES;

import com.google.appinventor.client.editor.simple.SimpleEditor;
import com.google.appinventor.client.utils.MessageDialog;
import com.google.gwt.safehtml.shared.SafeHtmlUtils;
import com.google.gwt.user.client.ui.HTML;
import com.google.gwt.user.client.ui.Image;

/**
 * Designer stand-in for the visible ChatBot component: draws a chat window
 * with a sample conversation and the text box, in the chosen colors.
 */
public final class MockChatBot extends MockVisibleComponent {
  public static final String TYPE = "ChatBot";

  private static boolean warningGiven = false;

  private final HTML view = new HTML();
  private String background = "#ffffff";
  private String userBubble = "#4f46e5";
  private String userText = "#ffffff";
  private String botBubble = "#f1f5f9";
  private String botText = "#0f172a";
  private String fontSize = "15";
  private String welcome = "";
  private String hint = "Type a message";
  private String sendText = "Send";
  private String provider = "chatgpt";
  private boolean showInput = true;

  public MockChatBot(SimpleEditor editor) {
    super(editor, TYPE, new Image("images/chatBot.svg"));
    initComponent(view);
    render();
  }

  private static String providerLabel(String value) {
    if ("claude".equals(value)) {
      return "Claude";
    } else if ("gemini".equals(value)) {
      return "Gemini";
    } else if ("deepseek".equals(value)) {
      return "DeepSeek";
    }
    return "ChatGPT";
  }

  private void bubble(StringBuilder b, String text, boolean fromUser) {
    b.append("<div style=\"display:flex;justify-content:")
        .append(fromUser ? "flex-end" : "flex-start").append(";margin:4px 0\">")
        .append("<div style=\"max-width:78%;padding:8px 12px;border-radius:16px;")
        .append(fromUser ? "border-bottom-right-radius:4px" : "border-bottom-left-radius:4px")
        .append(";background:").append(fromUser ? userBubble : botBubble)
        .append(";color:").append(fromUser ? userText : botText).append("\">")
        .append(SafeHtmlUtils.htmlEscape(text)).append("</div></div>");
  }

  private void render() {
    StringBuilder b = new StringBuilder();
    b.append("<div style=\"display:flex;flex-direction:column;box-sizing:border-box;")
        .append("height:100%;min-height:220px;background:").append(background)
        .append(";font-family:Poppins,sans-serif;font-size:").append(fontSize).append("px\">")
        .append("<div style=\"flex:1;padding:8px;overflow:hidden\">");
    bubble(b, welcome.isEmpty() ? providerLabel(provider) : welcome, false);
    bubble(b, "Hi!", true);
    bubble(b, "...", false);
    b.append("</div>");
    if (showInput) {
      b.append("<div style=\"display:flex;align-items:center;gap:6px;padding:6px 8px;")
          .append("border-top:1px solid rgba(100,116,139,.25)\">")
          .append("<div style=\"flex:1;padding:8px 12px;border-radius:20px;")
          .append("border:1px solid rgba(100,116,139,.4);color:#94a3b8;white-space:nowrap;")
          .append("overflow:hidden\">").append(SafeHtmlUtils.htmlEscape(hint)).append("</div>")
          .append("<div style=\"padding:8px 12px;border-radius:20px;font-weight:600;color:")
          .append(userText).append(";background:").append(userBubble).append("\">")
          .append(SafeHtmlUtils.htmlEscape(sendText)).append("</div></div>");
    }
    b.append("</div>");
    view.setHTML(b.toString());
  }

  @Override
  int getWidthHint() {
    int widthHint = super.getWidthHint();
    return widthHint == LENGTH_PREFERRED ? LENGTH_FILL_PARENT : widthHint;
  }

  @Override
  int getHeightHint() {
    int heightHint = super.getHeightHint();
    return heightHint == LENGTH_PREFERRED ? LENGTH_FILL_PARENT : heightHint;
  }

  @Override
  public void onCreateFromPalette() {
    super.onCreateFromPalette();
    if (!warningGiven) {
      warningGiven = true;
      MessageDialog.messageDialog(MESSAGES.warningDialogTitle(),
          MESSAGES.chatBotKeyWarning(), MESSAGES.okButton(), null, null);
    }
  }

  @Override
  public void onPropertyChange(String propertyName, String newValue) {
    super.onPropertyChange(propertyName, newValue);
    String v = newValue == null ? "" : newValue;
    if ("BackgroundColor".equals(propertyName)) {
      background = MockMenuBar.css(v, "#ffffff");
    } else if ("UserBubbleColor".equals(propertyName)) {
      userBubble = MockMenuBar.css(v, "#4f46e5");
    } else if ("UserTextColor".equals(propertyName)) {
      userText = MockMenuBar.css(v, "#ffffff");
    } else if ("BotBubbleColor".equals(propertyName)) {
      botBubble = MockMenuBar.css(v, "#f1f5f9");
    } else if ("BotTextColor".equals(propertyName)) {
      botText = MockMenuBar.css(v, "#0f172a");
    } else if ("FontSize".equals(propertyName)) {
      fontSize = v.replaceAll("[^0-9.]", "");
      if (fontSize.isEmpty()) {
        fontSize = "15";
      }
    } else if ("WelcomeMessage".equals(propertyName)) {
      welcome = v;
    } else if ("Hint".equals(propertyName)) {
      hint = v;
    } else if ("SendButtonText".equals(propertyName)) {
      sendText = v;
    } else if ("Provider".equals(propertyName)) {
      provider = v;
    } else if ("ShowInput".equals(propertyName)) {
      showInput = !"False".equalsIgnoreCase(v);
    } else {
      return;
    }
    render();
    refreshForm();
  }
}
