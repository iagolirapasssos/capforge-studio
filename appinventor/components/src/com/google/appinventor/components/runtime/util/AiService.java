// -*- mode: java; c-basic-offset: 2; -*-
// Copyright 2026 CapForge Studio
// Released under the Apache License, Version 2.0
// http://www.apache.org/licenses/LICENSE-2.0

package com.google.appinventor.components.runtime.util;

import android.util.Base64;

import java.io.ByteArrayOutputStream;
import java.io.IOException;
import java.io.InputStream;
import java.io.OutputStream;
import java.net.HttpURLConnection;
import java.net.URL;
import java.net.URLEncoder;
import java.util.ArrayList;
import java.util.List;
import java.util.Locale;

import org.json.JSONArray;
import org.json.JSONException;
import org.json.JSONObject;

/**
 * Calls the chat and image APIs of OpenAI (ChatGPT), Anthropic (Claude),
 * Google (Gemini) and DeepSeek straight from the app, with the developer's
 * own API key. Shared by ChatBot and ImageBot. All calls block, so run them
 * off the main thread.
 */
public final class AiService {
  public static final String CHATGPT = "chatgpt";
  public static final String CLAUDE = "claude";
  public static final String GEMINI = "gemini";
  public static final String DEEPSEEK = "deepseek";

  public static final String[] PROVIDERS = {CHATGPT, CLAUDE, GEMINI, DEEPSEEK};

  private static final String[] CHATGPT_MODELS = {"gpt-6.3-astra", "gpt-6-luna", "gpt-5.6-luna"};
  private static final String[] CLAUDE_MODELS = {"claude-opus-5-5", "claude-sonnet-5-5",
      "claude-haiku-5-5", "claude-fable-5-2"};
  private static final String[] GEMINI_MODELS = {"gemini-3.8-flash", "gemini-3.6-flash",
      "gemini-3.1-pro-preview", "gemini-3.5-flash-lite"};
  private static final String[] DEEPSEEK_MODELS = {"deepseek-flash", "deepseek-v4-pro"};

  private static final String[] CHATGPT_IMAGE_MODELS = {"gpt-image-2.6-sunburst",
      "gpt-image-2.6-flare", "gpt-image-2.5-sunburst", "gpt-image-2.5-flare"};
  private static final String[] GEMINI_IMAGE_MODELS = {"gemini-nano-banana-2.1",
      "gemini-nano-banana-3", "gemini-3.1-flash-image", "gemini-3-pro-image",
      "gemini-3.1-flash-lite-image"};

  private static final String ANTHROPIC_VERSION = "2026-10-21";
  private static final int TIMEOUT = 180000;

  private AiService() {
  }

  /** An error reported by a provider, with the HTTP status when there was one. */
  public static final class AiException extends Exception {
    public final int code;

    public AiException(int code, String message) {
      super(message);
      this.code = code;
    }
  }

  /** One message of a conversation. */
  public static final class Turn {
    public final boolean fromUser;
    public final String text;

    public Turn(boolean fromUser, String text) {
      this.fromUser = fromUser;
      this.text = text;
    }
  }

  /** A picture with its MIME type. */
  public static final class Picture {
    public final byte[] data;
    public final String mime;
    public final String text;

    public Picture(byte[] data, String mime, String text) {
      this.data = data;
      this.mime = mime;
      this.text = text;
    }
  }

  public static String normalize(String provider) {
    String p = provider == null ? "" : provider.trim().toLowerCase(Locale.US);
    if (p.startsWith("openai") || p.startsWith("gpt") || p.equals("chat-gpt")) {
      return CHATGPT;
    }
    if (p.startsWith("anthropic") || p.startsWith("claude")) {
      return CLAUDE;
    }
    if (p.startsWith("google") || p.startsWith("gemini")) {
      return GEMINI;
    }
    if (p.startsWith("deepseek")) {
      return DEEPSEEK;
    }
    return p.isEmpty() ? CHATGPT : p;
  }

