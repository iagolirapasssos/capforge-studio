package com.google.android.gms.games;
import android.content.Intent;
import com.google.android.gms.games.leaderboard.LeaderboardScore;
import com.google.android.gms.tasks.Task;
public interface LeaderboardsClient {
  void submitScore(String leaderboardId, long score);
  Task<Intent> getLeaderboardIntent(String leaderboardId);
  Task<Intent> getAllLeaderboardsIntent();
  Task<AnnotatedData<LeaderboardScore>> loadCurrentPlayerLeaderboardScore(String leaderboardId, int span, int leaderboardCollection);
}
