// -*- mode: java; c-basic-offset: 2; -*-
// Copyright 2026 MIT, All rights reserved
// Released under the Apache License, Version 2.0
// http://www.apache.org/licenses/LICENSE-2.0

package com.google.appinventor.client.local;

import com.google.appinventor.shared.rpc.RpcResult;
import com.google.gwt.core.client.JavaScriptObject;
import com.google.gwt.user.client.rpc.AsyncCallback;

/**
 * Builds apps with CapForge (GitHub Actions) for the browser-only editor.
 * The work is done by window.AICapForge (static/js/ai-capforge.js).
 */
public class CapForgeBuilder implements LocalProjectService.Builder, LocalDownloader.OutputHandler {

  /** Result code used while the build is still running (anything but 0, 1 and 2). */
  private static final int IN_PROGRESS = 3;

  @Override
  public void build(final long projectId, String target, boolean isAab, boolean forIos,
      final AsyncCallback<RpcResult> callback) {
    if (forIos) {
      callback.onSuccess(new RpcResult(1, "",
          "iOS builds (IPA) are not available in the browser editor yet."));
      return;
    }
    LocalStore.await(start(projectId, isAab), new AsyncCallback<JavaScriptObject>() {
      @Override
      public void onFailure(Throwable caught) {
        callback.onSuccess(new RpcResult(1, "", caught.getMessage()));
      }

      @Override
      public void onSuccess(JavaScriptObject result) {
        String error = errorOf(result);
        if (error != null) {
          callback.onSuccess(new RpcResult(1, "", error));
        } else {
          callback.onSuccess(RpcResult.createSuccessfulRpcResult("", "local"));
        }
      }
    });
  }

  @Override
  public void getBuildResult(long projectId, String target, AsyncCallback<RpcResult> callback) {
    JavaScriptObject s = status(projectId);
    String state = field(s, "state");
    String message = field(s, "message");
    if ("done".equals(state)) {
      callback.onSuccess(RpcResult.createSuccessfulRpcResult("", ""));
    } else if ("error".equals(state)) {
      callback.onSuccess(new RpcResult(1, message, message));
    } else {
      callback.onSuccess(new RpcResult(IN_PROGRESS, String.valueOf(progress(s)), ""));
    }
  }

  @Override
  public void download(long projectId, String target) {
    saveOutputs(projectId);
  }

  public static void showResult(long projectId) {
    showResultNative((double) projectId);
  }

  private static JavaScriptObject start(long projectId, boolean isAab) {
    return startNative((double) projectId, isAab);
  }

  private static JavaScriptObject status(long projectId) {
    return statusNative((double) projectId);
  }

  private static void saveOutputs(long projectId) {
    saveOutputsNative((double) projectId);
  }

  private static native JavaScriptObject startNative(double projectId, boolean isAab) /*-{
    if (!$wnd.AICapForge) {
      return Promise.resolve({error: 'CapForge did not load. Reload the page and try again.'});
    }
    return $wnd.AICapForge.start(projectId, isAab).then(function() {
      return {};
    }, function(e) {
      return {error: (e && e.message) ? e.message : String(e)};
    });
  }-*/;

  private static native JavaScriptObject statusNative(double projectId) /*-{
    return $wnd.AICapForge ? $wnd.AICapForge.status(projectId)
        : {state: 'error', message: 'CapForge did not load.'};
  }-*/;

  private static native void saveOutputsNative(double projectId) /*-{
    if ($wnd.AICapForge) $wnd.AICapForge.saveOutputs(projectId);
  }-*/;

  private static native void showResultNative(double projectId) /*-{
    if ($wnd.AICapForge) $wnd.AICapForge.showResult(projectId);
  }-*/;

  private static native String errorOf(JavaScriptObject o) /*-{
    return (o && o.error) ? String(o.error) : null;
  }-*/;

  private static native String field(JavaScriptObject o, String key) /*-{
    return (o && o[key] != null) ? String(o[key]) : '';
  }-*/;

  private static native int progress(JavaScriptObject o) /*-{
    return (o && o.progress) ? Math.floor(o.progress) : 0;
  }-*/;
}