  public static String[] chatModels(String provider) {
    String p = normalize(provider);
    if (CLAUDE.equals(p)) {
      return CLAUDE_MODELS.clone();
    } else if (GEMINI.equals(p)) {
      return GEMINI_MODELS.clone();
    } else if (DEEPSEEK.equals(p)) {
      return DEEPSEEK_MODELS.clone();
    }
    return CHATGPT_MODELS.clone();
  }

  public static String[] imageModels(String provider) {
    return GEMINI.equals(normalize(provider)) ? GEMINI_IMAGE_MODELS.clone()
        : CHATGPT_IMAGE_MODELS.clone();
  }

  public static String defaultChatModel(String provider) {
    return chatModels(provider)[0];
  }

  public static String defaultImageModel(String provider) {
    return imageModels(provider)[0];
  }

  private static String baseUrl(String provider, String custom) {
    if (custom != null && custom.trim().length() > 0 && !"DEFAULT".equals(custom.trim())) {
      String b = custom.trim();
      while (b.endsWith("/")) {
        b = b.substring(0, b.length() - 1);
      }
      return b;
    }
    String p = normalize(provider);
    if (CLAUDE.equals(p)) {
      return "https://api.anthropic.com";
    } else if (GEMINI.equals(p)) {
      return "https://generativelanguage.googleapis.com";
    } else if (DEEPSEEK.equals(p)) {
      return "https://api.deepseek.com";
    }
    return "https://api.openai.com";
  }

  /**
   * Sends the conversation plus the new question and returns the answer.
   */
  public static String chat(String provider, String model, String apiKey, String system,
      List<Turn> history, String question, Picture image, String customUrl) throws AiException {
    String p = normalize(provider);
    if (apiKey == null || apiKey.trim().isEmpty()) {
      throw new AiException(401, "Set the ApiKey property to your " + label(p) + " API key.");
    }
    String m = model == null || model.trim().isEmpty() ? defaultChatModel(p) : model.trim();
    String base = baseUrl(p, customUrl);
    try {
      if (CLAUDE.equals(p)) {
        return claudeChat(base, m, apiKey.trim(), system, history, question, image);
      } else if (GEMINI.equals(p)) {
        return geminiChat(base, m, apiKey.trim(), system, history, question, image);
      } else if (DEEPSEEK.equals(p)) {
        if (image != null) {
          throw new AiException(400, "DeepSeek does not read images. Use ChatGPT, Claude or Gemini.");
        }
        return openAiCompatibleChat(base + "/chat/completions", m, apiKey.trim(), system, history,
            question);
      } else if (CHATGPT.equals(p)) {
        return openAiChat(base, m, apiKey.trim(), system, history, question, image);
      }
      throw new AiException(400, "Unknown provider: " + provider
          + ". Use chatgpt, claude, gemini or deepseek.");
    } catch (JSONException e) {
      throw new AiException(0, "Unexpected answer from " + label(p) + ": " + e.getMessage());
    }
  }

  public static String label(String provider) {
    String p = normalize(provider);
    if (CLAUDE.equals(p)) {
      return "Claude";
    } else if (GEMINI.equals(p)) {
      return "Gemini";
    } else if (DEEPSEEK.equals(p)) {
      return "DeepSeek";
    }
    return "ChatGPT";
  }

