package com.google.android.gms.games.leaderboard;
public interface LeaderboardScore {
  long getRawScore();
  String getDisplayRank();
  String getDisplayScore();
}
