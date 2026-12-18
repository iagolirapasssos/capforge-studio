// -*- mode: java; c-basic-offset: 2; -*-
// Copyright 2026 CapForge Studio
// Released under the Apache License, Version 2.0
// http://www.apache.org/licenses/LICENSE-2.0

package com.google.appinventor.components.runtime;

import android.app.Activity;
import android.graphics.Color;
import android.os.Build;
import android.view.View;
import android.view.ViewGroup;
import android.webkit.JavascriptInterface;
import android.webkit.WebChromeClient;
import android.webkit.WebSettings;
import android.webkit.WebView;
import android.webkit.WebViewClient;
import android.widget.FrameLayout;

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

import java.util.regex.Matcher;
import java.util.regex.Pattern;

/**
 * Plays YouTube videos inside the app with the official YouTube player.
 */
@DesignerComponent(version = YaVersion.YOUTUBEPLAYER_COMPONENT_VERSION,
    description = "Plays YouTube videos inside the app with the official YouTube player. "
        + "Set VideoId to a video id or a YouTube link.",
    category = ComponentCategory.MEDIA,
    iconName = "images/youTubePlayer.svg")
@SimpleObject
@UsesPermissions(permissionNames = "android.permission.INTERNET")
public class YouTubePlayer extends AndroidViewComponent {

  private static final String ORIGIN = "https://capforge.app";
  private static final Pattern ID = Pattern.compile(
      "(?:v=|youtu\\.be/|embed/|shorts/|live/)([A-Za-z0-9_-]{11})");

  private final Form form;
  private final WebView web;
  private String videoId = "";
  private boolean autoPlay = false;
  private boolean showControls = true;
  private boolean muted = false;
  private boolean loop = false;
  private boolean ready = false;
  private double currentTime = 0;
  private double duration = 0;
  private String state = "unstarted";
  private View fullscreenView;

  public YouTubePlayer(ComponentContainer container) {
    super(container);
    form = container.$form();
    web = new WebView(form);
    WebSettings s = web.getSettings();
    s.setJavaScriptEnabled(true);
    s.setDomStorageEnabled(true);
    if (Build.VERSION.SDK_INT >= 17) {
      s.setMediaPlaybackRequiresUserGesture(false);
    }
    web.setBackgroundColor(Color.BLACK);
    web.addJavascriptInterface(new Bridge(), "CapForgeYT");
    web.setWebViewClient(new WebViewClient());
    web.setWebChromeClient(new WebChromeClient() {
      @Override
      public void onShowCustomView(View view, CustomViewCallback callback) {
        ViewGroup decor = (ViewGroup) form.getWindow().getDecorView();
        fullscreenView = view;
        decor.addView(view, new FrameLayout.LayoutParams(
            ViewGroup.LayoutParams.MATCH_PARENT, ViewGroup.LayoutParams.MATCH_PARENT));
      }

      @Override
      public void onHideCustomView() {
        if (fullscreenView != null) {
          ((ViewGroup) form.getWindow().getDecorView()).removeView(fullscreenView);
          fullscreenView = null;
        }
      }
    });
    container.$add(this);
    Width(LENGTH_FILL_PARENT);
    Height(220);
    load();
  }

  @Override
  public View getView() {
    return web;
  }

  /** Returns the 11-character video id found in a link, or the text itself. */
  static String videoIdOf(String text) {
    String t = text == null ? "" : text.trim();
    Matcher m = ID.matcher(t);
    return m.find() ? m.group(1) : t;
  }

  private static String js(String s) {
    return "'" + s.replace("\\", "\\\\").replace("'", "\\'") + "'";
  }