  // OpenAI Responses API
  private static String openAiChat(String base, String model, String key, String system,
      List<Turn> history, String question, Picture image) throws AiException, JSONException {
    JSONArray input = new JSONArray();
    for (Turn t : history) {
      JSONArray content = new JSONArray();
      content.put(new JSONObject().put("type", t.fromUser ? "input_text" : "output_text")
          .put("text", t.text));
      input.put(new JSONObject().put("role", t.fromUser ? "user" : "assistant")
          .put("content", content));
    }
    JSONArray content = new JSONArray();
    content.put(new JSONObject().put("type", "input_text").put("text", question));
    if (image != null) {
      content.put(new JSONObject().put("type", "input_image").put("image_url",
          "data:" + image.mime + ";base64," + b64(image.data)));
    }
    input.put(new JSONObject().put("role", "user").put("content", content));
    JSONObject body = new JSONObject().put("model", model).put("input", input)
        .put("store", false);
    if (system != null && !system.trim().isEmpty()) {
      body.put("instructions", system);
    }
    JSONObject res = post(base + "/v1/responses", body, "Authorization", "Bearer " + key);
    String direct = res.optString("output_text", "");
    if (!direct.isEmpty()) {
      return direct;
    }
    StringBuilder out = new StringBuilder();
    JSONArray output = res.optJSONArray("output");
    if (output != null) {
      for (int i = 0; i < output.length(); i++) {
        JSONObject item = output.optJSONObject(i);
        if (item == null || !"message".equals(item.optString("type"))) {
          continue;
        }
        JSONArray parts = item.optJSONArray("content");
        for (int j = 0; parts != null && j < parts.length(); j++) {
          JSONObject part = parts.optJSONObject(j);
          if (part != null && "output_text".equals(part.optString("type"))) {
            out.append(part.optString("text"));
          } else if (part != null && "refusal".equals(part.optString("type"))) {
            throw new AiException(200, part.optString("refusal", "The request was refused."));
          }
        }
      }
    }
    return out.toString();
  }

  // DeepSeek (OpenAI-compatible Chat Completions)
  private static String openAiCompatibleChat(String url, String model, String key, String system,
      List<Turn> history, String question) throws AiException, JSONException {
    JSONArray messages = new JSONArray();
    if (system != null && !system.trim().isEmpty()) {
      messages.put(new JSONObject().put("role", "system").put("content", system));
    }
    for (Turn t : history) {
      messages.put(new JSONObject().put("role", t.fromUser ? "user" : "assistant")
          .put("content", t.text));
    }
    messages.put(new JSONObject().put("role", "user").put("content", question));
    JSONObject body = new JSONObject().put("model", model).put("messages", messages);
    JSONObject res = post(url, body, "Authorization", "Bearer " + key);
    JSONArray choices = res.getJSONArray("choices");
    return choices.getJSONObject(0).getJSONObject("message").optString("content", "");
  }

  private static boolean claudeHasFallbacks(String model) {
    return model.startsWith("claude-opus-5-5") || model.startsWith("claude-sonnet-5-5")
        || model.startsWith("claude-fable-5");
  }

  // Anthropic Messages API
  private static String claudeChat(String base, String model, String key, String system,
      List<Turn> history, String question, Picture image) throws AiException, JSONException {
    JSONArray messages = new JSONArray();
    for (Turn t : history) {
      JSONArray content = new JSONArray();
      content.put(new JSONObject().put("type", "text").put("text", t.text));
      messages.put(new JSONObject().put("role", t.fromUser ? "user" : "assistant")
          .put("content", content));
    }
    JSONArray content = new JSONArray();
    if (image != null) {
      content.put(new JSONObject().put("type", "image").put("source", new JSONObject()
          .put("type", "base64").put("media_type", image.mime).put("data", b64(image.data))));
    }
    content.put(new JSONObject().put("type", "text").put("text", question));
    messages.put(new JSONObject().put("role", "user").put("content", content));
    JSONObject body = new JSONObject().put("model", model).put("max_tokens", 8192)
        .put("messages", messages);
    if (system != null && !system.trim().isEmpty()) {
      body.put("system", system);
    }
    String[] headers;
    if (claudeHasFallbacks(model)) {
      // If a safety check declines the request, Anthropic answers with a fitting model instead.
      body.put("fallbacks", "default");
      headers = new String[] {"x-api-key", key, "anthropic-version", ANTHROPIC_VERSION,
          "anthropic-beta", "server-side-fallback-2026-07-01"};
    } else {
      headers = new String[] {"x-api-key", key, "anthropic-version", ANTHROPIC_VERSION};
    }
    JSONObject res = post(base + "/v1/messages", body, headers);
    StringBuilder out = new StringBuilder();
    JSONArray parts = res.optJSONArray("content");
    for (int i = 0; parts != null && i < parts.length(); i++) {
      JSONObject part = parts.optJSONObject(i);
      if (part != null && "text".equals(part.optString("type"))) {
        out.append(part.optString("text"));
      }
    }
    if (out.length() == 0 && "refusal".equals(res.optString("stop_reason"))) {
      JSONObject details = res.optJSONObject("stop_details");
      String why = details == null ? "" : details.optString("explanation", "");
      throw new AiException(200, why.isEmpty() ? "Claude declined this request." : why);
    }
    return out.toString();
  }

