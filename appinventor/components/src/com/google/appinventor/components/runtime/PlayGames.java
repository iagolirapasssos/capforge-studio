// -*- mode: java; c-basic-offset: 2; -*-
// Copyright 2026 CapForge Studio
// Released under the Apache License, Version 2.0
// http://www.apache.org/licenses/LICENSE-2.0

package com.google.appinventor.components.runtime;

import android.app.Activity;
import android.content.Intent;

import com.google.appinventor.components.annotations.DesignerComponent;
import com.google.appinventor.components.annotations.DesignerProperty;
import com.google.appinventor.components.annotations.PropertyCategory;
import com.google.appinventor.components.annotations.SimpleEvent;
import com.google.appinventor.components.annotations.SimpleFunction;
import com.google.appinventor.components.annotations.SimpleObject;
import com.google.appinventor.components.annotations.SimpleProperty;
import com.google.appinventor.components.annotations.UsesActivities;
import com.google.appinventor.components.annotations.UsesApplicationMetadata;
import com.google.appinventor.components.annotations.UsesContentProviders;
import com.google.appinventor.components.annotations.UsesLibraries;
import com.google.appinventor.components.annotations.UsesPermissions;
import com.google.appinventor.components.annotations.UsesQueries;
import com.google.appinventor.components.annotations.androidmanifest.ActivityElement;
import com.google.appinventor.components.annotations.androidmanifest.ProviderElement;
import com.google.appinventor.components.annotations.androidmanifest.MetaDataElement;
import com.google.appinventor.components.common.ComponentCategory;
import com.google.appinventor.components.common.PropertyTypeConstants;
import com.google.appinventor.components.common.YaVersion;
import com.google.appinventor.components.runtime.games.PlayGamesBridge;
import com.google.appinventor.components.runtime.util.OnInitializeListener;

/**
 * Google Play Games Services v2: sign-in, achievements and leaderboards.
 */
@DesignerComponent(version = YaVersion.PLAYGAMES_COMPONENT_VERSION,
    description = "<p>Connects a game to Google Play Games: the player signs in with their "
        + "Play Games profile, unlocks achievements and sends scores to leaderboards.</p>"
        + "<p>Set AppId to the project ID that the Play Console shows under Play Games Services "
        + "(a number). Achievement and leaderboard IDs come from the same page. Works in the "
        + "built app (APK or AAB) that you upload to the Play Console.</p>"
        + "<p>On iPhone the same blocks use Apple's Game Center, with the achievement and "
        + "leaderboard IDs from App Store Connect; achievement steps count as percent there.</p>",
    category = ComponentCategory.SOCIAL,
    nonVisible = true,
    androidMinSdk = 24,
    iconName = "images/playGames.svg")
@SimpleObject
@UsesLibraries(libraries = "games-sdk")
@UsesPermissions({"android.permission.INTERNET", "android.permission.ACCESS_NETWORK_STATE"})
@UsesApplicationMetadata(metaDataElements = {
    @MetaDataElement(name = "com.google.android.gms.games.APP_ID",
        value = "@string/capforge_play_games_app_id"),
    @MetaDataElement(name = "com.google.android.gms.version",
        value = "@integer/google_play_services_version"),
    @MetaDataElement(name = "com.google.android.gms.games.version",
        value = "@string/play_games_sdk_version")})
@UsesQueries(packageNames = {"com.google.android.gms", "com.android.vending"})
@UsesActivities(activities = {
    @ActivityElement(
        name = "com.google.android.gms.games.internal.v2.resolution.GamesResolutionActivity",
        exported = "false", theme = "@style/Theme.Games.Transparent"),
    @ActivityElement(
        name = "com.google.android.gms.games.internal.v2.appshortcuts.PlayGamesAppShortcutsActivity",
        exported = "true", theme = "@style/Theme.Games.Transparent"),
    @ActivityElement(name = "com.google.android.gms.common.api.GoogleApiActivity",
        exported = "false", theme = "@android:style/Theme.Translucent.NoTitleBar")})
@UsesContentProviders(providers = {
    @ProviderElement(name = "com.google.android.gms.games.provider.PlayGamesInitProvider",
        authorities = "%packageName%.playgamesinitprovider", exported = "false",
        initOrder = "99")})
