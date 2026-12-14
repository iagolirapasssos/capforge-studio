// -*- mode: java; c-basic-offset: 2; -*-
// Copyright 2026 the App Inventor CapForge edition contributors
// Released under the Apache License, Version 2.0
// http://www.apache.org/licenses/LICENSE-2.0

package com.google.appinventor.client.local;

import com.google.gwt.core.client.JavaScriptObject;
import com.google.gwt.core.client.JsArray;
import com.google.gwt.core.client.JsArrayString;
import java.util.ArrayList;
import java.util.List;

/**
 * Java view of the browser storage in static/js/ai-local-store.js
 * (window.AILocal). Project ids are passed to JavaScript as doubles, which
 * hold them exactly because they are millisecond timestamps.
 */
public final class LocalStore {

  private LocalStore() {
  }

  /** A project record kept in IndexedDB. */
  public static final class ProjectRecord extends JavaScriptObject {
    protected ProjectRecord() {
    }

    public long getId() {
      return (long) getIdDouble();
    }

    private native double getIdDouble() /*-{
      return this.id;
    }-*/;

    public native String getName() /*-{
      return this.name;
    }-*/;

    public native String getType() /*-{
      return this.type || 'YoungAndroid';
    }-*/;

    public long getCreated() {
      return (long) getDouble("created");
    }

    public long getModified() {
      return (long) getDouble("modified");
    }

    public long getBuilt() {
      return (long) getDouble("built");
    }

    private native double getDouble(String key) /*-{
      return this[key] || 0;
    }-*/;
  }

  public static native JavaScriptObject ready() /*-{
    return $wnd.AILocal.ready;
  }-*/;

  public static native JavaScriptObject whenSaved() /*-{
    return $wnd.AILocal.whenSaved();
  }-*/;

  public static long nextProjectId() {
    return (long) nextProjectIdDouble();
  }

  private static native double nextProjectIdDouble() /*-{
    return $wnd.AILocal.nextProjectId();
  }-*/;

  public static List<ProjectRecord> listProjects() {
    JsArray<ProjectRecord> array = listProjectsNative();
    List<ProjectRecord> result = new ArrayList<>();
    for (int i = 0; i < array.length(); i++) {
      result.add(array.get(i));
    }
    return result;
  }

  private static native JsArray<ProjectRecord> listProjectsNative() /*-{
    return $wnd.AILocal.listProjects();
  }-*/;

  public static ProjectRecord getProject(long id) {
    return getProjectNative((double) id);
  }

  private static native ProjectRecord getProjectNative(double id) /*-{
    return $wnd.AILocal.getProject(id);
  }-*/;

  public static void putProject(long id, String name, String type, long created, long modified,
      long built) {
    putProjectNative((double) id, name, type, (double) created, (double) modified, (double) built);
  }

  private static native void putProjectNative(double id, String name, String type, double created,
      double modified, double built) /*-{
    $wnd.AILocal.putProject({id: id, name: name, type: type, created: created,
      modified: modified, built: built});
  }-*/;

  public static void removeProject(long id) {
    removeProjectNative((double) id);
  }

  private static native void removeProjectNative(double id) /*-{
    $wnd.AILocal.removeProject(id);
  }-*/;

  public static List<String> listFiles(long id) {
    JsArrayString array = listFilesNative((double) id);
    List<String> result = new ArrayList<>();
    for (int i = 0; i < array.length(); i++) {
      result.add(array.get(i));
    }
    return result;
  }

  private static native JsArrayString listFilesNative(double id) /*-{
    return $wnd.AILocal.listFiles(id);
  }-*/;

  public static boolean hasFile(long id, String path) {
    return hasFileNative((double) id, path);
  }

  private static native boolean hasFileNative(double id, String path) /*-{
    return $wnd.AILocal.hasFile(id, path);
  }-*/;

  public static String getText(long id, String path) {
    return getTextNative((double) id, path);
  }

  private static native String getTextNative(double id, String path) /*-{
    return $wnd.AILocal.getText(id, path);
  }-*/;

  public static String getBase64(long id, String path) {
    return getBase64Native((double) id, path);
  }

  private static native String getBase64Native(double id, String path) /*-{
    return $wnd.AILocal.getBase64(id, path);
  }-*/;

  public static JavaScriptObject getBytes(long id, String path) {
    return getBytesNative((double) id, path);
  }

  private static native JavaScriptObject getBytesNative(double id, String path) /*-{
    return $wnd.AILocal.getBytes(id, path);
  }-*/;

  public static long modified(long id, String path) {
    return (long) modifiedNative((double) id, path);
  }

  private static native double modifiedNative(double id, String path) /*-{
    return $wnd.AILocal.modified(id, path);
  }-*/;

  /** Stores text and returns the modification time. */
  public static long putText(long id, String path, String text) {
    return (long) putTextNative((double) id, path, text);
  }

  private static native double putTextNative(double id, String path, String text) /*-{
    return $wnd.AILocal.putText(id, path, text);
  }-*/;

  /** Stores bytes (Uint8Array or ArrayBuffer) and returns the modification time. */
  public static long putBytes(long id, String path, JavaScriptObject bytes) {
    return (long) putBytesNative((double) id, path, bytes);
  }

