// -*- mode: java; c-basic-offset: 2; -*-
// Copyright 2015-2017 MIT, All rights reserved
// Copyright 2026 CapForge Studio
// Released under the Apache License, Version 2.0
// http://www.apache.org/licenses/LICENSE-2.0

package com.google.appinventor.components.runtime;

import android.app.Activity;
import android.content.Context;
import android.content.SharedPreferences;
import android.os.Handler;
import android.util.Base64;
import android.util.Log;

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
import com.google.appinventor.components.runtime.errors.YailRuntimeError;
import com.google.appinventor.components.runtime.util.JsonUtil;
import com.google.appinventor.components.runtime.util.YailList;

import java.io.BufferedReader;
import java.io.ByteArrayOutputStream;
import java.io.IOException;
import java.io.InputStream;
import java.io.InputStreamReader;
import java.io.OutputStream;
import java.net.HttpURLConnection;
import java.net.URL;
import java.net.URLEncoder;
import java.util.ArrayList;
import java.util.Iterator;
import java.util.List;
import java.util.concurrent.ExecutorService;
import java.util.concurrent.Executors;

import org.json.JSONException;
import org.json.JSONObject;
import org.json.JSONTokener;

/**
 * The FirebaseDB component stores and retrieves values in a Firebase Realtime Database, and
 * tells the app when a value changes.
 *
 * It talks to Firebase through Firebase's official REST APIs (the Realtime Database REST API,
 * with its streaming of changes, and the Firebase Authentication REST API), so it needs no
 * Google library in the app and works the same in the Companion, in a built app and on iOS.
 *
 * With ApiKey set, the app signs in to Firebase Authentication before it reads or writes:
 * with FirebaseToken as a custom token when one is set, otherwise as an anonymous user. The
 * database rules can then check auth.uid. Without ApiKey, FirebaseToken is sent as it is
 * (a database secret or an ID token), as earlier versions did.
 *
 * [Additional Information](../other/firebaseIntro.html)
 *
 * @author kasmus@mit.edu (Kristin Asmus)
 * @author will2596@gmail.com (William Byrne) (default Firebase partitioning and user authentication)
 */
@DesignerComponent(version = YaVersion.FIREBASE_COMPONENT_VERSION,
    description = "Non-visible component that stores and retrieves values in your own "
        + "Firebase Realtime Database and tells the app when a value changes. Set FirebaseURL "
        + "to your database and ApiKey to your project's Web API key, and protect the data "
        + "with the database rules (for example \"auth != null\").",
    designerHelpDescription = "Non-visible component that communicates with your own Firebase"
        + " Realtime Database to store and retrieve information.",
    category = ComponentCategory.STORAGE,
    nonVisible = true,
    androidMinSdk = 10,
    iconName = "images/firebaseDB.png")