public class PlayGames extends AndroidNonvisibleComponent
    implements OnInitializeListener, ActivityResultListener {

  private final Activity activity;
  private String appId = "";
  private boolean autoSignIn = true;
  private boolean signedIn;
  private String playerName = "";
  private String playerId = "";
  private int requestCode;

  public PlayGames(ComponentContainer container) {
    super(container.$form());
    activity = container.$context();
    form.registerForOnInitialize(this);
  }

  @Override
  public void onInitialize() {
    if (autoSignIn) {
      check("Initialize", false);
    }
  }

  private void error(final String function, final String message) {
    form.runOnUiThread(new Runnable() {
      @Override
      public void run() {
        ErrorOccurred(function, message);
      }
    });
  }

  /** Runs a call to the SDK, and reports it as an error when the SDK is missing or fails. */
  private boolean safely(String function, Runnable call) {
    try {
      call.run();
      return true;
    } catch (Throwable t) {
      String m = t instanceof NoClassDefFoundError
          ? "Google Play Games works only in the built app (APK or AAB)."
          : (t.getMessage() == null ? t.toString() : t.getMessage());
      error(function, m);
      return false;
    }
  }

  private void check(final String function, final boolean ask) {
    safely(function, new Runnable() {
      @Override
      public void run() {
        PlayGamesBridge.signIn(activity, ask, new PlayGamesBridge.Callback<Boolean>() {
          @Override
          public void done(Boolean ok, String err) {
            if (err != null) {
              signedIn = false;
              error(function, err);
              SignInResult(false);
              return;
            }
            signedIn = ok;
            if (!ok) {
              playerName = "";
              playerId = "";
              SignInResult(false);
              return;
            }
            loadPlayer();
          }
        });
      }
    });
  }

  private void loadPlayer() {
    safely("SignIn", new Runnable() {
      @Override
      public void run() {
        PlayGamesBridge.player(activity, new PlayGamesBridge.Callback<String[]>() {
          @Override
          public void done(String[] p, String err) {
            if (p != null) {
              playerName = p[0] == null ? "" : p[0];
              playerId = p[1] == null ? "" : p[1];
            }
            SignInResult(true);
          }
        });
      }
    });
  }

  // ---------------------------------------------------------------- Properties

  /**
   * The Play Games project ID of the game, a number from the Play Console. The build puts it
   * into the app.
   */
  @DesignerProperty(editorType = PropertyTypeConstants.PROPERTY_TYPE_STRING, defaultValue = "")
  @SimpleProperty(category = PropertyCategory.BEHAVIOR, userVisible = false,
      description = "The Play Games project ID from the Play Console (a number).")
  public void AppId(String id) {
    appId = id == null ? "" : id.trim();
  }

  @SimpleProperty(category = PropertyCategory.BEHAVIOR,
      description = "The Play Games project ID from the Play Console (a number).")
  public String AppId() {
    return appId;
  }

  @DesignerProperty(editorType = PropertyTypeConstants.PROPERTY_TYPE_BOOLEAN,
      defaultValue = "True")
  @SimpleProperty(userVisible = false)
  public void AutoSignIn(boolean on) {
    autoSignIn = on;
  }

  @SimpleProperty(category = PropertyCategory.BEHAVIOR,
      description = "When true, the app checks the player's Play Games sign-in as the screen "
          + "opens and fires SignInResult.")
  public boolean AutoSignIn() {
    return autoSignIn;
  }

  @SimpleProperty(category = PropertyCategory.BEHAVIOR,
      description = "True when the player is signed in to Play Games.")
  public boolean SignedIn() {
    return signedIn;
  }

  @SimpleProperty(category = PropertyCategory.BEHAVIOR,
      description = "The player's Play Games name, or empty text before sign-in.")
  public String PlayerName() {
    return playerName;
  }

  @SimpleProperty(category = PropertyCategory.BEHAVIOR,
      description = "The player's Play Games ID, or empty text before sign-in.")
  public String PlayerId() {
    return playerId;
  }

  // ---------------------------------------------------------------- Methods

  @SimpleFunction(description = "Asks the player to sign in to Play Games. Fires SignInResult.")
  public void SignIn() {
    check("SignIn", true);
  }

  @SimpleFunction(description = "Checks the player's sign-in again without asking. "
      + "Fires SignInResult.")
  public void CheckSignIn() {
    check("CheckSignIn", false);
  }

  @SimpleFunction(description = "Unlocks an achievement.")
  public void UnlockAchievement(final String achievementId) {
    safely("UnlockAchievement", new Runnable() {
      @Override
      public void run() {
        PlayGamesBridge.unlock(activity, achievementId);
      }
    });
  }

  @SimpleFunction(description = "Adds steps to an incremental achievement.")
  public void IncrementAchievement(final String achievementId, final int steps) {
    safely("IncrementAchievement", new Runnable() {
      @Override
      public void run() {
        PlayGamesBridge.increment(activity, achievementId, steps);
      }
    });
  }

  @SimpleFunction(description = "Sets the steps of an incremental achievement (it never goes "
      + "down).")
  public void SetAchievementSteps(final String achievementId, final int steps) {
    safely("SetAchievementSteps", new Runnable() {
      @Override
      public void run() {
        PlayGamesBridge.setSteps(activity, achievementId, steps);
      }
    });
  }

  @SimpleFunction(description = "Shows a hidden achievement to the player.")
  public void RevealAchievement(final String achievementId) {
    safely("RevealAchievement", new Runnable() {
      @Override
      public void run() {
        PlayGamesBridge.reveal(activity, achievementId);
      }
    });
  }

  @SimpleFunction(description = "Sends a score to a leaderboard. Play Games keeps the "
      + "player's best one.")
  public void SubmitScore(final String leaderboardId, final long score) {
    safely("SubmitScore", new Runnable() {
      @Override
      public void run() {
        PlayGamesBridge.submitScore(activity, leaderboardId, score);
      }
    });
  }

  @SimpleFunction(description = "Opens Google's screen with the game's achievements.")
  public void ShowAchievements() {
    show("ShowAchievements", 0, null);
  }

  @SimpleFunction(description = "Opens Google's screen with one leaderboard.")
  public void ShowLeaderboard(String leaderboardId) {
    show("ShowLeaderboard", 1, leaderboardId);
  }

  @SimpleFunction(description = "Opens Google's screen with all the game's leaderboards.")
  public void ShowAllLeaderboards() {
    show("ShowAllLeaderboards", 1, null);
  }

  private void show(final String function, final int what, final String leaderboardId) {
    if (requestCode == 0) {
      requestCode = form.registerForActivityResult(this);
    }
    safely(function, new Runnable() {
      @Override
      public void run() {
        PlayGamesBridge.show(activity, what, leaderboardId, requestCode,
            new PlayGamesBridge.Callback<Boolean>() {
              @Override
              public void done(Boolean ok, String err) {
                if (err != null) {
                  error(function, err);
                }
              }
            });
      }
    });
  }

  @SimpleFunction(description = "Gets the player's score and rank on a leaderboard. "
      + "timeSpan is AllTime, Weekly or Daily. Fires GotMyScore.")
  public void GetMyScore(final String leaderboardId, String timeSpan) {
    final int span = "Daily".equalsIgnoreCase(timeSpan) ? 0
        : "Weekly".equalsIgnoreCase(timeSpan) ? 1 : 2;
    safely("GetMyScore", new Runnable() {
      @Override
      public void run() {
        PlayGamesBridge.myScore(activity, leaderboardId, span,
            new PlayGamesBridge.Callback<Object[]>() {
              @Override
              public void done(Object[] r, String err) {
                if (err != null) {
                  error("GetMyScore", err);
                  return;
                }
                GotMyScore(leaderboardId, ((Long) r[0]).longValue(), (String) r[1]);
              }
            });
      }
    });
  }

  @Override
  public void resultReturned(int code, int resultCode, Intent data) {
    if (code == requestCode) {
      // The player can sign out from Google's screens.
      check("CheckSignIn", false);
    }
  }

  // ---------------------------------------------------------------- Events

  @SimpleEvent(description = "The sign-in finished. When signedIn is true, PlayerName and "
      + "PlayerId are ready.")
  public void SignInResult(boolean signedIn) {
    EventDispatcher.dispatchEvent(this, "SignInResult", signedIn);
  }

  @SimpleEvent(description = "The player's score and rank on a leaderboard. score is -1 when "
      + "the player has no score there yet.")
  public void GotMyScore(String leaderboardId, long score, String rank) {
    EventDispatcher.dispatchEvent(this, "GotMyScore", leaderboardId, score, rank);
  }

  @SimpleEvent(description = "Something went wrong. function names the block that failed.")
  public void ErrorOccurred(String function, String message) {
    EventDispatcher.dispatchEvent(this, "ErrorOccurred", function, message);
  }
}
