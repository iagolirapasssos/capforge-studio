// -*- mode: java; c-basic-offset: 2; -*-
// Copyright 2024 MIT, All rights reserved
// Copyright 2026 the App Inventor CapForge edition contributors
// Released under the Apache License, Version 2.0
// http://www.apache.org/licenses/LICENSE-2.0

package com.google.appinventor.client.local;

import com.google.appinventor.client.Ode;
import com.google.appinventor.client.utils.Promise;
import com.google.appinventor.common.utils.StringUtils;
import com.google.appinventor.components.common.YaVersion;
import com.google.appinventor.shared.properties.json.JSONUtil;
import com.google.appinventor.shared.rpc.RpcResult;
import com.google.appinventor.shared.rpc.project.ChecksumedLoadFile;
import com.google.appinventor.shared.rpc.project.FileDescriptor;
import com.google.appinventor.shared.rpc.project.FileDescriptorWithContent;
import com.google.appinventor.shared.rpc.project.NewProjectParameters;
import com.google.appinventor.shared.rpc.project.ProjectNode;
import com.google.appinventor.shared.rpc.project.ProjectRootNode;
import com.google.appinventor.shared.rpc.project.ProjectServiceAsync;
import com.google.appinventor.shared.rpc.project.TextFile;
import com.google.appinventor.shared.rpc.project.UserProject;
import com.google.appinventor.shared.rpc.project.youngandroid.NewYoungAndroidProjectParameters;
import com.google.appinventor.shared.rpc.project.youngandroid.YoungAndroidAssetNode;
import com.google.appinventor.shared.rpc.project.youngandroid.YoungAndroidAssetsFolder;
import com.google.appinventor.shared.rpc.project.youngandroid.YoungAndroidBlocksNode;
import com.google.appinventor.shared.rpc.project.youngandroid.YoungAndroidComponentNode;
import com.google.appinventor.shared.rpc.project.youngandroid.YoungAndroidComponentsFolder;
import com.google.appinventor.shared.rpc.project.youngandroid.YoungAndroidFormNode;
import com.google.appinventor.shared.rpc.project.youngandroid.YoungAndroidPackageNode;
import com.google.appinventor.shared.rpc.project.youngandroid.YoungAndroidProjectNode;
import com.google.appinventor.shared.rpc.project.youngandroid.YoungAndroidSourceFolderNode;
import com.google.appinventor.shared.rpc.project.youngandroid.YoungAndroidSourceNode;
import com.google.appinventor.shared.rpc.project.youngandroid.YoungAndroidYailNode;
import com.google.appinventor.shared.storage.StorageUtil;
import com.google.gwt.core.client.JavaScriptObject;
import com.google.gwt.core.client.JsArrayString;
import com.google.gwt.core.client.Scheduler;
import com.google.gwt.user.client.rpc.AsyncCallback;
import java.util.ArrayList;
import java.util.HashMap;
import java.util.List;
import java.util.Map;

/**
 * Project service that keeps every project in the browser (IndexedDB, through
 * {@link LocalStore}) so App Inventor can run with no server.
 */
public class LocalProjectService implements ProjectServiceAsync {
  private static final String YOUNG_ANDROID = YoungAndroidProjectNode.YOUNG_ANDROID_PROJECT_TYPE;
  private static final String ASSETS = "assets";
  private static final String EXTERNAL_COMPS = "assets/external_comps";
  private static final String SRC = "src";

  /** The e-mail address of the local user, used to name packages. */
  public static final String LOCAL_USER_EMAIL = "local@appinventor";

  /** Optional hook that builds apps. Set by the CapForge integration. */
  public interface Builder {
    void build(long projectId, String target, boolean isAab, boolean forIos,
        AsyncCallback<RpcResult> callback);

    void getBuildResult(long projectId, String target, AsyncCallback<RpcResult> callback);
  }

  private static Builder builder = new CapForgeBuilder();

  public static void setBuilder(Builder b) {
    builder = b;
  }

  // ---------------------------------------------------------------------------
  // Helpers
  // ---------------------------------------------------------------------------

  private static <T> void later(final AsyncCallback<T> callback, final T value) {
    Scheduler.get().scheduleDeferred(() -> callback.onSuccess(value));
  }