  // Google Gemini generateContent
  private static String geminiChat(String base, String model, String key, String system,
      List<Turn> history, String question, Picture image) throws AiException, JSONException {
    JSONArray contents = new JSONArray();
    for (Turn t : history) {
      contents.put(new JSONObject().put("role", t.fromUser ? "user" : "model").put("parts",
          new JSONArray().put(new JSONObject().put("text", t.text))));
    }
    JSONArray parts = new JSONArray();
    parts.put(new JSONObject().put("text", question));
    if (image != null) {
      parts.put(new JSONObject().put("inline_data", new JSONObject()
          .put("mime_type", image.mime).put("data", b64(image.data))));
    }
    contents.put(new JSONObject().put("role", "user").put("parts", parts));
    JSONObject body = new JSONObject().put("contents", contents);
    if (system != null && !system.trim().isEmpty()) {
      body.put("systemInstruction", new JSONObject().put("parts",
          new JSONArray().put(new JSONObject().put("text", system))));
    }
    JSONObject res = post(base + "/v1beta/models/" + enc(model) + ":generateContent", body,
        "x-goog-api-key", key);
    StringBuilder out = new StringBuilder();
    JSONArray candidates = res.optJSONArray("candidates");
    if (candidates == null || candidates.length() == 0) {
      JSONObject feedback = res.optJSONObject("promptFeedback");
      throw new AiException(200, feedback != null
          ? "Gemini blocked the request: " + feedback.optString("blockReason")
          : "Gemini sent no answer.");
    }
    JSONObject c = candidates.getJSONObject(0).optJSONObject("content");
    JSONArray cp = c == null ? null : c.optJSONArray("parts");
    for (int i = 0; cp != null && i < cp.length(); i++) {
      JSONObject part = cp.optJSONObject(i);
      if (part != null && !part.optBoolean("thought", false)) {
        out.append(part.optString("text", ""));
      }
    }
    return out.toString();
  }

  /**
   * Makes a picture from a description, optionally starting from a picture.
   * Works with ChatGPT (gpt-image) and Gemini (Nano Banana) models.
   */
  public static Picture createImage(String provider, String model, String apiKey, String prompt,
      String size, Picture source, String customUrl) throws AiException {
    return createImage(provider, model, apiKey, prompt, size, source, null, customUrl);
  }

  /** Every picture model, ChatGPT first, then Gemini. */
  public static String[] allImageModels() {
    String[] out = new String[CHATGPT_IMAGE_MODELS.length + GEMINI_IMAGE_MODELS.length];
    System.arraycopy(CHATGPT_IMAGE_MODELS, 0, out, 0, CHATGPT_IMAGE_MODELS.length);
    System.arraycopy(GEMINI_IMAGE_MODELS, 0, out, CHATGPT_IMAGE_MODELS.length,
        GEMINI_IMAGE_MODELS.length);
    return out;
  }

  /** Works out which provider serves a picture model from its name. */
  public static String imageProvider(String model) {
    String m = model == null ? "" : model.trim().toLowerCase(Locale.US);
    if (m.startsWith("gemini") || m.contains("banana") || m.startsWith("imagen")) {
      return GEMINI;
    }
    return CHATGPT;
  }

