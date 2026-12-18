// -*- mode: java; c-basic-offset: 2; -*-
// Copyright 2024-2026 Francisco Iago Lira Passos. MIT License.
// Native port of iagolirapasssos/imgur-app-inventor-extension for CapForge Studio.

package com.google.appinventor.components.runtime;

import com.google.appinventor.components.annotations.DesignerComponent;
import com.google.appinventor.components.annotations.DesignerProperty;
import com.google.appinventor.components.annotations.PropertyCategory;
import com.google.appinventor.components.annotations.SimpleEvent;
import com.google.appinventor.components.annotations.SimpleFunction;
import com.google.appinventor.components.annotations.SimpleObject;
import com.google.appinventor.components.annotations.SimpleProperty;
import com.google.appinventor.components.annotations.UsesPermissions;
import com.google.appinventor.components.common.ComponentCategory;
import com.google.appinventor.components.common.PropertyTypeConstants;
import com.google.appinventor.components.common.YaVersion;
import com.google.appinventor.components.runtime.util.AsynchUtil;
import com.google.appinventor.components.runtime.util.MediaUtil;

import java.io.ByteArrayOutputStream;
import java.io.DataOutputStream;
import java.io.IOException;
import java.io.InputStream;
import java.net.HttpURLConnection;
import java.net.URL;
import java.net.URLEncoder;

import org.json.JSONObject;

/**
 * Uploads pictures to Imgur and gives back their public link. Works without signing in
 * (with a Client ID) or on a user's account (with an access token).
 */
@DesignerComponent(version = YaVersion.IMGUR_COMPONENT_VERSION,
    description = "Uploads pictures to Imgur and gives back their public link. "
        + "Register an app at api.imgur.com to get a Client ID. With only the Client ID "
        + "the upload is anonymous; with an AccessToken it goes to that Imgur account.",
    category = ComponentCategory.SOCIAL,
    nonVisible = true,
    iconName = "images/imgur.svg")
@SimpleObject
@UsesPermissions(permissionNames = "android.permission.INTERNET")
public class Imgur extends AndroidNonvisibleComponent {
  private static final String API = "https://api.imgur.com/3/";
  private static final String BOUNDARY = "----CapForgeImgur7MA4YWxkTrZu0gW";
  private static final int TIMEOUT = 60000;

  private String clientId = "";
  private String accessToken = "";
  private volatile boolean busy = false;
  private String lastLink = "";

  public Imgur(ComponentContainer container) {
    super(container.$form());
  }

  // region Properties

  /**
   * The Client ID of your app registered at api.imgur.com.
   */
  @DesignerProperty(editorType = PropertyTypeConstants.PROPERTY_TYPE_STRING, defaultValue = "")
  @SimpleProperty(category = PropertyCategory.BEHAVIOR)
  public void ClientId(String id) {
    clientId = id == null ? "" : id.trim();
  }

  @SimpleProperty(description = "The Client ID of your app registered at api.imgur.com.")
  public String ClientId() {
    return clientId;
  }

  /**
   * An OAuth access token. When set, uploads go to that user's Imgur account.
   */
  @DesignerProperty(editorType = PropertyTypeConstants.PROPERTY_TYPE_STRING, defaultValue = "")
  @SimpleProperty(category = PropertyCategory.ADVANCED)
  public void AccessToken(String token) {
    accessToken = token == null ? "" : token.trim();
  }

  @SimpleProperty(category = PropertyCategory.ADVANCED,
      description = "An OAuth access token. When set, uploads go to that user's account.")
  public String AccessToken() {
    return accessToken;
  }

  @SimpleProperty(category = PropertyCategory.BEHAVIOR,
      description = "True while a request to Imgur is running.")
  public boolean Busy() {
    return busy;
  }

  @SimpleProperty(category = PropertyCategory.BEHAVIOR,
      description = "The link of the last picture uploaded.")
  public String LastLink() {
    return lastLink;
  }

  // endregion

  // region Methods