  private static <T> void fail(final AsyncCallback<T> callback, final String message) {
    Scheduler.get().scheduleDeferred(() -> callback.onFailure(new RuntimeException(message)));
  }

  private static UserProject toUserProject(LocalStore.ProjectRecord r) {
    return new UserProject(r.getId(), r.getName(), r.getType(), r.getCreated(),
        r.getModified(), r.getBuilt());
  }

  String getProjectName(String projectId) {
    LocalStore.ProjectRecord r = LocalStore.getProject(Long.parseLong(projectId));
    return r == null ? null : r.getName();
  }

  private static String qualifiedFormName(String projectName) {
    return StringUtils.getQualifiedFormName(LOCAL_USER_EMAIL, projectName);
  }

  /** src/appinventor/ai_local/Name for a qualified form name. */
  private static String sourceDirectory(String qualifiedFormName) {
    String pkg = qualifiedFormName.substring(0, qualifiedFormName.lastIndexOf('.'));
    return packageNameToPath(pkg);
  }

  private static String packageNameToPath(String packageName) {
    return SRC + "/" + packageName.replace('.', '/');
  }

  private static boolean isFormOrBlocks(String fileId) {
    return fileId.endsWith(".scm") || fileId.endsWith(".bky");
  }

  /** Builds the project tree the editor expects, as the server's getRootNode does. */
  static ProjectRootNode buildRoot(long projectId) {
    LocalStore.ProjectRecord record = LocalStore.getProject(projectId);
    String name = record == null ? "Project" + projectId : record.getName();
    YoungAndroidProjectNode root = new YoungAndroidProjectNode(name, projectId);
    ProjectNode assetsNode = new YoungAndroidAssetsFolder(ASSETS);
    ProjectNode sourcesNode = new YoungAndroidSourceFolderNode(SRC);
    ProjectNode compsNode = new YoungAndroidComponentsFolder(EXTERNAL_COMPS);
    root.addChild(assetsNode);
    root.addChild(sourcesNode);
    root.addChild(compsNode);
    Map<String, ProjectNode> packages = new HashMap<>();
    for (String fileId : LocalStore.listFiles(projectId)) {
      if (fileId.startsWith(ASSETS + "/")) {
        if (fileId.startsWith(EXTERNAL_COMPS + "/")) {
          compsNode.addChild(new YoungAndroidComponentNode(StorageUtil.basename(fileId), fileId));
        } else {
          assetsNode.addChild(new YoungAndroidAssetNode(StorageUtil.basename(fileId), fileId));
        }
      } else if (fileId.startsWith(SRC + "/")) {
        YoungAndroidSourceNode node = null;
        if (fileId.endsWith(".scm")) {
          node = new YoungAndroidFormNode(fileId);
        } else if (fileId.endsWith(".bky")) {
          node = new YoungAndroidBlocksNode(fileId);
        } else if (fileId.endsWith(".yail")) {
          node = new YoungAndroidYailNode(fileId);
        }
        if (node != null) {
          String pkg = StorageUtil.getPackageName(node.getQualifiedName());
          ProjectNode pkgNode = packages.get(pkg);
          if (pkgNode == null) {
            pkgNode = new YoungAndroidPackageNode(pkg, packageNameToPath(pkg));
            packages.put(pkg, pkgNode);
            sourcesNode.addChild(pkgNode);
          }
          pkgNode.addChild(node);
        }
      }
    }
    return root;
  }

  private static String initialForm(String qualifiedName, String theme, String toolkit) {
    final int lastDotPos = qualifiedName.lastIndexOf('.');
    String packageName = qualifiedName.split("\\.")[2];
    String formName = qualifiedName.substring(lastDotPos + 1);
    StringBuilder sb = new StringBuilder("#|\n$JSON\n{\"authURL\":[],");
    sb.append("\"YaVersion\":\"").append(YaVersion.YOUNG_ANDROID_VERSION)
        .append("\",\"Source\":\"Form\",\"Properties\":{\"$Name\":\"").append(formName)
        .append("\",\"$Type\":\"Form\",\"$Version\":\"").append(YaVersion.FORM_COMPONENT_VERSION)
        .append("\",\"Uuid\":\"0\",\"Title\":\"").append(formName)
        .append("\",\"AppName\":\"").append(packageName).append("\"");
    if (theme != null) {
      sb.append(",\"Theme\":\"").append(theme).append("\"");
    }
    if (toolkit != null && !toolkit.isEmpty()) {
      sb.append(",\"BlocksToolkit\":").append(JSONUtil.toJson(toolkit));
    }
    sb.append("}}\n|#");
    return sb.toString();
  }