  /**
   * Makes a picture. With a mask (ChatGPT only), only the transparent parts of the mask
   * are painted again.
   */
  public static Picture createImage(String provider, String model, String apiKey, String prompt,
      String size, Picture source, Picture mask, String customUrl) throws AiException {
    String p = normalize(provider);
    if (apiKey == null || apiKey.trim().isEmpty()) {
      throw new AiException(401, "Set the ApiKey property to your " + label(p) + " API key.");
    }
    if (!CHATGPT.equals(p) && !GEMINI.equals(p)) {
      throw new AiException(400, label(p) + " does not make pictures. Use chatgpt or gemini.");
    }
    String m = model == null || model.trim().isEmpty() ? defaultImageModel(p) : model.trim();
    String base = baseUrl(p, customUrl);
    try {
      if (GEMINI.equals(p)) {
        return geminiImage(base, m, apiKey.trim(), prompt, size, source);
      }
      return openAiImage(base, m, apiKey.trim(), prompt, size, source, mask);
    } catch (JSONException e) {
      throw new AiException(0, "Unexpected answer from " + label(p) + ": " + e.getMessage());
    }
  }

  private static Picture openAiImage(String base, String model, String key, String prompt,
      String size, Picture source, Picture mask) throws AiException, JSONException {
    JSONObject res;
    if (source == null) {
      JSONObject body = new JSONObject().put("model", model).put("prompt", prompt).put("n", 1);
      if (size != null && !size.trim().isEmpty() && !"auto".equalsIgnoreCase(size.trim())) {
        body.put("size", size.trim());
      }
      res = post(base + "/v1/images/generations", body, "Authorization", "Bearer " + key);
    } else {
      List<String[]> fields = new ArrayList<String[]>();
      fields.add(new String[] {"model", model});
      fields.add(new String[] {"prompt", prompt});
      if (size != null && !size.trim().isEmpty() && !"auto".equalsIgnoreCase(size.trim())) {
        fields.add(new String[] {"size", size.trim()});
      }
      res = postMultipart(base + "/v1/images/edits", fields, "image[]", source, mask, key);
    }
    JSONArray data = res.getJSONArray("data");
    JSONObject first = data.getJSONObject(0);
    String b64 = first.optString("b64_json", "");
    if (b64.isEmpty()) {
      String url = first.optString("url", "");
      if (url.isEmpty()) {
        throw new AiException(200, "ChatGPT sent no picture.");
      }
      return new Picture(download(url), "image/png", first.optString("revised_prompt", ""));
    }
    return new Picture(Base64.decode(b64, Base64.DEFAULT), "image/png",
        first.optString("revised_prompt", ""));
  }

  private static Picture geminiImage(String base, String model, String key, String prompt,
      String size, Picture source) throws AiException, JSONException {
    JSONArray parts = new JSONArray();
    parts.put(new JSONObject().put("text", prompt));
    if (source != null) {
      parts.put(new JSONObject().put("inline_data", new JSONObject()
          .put("mime_type", source.mime).put("data", b64(source.data))));
    }
    JSONObject config = new JSONObject().put("responseModalities",
        new JSONArray().put("TEXT").put("IMAGE"));
    if (size != null && size.matches("\\s*\\d+\\s*:\\s*\\d+\\s*")) {
      config.put("imageConfig", new JSONObject().put("aspectRatio", size.replace(" ", "")));
    }
    JSONObject body = new JSONObject()
        .put("contents", new JSONArray().put(new JSONObject().put("role", "user")
            .put("parts", parts)))
        .put("generationConfig", config);
    JSONObject res = post(base + "/v1beta/models/" + enc(model) + ":generateContent", body,
        "x-goog-api-key", key);
    JSONArray candidates = res.optJSONArray("candidates");
    if (candidates == null || candidates.length() == 0) {
      throw new AiException(200, "Gemini sent no picture.");
    }
    JSONObject c = candidates.getJSONObject(0).optJSONObject("content");
    JSONArray cp = c == null ? null : c.optJSONArray("parts");
    StringBuilder text = new StringBuilder();
    for (int i = 0; cp != null && i < cp.length(); i++) {
      JSONObject part = cp.optJSONObject(i);
      if (part == null || part.optBoolean("thought", false)) {
        continue;
      }
      JSONObject inline = part.optJSONObject("inlineData");
      if (inline == null) {
        inline = part.optJSONObject("inline_data");
      }
      if (inline != null) {
        String mime = inline.optString("mimeType", inline.optString("mime_type", "image/png"));
        return new Picture(Base64.decode(inline.getString("data"), Base64.DEFAULT), mime,
            text.toString());
      }
      text.append(part.optString("text", ""));
    }
    throw new AiException(200, text.length() > 0 ? text.toString() : "Gemini sent no picture.");
  }

