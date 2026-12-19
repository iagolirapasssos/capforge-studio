// -*- mode: java; c-basic-offset: 2; -*-
// Copyright 2026 CapForge Studio
// Released under the Apache License, Version 2.0
// http://www.apache.org/licenses/LICENSE-2.0

package com.google.appinventor.components.runtime.games;

import android.app.Activity;
import android.content.Intent;

import com.google.android.gms.games.AnnotatedData;
import com.google.android.gms.games.AuthenticationResult;
import com.google.android.gms.games.PlayGames;
import com.google.android.gms.games.PlayGamesSdk;
import com.google.android.gms.games.Player;
import com.google.android.gms.games.leaderboard.LeaderboardScore;
import com.google.android.gms.games.leaderboard.LeaderboardVariant;
import com.google.android.gms.tasks.OnFailureListener;
import com.google.android.gms.tasks.OnSuccessListener;

/**
 * The only class that talks to Google Play Games Services v2. The PlayGames component calls
 * it inside try/catch, so an app without the SDK reports an error event instead of closing.
 */
public final class PlayGamesBridge {
  /** Gets a result, or the error message when the call failed (then value is null). */
  public interface Callback<T> {
    void done(T value, String error);
  }

  private static boolean initialized;

  private PlayGamesBridge() {
  }

  public static void init(Activity activity) {
    if (!initialized) {
      PlayGamesSdk.initialize(activity.getApplicationContext());
      initialized = true;
    }
  }

  private static String message(Exception e) {
    return e == null ? "Unknown error" : (e.getMessage() == null ? e.toString() : e.getMessage());
  }

  /** Checks the automatic sign-in (signIn false) or asks the player to sign in (signIn true). */
  public static void signIn(Activity activity, boolean signIn, final Callback<Boolean> then) {
    init(activity);
    com.google.android.gms.tasks.Task<AuthenticationResult> task = signIn
        ? PlayGames.getGamesSignInClient(activity).signIn()
        : PlayGames.getGamesSignInClient(activity).isAuthenticated();
    task.addOnSuccessListener(new OnSuccessListener<AuthenticationResult>() {
      @Override
      public void onSuccess(AuthenticationResult result) {
        then.done(result != null && result.isAuthenticated(), null);
      }
    }).addOnFailureListener(new OnFailureListener() {
      @Override
      public void onFailure(Exception e) {
        then.done(null, message(e));
      }
    });
  }

  /** Gets the player's name and id, as {name, id}. */
  public static void player(Activity activity, final Callback<String[]> then) {
    PlayGames.getPlayersClient(activity).getCurrentPlayer()
        .addOnSuccessListener(new OnSuccessListener<Player>() {
          @Override
          public void onSuccess(Player p) {
            then.done(new String[] {p.getDisplayName(), p.getPlayerId()}, null);
          }
        }).addOnFailureListener(new OnFailureListener() {
          @Override
          public void onFailure(Exception e) {
            then.done(null, message(e));
          }
        });
  }

  public static void unlock(Activity activity, String id) {
    PlayGames.getAchievementsClient(activity).unlock(id);
  }

  public static void increment(Activity activity, String id, int steps) {
    PlayGames.getAchievementsClient(activity).increment(id, steps);
  }

  public static void setSteps(Activity activity, String id, int steps) {
    PlayGames.getAchievementsClient(activity).setSteps(id, steps);
  }

  public static void reveal(Activity activity, String id) {
    PlayGames.getAchievementsClient(activity).reveal(id);
  }

  public static void submitScore(Activity activity, String leaderboardId, long score) {
    PlayGames.getLeaderboardsClient(activity).submitScore(leaderboardId, score);
  }

  /** Opens Google's achievements screen (leaderboardId null), one leaderboard or all of them. */
  public static void show(final Activity activity, int what, String leaderboardId,
      final int requestCode, final Callback<Boolean> then) {
    com.google.android.gms.tasks.Task<Intent> task;
    if (what == 0) {
      task = PlayGames.getAchievementsClient(activity).getAchievementsIntent();
    } else if (leaderboardId == null || leaderboardId.isEmpty()) {
      task = PlayGames.getLeaderboardsClient(activity).getAllLeaderboardsIntent();
    } else {
      task = PlayGames.getLeaderboardsClient(activity).getLeaderboardIntent(leaderboardId);
    }
    task.addOnSuccessListener(new OnSuccessListener<Intent>() {
      @Override
      public void onSuccess(Intent intent) {
        activity.startActivityForResult(intent, requestCode);
        then.done(true, null);
      }
    }).addOnFailureListener(new OnFailureListener() {
      @Override
      public void onFailure(Exception e) {
        then.done(null, message(e));
      }
    });
  }

  /**
   * Gets the player's score on a leaderboard, as {raw score, rank text}, or null values when
   * the player has no score there yet. span: 0 daily, 1 weekly, 2 all time.
   */
  public static void myScore(Activity activity, String leaderboardId, int span,
      final Callback<Object[]> then) {
    int timeSpan = span == 0 ? LeaderboardVariant.TIME_SPAN_DAILY
        : span == 1 ? LeaderboardVariant.TIME_SPAN_WEEKLY : LeaderboardVariant.TIME_SPAN_ALL_TIME;
    PlayGames.getLeaderboardsClient(activity)
        .loadCurrentPlayerLeaderboardScore(leaderboardId, timeSpan,
            LeaderboardVariant.COLLECTION_PUBLIC)
        .addOnSuccessListener(new OnSuccessListener<AnnotatedData<LeaderboardScore>>() {
          @Override
          public void onSuccess(AnnotatedData<LeaderboardScore> data) {
            LeaderboardScore s = data == null ? null : data.get();
            if (s == null) {
              then.done(new Object[] {-1L, ""}, null);
            } else {
              then.done(new Object[] {s.getRawScore(), s.getDisplayRank()}, null);
            }
          }
        }).addOnFailureListener(new OnFailureListener() {
          @Override
          public void onFailure(Exception e) {
            then.done(null, message(e));
          }
        });
  }
}