  private void load() {
    ready = false;
    String html = "<!DOCTYPE html><html><head><meta name=\"viewport\" content=\""
        + "width=device-width,initial-scale=1\"><style>html,body{margin:0;height:100%;"
        + "background:#000;overflow:hidden}#p{position:absolute;top:0;left:0;right:0;bottom:0;width:100%;"
        + "height:100%}</style></head><body><div id=\"p\"></div><script>"
        + "var player,timer;function onYouTubeIframeAPIReady(){player=new YT.Player('p',{"
        + "width:'100%',height:'100%',videoId:" + js(videoId) + ",playerVars:{autoplay:"
        + (autoPlay ? 1 : 0) + ",controls:" + (showControls ? 1 : 0) + ",mute:"
        + (muted ? 1 : 0) + ",playsinline:1,rel:0,origin:" + js(ORIGIN)
        + (loop && !videoId.isEmpty() ? ",loop:1,playlist:" + js(videoId) : "")
        + "},events:{onReady:function(){CapForgeYT.ready(player.getDuration()||0);"
        + "timer=setInterval(function(){try{CapForgeYT.time(player.getCurrentTime()||0,"
        + "player.getDuration()||0)}catch(e){}},500)},onStateChange:function(e){"
        + "CapForgeYT.state(e.data)},onError:function(e){CapForgeYT.error(e.data)}}})}"
        + "</script><script src=\"https://www.youtube.com/iframe_api\"></script>"
        + "</body></html>";
    web.loadDataWithBaseURL(ORIGIN + "/", html, "text/html", "UTF-8", null);
  }

  private void run(String code) {
    String safe = "try{" + code + "}catch(e){}";
    if (Build.VERSION.SDK_INT >= 19) {
      web.evaluateJavascript(safe, null);
    } else {
      web.loadUrl("javascript:" + safe);
    }
  }

  private class Bridge {
    @JavascriptInterface
    public void ready(final double length) {
      form.runOnUiThread(new Runnable() {
        @Override
        public void run() {
          ready = true;
          duration = length;
          Ready();
        }
      });
    }

    @JavascriptInterface
    public void time(double now, double length) {
      currentTime = now;
      duration = length;
    }

    @JavascriptInterface
    public void state(final int code) {
      form.runOnUiThread(new Runnable() {
        @Override
        public void run() {
          String name;
          switch (code) {
            case 0: name = "ended"; break;
            case 1: name = "playing"; break;
            case 2: name = "paused"; break;
            case 3: name = "buffering"; break;
            case 5: name = "cued"; break;
            default: name = "unstarted"; break;
          }
          state = name;
          StateChanged(name);
          if (code == 0) {
            VideoEnded();
          }
        }
      });
    }

    @JavascriptInterface
    public void error(final int code) {
      form.runOnUiThread(new Runnable() {
        @Override
        public void run() {
          String message;
          switch (code) {
            case 2: message = "The video id is not valid."; break;
            case 5: message = "The video cannot play in this player."; break;
            case 100: message = "The video was not found or is private."; break;
            case 101:
            case 150: message = "The owner does not allow this video in other apps."; break;
            default: message = "The video could not play (error " + code + ")."; break;
          }
          ErrorOccurred(code, message);
        }
      });
    }
  }

  @DesignerProperty(editorType = PropertyTypeConstants.PROPERTY_TYPE_STRING, defaultValue = "")
  @SimpleProperty(description = "The video to show: its id (like dQw4w9WgXcQ) or a YouTube link.")
  public void VideoId(String id) {
    videoId = videoIdOf(id);
    load();
  }

  @SimpleProperty(category = PropertyCategory.BEHAVIOR)
  public String VideoId() {
    return videoId;
  }

  @DesignerProperty(editorType = PropertyTypeConstants.PROPERTY_TYPE_BOOLEAN,
      defaultValue = "False")
  @SimpleProperty(description = "Start playing as soon as the video loads. Some phones only "
      + "allow this when Muted is true.")
  public void AutoPlay(boolean value) {
    autoPlay = value;
    load();
  }

  @SimpleProperty(category = PropertyCategory.BEHAVIOR)
  public boolean AutoPlay() {
    return autoPlay;
  }