  /** Lists the models the key can use, straight from the provider. */
  public static List<String> listModels(String provider, String apiKey, String customUrl)
      throws AiException {
    String p = normalize(provider);
    List<String> out = new ArrayList<String>();
    if (apiKey == null || apiKey.trim().isEmpty()) {
      for (String m : chatModels(p)) {
        out.add(m);
      }
      return out;
    }
    String base = baseUrl(p, customUrl);
    String key = apiKey.trim();
    try {
      JSONObject res;
      if (CLAUDE.equals(p)) {
        res = get(base + "/v1/models?limit=100", "x-api-key", key, "anthropic-version",
            ANTHROPIC_VERSION);
      } else if (GEMINI.equals(p)) {
        res = get(base + "/v1beta/models?pageSize=200", "x-goog-api-key", key);
        JSONArray models = res.optJSONArray("models");
        for (int i = 0; models != null && i < models.length(); i++) {
          String name = models.getJSONObject(i).optString("name");
          out.add(name.startsWith("models/") ? name.substring(7) : name);
        }
        return out;
      } else if (DEEPSEEK.equals(p)) {
        res = get(base + "/models", "Authorization", "Bearer " + key);
      } else {
        res = get(base + "/v1/models", "Authorization", "Bearer " + key);
      }
      JSONArray data = res.optJSONArray("data");
      for (int i = 0; data != null && i < data.length(); i++) {
        out.add(data.getJSONObject(i).optString("id"));
      }
    } catch (JSONException e) {
      throw new AiException(0, "Unexpected answer from " + label(p) + ": " + e.getMessage());
    }
    return out;
  }

  private static String enc(String s) {
    try {
      return URLEncoder.encode(s, "UTF-8").replace("+", "%20");
    } catch (IOException e) {
      return s;
    }
  }

  private static String b64(byte[] data) {
    return Base64.encodeToString(data, Base64.NO_WRAP);
  }

  private static JSONObject post(String url, JSONObject body, String... headers)
      throws AiException {
    return request("POST", url, "application/json",
        body.toString().getBytes(java.nio.charset.Charset.forName("UTF-8")), headers);
  }

  private static JSONObject get(String url, String... headers) throws AiException {
    return request("GET", url, null, null, headers);
  }