  private static native double putBytesNative(double id, String path, JavaScriptObject bytes) /*-{
    return $wnd.AILocal.putFile(id, path, bytes).modified;
  }-*/;

  public static void deleteFile(long id, String path) {
    deleteFileNative((double) id, path);
  }

  private static native void deleteFileNative(double id, String path) /*-{
    $wnd.AILocal.deleteFile(id, path);
  }-*/;

  public static void touch(long id) {
    touchNative((double) id);
  }

  private static native void touchNative(double id) /*-{
    $wnd.AILocal.touch(id);
  }-*/;

  public static native String kvGetString(String key) /*-{
    var v = $wnd.AILocal.kvGet(key);
    return v == null ? null : String(v);
  }-*/;

  public static native JavaScriptObject kvGet(String key) /*-{
    return $wnd.AILocal.kvGet(key);
  }-*/;

  public static native void kvPutString(String key, String value) /*-{
    $wnd.AILocal.kvPut(key, value);
  }-*/;

  public static native void kvPut(String key, JavaScriptObject value) /*-{
    $wnd.AILocal.kvPut(key, value);
  }-*/;

  public static native JavaScriptObject kvClear() /*-{
    return $wnd.AILocal.kvClear();
  }-*/;

  public static native void kvDelete(String key) /*-{
    $wnd.AILocal.kvDelete(key);
  }-*/;

  /** Unzips bytes into a JS object of path -> Uint8Array. */
  public static native JavaScriptObject unzip(JavaScriptObject bytes) /*-{
    return $wnd.AILocal.unzip(bytes);
  }-*/;

  public static native JsArrayString keys(JavaScriptObject map) /*-{
    return Object.keys(map);
  }-*/;

  public static native JavaScriptObject get(JavaScriptObject map, String key) /*-{
    return map[key];
  }-*/;

  public static native String bytesToText(JavaScriptObject bytes) /*-{
    return new TextDecoder('utf-8').decode(bytes);
  }-*/;

  public static native JavaScriptObject textToBytes(String text) /*-{
    return new TextEncoder().encode(text);
  }-*/;

  public static native JavaScriptObject base64ToBytes(String base64) /*-{
    var bin = $wnd.atob(base64);
    var out = new Uint8Array(bin.length);
    for (var i = 0; i < bin.length; i++) out[i] = bin.charCodeAt(i);
    return out;
  }-*/;

  public static native JavaScriptObject readFileInput(
      com.google.gwt.dom.client.Element input) /*-{
    return $wnd.AILocal.readFile(input);
  }-*/;

  public static native JavaScriptObject fetchBytes(String url) /*-{
    return $wnd.AILocal.fetchBytes(url);
  }-*/;

  public static JavaScriptObject exportProject(long id, boolean includeKeystore) {
    return exportProjectNative((double) id, includeKeystore);
  }

  private static native JavaScriptObject exportProjectNative(double id,
      boolean includeKeystore) /*-{
    return $wnd.AILocal.exportProject(id, includeKeystore);
  }-*/;

  public static JavaScriptObject exportProjects(List<Long> ids) {
    JavaScriptObject array = JavaScriptObject.createArray();
    for (Long id : ids) {
      push(array, (double) id);
    }
    return exportProjectsNative(array);
  }

  private static native void push(JavaScriptObject array, double value) /*-{
    array.push(value);
  }-*/;

  private static native JavaScriptObject exportProjectsNative(JavaScriptObject ids) /*-{
    return $wnd.AILocal.exportProjects(ids);
  }-*/;

  public static native void saveAs(JavaScriptObject bytes, String fileName) /*-{
    $wnd.AILocal.saveAs(bytes, fileName);
  }-*/;

  public static native int byteLength(JavaScriptObject bytes) /*-{
    return bytes ? bytes.byteLength : 0;
  }-*/;

  public static native void log(String message) /*-{
    if ($wnd.console) $wnd.console.log('[App Inventor local] ' + message);
  }-*/;

  /** Calls back when a JavaScript promise settles. */
  public static native void await(JavaScriptObject promise,
      com.google.gwt.user.client.rpc.AsyncCallback<JavaScriptObject> callback) /*-{
    promise.then($entry(function(value) {
      // Java sees the result as a JavaScriptObject, so wrap plain values.
      if (value === null || value === undefined || (typeof value !== 'object' && typeof value !== 'function')) {
        value = {value: value};
      }
      callback.@com.google.gwt.user.client.rpc.AsyncCallback::onSuccess(Ljava/lang/Object;)(value);
    }), $entry(function(e) {
      var message = String(e && e.message ? e.message : e);
      callback.@com.google.gwt.user.client.rpc.AsyncCallback::onFailure(Ljava/lang/Throwable;)(
        @com.google.appinventor.client.local.LocalStore::error(Ljava/lang/String;)(message));
    }));
  }-*/;

  private static Throwable error(String message) {
    return new RuntimeException(message);
  }

  /** Copies JavaScript bytes into a Java byte array. */
  public static byte[] toByteArray(JavaScriptObject bytes) {
    int n = byteLength(bytes);
    byte[] out = new byte[n];
    for (int i = 0; i < n; i++) {
      out[i] = (byte) byteAt(bytes, i);
    }
    return out;
  }

  private static native int byteAt(JavaScriptObject bytes, int i) /*-{
    return bytes[i];
  }-*/;
}
