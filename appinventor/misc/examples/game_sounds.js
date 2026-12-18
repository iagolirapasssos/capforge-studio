// Renders the example games' music and effects with the CapForge sound library.
// Usage: node game_sounds.js <assets dir>   (writes <assets dir>/<Game>/*.wav)
'use strict';
const fs = require('fs');
const path = require('path');
const S = require('../../appengine/war/static/js/ai-sound-lib.js');

const out = process.argv[2];
if (!out) { console.error('usage: node game_sounds.js <assets dir>'); process.exit(1); }

const BASE = {sfx_win: ['win', {}], sfx_lose: ['lose', {}], music_menu: ['musicChip', {volume: 0.5}]};
const GAMES = {
  BlockKingdom: {music_game: ['musicAdventure', {}], sfx_jump: ['jump', {}], sfx_coin: ['coin', {}],
                 sfx_hit: ['hit', {}], sfx_stomp: ['bounce', {}]},
  SkyTower: {music_game: ['musicMystery', {}], sfx_jump: ['jump', {pitch: 3}], sfx_coin: ['pickup', {}],
             sfx_hit: ['hit', {}]},
  TurboLanes: {music_game: ['musicRace', {}], sfx_slip: ['splash', {}], sfx_boost: ['powerUp', {}],
               sfx_crash: ['explosion', {}]},
  CastleCatapult: {music_game: ['musicCalm', {}], sfx_shoot: ['shoot', {}], sfx_pop: ['explosion', {length: 0.7}]},
  BuzzyFlight: {music_game: ['musicHappy', {}], sfx_flap: ['jump', {pitch: 5, length: 0.6}], sfx_coin: ['coin', {}]},
};

for (const [game, sounds] of Object.entries(GAMES)) {
  const dir = path.join(out, game);
  fs.mkdirSync(dir, {recursive: true});
  for (const [file, [id, opts]] of Object.entries(Object.assign({}, BASE, sounds))) {
    const music = S.isMusic(id);
    const rate = music ? 16000 : 22050;
    const samples = S.render(id, Object.assign({rate: rate, volume: 0.8, seed: 7}, opts));
    fs.writeFileSync(path.join(dir, file + '.wav'), Buffer.from(S.wav(samples, rate, music ? 8 : 16)));
  }
}
console.log('ok');