@SimpleObject
@UsesPermissions(permissionNames = "android.permission.INTERNET")
public class FirebaseDB extends AndroidNonvisibleComponent
    implements Component, OnDestroyListener {

  private static final String LOG_TAG = "Firebase";
  private static final String PREFS = "CapForgeFirebaseDB";
  private static final int TIMEOUT_MS = 20000;
  // Firebase sends a keep-alive every 30 seconds while the stream is open.
  private static final int STREAM_READ_TIMEOUT_MS = 75000;
  private static final int MAX_TRANSACTION_TRIES = 25;

  private String firebaseURL = null;
  private String defaultURL = null;
  private boolean useDefault = true;
  private String developerBucket = "";
  private String projectBucket = "";
  private String firebaseToken = "";
  private String apiKey = "";
  private boolean persist = false;
  private boolean isInitialized = false;

  private final Handler androidUIHandler = new Handler();
  private final Activity activity;
  private final ExecutorService executor = Executors.newCachedThreadPool();

  // Firebase Authentication state; guarded by "this".
  private volatile String idToken;
  private volatile long idTokenExpiresAt;
  private volatile String refreshToken;
  // Changes when the sign-in is forgotten, so that a sign-in already under way is not kept.
  private volatile int signInEpoch = 0;
  private volatile String userId = "";

  // The stream of changes. A new generation stops the old stream.
  private volatile int streamGeneration = 0;
  private volatile HttpURLConnection streamConnection;

  // Holder that a transaction fills in.
  private static class ReturnVal {
    String err;
    Object retval;

    Object getRetval() {
      return retval;
    }
  }

  // One step of an atomic change: gets the current value (as stored, null when there is
  // none) and returns the new value as JSON text, or null to give up with result.err.
  private interface Transactional {
    String run(Object currentValue, ReturnVal result);
  }

  private static class Response {
    int code;
    String body;
    String etag;
  }

  /**
   * Creates a new FirebaseDB component.
   *
   * @param container the Form that this component is contained in.
   */
  public FirebaseDB(ComponentContainer container) {
    super(container.$form());
    this.activity = container.$context();
    form.registerForOnDestroy(this);
  }

  /**
   * Called after every component and property is set up (from runtime.scm). The connection
   * waits until then, because the properties can change in any order before it.
   */
  public void Initialize() {
    Log.i(LOG_TAG, "Initialize called");
    isInitialized = true;
    resetListener();
  }

  @Override
  public void onDestroy() {
    stopStream();
    executor.shutdown();
  }

  /**
   * Getter for the Firebase URL.
   *
   * @return the URL for this Firebase
   */
  @SimpleProperty(category = PropertyCategory.BEHAVIOR,
      description = "Gets the URL for this FirebaseDB.",
      userVisible = false)
  public String FirebaseURL() {
    if (useDefault) {
      return "DEFAULT";
    } else {
      return firebaseURL;
    }
  }

  /**
   * Specifies the URL of your Firebase Realtime Database, for example
   * https://my-project-default-rtdb.firebaseio.com/
   *
   * @param url the URL for the Firebase
   */
  @DesignerProperty(editorType = PropertyTypeConstants.PROPERTY_TYPE_FIREBASE_URL,
      defaultValue = "DEFAULT")
  @SimpleProperty(description = "Sets the URL for this FirebaseDB.")
  public void FirebaseURL(String url) {
    if (url == null) {
      url = "";
    }
    if (url.equals("DEFAULT")) {
      useDefault = true;
      if (defaultURL != null && !defaultURL.equals(firebaseURL)) {
        firebaseURL = defaultURL;
        resetListener();
      }
    } else {
      useDefault = false;
      url = url.trim();
      if (!url.isEmpty() && !url.endsWith("/")) {
        url = url + "/";
      }
      if (!url.equals(firebaseURL)) {
        firebaseURL = url;
        resetListener();
      }
    }
  }

  /**
   * Specifies the unique developer path of the Firebase.
   *
   * @internaldoc
   * This is set programmatically
   * in {@link com.google.appinventor.client.editor.simple.components.MockFirebaseDB}
   * and consists of the current App Inventor user's email.
   *
   * @param bucket the name of the developer's bucket
   */
  @DesignerProperty(editorType = PropertyTypeConstants.PROPERTY_TYPE_STRING)
  @SimpleProperty
  public void DeveloperBucket(String bucket) {
    developerBucket = bucket == null ? "" : bucket;
    resetListener();
  }

  /**
   * Getter for the DeveloperBucket.
   *
   * @return the DeveloperBucket for this Firebase
   */
  @SimpleProperty(category = PropertyCategory.BEHAVIOR, userVisible = false)
  public String DeveloperBucket() {
    return developerBucket;
  }

  /**
   * Specifies the path in the database under which this app keeps its tags.
   *
   * @param bucket the name of the project's bucket
   */
  @DesignerProperty(editorType = PropertyTypeConstants.PROPERTY_TYPE_STRING,
      defaultValue = "")
  @SimpleProperty(description = "Sets the ProjectBucket for this FirebaseDB: the path in the "
      + "database under which this app keeps its tags.")
  public void ProjectBucket(String bucket) {
    if (bucket == null) {
      bucket = "";
    }
    if (!projectBucket.equals(bucket)) {
      projectBucket = bucket;
      resetListener();
    }
  }

  /**
   * Getter for the ProjectBucket.
   *
   * @return the ProjectBucket for this Firebase
   */
  @SimpleProperty(category = PropertyCategory.BEHAVIOR,
      description = "Gets the ProjectBucket for this FirebaseDB.")
  public String ProjectBucket() {
    return projectBucket;
  }

  /**
   * With ApiKey set: a Firebase Authentication custom token that the app signs in with.
   * Without ApiKey: a database secret or ID token sent with every request, as before.
   *
   * @param JWT the token
   */
  @DesignerProperty(editorType = PropertyTypeConstants.PROPERTY_TYPE_STRING)
  @SimpleProperty(description = "With ApiKey set, a Firebase Authentication custom token that "
      + "the app signs in with (leave it empty to sign in anonymously). Without ApiKey, a "
      + "database secret or ID token sent with every request. Anyone who has the app can "
      + "read it, so protect your data with the database rules.")
  public void FirebaseToken(String JWT) {
    String token = JWT == null ? "" : JWT.trim();
    if (!token.equals(firebaseToken)) {
      firebaseToken = token;
      forgetSignIn(false);
      resetListener();
    }
  }

  /**
   * Getter for the FirebaseToken.
   *
   * @return the token
   */
  @SimpleProperty(category = PropertyCategory.BEHAVIOR, userVisible = false)
  public String FirebaseToken() {
    return firebaseToken;
  }

  /**
   * The Web API key of your Firebase project (Project settings in the Firebase console).
   * With it, the app signs in to Firebase Authentication so your rules can check auth.uid.
   *
   * @param key the Web API key
   */
  @DesignerProperty(editorType = PropertyTypeConstants.PROPERTY_TYPE_STRING,
      defaultValue = "")
  @SimpleProperty(description = "The Web API key of your Firebase project (Project settings "
      + "in the Firebase console). With it, the app signs in to Firebase Authentication "
      + "(with FirebaseToken as a custom token, or anonymously) so that your database rules "
      + "can check auth.uid. Turn on Anonymous sign-in in Firebase Authentication for that.")
  public void ApiKey(String key) {
    String k = key == null ? "" : key.trim();
    if (!k.equals(apiKey)) {
      apiKey = k;
      forgetSignIn(false);
      resetListener();
    }
  }

  @SimpleProperty(category = PropertyCategory.BEHAVIOR)
  public String ApiKey() {
    return apiKey;
  }

  /**
   * The Firebase Authentication user id of this app user, which the database rules see as
   * auth.uid. It is empty until the app has signed in, and without ApiKey.
   */
  @SimpleProperty(category = PropertyCategory.BEHAVIOR,
      description = "The Firebase Authentication user id of this app user, which the database "
          + "rules see as auth.uid. Empty until the app has signed in, and without ApiKey.")
  public String UserId() {
    return userId;
  }

  @DesignerProperty(editorType = PropertyTypeConstants.PROPERTY_TYPE_BOOLEAN,
      defaultValue = "False")
  @SimpleProperty(userVisible = false,
      description = "Kept for older projects. Values are always stored in Firebase right "
          + "away; the app does not keep a copy while it is off-line.",
      category = PropertyCategory.BEHAVIOR)
  public void Persist(boolean value) {
    persist = value;
  }

  // This is a non-documented property because it is hidden in the UI. Its purpose in life is
  // to transmit the default firebase URL from the system into the Companion or packaged app.
  @DesignerProperty(editorType = PropertyTypeConstants.PROPERTY_TYPE_STRING)
  @SimpleProperty(category = PropertyCategory.BEHAVIOR,
      userVisible = false)
  public void DefaultURL(String url) {
    if (url == null || url.isEmpty()) {
      // CapForge Studio has no shared Firebase server; keep any URL already set.
      defaultURL = null;
      return;
    }
    defaultURL = url;
    if (useDefault) {
      firebaseURL = defaultURL;
      resetListener();
    }
  }

  /**
   * Asks Firebase to forget (delete) a given tag.
   *
   * @param tag The tag to remove
   */
  @SimpleFunction(description = "Remove the tag from Firebase")
  public void ClearTag(final String tag) {
    final String url = tagUrl(tag);
    if (url == null) {
      return;
    }
    executor.execute(new Runnable() {
      @Override
      public void run() {
        try {
          Response r = request("DELETE", url, null, null, false);
          if (r.code >= 300) {
            reportError(errorText(r));
          }
        } catch (IOException e) {
          reportError("ClearTag: " + e.getMessage());
        }
      }
    });
  }

  /**
   * Asks Firebase to store the given value under the given tag.
   *
   * @param tag The tag to use
   * @param valueToStore The value to store. Can be any type of value (e.g.
   * number, text, boolean or list).
   */
  @SimpleFunction
  public void StoreValue(final String tag, Object valueToStore) {
    final String json;
    try {
      json = JsonUtil.getJsonRepresentation(valueToStore);
    } catch (JSONException e) {
      throw new YailRuntimeError("Value failed to convert to JSON.", "JSON Creation Error.");
    }
    final String url = tagUrl(tag);
    if (url == null) {
      return;
    }
    executor.execute(new Runnable() {
      @Override
      public void run() {
        try {
          // Each tag holds its value as JSON text, as earlier versions stored it.
          Response r = request("PUT", url, JSONObject.quote(json), null, false);
          if (r.code >= 300) {
            reportError(errorText(r));
          }
        } catch (IOException e) {
          reportError("StoreValue: " + e.getMessage());
        }
      }
    });
  }

  /**
   * GetValue asks Firebase to get the value stored under the given tag.
   * It will pass valueIfTagNotThere to GotValue if there is no value stored
   * under the tag.
   *
   * @param tag The tag whose value is to be retrieved.
   * @param valueIfTagNotThere The value to pass to the event if the tag does
   *                           not exist.
   */
  @SimpleFunction
  public void GetValue(final String tag, final Object valueIfTagNotThere) {
    final String fallback;
    try {
      fallback = JsonUtil.getJsonRepresentation(valueIfTagNotThere);
    } catch (JSONException e) {
      throw new YailRuntimeError("Value failed to convert to JSON.", "JSON Creation Error.");
    }
    final String url = tagUrl(tag);
    if (url == null) {
      return;
    }
    executor.execute(new Runnable() {
      @Override
      public void run() {
        try {
          Response r = request("GET", url, null, null, false);
          if (r.code >= 300) {
            reportError(errorText(r));
            return;
          }
          String text = asStoredText(parse(r.body));
          final String value = text == null ? fallback : text;
          androidUIHandler.post(new Runnable() {
            @Override
            public void run() {
              GotValue(tag, value);
            }
          });
        } catch (IOException e) {
          reportError("GetValue: " + e.getMessage());
        }
      }
    });
  }

  /**
   * Indicates that a GetValue request has succeeded.
   *
   * @param value the value that was returned. Can be any type of value
   *              (e.g. number, text, boolean or list).
   */
  @SimpleEvent
  public void GotValue(String tag, Object value) {
    EventDispatcher.dispatchEvent(this, "GotValue", tag, fromJson(value));
  }

  /**
   * Indicates that the data in the Firebase has changed.
   * Launches an event with the tag and value that have been updated.
   *
   * @param tag the tag that has changed.
   * @param value the value that has changed.
   */
  @SimpleEvent
  public void DataChanged(String tag, Object value) {
    EventDispatcher.dispatchEvent(this, "DataChanged", tag, fromJson(value));
  }

  /**
   * Indicates that the communication with the Firebase signaled an error.
   *
   * @param message the error message
   */
  @SimpleEvent
  public void FirebaseError(String message) {
    Log.e(LOG_TAG, message);
    boolean dispatched = EventDispatcher.dispatchEvent(this, "FirebaseError", message);
    if (!dispatched) {
      Notifier.oneButtonAlert(form, message, "FirebaseError", "Continue");
    }
  }

  @SimpleFunction(description = "Signs this app user out of Firebase Authentication. The "
      + "next request signs in again with the current ApiKey and FirebaseToken (an "
      + "anonymous user then gets a new user id).")
  public void Unauthenticate() {
    forgetSignIn(true);
    resetListener();
  }

  @SimpleFunction(description = "Return the first element of a list and atomically remove it. "
      + "If two devices use this function simultaneously, one will get the first element and "
      + "the other will get the second element, or an error if there is no available element. "
      + "When the element is available, the \"FirstRemoved\" event will be triggered.")
  public void RemoveFirst(final String tag) {
    final ReturnVal result = new ReturnVal();
    Transactional toRun = new Transactional() {
      @Override
      public String run(Object value, ReturnVal result) {
        if (value == null) {
          result.err = "Previous value was empty.";
          return null;
        }
        if (!(value instanceof List)) {
          result.err = "You can only remove elements from a list.";
          return null;
        }
        List list = (List) value;
        if (list.isEmpty()) {
          result.err = "The list was empty";
          return null;
        }
        result.retval = list.remove(0);
        try {
          return JsonUtil.getJsonRepresentation(YailList.makeList(list));
        } catch (JSONException e) {
          result.err = "Could not convert value to JSON.";
          return null;
        }
      }
    };
    firebaseTransaction(tag, toRun, result, new Runnable() {
      @Override
      public void run() {
        FirstRemoved(result.getRetval());
      }
    });
  }

  @SimpleFunction(description = "Get the list of tags for this application. "
      + "When complete a \"TagList\" event will be triggered with the list of "
      + "known tags.")
  public void GetTagList() {
    final String base = baseUrl();
    if (base == null) {
      return;
    }
    executor.execute(new Runnable() {
      @Override
      public void run() {
        try {
          Response r = request("GET", base + ".json", null, "shallow=true", false);
          if (r.code >= 300) {
            reportError(errorText(r));
            return;
          }
          final List<String> tags = new ArrayList<String>();
          Object data = parse(r.body);
          if (data instanceof JSONObject) {
            Iterator<String> keys = ((JSONObject) data).keys();
            while (keys.hasNext()) {
              tags.add(keys.next());
            }
          }
          androidUIHandler.post(new Runnable() {
            @Override
            public void run() {
              TagList(tags);
            }
          });
        } catch (IOException e) {
          reportError("GetTagList: " + e.getMessage());
        }
      }
    });
  }

  @SimpleEvent(description = "Event triggered when we have received the list of known tags. "
      + "Used with the \"GetTagList\" Function.")
  public void TagList(List value) {
    EventDispatcher.dispatchEvent(this, "TagList", value);
  }

  @SimpleEvent(description = "Event triggered by the \"RemoveFirst\" function. The "
      + "argument \"value\" is the object that was the first in the list, and which is now "
      + "removed.")
  public void FirstRemoved(Object value) {
    EventDispatcher.dispatchEvent(this, "FirstRemoved", value);
  }

  @SimpleFunction(description = "Append a value to the end of a list atomically. "
      + "If two devices use this function simultaneously, both will be appended and no "
      + "data lost.")
  public void AppendValue(final String tag, final Object valueToAdd) {
    final ReturnVal result = new ReturnVal();
    Transactional toRun = new Transactional() {
      @Override
      public String run(Object value, ReturnVal result) {
        if (value == null) {
          result.err = "Previous value was empty.";
          return null;
        }
        if (!(value instanceof List)) {
          result.err = "You can only append to a list.";
          return null;
        }
        List list = (List) value;
        list.add(valueToAdd);
        try {
          return JsonUtil.getJsonRepresentation(list);
        } catch (JSONException e) {
          result.err = "Could not convert value to JSON.";
          return null;
        }
      }
    };
    firebaseTransaction(tag, toRun, result, null);
  }

  // ---------------------------------------------------------------------------------------
  // Connection

  private void resetListener() {
    if (!isInitialized) {
      return;
    }
    stopStream();
    final String base = baseUrl();
    if (base == null) {
      return;
    }
    final int generation = ++streamGeneration;
    executor.execute(new Runnable() {
      @Override
      public void run() {
        streamChanges(base + ".json", generation);
      }
    });
  }

  private void stopStream() {
    streamGeneration++;
    final HttpURLConnection c = streamConnection;
    streamConnection = null;
    if (c != null) {
      new Thread(new Runnable() {
        @Override
        public void run() {
          try {
            c.disconnect();
          } catch (RuntimeException e) {
            // Already closed.
          }
        }
      }).start();
    }
  }

  /**
   * The database path where this app keeps its tags, without ".json", or null after
   * reporting why there is none.
   */
  private String baseUrl() {
    if (!isInitialized) {
      FirebaseError("FirebaseDB is not ready yet.");
      return null;
    }
    String url = firebaseURL == null ? "" : firebaseURL.trim();
    if (url.isEmpty() || url.equals("/")) {
      FirebaseError("FirebaseURL is empty. Set FirebaseURL to your own Firebase Realtime "
          + "Database in the Designer.");
      return null;
    }
    if (!url.startsWith("https://")) {
      FirebaseError("FirebaseURL must start with https:// so that data is sent encrypted.");
      return null;
    }
    StringBuilder sb = new StringBuilder(url.endsWith("/")
        ? url.substring(0, url.length() - 1) : url);
    if (useDefault) {
      appendPath(sb, "developers/" + developerBucket);
    }
    appendPath(sb, projectBucket);
    return sb.toString();
  }

  private String tagUrl(String tag) {
    String base = baseUrl();
    if (base == null) {
      return null;
    }
    if (tag == null || tag.trim().isEmpty()) {
      FirebaseError("The tag is empty.");
      return null;
    }
    StringBuilder sb = new StringBuilder(base);
    appendPath(sb, tag);
    return sb.append(".json").toString();
  }

  private static void appendPath(StringBuilder sb, String path) {
    if (path == null) {
      return;
    }
    for (String part : path.split("/")) {
      if (part.isEmpty()) {
        continue;
      }
      sb.append('/').append(encode(part));
    }
  }

  private static String encode(String s) {
    try {
      return URLEncoder.encode(s, "UTF-8").replace("+", "%20");
    } catch (IOException e) {
      return s;
    }
  }

  /** Sends one request to the database, signed in when the properties ask for it. */
  private Response request(String method, String url, String body, String query,
      boolean wantEtag) throws IOException {
    return request(method, url, body, query, wantEtag, null);
  }

  private Response request(String method, String url, String body, String query,
      boolean wantEtag, String ifMatch) throws IOException {
    Response r = send(method, url, body, query, wantEtag, ifMatch);
    if (r.code == 401 && !apiKey.isEmpty()) {
      // The ID token expired early or was revoked: sign in again once.
      synchronized (this) {
        idToken = null;
      }
      r = send(method, url, body, query, wantEtag, ifMatch);
    }
    return r;
  }

  private Response send(String method, String url, String body, String query,
      boolean wantEtag, String ifMatch) throws IOException {
    StringBuilder full = new StringBuilder(url);
    char sep = '?';
    String auth = authToken();
    if (auth != null && !auth.isEmpty()) {
      full.append(sep).append("auth=").append(encode(auth));
      sep = '&';
    }
    if (query != null) {
      full.append(sep).append(query);
    }
    HttpURLConnection c = (HttpURLConnection) new URL(full.toString()).openConnection();
    try {
      c.setConnectTimeout(TIMEOUT_MS);
      c.setReadTimeout(TIMEOUT_MS);
      c.setRequestMethod(method);
      c.setRequestProperty("Accept", "application/json");
      if (wantEtag) {
        c.setRequestProperty("X-Firebase-ETag", "true");
      }
      if (ifMatch != null) {
        c.setRequestProperty("if-match", ifMatch);
      }
      if (body != null) {
        byte[] bytes = body.getBytes("UTF-8");
        c.setDoOutput(true);
        c.setRequestProperty("Content-Type", "application/json; charset=utf-8");
        c.setFixedLengthStreamingMode(bytes.length);
        OutputStream out = c.getOutputStream();
        try {
          out.write(bytes);
        } finally {
          out.close();
        }
      }
      Response r = new Response();
      r.code = c.getResponseCode();
      r.etag = c.getHeaderField("ETag");
      InputStream in = r.code >= 400 ? c.getErrorStream() : c.getInputStream();
      r.body = readAll(in);
      return r;
    } finally {
      c.disconnect();
    }
  }

  private static String readAll(InputStream in) throws IOException {
    if (in == null) {
      return "";
    }
    try {
      ByteArrayOutputStream out = new ByteArrayOutputStream();
      byte[] buf = new byte[8192];
      int n;
      while ((n = in.read(buf)) > 0) {
        out.write(buf, 0, n);
      }
      return out.toString("UTF-8");
    } finally {
      in.close();
    }
  }

  private static Object parse(String body) {
    if (body == null || body.trim().isEmpty()) {
      return null;
    }
    try {
      Object v = new JSONTokener(body).nextValue();
      return v == JSONObject.NULL ? null : v;
    } catch (JSONException e) {
      return body;
    }
  }

  /**
   * The value of a database node as the JSON text that the events decode. Values that this
   * component stored are already JSON text; anything else (for example a number written in
   * the Firebase console) is turned into JSON text here. Null when there is no value.
   */
  private static String asStoredText(Object v) {
    if (v == null || v == JSONObject.NULL) {
      return null;
    }
    if (v instanceof String) {
      return (String) v;
    }
    return v.toString();
  }

  private static Object fromJson(Object value) {
    if (value instanceof String) {
      try {
        return JsonUtil.getObjectFromJson((String) value, true);
      } catch (JSONException e) {
        // Text that is not JSON (for example written in the Firebase console) stays text.
        return value;
      }
    }
    return value;
  }

  private static String errorText(Response r) {
    Object v = parse(r.body);
    if (v instanceof JSONObject) {
      String e = ((JSONObject) v).optString("error", "");
      if (!e.isEmpty()) {
        return "Firebase: " + e;
      }
    }
    if (r.code == 401) {
      return "Firebase: Permission denied. Check FirebaseToken, ApiKey and the database rules.";
    }
    return "Firebase error " + r.code;
  }

  private void reportError(final String message) {
    androidUIHandler.post(new Runnable() {
      @Override
      public void run() {
        FirebaseError(message);
      }
    });
  }

  // ---------------------------------------------------------------------------------------
  // Atomic changes (ETag + if-match)

  private void firebaseTransaction(final String tag, final Transactional toRun,
      final ReturnVal result, final Runnable whenDone) {
    final String url = tagUrl(tag);
    if (url == null) {
      return;
    }
    executor.execute(new Runnable() {
      @Override
      public void run() {
        try {
          for (int i = 0; i < MAX_TRANSACTION_TRIES; i++) {
            Response g = request("GET", url, null, null, true);
            if (g.code >= 300) {
              reportError(errorText(g));
              return;
            }
            Object current = null;
            String text = asStoredText(parse(g.body));
            if (text != null) {
              try {
                current = JsonUtil.getObjectFromJson(text, true);
              } catch (JSONException e) {
                reportError("Invalid JSON object in database.");
                return;
              }
            }
            result.err = null;
            result.retval = null;
            String next = toRun.run(current, result);
            if (next == null) {
              reportError(result.err == null ? "The change was not made." : result.err);
              return;
            }
            Response p = request("PUT", url, JSONObject.quote(next), null, false,
                g.etag == null ? "null_etag" : g.etag);
            if (p.code == 412) {
              continue;           // Someone else changed it first; try again.
            }
            if (p.code >= 300) {
              reportError(errorText(p));
              return;
            }
            if (whenDone != null) {
              androidUIHandler.post(whenDone);
            }
            return;
          }
          reportError("The value under " + tag + " kept changing; try again.");
        } catch (IOException e) {
          reportError(e.getMessage());
        }
      }
    });
  }

  // ---------------------------------------------------------------------------------------
  // Stream of changes (Server-Sent Events)

  private void streamChanges(String url, int generation) {
    long backoff = 1000;
    while (generation == streamGeneration) {
      HttpURLConnection c = null;
      try {
        String auth = authToken();
        String full = url + (auth == null || auth.isEmpty() ? "" : "?auth=" + encode(auth));
        c = (HttpURLConnection) new URL(full).openConnection();
        c.setConnectTimeout(TIMEOUT_MS);
        c.setReadTimeout(STREAM_READ_TIMEOUT_MS);
        c.setRequestProperty("Accept", "text/event-stream");
        c.setInstanceFollowRedirects(true);
        if (generation != streamGeneration) {
          return;
        }
        streamConnection = c;
        int code = c.getResponseCode();
        if (code >= 300) {
          Response r = new Response();
          r.code = code;
          r.body = readAll(c.getErrorStream());
          if (code == 401 && !apiKey.isEmpty()) {
            synchronized (this) {
              idToken = null;
            }
          } else {
            if (generation == streamGeneration) {
              reportError(errorText(r));
            }
            return;
          }
        } else {
          backoff = 1000;
          if (!readEvents(c.getInputStream(), generation)) {
            return;
          }
        }
      } catch (IOException e) {
        Log.i(LOG_TAG, "Stream closed: " + e.getMessage());
      } finally {
        if (c != null) {
          c.disconnect();
        }
      }
      if (generation != streamGeneration) {
        return;
      }
      try {
        Thread.sleep(backoff);
      } catch (InterruptedException e) {
        return;
      }
      backoff = Math.min(backoff * 2, 30000);
    }
  }

  /** Reads events until the stream ends. Returns false when it must not be opened again. */
  private boolean readEvents(InputStream in, int generation) throws IOException {
    BufferedReader reader = new BufferedReader(new InputStreamReader(in, "UTF-8"));
    String event = null;
    StringBuilder data = new StringBuilder();
    String line;
    while ((line = reader.readLine()) != null) {
      if (generation != streamGeneration) {
        return false;
      }
      if (line.isEmpty()) {
        if (event != null && !handleEvent(event, data.toString(), generation)) {
          return false;
        }
        event = null;
        data.setLength(0);
      } else if (line.startsWith("event:")) {
        event = line.substring(6).trim();
      } else if (line.startsWith("data:")) {
        if (data.length() > 0) {
          data.append('\n');
        }
        data.append(line.substring(5).trim());
      }
    }
    return true;
  }

  private boolean handleEvent(String event, String data, int generation) {
    if ("keep-alive".equals(event)) {
      return true;
    }
    if ("cancel".equals(event)) {
      reportError("Firebase stopped sending changes: "
          + (data.isEmpty() || "null".equals(data) ? "permission denied" : data)
          + ". Check the database rules.");
      return false;
    }
    if ("auth_revoked".equals(event)) {
      synchronized (this) {
        idToken = null;
      }
      return true;          // The loop opens the stream again with a new token.
    }
    if (!"put".equals(event) && !"patch".equals(event)) {
      return true;
    }
    Object msg = parse(data);
    if (!(msg instanceof JSONObject)) {
      return true;
    }
    String path = ((JSONObject) msg).optString("path", "/");
    Object value = ((JSONObject) msg).opt("data");
    if (value == JSONObject.NULL) {
      value = null;
    }
    List<String> parts = new ArrayList<String>();
    for (String p : path.split("/")) {
      if (!p.isEmpty()) {
        parts.add(p);
      }
    }
    if (parts.isEmpty()) {
      // The whole bucket: at the start, or when many tags change at once.
      if (value instanceof JSONObject) {
        JSONObject all = (JSONObject) value;
        Iterator<String> keys = all.keys();
        while (keys.hasNext()) {
          String tag = keys.next();
          fireChanged(tag, all.opt(tag), generation);
        }
      }
    } else if (parts.size() == 1) {
      fireChanged(parts.get(0), value, generation);
    } else {
      // Something inside a tag changed: send the whole tag, as earlier versions did.
      String tag = parts.get(0);
      String url = tagUrl(tag);
      if (url != null) {
        try {
          Response r = request("GET", url, null, null, false);
          if (r.code < 300) {
            fireChanged(tag, parse(r.body), generation);
          }
        } catch (IOException e) {
          Log.i(LOG_TAG, "Could not read " + tag + ": " + e.getMessage());
        }
      }
    }
    return true;
  }

  private void fireChanged(final String tag, Object value, final int generation) {
    final String text = asStoredText(value);
    if (text == null) {
      return;               // A removed tag (earlier versions sent no event either).
    }
    androidUIHandler.post(new Runnable() {
      @Override
      public void run() {
        if (generation == streamGeneration) {
          DataChanged(tag, text);
        }
      }
    });
  }

  // ---------------------------------------------------------------------------------------
  // Firebase Authentication (REST)

  /**
   * The token to send as "auth", signing in first when ApiKey is set, or null for none.
   * Runs on a background thread.
   */
  private String authToken() throws IOException {
    if (apiKey.isEmpty()) {
      return firebaseToken.isEmpty() ? null : firebaseToken;
    }
    synchronized (this) {
      final int epoch = signInEpoch;
      long now = System.currentTimeMillis();
      if (idToken != null && now < idTokenExpiresAt - 60000) {
        return idToken;
      }
      SharedPreferences prefs = activity.getSharedPreferences(PREFS, Context.MODE_PRIVATE);
      String key = prefsKey();
      if (refreshToken == null) {
        refreshToken = prefs.getString(key, null);
      }
      if (refreshToken != null) {
        try {
          JSONObject r = postForm("https://securetoken.googleapis.com/v1/token?key="
              + encode(apiKey), "grant_type=refresh_token&refresh_token="
              + encode(refreshToken));
          String id = useTokens(r.getString("id_token"),
              r.optString("refresh_token", refreshToken),
              r.optString("expires_in", "3600"), r.optString("user_id", ""), epoch);
          return keep(prefs, key, epoch, id);
        } catch (IOException e) {
          // The saved sign-in no longer works; sign in again below.
          refreshToken = null;
        } catch (JSONException e) {
          refreshToken = null;
        }
      }
      try {
        JSONObject req = new JSONObject();
        req.put("returnSecureToken", true);
        JSONObject r;
        if (!firebaseToken.isEmpty()) {
          req.put("token", firebaseToken);
          r = postJson("https://identitytoolkit.googleapis.com/v1/accounts:signInWithCustomToken"
              + "?key=" + encode(apiKey), req);
        } else {
          r = postJson("https://identitytoolkit.googleapis.com/v1/accounts:signUp?key="
              + encode(apiKey), req);
        }
        String id = useTokens(r.getString("idToken"), r.getString("refreshToken"),
            r.optString("expiresIn", "3600"), r.optString("localId", ""), epoch);
        return keep(prefs, key, epoch, id);
      } catch (JSONException e) {
        throw new IOException("Firebase sign-in answered in an unexpected way.");
      }
    }
  }

  /** Saves the sign-in unless it was forgotten meanwhile; returns the ID token to send. */
  private String keep(SharedPreferences prefs, String key, int epoch, String id) {
    if (epoch == signInEpoch && refreshToken != null) {
      prefs.edit().putString(key, refreshToken).apply();
    }
    return id;
  }

  private String useTokens(String id, String refresh, String expiresIn, String uid, int epoch) {
    if (epoch != signInEpoch) {
      // The properties changed while signing in: use this token once, keep nothing.
      return id;
    }
    idToken = id;
    refreshToken = refresh;
    long seconds = 3600;
    try {
      seconds = Long.parseLong(expiresIn);
    } catch (NumberFormatException e) {
      // Keep the usual hour.
    }
    idTokenExpiresAt = System.currentTimeMillis() + seconds * 1000;
    if (uid == null || uid.isEmpty()) {
      uid = subjectOf(id);
    }
    userId = uid;
    return id;
  }

  private static String subjectOf(String jwt) {
    try {
      String[] parts = jwt.split("\\.");
      String payload = new String(Base64.decode(parts[1],
          Base64.URL_SAFE | Base64.NO_WRAP | Base64.NO_PADDING), "UTF-8");
      JSONObject o = new JSONObject(payload);
      return o.optString("user_id", o.optString("sub", ""));
    } catch (Exception e) {
      return "";
    }
  }

  /** Where the sign-in of this ApiKey and FirebaseToken is kept between runs. */
  private String prefsKey() {
    return "refresh." + apiKey + "." + Integer.toHexString(firebaseToken.hashCode());
  }

  private void forgetSignIn(boolean saved) {
    signInEpoch++;
    if (saved && !apiKey.isEmpty()) {
      activity.getSharedPreferences(PREFS, Context.MODE_PRIVATE).edit()
          .remove(prefsKey()).apply();
    }
    idToken = null;
    refreshToken = null;
    idTokenExpiresAt = 0;
    userId = "";
  }

  private static JSONObject postJson(String url, JSONObject body) throws IOException {
    return post(url, body.toString(), "application/json; charset=utf-8");
  }

  private static JSONObject postForm(String url, String body) throws IOException {
    return post(url, body, "application/x-www-form-urlencoded");
  }

  private static JSONObject post(String url, String body, String type) throws IOException {
    HttpURLConnection c = (HttpURLConnection) new URL(url).openConnection();
    try {
      byte[] bytes = body.getBytes("UTF-8");
      c.setConnectTimeout(TIMEOUT_MS);
      c.setReadTimeout(TIMEOUT_MS);
      c.setRequestMethod("POST");
      c.setDoOutput(true);
      c.setRequestProperty("Content-Type", type);
      c.setFixedLengthStreamingMode(bytes.length);
      OutputStream out = c.getOutputStream();
      try {
        out.write(bytes);
      } finally {
        out.close();
      }
      int code = c.getResponseCode();
      String text = readAll(code >= 400 ? c.getErrorStream() : c.getInputStream());
      if (code >= 300) {
        String why = text;
        try {
          JSONObject err = new JSONObject(text).optJSONObject("error");
          if (err != null) {
            why = err.optString("message", text);
          }
        } catch (JSONException e) {
          // Keep the raw text.
        }
        if (why.contains("ADMIN_ONLY_OPERATION") || why.contains("OPERATION_NOT_ALLOWED")) {
          why = why + " (turn on Anonymous sign-in in Firebase Authentication, or set "
              + "FirebaseToken to a custom token)";
        }
        throw new IOException("Firebase sign-in failed: " + why);
      }
      return new JSONObject(text);
    } catch (JSONException e) {
      throw new IOException("Firebase sign-in answered in an unexpected way.");
    } finally {
      c.disconnect();
    }
  }
}