  private static JSONObject postMultipart(String url, List<String[]> fields, String fileField,
      Picture file, Picture mask, String key) throws AiException {
    String boundary = "----CapForge" + System.nanoTime();
    ByteArrayOutputStream out = new ByteArrayOutputStream();
    try {
      for (String[] f : fields) {
        out.write(("--" + boundary + "\r\nContent-Disposition: form-data; name=\"" + f[0]
            + "\"\r\n\r\n" + f[1] + "\r\n").getBytes("UTF-8"));
      }
      String ext = file.mime.contains("jpeg") ? "jpg" : file.mime.contains("webp") ? "webp" : "png";
      out.write(("--" + boundary + "\r\nContent-Disposition: form-data; name=\"" + fileField
          + "\"; filename=\"image." + ext + "\"\r\nContent-Type: " + file.mime + "\r\n\r\n")
          .getBytes("UTF-8"));
      out.write(file.data);
      if (mask != null) {
        out.write(("\r\n--" + boundary + "\r\nContent-Disposition: form-data; name=\"mask\";"
            + " filename=\"mask.png\"\r\nContent-Type: image/png\r\n\r\n").getBytes("UTF-8"));
        out.write(mask.data);
      }
      out.write(("\r\n--" + boundary + "--\r\n").getBytes("UTF-8"));
    } catch (IOException e) {
      throw new AiException(0, e.getMessage());
    }
    return request("POST", url, "multipart/form-data; boundary=" + boundary, out.toByteArray(),
        "Authorization", "Bearer " + key);
  }

  private static byte[] download(String url) throws AiException {
    HttpURLConnection conn = null;
    try {
      conn = (HttpURLConnection) new URL(url).openConnection();
      conn.setConnectTimeout(30000);
      conn.setReadTimeout(TIMEOUT);
      return readAll(conn.getInputStream());
    } catch (IOException e) {
      throw new AiException(0, "Could not download the picture: " + e.getMessage());
    } finally {
      if (conn != null) {
        conn.disconnect();
      }
    }
  }

  private static JSONObject request(String method, String url, String contentType, byte[] body,
      String... headers) throws AiException {
    HttpURLConnection conn = null;
    try {
      conn = (HttpURLConnection) new URL(url).openConnection();
      conn.setRequestMethod(method);
      conn.setConnectTimeout(30000);
      conn.setReadTimeout(TIMEOUT);
      conn.setRequestProperty("Accept", "application/json");
      for (int i = 0; i + 1 < headers.length; i += 2) {
        conn.setRequestProperty(headers[i], headers[i + 1]);
      }
      if (body != null) {
        conn.setDoOutput(true);
        conn.setRequestProperty("Content-Type", contentType);
        conn.setFixedLengthStreamingMode(body.length);
        OutputStream os = conn.getOutputStream();
        try {
          os.write(body);
        } finally {
          os.close();
        }
      }
      int code = conn.getResponseCode();
      InputStream in = code >= 400 ? conn.getErrorStream() : conn.getInputStream();
      String text = in == null ? "" : new String(readAll(in), "UTF-8");
      if (code >= 400) {
        throw new AiException(code, errorMessage(code, text));
      }
      return new JSONObject(text);
    } catch (JSONException e) {
      throw new AiException(0, "Unexpected answer: " + e.getMessage());
    } catch (IOException e) {
      throw new AiException(0, "Network error: " + e.getMessage());
    } finally {
      if (conn != null) {
        conn.disconnect();
      }
    }
  }

  private static String errorMessage(int code, String text) {
    String message = text;
    try {
      Object parsed = new JSONObject(text).opt("error");
      if (parsed instanceof JSONObject) {
        message = ((JSONObject) parsed).optString("message", text);
      } else if (parsed instanceof String) {
        message = (String) parsed;
      }
    } catch (JSONException e) {
      // keep the raw text
    }
    if (message.length() > 500) {
      message = message.substring(0, 500);
    }
    if (code == 401 || code == 403) {
      return "The API key was refused (" + code + "): " + message;
    }
    if (code == 429) {
      return "Too many requests or no credit left (429): " + message;
    }
    return "Error " + code + ": " + message;
  }

  private static byte[] readAll(InputStream in) throws IOException {
    try {
      ByteArrayOutputStream out = new ByteArrayOutputStream();
      byte[] buf = new byte[8192];
      int n;
      while ((n = in.read(buf)) > 0) {
        out.write(buf, 0, n);
      }
      return out.toByteArray();
    } finally {
      in.close();
    }
  }
}