  @DesignerProperty(editorType = PropertyTypeConstants.PROPERTY_TYPE_BOOLEAN,
      defaultValue = "True")
  @SimpleProperty(description = "Show the player's buttons.")
  public void ShowControls(boolean value) {
    showControls = value;
    load();
  }

  @SimpleProperty(category = PropertyCategory.APPEARANCE)
  public boolean ShowControls() {
    return showControls;
  }

  @DesignerProperty(editorType = PropertyTypeConstants.PROPERTY_TYPE_BOOLEAN,
      defaultValue = "False")
  @SimpleProperty(description = "Play without sound.")
  public void Muted(boolean value) {
    muted = value;
    if (ready) {
      run(value ? "player.mute()" : "player.unMute()");
    } else {
      load();
    }
  }

  @SimpleProperty(category = PropertyCategory.BEHAVIOR)
  public boolean Muted() {
    return muted;
  }

  @DesignerProperty(editorType = PropertyTypeConstants.PROPERTY_TYPE_BOOLEAN,
      defaultValue = "False")
  @SimpleProperty(description = "Start the video again when it ends.")
  public void Loop(boolean value) {
    loop = value;
    load();
  }

  @SimpleProperty(category = PropertyCategory.BEHAVIOR)
  public boolean Loop() {
    return loop;
  }

  @SimpleProperty(category = PropertyCategory.BEHAVIOR,
      description = "Where the video is now, in seconds.")
  public double CurrentTime() {
    return currentTime;
  }

  @SimpleProperty(category = PropertyCategory.BEHAVIOR,
      description = "The length of the video, in seconds.")
  public double Duration() {
    return duration;
  }

  @SimpleProperty(category = PropertyCategory.BEHAVIOR,
      description = "unstarted, playing, paused, buffering, cued or ended.")
  public String State() {
    return state;
  }

  @SimpleFunction(description = "Plays the video.")
  public void Play() {
    run("player.playVideo()");
  }

  @SimpleFunction(description = "Pauses the video.")
  public void Pause() {
    run("player.pauseVideo()");
  }

  @SimpleFunction(description = "Stops the video.")
  public void Stop() {
    run("player.stopVideo()");
  }

  @SimpleFunction(description = "Jumps to the given second.")
  public void SeekTo(double seconds) {
    run("player.seekTo(" + Math.max(0, seconds) + ",true)");
  }

  @SimpleFunction(description = "Sets the volume, from 0 to 100.")
  public void SetVolume(int volume) {
    run("player.setVolume(" + Math.max(0, Math.min(100, volume)) + ")");
  }

  @SimpleFunction(description = "Loads another video, by id or link, and plays it.")
  public void LoadVideo(String idOrLink) {
    videoId = videoIdOf(idOrLink);
    if (ready) {
      run("player.loadVideoById(" + js(videoId) + ")");
    } else {
      load();
    }
  }

  @SimpleFunction(description = "Loads another video, by id or link, without playing it.")
  public void CueVideo(String idOrLink) {
    videoId = videoIdOf(idOrLink);
    if (ready) {
      run("player.cueVideoById(" + js(videoId) + ")");
    } else {
      load();
    }
  }

  @SimpleEvent(description = "The player is ready.")
  public void Ready() {
    EventDispatcher.dispatchEvent(this, "Ready");
  }

  @SimpleEvent(description = "The player changed state: unstarted, playing, paused, "
      + "buffering, cued or ended.")
  public void StateChanged(String state) {
    EventDispatcher.dispatchEvent(this, "StateChanged", state);
  }

  @SimpleEvent(description = "The video reached its end.")
  public void VideoEnded() {
    EventDispatcher.dispatchEvent(this, "VideoEnded");
  }

  @SimpleEvent(description = "The video could not play.")
  public void ErrorOccurred(int code, String message) {
    EventDispatcher.dispatchEvent(this, "ErrorOccurred", code, message);
  }
}