  @SimpleFunction(description = "Uploads a picture (a file, an asset or a Canvas Save result) "
      + "to Imgur. Title and description can be empty.")
  public void UploadImage(final String path, final String title, final String description) {
    if (!ready("UploadImage")) {
      return;
    }
    run(new Runnable() {
      @Override
      public void run() {
        try {
          byte[] data = readAll(MediaUtil.openMedia(form, path));
          JSONObject res = request("POST", API + "image", multipart(data, fileName(path),
              title, description));
          reportUpload(res);
        } catch (Exception e) {
          fail("UploadImage", e);
        }
      }
    });
  }

  @SimpleFunction(description = "Asks Imgur to copy a picture from a web address. "
      + "Title and description can be empty.")
  public void UploadImageFromUrl(final String url, final String title, final String description) {
    if (!ready("UploadImageFromUrl")) {
      return;
    }
    run(new Runnable() {
      @Override
      public void run() {
        try {
          String body = "type=url&image=" + enc(url) + "&title=" + enc(title)
              + "&description=" + enc(description);
          JSONObject res = request("POST", API + "image", body.getBytes("UTF-8"),
              "application/x-www-form-urlencoded");
          reportUpload(res);
        } catch (Exception e) {
          fail("UploadImageFromUrl", e);
        }
      }
    });
  }

  @SimpleFunction(description = "Deletes a picture. Use the DeleteHash from ImageUploaded for "
      + "anonymous uploads, or the image id when an AccessToken is set.")
  public void DeleteImage(final String deleteHashOrId) {
    if (!ready("DeleteImage")) {
      return;
    }
    run(new Runnable() {
      @Override
      public void run() {
        try {
          JSONObject res = request("DELETE", API + "image/" + enc(deleteHashOrId), null, null);
          final boolean ok = res.optBoolean("success", false);
          form.runOnUiThread(new Runnable() {
            @Override
            public void run() {
              ImageDeleted(deleteHashOrId, ok);
            }
          });
        } catch (Exception e) {
          fail("DeleteImage", e);
        }
      }
    });
  }

  @SimpleFunction(description = "Gets the details of a picture by its id.")
  public void GetImageInfo(final String imageId) {
    if (!ready("GetImageInfo")) {
      return;
    }
    run(new Runnable() {
      @Override
      public void run() {
        try {
          final JSONObject res = request("GET", API + "image/" + enc(imageId), null, null);
          final JSONObject d = res.optJSONObject("data");
          if (d == null) {
            throw new IOException("Imgur sent no data");
          }
          form.runOnUiThread(new Runnable() {
            @Override
            public void run() {
              ImageInfoReceived(d.optString("id"), d.optString("link"), d.optString("title"),
                  d.optString("description"), d.optInt("width"), d.optInt("height"),
                  d.optInt("views"), res.toString());
            }
          });
        } catch (Exception e) {
          fail("GetImageInfo", e);
        }
      }
    });
  }

  // endregion

  // region Events

  @SimpleEvent(description = "A picture was uploaded. Keep the deleteHash if you may want to "
      + "delete it later.")
  public void ImageUploaded(String link, String imageId, String deleteHash, String response) {
    EventDispatcher.dispatchEvent(this, "ImageUploaded", link, imageId, deleteHash, response);
  }

  @SimpleEvent(description = "DeleteImage finished.")
  public void ImageDeleted(String deleteHash, boolean success) {
    EventDispatcher.dispatchEvent(this, "ImageDeleted", deleteHash, success);
  }

  @SimpleEvent(description = "GetImageInfo finished.")
  public void ImageInfoReceived(String imageId, String link, String title, String description,
      int width, int height, int views, String response) {
    EventDispatcher.dispatchEvent(this, "ImageInfoReceived", imageId, link, title, description,
        width, height, views, response);
  }

  @SimpleEvent(description = "Something went wrong. The message says what.")
  public void ErrorOccurred(String method, String message) {
    EventDispatcher.dispatchEvent(this, "ErrorOccurred", method, message);
  }

  // endregion

  private boolean ready(String method) {
    if (clientId.isEmpty() && accessToken.isEmpty()) {
      ErrorOccurred(method, "Set ClientId (or AccessToken) first.");
      return false;
    }
    if (busy) {
      ErrorOccurred(method, "Imgur is still busy with the last request.");
      return false;
    }
    return true;
  }

