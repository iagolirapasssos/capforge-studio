// -*- mode: swift; swift-mode:basic-offset: 2; -*-
// Copyright 2026 CapForge Studio
// Released under the Apache License, Version 2.0
// http://www.apache.org/licenses/LICENSE-2.0

import Foundation
import GameKit

/// On iPhone the PlayGames component uses Apple's Game Center: sign-in, achievements and
/// leaderboards, with the same blocks as Google Play Games on Android. Achievement and
/// leaderboard IDs are the ones from App Store Connect. Achievement steps count as percent.
@objc open class PlayGames: NonvisibleComponent, GKGameCenterControllerDelegate {
  fileprivate var _appId = ""
  fileprivate var _autoSignIn = true
  fileprivate var _signedIn = false
  fileprivate var _askedToSignIn = false

  public override init(_ container: ComponentContainer) {
    super.init(container)
    // Designer properties are set right after the component is made, so check the
    // sign-in once they are in place.
    DispatchQueue.main.async { [weak self] in
      guard let self = self, self._autoSignIn else {
        return
      }
      self.authenticate("Initialize", ask: false)
    }
  }

  // MARK: Properties

  /// The Google Play Games project ID. Game Center does not use it.
  @objc open var AppId: String {
    get {
      return _appId
    }
    set(id) {
      _appId = id
    }
  }

  @objc open var AutoSignIn: Bool {
    get {
      return _autoSignIn
    }
    set(on) {
      _autoSignIn = on
    }
  }

  @objc open var SignedIn: Bool {
    return _signedIn
  }

  @objc open var PlayerName: String {
    return _signedIn ? GKLocalPlayer.local.displayName : ""
  }

  @objc open var PlayerId: String {
    return _signedIn ? GKLocalPlayer.local.gamePlayerID : ""
  }

  // MARK: Sign-in

  fileprivate func authenticate(_ function: String, ask: Bool) {
    let player = GKLocalPlayer.local
    if player.isAuthenticated {
      _signedIn = true
      SignInResult(true)
      return
    }
    _askedToSignIn = ask
    player.authenticateHandler = { [weak self] viewController, error in
      guard let self = self else {
        return
      }
      if let viewController = viewController {
        // Game Center shows its own sign-in screen. Show it only when the app asked.
        if self._askedToSignIn {
          self._form?.present(viewController, animated: true, completion: nil)
        } else {
          self._signedIn = false
          self.SignInResult(false)
        }
        return
      }
      if let error = error {
        self._signedIn = false
        self.ErrorOccurred(function, error.localizedDescription)
        self.SignInResult(false)
        return
      }
      self._signedIn = GKLocalPlayer.local.isAuthenticated
      self.SignInResult(self._signedIn)
    }
  }

  @objc open func SignIn() {
    authenticate("SignIn", ask: true)
  }

  @objc open func CheckSignIn() {
    _signedIn = GKLocalPlayer.local.isAuthenticated
    SignInResult(_signedIn)
  }

  // MARK: Achievements

  fileprivate func report(_ function: String, _ id: String, percent: @escaping (Double) -> Double) {
    GKAchievement.loadAchievements { [weak self] achievements, error in
      guard let self = self else {
        return
      }
      if let error = error {
        self.ErrorOccurred(function, error.localizedDescription)
        return
      }
      let achievement = achievements?.first(where: { $0.identifier == id })
        ?? GKAchievement(identifier: id)
      achievement.percentComplete = max(0, min(100, percent(achievement.percentComplete)))
      achievement.showsCompletionBanner = true
      GKAchievement.report([achievement]) { error in
        if let error = error {
          self.ErrorOccurred(function, error.localizedDescription)
        }
      }
    }
  }

  @objc open func UnlockAchievement(_ achievementId: String) {
    report("UnlockAchievement", achievementId) { _ in 100 }
  }

  @objc open func IncrementAchievement(_ achievementId: String, _ steps: Int32) {
    report("IncrementAchievement", achievementId) { $0 + Double(steps) }
  }

  @objc open func SetAchievementSteps(_ achievementId: String, _ steps: Int32) {
    // Like Play Games, the progress never goes down.
    report("SetAchievementSteps", achievementId) { max($0, Double(steps)) }
  }

  @objc open func RevealAchievement(_ achievementId: String) {
    // Game Center shows a hidden achievement once it has any progress, so there is
    // nothing to do here.
  }

  // MARK: Leaderboards

  @objc open func SubmitScore(_ leaderboardId: String, _ score: Int64) {
    GKLeaderboard.submitScore(Int(score), context: 0, player: GKLocalPlayer.local,
                              leaderboardIDs: [leaderboardId]) { [weak self] error in
      if let error = error {
        self?.ErrorOccurred("SubmitScore", error.localizedDescription)
      }
    }
  }

  fileprivate func show(_ controller: GKGameCenterViewController) {
    controller.gameCenterDelegate = self
    _form?.present(controller, animated: true, completion: nil)
  }

  @objc open func ShowAchievements() {
    show(GKGameCenterViewController(state: .achievements))
  }

  @objc open func ShowLeaderboard(_ leaderboardId: String) {
    show(GKGameCenterViewController(leaderboardID: leaderboardId, playerScope: .global,
                                    timeScope: .allTime))
  }

  @objc open func ShowAllLeaderboards() {
    show(GKGameCenterViewController(state: .leaderboards))
  }

  public func gameCenterViewControllerDidFinish(_ gameCenterViewController: GKGameCenterViewController) {
    gameCenterViewController.dismiss(animated: true, completion: nil)
  }

  @objc open func GetMyScore(_ leaderboardId: String, _ timeSpan: String) {
    let scope: GKLeaderboard.TimeScope
    switch timeSpan.lowercased() {
    case "daily":
      scope = .today
    case "weekly":
      scope = .week
    default:
      scope = .allTime
    }
    GKLeaderboard.loadLeaderboards(IDs: [leaderboardId]) { [weak self] boards, error in
      guard let self = self else {
        return
      }
      if let error = error {
        self.ErrorOccurred("GetMyScore", error.localizedDescription)
        return
      }
      guard let board = boards?.first else {
        self.ErrorOccurred("GetMyScore", "There is no leaderboard with the ID \(leaderboardId).")
        return
      }
      board.loadEntries(for: [GKLocalPlayer.local], timeScope: scope) { local, _, error in
        if let error = error {
          self.ErrorOccurred("GetMyScore", error.localizedDescription)
          return
        }
        if let entry = local {
          self.GotMyScore(leaderboardId, Int64(entry.score), String(entry.rank))
        } else {
          self.GotMyScore(leaderboardId, -1, "")
        }
      }
    }
  }

  // MARK: Events

  @objc open func SignInResult(_ signedIn: Bool) {
    DispatchQueue.main.async {
      EventDispatcher.dispatchEvent(of: self, called: "SignInResult",
                                    arguments: signedIn as AnyObject)
    }
  }

  @objc open func GotMyScore(_ leaderboardId: String, _ score: Int64, _ rank: String) {
    DispatchQueue.main.async {
      EventDispatcher.dispatchEvent(of: self, called: "GotMyScore",
                                    arguments: leaderboardId as NSString, score as AnyObject,
                                    rank as NSString)
    }
  }

  @objc open func ErrorOccurred(_ function: String, _ message: String) {
    DispatchQueue.main.async {
      EventDispatcher.dispatchEvent(of: self, called: "ErrorOccurred",
                                    arguments: function as NSString, message as NSString)
    }
  }
}