  /** Kept for callers of the earlier MIT implementation. */
  public static String getInitialFormPropertiesFileContents(String qualifiedName,
      NewYoungAndroidProjectParameters params) {
    return initialForm(qualifiedName, params.getThemeName(), params.getBlocksToolkit());
  }

  /**
   * Imports a project archive (.aia) under the given name. Mirrors the server's
   * FileImporterImpl.importProject.
   */
  public static void importArchive(final String projectName, JavaScriptObject zipBytes,
      final AsyncCallback<UserProject> callback) {
    LocalStore.await(LocalStore.unzip(zipBytes), new AsyncCallback<JavaScriptObject>() {
      @Override
      public void onSuccess(JavaScriptObject entries) {
        JsArrayString names = LocalStore.keys(entries);
        boolean hasProperties = false;
        for (int i = 0; i < names.length(); i++) {
          if (LocalProperties.FILE_NAME.equals(names.get(i))) {
            hasProperties = true;
          }
        }
        if (!hasProperties) {
          callback.onFailure(new RuntimeException("NOT_PROJECT_ARCHIVE"));
          return;
        }
        long id = LocalStore.nextProjectId();
        long now = System.currentTimeMillis();
        String qualified = qualifiedFormName(projectName);
        String srcDir = sourceDirectory(qualified);
        LocalStore.putProject(id, projectName, YOUNG_ANDROID, now, now, 0);
        for (int i = 0; i < names.length(); i++) {
          String name = names.get(i);
          JavaScriptObject data = LocalStore.get(entries, name);
          if (name.equals(LocalProperties.FILE_NAME)) {
            Map<String, String> props = LocalProperties.parse(LocalStore.bytesToText(data));
            props.put("name", projectName);
            props.put("main", qualified);
            props.put("assets", "../assets");
            props.put("source", "../src");
            props.put("build", "../build");
            LocalStore.putText(id, name, LocalProperties.serialize(props));
          } else if (name.equals("android.keystore") || name.startsWith("build")
              || name.equals("youngandroidproject/remix_history")) {
            continue;
          } else if (name.startsWith(SRC + "/")) {
            LocalStore.putBytes(id, srcDir + "/" + StorageUtil.basename(name), data);
          } else {
            LocalStore.putBytes(id, name, data);
          }
        }
        callback.onSuccess(toUserProject(LocalStore.getProject(id)));
      }

      @Override
      public void onFailure(Throwable caught) {
        callback.onFailure(caught);
      }
    });
  }

  // ---------------------------------------------------------------------------
  // ProjectServiceAsync
  // ---------------------------------------------------------------------------

  @Override
  public void newProject(String projectType, String projectName, NewProjectParameters params,
      AsyncCallback<UserProject> callback) {
    NewYoungAndroidProjectParameters yaParams = (NewYoungAndroidProjectParameters) params;
    String qualified = yaParams.getQualifiedFormName();
    long id = LocalStore.nextProjectId();
    long now = System.currentTimeMillis();
    LocalStore.putProject(id, projectName, YOUNG_ANDROID, now, now, 0);

    Map<String, String> props = LocalProperties.defaults(projectName, qualified);
    if (yaParams.getThemeName() != null && !yaParams.getThemeName().isEmpty()) {
      props.put("theme", yaParams.getThemeName());
    }
    if (yaParams.getBlocksToolkit() != null && !yaParams.getBlocksToolkit().isEmpty()) {
      props.put("subsetjson", yaParams.getBlocksToolkit());
    }
    LocalStore.putText(id, LocalProperties.FILE_NAME, LocalProperties.serialize(props));
    LocalStore.putText(id, YoungAndroidFormNode.getFormFileId(qualified),
        initialForm(qualified, yaParams.getThemeName(), yaParams.getBlocksToolkit()));
    LocalStore.putText(id, YoungAndroidBlocksNode.getBlocklyFileId(qualified), "");
    LocalStore.putText(id, YoungAndroidYailNode.getYailFileId(qualified), "");
    later(callback, toUserProject(LocalStore.getProject(id)));
  }