  private void run(final Runnable job) {
    busy = true;
    AsynchUtil.runAsynchronously(new Runnable() {
      @Override
      public void run() {
        try {
          job.run();
        } finally {
          busy = false;
        }
      }
    });
  }

  private void reportUpload(final JSONObject res) throws IOException {
    final JSONObject d = res.optJSONObject("data");
    if (d == null || d.optString("link").isEmpty()) {
      throw new IOException("Imgur sent no link");
    }
    lastLink = d.optString("link");
    form.runOnUiThread(new Runnable() {
      @Override
      public void run() {
        ImageUploaded(d.optString("link"), d.optString("id"), d.optString("deletehash"),
            res.toString());
      }
    });
  }

  private void fail(final String method, final Exception e) {
    final String msg = e.getMessage() == null ? e.toString() : e.getMessage();
    form.runOnUiThread(new Runnable() {
      @Override
      public void run() {
        ErrorOccurred(method, msg);
      }
    });
  }

  private byte[][] multipart(byte[] data, String name, String title, String description)
      throws IOException {
    ByteArrayOutputStream out = new ByteArrayOutputStream();
    DataOutputStream w = new DataOutputStream(out);
    field(w, "type", "file");
    if (title != null && !title.isEmpty()) {
      field(w, "title", title);
    }
    if (description != null && !description.isEmpty()) {
      field(w, "description", description);
    }
    String type = HttpURLConnection.guessContentTypeFromName(name);
    w.writeBytes("--" + BOUNDARY + "\r\n");
    w.writeBytes("Content-Disposition: form-data; name=\"image\"; filename=\"" + name + "\"\r\n");
    w.writeBytes("Content-Type: " + (type == null ? "application/octet-stream" : type) + "\r\n\r\n");
    w.write(data);
    w.writeBytes("\r\n--" + BOUNDARY + "--\r\n");
    w.flush();
    return new byte[][] {out.toByteArray()};
  }

  private static void field(DataOutputStream w, String name, String value) throws IOException {
    w.writeBytes("--" + BOUNDARY + "\r\n");
    w.writeBytes("Content-Disposition: form-data; name=\"" + name + "\"\r\n\r\n");
    w.write(value.getBytes("UTF-8"));
    w.writeBytes("\r\n");
  }

  private JSONObject request(String method, String url, byte[][] multipartBody)
      throws Exception {
    return request(method, url, multipartBody[0], "multipart/form-data; boundary=" + BOUNDARY);
  }

  private JSONObject request(String method, String url, byte[] body, String contentType)
      throws Exception {
    HttpURLConnection con = (HttpURLConnection) new URL(url).openConnection();
    con.setConnectTimeout(TIMEOUT);
    con.setReadTimeout(TIMEOUT);
    con.setRequestMethod(method);
    con.setRequestProperty("Authorization", accessToken.isEmpty()
        ? "Client-ID " + clientId : "Bearer " + accessToken);
    con.setRequestProperty("Accept", "application/json");
    if (body != null) {
      con.setDoOutput(true);
      con.setRequestProperty("Content-Type", contentType);
      con.setFixedLengthStreamingMode(body.length);
      con.getOutputStream().write(body);
    }
    int code = con.getResponseCode();
    InputStream in = code >= 400 ? con.getErrorStream() : con.getInputStream();
    String text = in == null ? "" : new String(readAll(in), "UTF-8");
    con.disconnect();
    JSONObject json = text.isEmpty() ? new JSONObject() : new JSONObject(text);
    if (code >= 400) {
      Object err = json.optJSONObject("data") != null
          ? json.optJSONObject("data").opt("error") : null;
      throw new IOException("Imgur answered " + code + (err == null ? "" : ": " + err));
    }
    return json;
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

  private static String fileName(String path) {
    String p = path == null ? "" : path;
    int i = p.lastIndexOf('/');
    String n = i >= 0 ? p.substring(i + 1) : p;
    return n.isEmpty() ? "image.png" : n;
  }

  private static String enc(String s) {
    try {
      return URLEncoder.encode(s == null ? "" : s, "UTF-8");
    } catch (Exception e) {
      return "";
    }
  }
}
