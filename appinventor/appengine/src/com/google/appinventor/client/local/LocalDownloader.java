// -*- mode: java; c-basic-offset: 2; -*-
// Copyright 2024 MIT, All rights reserved
// Copyright 2026 the App Inventor CapForge edition contributors
// Released under the Apache License, Version 2.0
// http://www.apache.org/licenses/LICENSE-2.0

package com.google.appinventor.client.local;

import com.google.appinventor.client.ErrorReporter;
import com.google.appinventor.client.utils.Downloader;
import com.google.appinventor.shared.rpc.ServerLayout;
import com.google.appinventor.shared.storage.StorageUtil;
import com.google.gwt.core.client.JavaScriptObject;
import java.util.ArrayList;
import java.util.List;

/**
 * Downloads files kept in the browser, in place of the server's download servlet.
 */
public class LocalDownloader extends Downloader {

  /** Optional hook for build outputs. Set by the CapForge integration. */
  public interface OutputHandler {
    void download(long projectId, String target);
  }

  private static OutputHandler outputHandler = new CapForgeBuilder();

  public static void setOutputHandler(OutputHandler handler) {
    outputHandler = handler;
  }

  @Override
  public final void download(String path) {
    ErrorReporter.hide();
    if (path.startsWith(ServerLayout.DOWNLOAD_SERVLET_BASE)) {
      path = path.substring(ServerLayout.DOWNLOAD_SERVLET_BASE.length());
    }
    int q = path.indexOf('?');
    if (q >= 0) {
      path = path.substring(0, q);
    }
    String[] parts = path.split("/");
    String kind = parts[0];
    if (ServerLayout.DOWNLOAD_PROJECT_SOURCE.equals(kind)
        || ServerLayout.DOWNLOAD_USER_PROJECT_SOURCE.equals(kind)) {
      LocalProjectService.downloadProject(Long.parseLong(parts[1]), false);
    } else if (ServerLayout.DOWNLOAD_ALL_PROJECTS_SOURCE.equals(kind)) {
      List<Long> ids = new ArrayList<>();
      for (LocalStore.ProjectRecord r : LocalStore.listProjects()) {
        ids.add(r.getId());
      }
      LocalProjectService.downloadProjects(ids, "all-projects.zip");
    } else if (ServerLayout.DOWNLOAD_SELECTED_PROJECTS_SOURCE.equals(kind)) {
      List<Long> ids = new ArrayList<>();
      if (parts.length > 1) {
        for (String id : parts[1].split("-")) {
          if (!id.isEmpty()) {
            ids.add(Long.parseLong(id));
          }
        }
      }
      if (ids.size() == 1) {
        LocalProjectService.downloadProject(ids.get(0), false);
      } else {
        LocalProjectService.downloadProjects(ids, "selected-projects.zip");
      }
    } else if (ServerLayout.DOWNLOAD_FILE.equals(kind) && parts.length > 2) {
      long projectId = Long.parseLong(parts[1]);
      String fileId = path.substring(kind.length() + parts[1].length() + 2);
      JavaScriptObject bytes = LocalStore.getBytes(projectId, fileId);
      if (bytes != null) {
        LocalStore.saveAs(bytes, StorageUtil.basename(fileId));
      }
    } else if (ServerLayout.DOWNLOAD_USERFILE.equals(kind) && parts.length > 1) {
      JavaScriptObject bytes = LocalStore.kvGet(LocalUserInfoService.USER_FILE_PREFIX + parts[1]);
      if (bytes != null) {
        LocalStore.saveAs(bytes, parts[1]);
      }
    } else if (ServerLayout.DOWNLOAD_CSR.equals(kind)) {
      downloadCsr();
    } else if (ServerLayout.DOWNLOAD_PROJECT_OUTPUT.equals(kind) && parts.length > 2
        && outputHandler != null) {
      outputHandler.download(Long.parseLong(parts[1]), parts[2]);
    } else {
      LocalStore.log("Download not available without a server: " + path);
    }
  }

  private static native void downloadCsr() /*-{
    if ($wnd.AIiOS) {
      $wnd.AIiOS.downloadCsr();
    }
  }-*/;
}