  @Override
  public void newProjectFromTemplate(String projectName, String pathToZip,
      AsyncCallback<UserProject> callback) {
    final AsyncCallback<UserProject> cb = callback;
    LocalStore.await(LocalStore.fetchBytes(pathToZip), new AsyncCallback<JavaScriptObject>() {
      @Override
      public void onSuccess(JavaScriptObject bytes) {
        importArchive(projectName, bytes, cb);
      }

      @Override
      public void onFailure(Throwable caught) {
        cb.onFailure(caught);
      }
    });
  }

  @Override
  public void newProjectFromExternalTemplate(String projectName, String zipData,
      AsyncCallback<UserProject> callback) {
    importArchive(projectName, LocalStore.base64ToBytes(zipData), callback);
  }

  @Override
  public void retrieveTemplateData(String pathToTemplates, AsyncCallback<String> callback) {
    later(callback, "[]");
  }

  @Override
  public void copyProject(long oldProjectId, String newName, AsyncCallback<UserProject> callback) {
    LocalStore.ProjectRecord old = LocalStore.getProject(oldProjectId);
    if (old == null) {
      fail(callback, "Project not found");
      return;
    }
    long id = LocalStore.nextProjectId();
    long now = System.currentTimeMillis();
    String qualified = qualifiedFormName(newName);
    String srcDir = sourceDirectory(qualified);
    LocalStore.putProject(id, newName, old.getType(), now, now, 0);
    for (String file : LocalStore.listFiles(oldProjectId)) {
      if (file.equals(LocalProperties.FILE_NAME)) {
        Map<String, String> props = LocalProperties.parse(LocalStore.getText(oldProjectId, file));
        props.put("name", newName);
        props.put("main", qualified);
        LocalStore.putText(id, file, LocalProperties.serialize(props));
      } else if (file.startsWith(SRC + "/")) {
        LocalStore.putBytes(id, srcDir + "/" + StorageUtil.basename(file),
            LocalStore.getBytes(oldProjectId, file));
      } else if (!file.startsWith("build/")) {
        LocalStore.putBytes(id, file, LocalStore.getBytes(oldProjectId, file));
      }
    }
    later(callback, toUserProject(LocalStore.getProject(id)));
  }

  @Override
  public void loginToGallery(AsyncCallback<RpcResult> callback) {
    later(callback, RpcResult.createFailingRpcResult("",
        "The gallery is not available in this version of App Inventor."));
  }

  @Override
  public void sendToGallery(long projectId, AsyncCallback<RpcResult> callback) {
    later(callback, RpcResult.createFailingRpcResult("",
        "The gallery is not available in this version of App Inventor."));
  }

  @Override
  public void loadFromGallery(String galleryId, AsyncCallback<UserProject> callback) {
    fail(callback, "The gallery is not available in this version of App Inventor.");
  }

  @Override
  public void deleteProject(long projectId, AsyncCallback<Void> callback) {
    LocalStore.removeProject(projectId);
    later(callback, null);
  }

  @Override
  public void getProjects(final AsyncCallback<long[]> callback) {
    LocalStore.await(LocalStore.ready(), new AsyncCallback<JavaScriptObject>() {
      @Override
      public void onSuccess(JavaScriptObject result) {
        List<LocalStore.ProjectRecord> records = LocalStore.listProjects();
        long[] ids = new long[records.size()];
        for (int i = 0; i < ids.length; i++) {
          ids[i] = records.get(i).getId();
        }
        callback.onSuccess(ids);
      }

      @Override
      public void onFailure(Throwable caught) {
        callback.onFailure(caught);
      }
    });
  }

  @Override
  public void getProjectInfos(final AsyncCallback<List<UserProject>> callback) {
    LocalStore.await(LocalStore.ready(), new AsyncCallback<JavaScriptObject>() {
      @Override
      public void onSuccess(JavaScriptObject result) {
        List<UserProject> projects = new ArrayList<>();
        for (LocalStore.ProjectRecord r : LocalStore.listProjects()) {
          projects.add(toUserProject(r));
        }
        callback.onSuccess(projects);
      }

      @Override
      public void onFailure(Throwable caught) {
        callback.onFailure(caught);
      }
    });
  }

