package com.google.android.gms.games;
import android.content.Intent;
import com.google.android.gms.tasks.Task;
public interface AchievementsClient {
  void unlock(String id);
  void increment(String id, int numSteps);
  void setSteps(String id, int numSteps);
  void reveal(String id);
  Task<Intent> getAchievementsIntent();
}