  @Override
  public void getProject(long projectId, AsyncCallback<ProjectRootNode> callback) {
    if (LocalStore.getProject(projectId) == null) {
      fail(callback, "Project not found");
      return;
    }
    later(callback, buildRoot(projectId));
  }

  private static Map<String, String> readProperties(long projectId) {
    return LocalProperties.parse(LocalStore.getText(projectId, LocalProperties.FILE_NAME));
  }

  @Override
  public void loadProjectSettings(long projectId, AsyncCallback<String> callback) {
    if (!LocalStore.hasFile(projectId, LocalProperties.FILE_NAME)) {
      fail(callback, "File not found");
      return;
    }
    later(callback, LocalProperties.toSettingsJson(readProperties(projectId)));
  }

  @Override
  public void storeProjectSettings(String sessionId, long projectId, String settings,
      AsyncCallback<Void> callback) {
    try {
      Map<String, String> props = LocalProperties.applySettingsJson(readProperties(projectId),
          settings);
      LocalStore.putText(projectId, LocalProperties.FILE_NAME, LocalProperties.serialize(props));
      later(callback, null);
    } catch (RuntimeException e) {
      callback.onFailure(e);
    }
  }

  @Override
  public void deleteFile(String sessionId, long projectId, String fileId,
      AsyncCallback<Long> callback) {
    if (isFormOrBlocks(fileId)) {
      String qualified = YoungAndroidSourceNode.getQualifiedName(fileId);
      LocalStore.deleteFile(projectId, YoungAndroidFormNode.getFormFileId(qualified));
      LocalStore.deleteFile(projectId, YoungAndroidBlocksNode.getBlocklyFileId(qualified));
      LocalStore.deleteFile(projectId, YoungAndroidBlocksNode.getCodeblocksFileId(qualified));
      LocalStore.deleteFile(projectId, YoungAndroidYailNode.getYailFileId(qualified));
    } else {
      LocalStore.deleteFile(projectId, fileId);
    }
    later(callback, System.currentTimeMillis());
  }

  private static void deleteUnder(long projectId, String directory) {
    String prefix = directory.endsWith("/") ? directory : directory + "/";
    for (String file : LocalStore.listFiles(projectId)) {
      if (file.startsWith(prefix)) {
        LocalStore.deleteFile(projectId, file);
      }
    }
  }

  @Override
  public void deleteFiles(String sessionId, long projectId, String directory,
      AsyncCallback<Long> callback) {
    deleteUnder(projectId, directory);
    later(callback, System.currentTimeMillis());
  }

  @Override
  public void deleteFolder(String sessionId, long projectId, String directory,
      AsyncCallback<Void> callback) {
    deleteUnder(projectId, directory);
    later(callback, null);
  }

  @Override
  public void load(long projectId, String fileId, AsyncCallback<String> callback) {
    String text = LocalStore.getText(projectId, fileId);
    if (text == null) {
      fail(callback, "File not found: " + fileId);
    } else {
      later(callback, text);
    }
  }

  @Override
  public void loadDataFile(long projectId, String fileId,
      AsyncCallback<List<List<String>>> callback) {
    String text = LocalStore.getText(projectId, fileId);
    if (text == null) {
      fail(callback, "File not found: " + fileId);
      return;
    }
    later(callback, parseCsv(text, 10));
  }

  /** Reads up to maxRows rows of CSV, as the server's loadDataFile does. */
  static List<List<String>> parseCsv(String text, int maxRows) {
    List<List<String>> rows = new ArrayList<>();
    List<String> row = new ArrayList<>();
    StringBuilder cell = new StringBuilder();
    boolean quoted = false;
    for (int i = 0; i < text.length() && rows.size() < maxRows; i++) {
      char c = text.charAt(i);
      if (quoted) {
        if (c == '"' && i + 1 < text.length() && text.charAt(i + 1) == '"') {
          cell.append('"');
          i++;
        } else if (c == '"') {
          quoted = false;
        } else {
          cell.append(c);
        }
      } else if (c == '"') {
        quoted = true;
      } else if (c == ',') {
        row.add(cell.toString());
        cell.setLength(0);
      } else if (c == '\n' || c == '\r') {
        if (c == '\r' && i + 1 < text.length() && text.charAt(i + 1) == '\n') {
          i++;
        }
        row.add(cell.toString());
        cell.setLength(0);
        rows.add(row);
        row = new ArrayList<>();
      } else {
        cell.append(c);
      }
    }
    if ((cell.length() > 0 || !row.isEmpty()) && rows.size() < maxRows) {
      row.add(cell.toString());
      rows.add(row);
    }
    return rows;
  }

  @Override
  public void load2(long projectId, String fileId, final AsyncCallback<ChecksumedLoadFile> callback) {
    String text = LocalStore.getText(projectId, fileId);
    if (text == null) {
      fail(callback, "File not found: " + fileId);
      return;
    }
    ChecksumedLoadFile file = new ChecksumedLoadFile();
    try {
      file.setContent(text);
    } catch (Exception e) {
      callback.onFailure(e);
      return;
    }
    later(callback, file);
  }

  @Override
  public void recordCorruption(long projectId, String fileId, String message,
      AsyncCallback<Void> callback) {
    LocalStore.log("Corruption in " + projectId + "/" + fileId + ": " + message);
    later(callback, null);
  }

  @Override
  public void loadraw(long projectId, String fileId, AsyncCallback<byte[]> callback) {
    JavaScriptObject bytes = LocalStore.getBytes(projectId, fileId);
    if (bytes == null) {
      fail(callback, "File not found: " + fileId);
    } else {
      later(callback, LocalStore.toByteArray(bytes));
    }
  }

  @Override
  public void loadraw2(long projectId, String fileId, AsyncCallback<String> callback) {
    String base64 = LocalStore.getBase64(projectId, fileId);
    if (base64 == null) {
      fail(callback, "File not found: " + fileId);
    } else {
      later(callback, base64);
    }
  }

  @Override
  public void load(List<FileDescriptor> files,
      AsyncCallback<List<FileDescriptorWithContent>> callback) {
    List<FileDescriptorWithContent> result = new ArrayList<>();
    for (FileDescriptor fd : files) {
      String text = LocalStore.getText(fd.getProjectId(), fd.getFileId());
      result.add(new FileDescriptorWithContent(fd.getProjectId(), fd.getFileId(),
          text == null ? "" : text));
    }
    later(callback, result);
  }

  @Override
  public void save(String sessionId, long projectId, String fileId, String source,
      AsyncCallback<Long> callback) {
    save2(sessionId, projectId, fileId, false, source, callback);
  }

  @Override
  public void save2(String sessionId, long projectId, String fileId, boolean force, String source,
      AsyncCallback<Long> callback) {
    later(callback, LocalStore.putText(projectId, fileId, source));
  }

  @Override
  public void save(String sessionId, List<FileDescriptorWithContent> filesAndContent,
      AsyncCallback<Long> callback) {
    long modified = System.currentTimeMillis();
    for (FileDescriptorWithContent file : filesAndContent) {
      modified = LocalStore.putText(file.getProjectId(), file.getFileId(), file.getContent());
    }
    later(callback, modified);
  }

  @Override
  public void screenshot(String sessionId, long projectId, String fileId, String content,
      AsyncCallback<RpcResult> callback) {
    LocalStore.putBytes(projectId, fileId, LocalStore.base64ToBytes(content.replaceAll("\\s", "")));
    later(callback, RpcResult.createSuccessfulRpcResult("", ""));
  }

  @Override
  public void build(long projectId, String target, boolean secondBuildserver,
      boolean isAab, boolean foriOS, boolean forAppStore, AsyncCallback<RpcResult> callback) {
    if (builder == null) {
      later(callback, new RpcResult(1, "",
          "Building apps needs CapForge. Set up building in Build > CapForge settings."));
      return;
    }
    builder.build(projectId, target, isAab, foriOS, callback);
  }

  @Override
  public void getBuildResult(long projectId, String target, AsyncCallback<RpcResult> callback) {
    if (builder == null) {
      later(callback, new RpcResult(1, "", "No build is running."));
      return;
    }
    builder.getBuildResult(projectId, target, callback);
  }

  @Override
  public void addFile(long projectId, String fileId, AsyncCallback<Long> callback) {
    if (isFormOrBlocks(fileId)) {
      String qualified = YoungAndroidSourceNode.getQualifiedName(fileId);
      String form = YoungAndroidFormNode.getFormFileId(qualified);
      String blocks = YoungAndroidBlocksNode.getBlocklyFileId(qualified);
      String yail = YoungAndroidYailNode.getYailFileId(qualified);
      if (LocalStore.hasFile(projectId, form) || LocalStore.hasFile(projectId, blocks)
          || LocalStore.hasFile(projectId, yail)) {
        fail(callback, "One or more files to be added already exists.");
        return;
      }
      LocalStore.putText(projectId, form, initialForm(qualified, null, null));
      LocalStore.putText(projectId, blocks, "");
      later(callback, LocalStore.putText(projectId, yail, ""));
    } else {
      if (!LocalStore.hasFile(projectId, fileId)) {
        LocalStore.putText(projectId, fileId, "");
      }
      later(callback, LocalStore.modified(projectId, fileId));
    }
  }

  @Override
  public void importMedia(String sessionId, final long projectId, final String url,
      final boolean save, final AsyncCallback<TextFile> callback) {
    LocalStore.await(LocalStore.fetchBytes(url), new AsyncCallback<JavaScriptObject>() {
      @Override
      public void onSuccess(JavaScriptObject bytes) {
        String fileName = null;
        if (save) {
          String path = url.replaceAll("[?#].*$", "");
          String base = path.substring(path.lastIndexOf('/') + 1);
          if (base.isEmpty()) {
            callback.onFailure(new RuntimeException(
                "Cannot determine name when saving media resource."));
            return;
          }
          fileName = "assets/" + base;
          LocalStore.putBytes(projectId, fileName, bytes);
        }
        callback.onSuccess(new TextFile(fileName, bytesToBase64(bytes)));
      }

      @Override
      public void onFailure(Throwable caught) {
        callback.onFailure(caught);
      }
    });
  }

  private static native String bytesToBase64(JavaScriptObject b) /*-{
    var s = '';
    for (var i = 0; i < b.length; i += 0x8000) {
      s += String.fromCharCode.apply(null, b.subarray(i, i + 0x8000));
    }
    return $wnd.btoa(s);
  }-*/;

  @Override
  public void log(String message, AsyncCallback<Void> callback) {
    LocalStore.log(message);
    later(callback, null);
  }

  /** Exports a project as a base64 .aia, for code written for the earlier MIT version. */
  public Promise<String> exportProject(long projectId) {
    return exportBase64(LocalStore.exportProject(projectId, false));
  }

  private static native Promise<String> exportBase64(JavaScriptObject promise) /*-{
    return promise.then(function(b) {
      var s = '';
      for (var i = 0; i < b.length; i += 0x8000) {
        s += String.fromCharCode.apply(null, b.subarray(i, i + 0x8000));
      }
      return $wnd.btoa(s);
    });
  }-*/;

  /** Downloads a project as a .aia file. */
  public static void downloadProject(final long projectId, final boolean includeKeystore) {
    LocalStore.ProjectRecord r = LocalStore.getProject(projectId);
    final String name = r == null ? "Project" + projectId : r.getName();
    LocalStore.await(LocalStore.exportProject(projectId, includeKeystore),
        new AsyncCallback<JavaScriptObject>() {
          @Override
          public void onSuccess(JavaScriptObject bytes) {
            LocalStore.saveAs(bytes, name + ".aia");
          }

          @Override
          public void onFailure(Throwable caught) {
            LocalStore.log("Export failed: " + caught.getMessage());
          }
        });
  }

  /** Downloads several projects as one zip file. */
  public static void downloadProjects(List<Long> ids, final String fileName) {
    LocalStore.await(LocalStore.exportProjects(ids), new AsyncCallback<JavaScriptObject>() {
      @Override
      public void onSuccess(JavaScriptObject bytes) {
        LocalStore.saveAs(bytes, fileName);
      }

      @Override
      public void onFailure(Throwable caught) {
        LocalStore.log("Export failed: " + caught.getMessage());
      }
    });
  }

  /** The id of the project open in the editor, for build integrations. */
  public static long currentProjectId() {
    return Ode.getInstance().getCurrentYoungAndroidProjectId();
  }
}
