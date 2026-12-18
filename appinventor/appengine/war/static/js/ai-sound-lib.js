/**
 * CapForge Studio sound library.
 *
 * Every sound is made by math (oscillators, noise, envelopes and filters), so
 * nothing is downloaded and every sound can be changed: pitch, length, volume
 * and a random variation. The game editor uses it in its Sounds tab, and the
 * example games use it to make their music and effects (misc/examples).
 *
 *   CapForgeSounds.categories                    [{id, icon, sounds: [id...]}]
 *   CapForgeSounds.render(id, opts)              Float32Array (mono, -1..1)
 *       opts: {pitch: semitones, length: x, volume: 0..1, seed: int, rate: Hz}
 *   CapForgeSounds.isMusic(id)                   true for the music loops
 *   CapForgeSounds.wav(samples, rate, bits)      Uint8Array with a .wav file
 */
(function(root, factory) {
  var lib = factory();
  if (typeof module === 'object' && module.exports) module.exports = lib;
  else root.CapForgeSounds = lib;
})(typeof self !== 'undefined' ? self : this, function() {
  'use strict';

  var TAU = Math.PI * 2;

  function rng(seed) {
    var s = (seed >>> 0) || 1;
    return function() {
      s ^= s << 13; s >>>= 0;
      s ^= s >>> 17;
      s ^= s << 5; s >>>= 0;
      return s / 4294967296;
    };
  }

  function midi(n) { return 440 * Math.pow(2, (n - 69) / 12); }

  // ---------------------------------------------------------------- building blocks

  function Track(rate, seconds) {
    this.rate = rate;
    this.data = new Float32Array(Math.max(1, Math.ceil(rate * seconds)));
  }

  function wave(type, ph, duty, rand) {
    var x = ph - Math.floor(ph);
    switch (type) {
      case 'square': return x < (duty || 0.5) ? 1 : -1;
      case 'saw': return 2 * x - 1;
      case 'triangle': return 1 - 4 * Math.abs(x - 0.5);
      case 'noise': return rand() * 2 - 1;
      default: return Math.sin(TAU * x);
    }
  }

  function env(t, dur, a, d, s, r) {
    if (t < a) return a > 0 ? t / a : 1;
    if (t < a + d) return 1 - (1 - s) * ((t - a) / d);
    var rel = dur - r;
    if (t < rel) return s;
    if (t < dur) return s * (1 - (t - rel) / r);
    return 0;
  }

  /**
   * Adds a tone to the track.
   * o: {at, dur, wave, f0, f1 (end frequency), curve ('exp'|'lin'), vol, a, d, s, r,
   *     duty, vib (Hz), vibDepth (semitones), lp (0..1 low pass), seed, arp: [semitone steps], arpRate}
   */
  Track.prototype.tone = function(o) {
    var rate = this.rate, data = this.data;
    var start = Math.floor((o.at || 0) * rate);
    var n = Math.floor(o.dur * rate);
    var a = o.a === undefined ? 0.005 : o.a, d = o.d === undefined ? 0.05 : o.d;
    var s = o.s === undefined ? 0.7 : o.s, r = o.r === undefined ? 0.05 : o.r;
    var vol = o.vol === undefined ? 0.5 : o.vol;
    var f0 = o.f0, f1 = o.f1 === undefined ? o.f0 : o.f1;
    var rand = rng(o.seed || 7);
    var ph = 0, lp = 0, prev = 0;
    var k = o.lp === undefined ? 1 : o.lp;
    for (var i = 0; i < n; i++) {
      var idx = start + i;
      if (idx >= data.length) break;
      if (idx < 0) continue;
      var t = i / rate, u = n > 1 ? i / (n - 1) : 0;
      var f = o.curve === 'lin' ? f0 + (f1 - f0) * u : f0 * Math.pow(f1 / f0, u);
      if (o.arp) f *= Math.pow(2, o.arp[Math.floor(t * (o.arpRate || 16)) % o.arp.length] / 12);
      if (o.vib) f *= Math.pow(2, (o.vibDepth || 0.3) * Math.sin(TAU * o.vib * t) / 12);
      ph += f / rate;
      var v = wave(o.wave || 'sine', ph, o.duty, rand);
      if (o.wave === 'noise' && o.hold) {   // noise that changes at the frequency (8 bit style)
        if (Math.floor(ph) !== Math.floor(ph - f / rate)) prev = v;
        v = prev;
      }
      lp += k * (v - lp);
      data[idx] += lp * vol * env(t, o.dur, a, d, s, r);
    }
    return this;
  };

  /** A plucked string (Karplus-Strong). */
  Track.prototype.pluck = function(at, freq, dur, vol, damp, seed) {
    var rate = this.rate, data = this.data;
    var p = Math.max(2, Math.round(rate / freq));
    var buf = new Float32Array(p);
    var rand = rng(seed || 3);
    for (var i = 0; i < p; i++) buf[i] = rand() * 2 - 1;
    var start = Math.floor(at * rate), n = Math.floor(dur * rate), j = 0;
    damp = damp === undefined ? 0.996 : damp;
    for (i = 0; i < n; i++) {
      var idx = start + i;
      if (idx >= data.length) break;
      var nx = (j + 1) % p;
      var v = buf[j];
      buf[j] = (buf[j] + buf[nx]) * 0.5 * damp;
      j = nx;
      var fade = i > n - rate * 0.02 ? (n - i) / (rate * 0.02) : 1;
      data[idx] += v * vol * fade;
    }
    return this;
  };

  /** A bell or metal sound: a few sine partials that fade out. */
  Track.prototype.bell = function(at, freq, dur, vol) {
    var parts = [[1, 1], [2.76, 0.5], [5.4, 0.25], [8.9, 0.12]];
    for (var i = 0; i < parts.length; i++) {
      this.tone({at: at, dur: dur / (1 + i * 0.6), wave: 'sine', f0: freq * parts[i][0],
        vol: vol * parts[i][1], a: 0.002, d: dur / (1 + i), s: 0, r: 0.01});
    }
    return this;
  };

  // Drums for the music and the percussion sounds.
  Track.prototype.kick = function(at, vol) {
    return this.tone({at: at, dur: 0.28, wave: 'sine', f0: 150, f1: 40, vol: vol, a: 0.001, d: 0.25, s: 0, r: 0.02});
  };
  Track.prototype.snare = function(at, vol, seed) {
    this.tone({at: at, dur: 0.2, wave: 'noise', f0: 1, vol: vol * 0.8, a: 0.001, d: 0.18, s: 0, r: 0.02, lp: 0.6, seed: seed});
    return this.tone({at: at, dur: 0.1, wave: 'triangle', f0: 220, f1: 160, vol: vol * 0.5, a: 0.001, d: 0.09, s: 0, r: 0.01});
  };
  Track.prototype.hat = function(at, vol, seed, open) {
    var d = open ? 0.25 : 0.05;
    return this.tone({at: at, dur: d, wave: 'noise', f0: 1, vol: vol * 0.45, a: 0.001, d: d, s: 0, r: 0.005, lp: 1, seed: seed});
  };

  /** Shapes the whole track: soft limit, fades, volume. */
  Track.prototype.finish = function(vol, fadeIn, fadeOut) {
    var data = this.data, rate = this.rate, peak = 0, i;
    for (i = 0; i < data.length; i++) peak = Math.max(peak, Math.abs(data[i]));
    var g = peak > 0 ? 0.92 / peak : 1;
    var fi = Math.floor((fadeIn || 0) * rate), fo = Math.floor((fadeOut === undefined ? 0.01 : fadeOut) * rate);
    for (i = 0; i < data.length; i++) {
      var v = Math.tanh(data[i] * g * 1.2) / Math.tanh(1.2);
      if (i < fi) v *= i / fi;
      if (fo && i > data.length - fo) v *= (data.length - i) / fo;
      data[i] = v * vol;
    }
    return data;
  };

  // ---------------------------------------------------------------- music

  var SCALES = {
    major: [0, 2, 4, 5, 7, 9, 11], minor: [0, 2, 3, 5, 7, 8, 10],
    penta: [0, 2, 4, 7, 9], dorian: [0, 2, 3, 5, 7, 9, 10]
  };

  /**
   * A short loop that repeats without a gap. The melody comes from the seed,
   * so every variation is another tune in the same style.
   */
  function song(tr, style, f, rand) {
    var bpm = style.bpm, beat = 60 / bpm, bars = style.bars, steps = 8;
    var scale = SCALES[style.scale];
    var root = 57 + Math.round(12 * Math.log(f) / Math.log(2));
    var chords = style.chords;
    function note(deg, oct) {
      var o = Math.floor(deg / scale.length);
      var d = ((deg % scale.length) + scale.length) % scale.length;
      return root + scale[d] + 12 * (o + (oct || 0));
    }
    var mel = [], last = 4;
    for (var b = 0; b < bars; b++) {
      for (var s = 0; s < steps; s++) {
        var rest = rand() < style.rests && s % 2 === 1;
        var move = Math.floor(rand() * 5) - 2;
        if (s === 0) last = chords[b % chords.length] + (rand() < 0.5 ? 2 : 4);
        else last = Math.max(0, Math.min(scale.length * 2, last + move));
        mel.push(rest ? null : last);
      }
    }
    for (b = 0; b < bars; b++) {
      var t0 = b * 4 * beat, ch = chords[b % chords.length];
      // Bass
      for (var q = 0; q < 4; q++) {
        var bn = note(ch, -2) + (style.walk && q === 3 ? 7 : 0);
        tr.tone({at: t0 + q * beat, dur: beat * 0.9, wave: style.bass, f0: midi(bn), vol: 0.32,
          a: 0.005, d: 0.1, s: 0.6, r: 0.05, lp: 0.35, duty: 0.25});
      }
      // Chord or arpeggio
      var tri = [note(ch), note(ch + 2), note(ch + 4)];
      if (style.arp) {
        for (var a = 0; a < 8; a++) {
          tr.tone({at: t0 + a * beat / 2, dur: beat / 2 * 0.9, wave: style.pad, f0: midi(tri[a % 3]), vol: 0.13,
            a: 0.005, d: 0.08, s: 0.4, r: 0.05, duty: 0.125, lp: 0.5});
        }
      } else {
        for (var c = 0; c < 3; c++) {
          tr.tone({at: t0, dur: beat * 4, wave: style.pad, f0: midi(tri[c]), vol: 0.08,
            a: 0.3, d: 0.4, s: 0.7, r: 0.4, lp: 0.12, vib: 4, vibDepth: 0.08});
        }
      }
      // Melody
      for (s = 0; s < steps; s++) {
        var m = mel[b * steps + s];
        if (m === null) continue;
        var len = 1;
        while (s + len < steps && mel[b * steps + s + len] === null && len < 3) len++;
        tr.tone({at: t0 + s * beat / 2, dur: beat / 2 * len * 0.95, wave: style.lead, f0: midi(note(m, 1)),
          vol: 0.2, a: 0.01, d: 0.1, s: 0.6, r: 0.06, duty: 0.5, vib: 5, vibDepth: 0.15, lp: style.leadLp || 0.6});
      }
      // Drums
      if (style.drums) {
        for (q = 0; q < 8; q++) {
          var at = t0 + q * beat / 2;
          if (q % 4 === 0 || (style.drums > 1 && q === 6)) tr.kick(at, 0.5);
          if (q % 4 === 2) tr.snare(at, 0.35, 11 + q);
          tr.hat(at, q % 2 ? 0.25 : 0.4, 23 + q);
        }
      }
    }
  }

  var STYLES = {
    musicAdventure: {bpm: 128, bars: 8, scale: 'major', chords: [0, 3, 4, 0, 5, 3, 4, 4], bass: 'triangle',
      pad: 'square', lead: 'square', arp: true, drums: 1, rests: 0.25},
    musicCalm: {bpm: 84, bars: 8, scale: 'penta', chords: [0, 3, 1, 4, 0, 3, 1, 4], bass: 'sine',
      pad: 'triangle', lead: 'sine', arp: false, drums: 0, rests: 0.45, leadLp: 0.3},
    musicChip: {bpm: 150, bars: 8, scale: 'minor', chords: [0, 5, 3, 4, 0, 5, 3, 6], bass: 'square',
      pad: 'square', lead: 'square', arp: true, drums: 2, rests: 0.15},
    musicRace: {bpm: 160, bars: 8, scale: 'dorian', chords: [0, 0, 3, 4, 0, 0, 5, 4], bass: 'saw',
      pad: 'saw', lead: 'saw', arp: true, drums: 2, rests: 0.1, walk: true, leadLp: 0.35},
    musicMystery: {bpm: 96, bars: 8, scale: 'minor', chords: [0, 5, 0, 4, 0, 5, 2, 4], bass: 'triangle',
      pad: 'saw', lead: 'triangle', arp: false, drums: 1, rests: 0.4, leadLp: 0.4},
    musicHappy: {bpm: 116, bars: 8, scale: 'major', chords: [0, 4, 5, 3, 0, 4, 3, 4], bass: 'square',
      pad: 'triangle', lead: 'triangle', arp: true, drums: 1, rests: 0.3}
  };

  // ---------------------------------------------------------------- the sounds
  // Each maker gets (track, f = pitch factor, L = length factor, rand) and the
  // length in seconds of its track is given in LEN.

  var LEN = {
    jump: 0.3, coin: 0.4, powerUp: 0.7, laser: 0.3, explosion: 1.2, hit: 0.25, shoot: 0.25,
    bounce: 0.3, pickup: 0.25, lose: 1.2, win: 1.4, blip: 0.12, alarm: 1.2, teleport: 0.8,
    splash: 0.7, click: 0.06, select: 0.15, back: 0.15, error: 0.4, success: 0.5, notify: 0.6,
    wind: 4, rain: 4, ocean: 6, birds: 3, thunder: 3, fire: 4,
    kick: 0.35, snare: 0.25, hihat: 0.08, clap: 0.25, tom: 0.4, cymbal: 1.2,
    piano: 1.2, bell: 2, pluck: 1.2, bass: 0.8, organ: 1, flute: 1,
    musicAdventure: 15, musicCalm: 22.9, musicChip: 12.8, musicRace: 12, musicMystery: 20, musicHappy: 16.6
  };

  var MAKERS = {
    jump: function(tr, f) { tr.tone({dur: 0.28, wave: 'square', f0: 260 * f, f1: 720 * f, duty: 0.25, vol: 0.5, s: 0.6, r: 0.08}); },
    coin: function(tr, f) {
      tr.tone({dur: 0.08, wave: 'square', f0: 988 * f, vol: 0.4, s: 0.8});
      tr.tone({at: 0.08, dur: 0.3, wave: 'square', f0: 1319 * f, vol: 0.4, s: 0.6, r: 0.2});
    },
    powerUp: function(tr, f) {
      tr.tone({dur: 0.65, wave: 'square', f0: 330 * f, f1: 990 * f, arp: [0, 4, 7, 12], arpRate: 24, duty: 0.25, vol: 0.4, s: 0.8, r: 0.15});
    },
    laser: function(tr, f) { tr.tone({dur: 0.28, wave: 'saw', f0: 1400 * f, f1: 180 * f, vol: 0.45, s: 0.5, r: 0.1, lp: 0.5}); },
    explosion: function(tr, f, L, rand) {
      tr.tone({dur: 1.15, wave: 'noise', f0: 600 * f, f1: 60 * f, hold: true, vol: 0.8, a: 0.002, d: 0.3, s: 0.4, r: 0.8, lp: 0.25, seed: 1 + rand() * 1e6});
      tr.tone({dur: 0.5, wave: 'sine', f0: 90 * f, f1: 30 * f, vol: 0.6, a: 0.002, d: 0.45, s: 0, r: 0.05});
    },
    hit: function(tr, f, L, rand) {
      tr.tone({dur: 0.22, wave: 'noise', f0: 1, vol: 0.5, a: 0.001, d: 0.2, s: 0, r: 0.02, lp: 0.4, seed: 1 + rand() * 1e6});
      tr.tone({dur: 0.15, wave: 'square', f0: 220 * f, f1: 90 * f, vol: 0.35, s: 0.3, duty: 0.5});
    },
    shoot: function(tr, f, L, rand) {
      tr.tone({dur: 0.22, wave: 'noise', f0: 3000 * f, f1: 300 * f, hold: true, vol: 0.5, a: 0.001, d: 0.2, s: 0, r: 0.02, seed: 1 + rand() * 1e6});
    },
    bounce: function(tr, f) { tr.tone({dur: 0.28, wave: 'triangle', f0: 180 * f, f1: 520 * f, curve: 'lin', vol: 0.6, s: 0.5, r: 0.1}); },
    pickup: function(tr, f) { tr.tone({dur: 0.22, wave: 'sine', f0: 660 * f, arp: [0, 7, 12], arpRate: 18, vol: 0.5, s: 0.7}); },
    lose: function(tr, f) {
      var n = [392, 370, 349, 294];
      for (var i = 0; i < 4; i++) tr.tone({at: i * 0.25, dur: i === 3 ? 0.5 : 0.24, wave: 'square', f0: n[i] * f, f1: i === 3 ? n[i] * f * 0.8 : n[i] * f, duty: 0.5, vol: 0.35, s: 0.7, vib: i === 3 ? 6 : 0, lp: 0.5});
    },
    win: function(tr, f) {
      var n = [523, 659, 784, 1047, 784, 1047];
      var t = [0, 0.12, 0.24, 0.36, 0.6, 0.72];
      for (var i = 0; i < n.length; i++) tr.tone({at: t[i], dur: i === 5 ? 0.6 : 0.13, wave: 'square', f0: n[i] * f, duty: 0.25, vol: 0.35, s: 0.7, r: i === 5 ? 0.3 : 0.03});
    },
    blip: function(tr, f) { tr.tone({dur: 0.1, wave: 'square', f0: 880 * f, duty: 0.25, vol: 0.4, s: 0.6, r: 0.03}); },
    alarm: function(tr, f) { for (var i = 0; i < 4; i++) tr.tone({at: i * 0.3, dur: 0.28, wave: 'saw', f0: 600 * f, f1: 900 * f, curve: 'lin', vol: 0.35, lp: 0.4}); },
    teleport: function(tr, f) { tr.tone({dur: 0.78, wave: 'sine', f0: 200 * f, f1: 1600 * f, vib: 18, vibDepth: 2, vol: 0.45, a: 0.05, s: 0.7, r: 0.3}); },
    splash: function(tr, f, L, rand) {
      tr.tone({dur: 0.65, wave: 'noise', f0: 1, vol: 0.6, a: 0.005, d: 0.2, s: 0.4, r: 0.4, lp: 0.15 * f, seed: 1 + rand() * 1e6});
      for (var i = 0; i < 5; i++) tr.tone({at: 0.1 + rand() * 0.4, dur: 0.06, wave: 'sine', f0: (600 + rand() * 900) * f, f1: (1200 + rand() * 900) * f, vol: 0.15, s: 0.4});
    },
    click: function(tr, f) { tr.tone({dur: 0.05, wave: 'square', f0: 1800 * f, f1: 900 * f, vol: 0.3, a: 0.001, d: 0.04, s: 0, r: 0.005}); },
    select: function(tr, f) {
      tr.tone({dur: 0.06, wave: 'triangle', f0: 660 * f, vol: 0.4, s: 0.7});
      tr.tone({at: 0.06, dur: 0.08, wave: 'triangle', f0: 990 * f, vol: 0.4, s: 0.7});
    },
    back: function(tr, f) {
      tr.tone({dur: 0.06, wave: 'triangle', f0: 990 * f, vol: 0.4, s: 0.7});
      tr.tone({at: 0.06, dur: 0.08, wave: 'triangle', f0: 660 * f, vol: 0.4, s: 0.7});
    },
    error: function(tr, f) {
      tr.tone({dur: 0.15, wave: 'square', f0: 196 * f, vol: 0.35, lp: 0.4});
      tr.tone({at: 0.18, dur: 0.2, wave: 'square', f0: 165 * f, vol: 0.35, lp: 0.4});
    },
    success: function(tr, f) {
      tr.tone({dur: 0.12, wave: 'sine', f0: 784 * f, vol: 0.4, s: 0.7});
      tr.tone({at: 0.12, dur: 0.35, wave: 'sine', f0: 1175 * f, vol: 0.4, s: 0.6, r: 0.25});
    },
    notify: function(tr, f) { tr.bell(0, 880 * f, 0.55, 0.4); tr.bell(0.15, 1320 * f, 0.45, 0.3); },
    wind: function(tr, f, L, rand) {
      var d = LEN.wind * L;
      tr.tone({dur: d, wave: 'noise', f0: 1, vol: 0.5, a: 0.8, d: 0.1, s: 1, r: 0.8, lp: 0.03 * f, seed: 1 + rand() * 1e6});
      var data = tr.data, rate = tr.rate, ph = rand() * 6;
      for (var i = 0; i < data.length; i++) data[i] *= 0.6 + 0.4 * Math.sin(ph + TAU * 0.25 * i / rate) * Math.sin(TAU * 0.11 * i / rate + 1);
    },
    rain: function(tr, f, L, rand) {
      var d = LEN.rain * L;
      tr.tone({dur: d, wave: 'noise', f0: 1, vol: 0.35, a: 0.4, d: 0.1, s: 1, r: 0.4, lp: 0.5, seed: 1 + rand() * 1e6});
      for (var i = 0; i < d * 30; i++) tr.tone({at: rand() * d, dur: 0.02, wave: 'sine', f0: (1500 + rand() * 2500) * f, f1: 600 * f, vol: 0.06 + rand() * 0.06, a: 0.001, s: 0.3, r: 0.01});
    },
    ocean: function(tr, f, L, rand) {
      var d = LEN.ocean * L;
      tr.tone({dur: d, wave: 'noise', f0: 1, vol: 0.6, a: 0.5, d: 0.1, s: 1, r: 0.5, lp: 0.08 * f, seed: 1 + rand() * 1e6});
      var data = tr.data, rate = tr.rate;
      for (var i = 0; i < data.length; i++) { var w = 0.5 + 0.5 * Math.sin(TAU * i / rate / 3 - 1.5); data[i] *= 0.15 + w * w; }
    },
    birds: function(tr, f, L, rand) {
      var d = LEN.birds * L;
      for (var i = 0; i < d * 3; i++) {
        var at = rand() * (d - 0.3), base = (2000 + rand() * 1500) * f;
        for (var j = 0; j < 2 + Math.floor(rand() * 3); j++) tr.tone({at: at + j * 0.09, dur: 0.07, wave: 'sine', f0: base, f1: base * (1.2 + rand() * 0.4), vol: 0.25, a: 0.005, s: 0.6, r: 0.02});
      }
    },
    thunder: function(tr, f, L, rand) {
      tr.tone({dur: LEN.thunder * L, wave: 'noise', f0: 1, vol: 0.9, a: 0.01, d: 0.4, s: 0.5, r: 2, lp: 0.05 * f, seed: 1 + rand() * 1e6});
      tr.tone({dur: 0.15, wave: 'noise', f0: 1, vol: 0.5, a: 0.001, d: 0.14, s: 0, r: 0.01, lp: 0.7, seed: 5 + rand() * 1e6});
    },
    fire: function(tr, f, L, rand) {
      var d = LEN.fire * L;
      tr.tone({dur: d, wave: 'noise', f0: 1, vol: 0.3, a: 0.3, d: 0.1, s: 1, r: 0.3, lp: 0.06 * f, seed: 1 + rand() * 1e6});
      for (var i = 0; i < d * 25; i++) tr.tone({at: rand() * d, dur: 0.012, wave: 'noise', f0: 1, vol: 0.2 + rand() * 0.3, a: 0.001, d: 0.01, s: 0, r: 0.001, lp: 0.8, seed: i + 9});
    },
    kick: function(tr) { tr.kick(0, 0.9); },
    snare: function(tr, f, L, rand) { tr.snare(0, 0.9, 1 + rand() * 1e6); },
    hihat: function(tr, f, L, rand) { tr.hat(0, 1.2, 1 + rand() * 1e6); },
    clap: function(tr, f, L, rand) {
      for (var i = 0; i < 3; i++) tr.tone({at: i * 0.012, dur: i === 2 ? 0.2 : 0.012, wave: 'noise', f0: 1, vol: 0.7, a: 0.001, d: i === 2 ? 0.18 : 0.01, s: 0, r: 0.005, lp: 0.45 * f, seed: 1 + rand() * 1e6});
    },
    tom: function(tr, f) { tr.tone({dur: 0.38, wave: 'sine', f0: 220 * f, f1: 110 * f, vol: 0.8, a: 0.001, d: 0.35, s: 0, r: 0.03}); },
    cymbal: function(tr, f, L, rand) { tr.tone({dur: LEN.cymbal * L, wave: 'noise', f0: 1, vol: 0.5, a: 0.001, d: 1, s: 0, r: 0.1, lp: 0.95, seed: 1 + rand() * 1e6}); },
    piano: function(tr, f) {
      var fr = 261.63 * f;
      tr.tone({dur: 1.15, wave: 'triangle', f0: fr, vol: 0.5, a: 0.003, d: 1.1, s: 0, r: 0.05, lp: 0.5});
      tr.tone({dur: 0.9, wave: 'sine', f0: fr * 2, vol: 0.2, a: 0.003, d: 0.8, s: 0, r: 0.05});
    },
    bell: function(tr, f) { tr.bell(0, 523 * f, 1.95, 0.5); },
    pluck: function(tr, f, L, rand) { tr.pluck(0, 196 * f, 1.15, 0.8, 0.996, 1 + rand() * 1e6); },
    bass: function(tr, f) { tr.tone({dur: 0.75, wave: 'saw', f0: 65.4 * f, vol: 0.6, a: 0.005, d: 0.3, s: 0.5, r: 0.1, lp: 0.08}); },
    organ: function(tr, f) {
      [1, 2, 3, 4].forEach(function(h, i) { tr.tone({dur: 0.95, wave: 'sine', f0: 261.63 * f * h, vol: 0.3 / (i + 1), a: 0.02, d: 0.05, s: 1, r: 0.1}); });
    },
    flute: function(tr, f, L, rand) {
      tr.tone({dur: 0.95, wave: 'sine', f0: 523 * f, vol: 0.45, a: 0.08, d: 0.1, s: 0.8, r: 0.15, vib: 5, vibDepth: 0.2});
      tr.tone({dur: 0.95, wave: 'noise', f0: 1, vol: 0.05, a: 0.08, d: 0.1, s: 0.8, r: 0.15, lp: 0.2, seed: 1 + rand() * 1e6});
    }
  };
  Object.keys(STYLES).forEach(function(id) {
    MAKERS[id] = function(tr, f, L, rand) { song(tr, STYLES[id], f, rand); };
  });

  var CATEGORIES = [
    {id: 'effects', icon: 'bolt', sounds: ['jump', 'coin', 'powerUp', 'laser', 'explosion', 'hit', 'shoot', 'bounce', 'pickup', 'lose', 'win', 'blip', 'alarm', 'teleport', 'splash']},
    {id: 'music', icon: 'music_note', sounds: ['musicAdventure', 'musicCalm', 'musicChip', 'musicRace', 'musicMystery', 'musicHappy']},
    {id: 'ui', icon: 'touch_app', sounds: ['click', 'select', 'back', 'error', 'success', 'notify']},
    {id: 'nature', icon: 'forest', sounds: ['wind', 'rain', 'ocean', 'birds', 'thunder', 'fire']},
    {id: 'drums', icon: 'graphic_eq', sounds: ['kick', 'snare', 'hihat', 'clap', 'tom', 'cymbal']},
    {id: 'instruments', icon: 'piano', sounds: ['piano', 'bell', 'pluck', 'bass', 'organ', 'flute']}
  ];

  function isMusic(id) { return !!STYLES[id]; }
  function isLoop(id) { return isMusic(id) || /^(wind|rain|ocean|fire)$/.test(id); }

  function render(id, opts) {
    opts = opts || {};
    var make = MAKERS[id];
    if (!make) throw new Error('Unknown sound: ' + id);
    var rate = opts.rate || 22050;
    var f = Math.pow(2, (+opts.pitch || 0) / 12);
    var L = Math.max(0.25, Math.min(4, +opts.length || 1));
    var music = isMusic(id);
    // Music keeps its notes and changes speed with the length; effects stretch.
    var seconds = music ? LEN[id] : LEN[id] * L;
    if (music) {
      var st = STYLES[id];
      seconds = st.bars * 4 * 60 / st.bpm;
    }
    var tr = new Track(rate, seconds + (music ? 0 : 0.02));
    var rand = rng((opts.seed || 1) * 7919 + 1);
    if (!music && L !== 1) {
      // Render at the normal length, then resample to stretch.
      var base = new Track(rate, LEN[id] + 0.02);
      make(base, f, 1, rand);
      var src = base.data, dst = tr.data, k = src.length / dst.length;
      for (var i = 0; i < dst.length; i++) {
        var x = i * k, i0 = Math.floor(x), fr = x - i0;
        dst[i] = (src[i0] || 0) * (1 - fr) + (src[i0 + 1] || 0) * fr;
      }
      if (/^(wind|rain|ocean|birds|thunder|fire|cymbal)$/.test(id)) {
        tr = new Track(rate, seconds + 0.02);
        make(tr, f, L, rng((opts.seed || 1) * 7919 + 1));
      }
    } else {
      make(tr, f, L, rand);
    }
    if (music && L !== 1) {
      // Faster or slower music: resample the whole loop.
      var out = new Track(rate, seconds * L), sd = tr.data, od = out.data, kk = sd.length / od.length;
      for (var j = 0; j < od.length; j++) {
        var xx = j * kk, j0 = Math.floor(xx), ff = xx - j0;
        od[j] = (sd[j0] || 0) * (1 - ff) + (sd[(j0 + 1) % sd.length] || 0) * ff;
      }
      tr = out;
    }
    var vol = opts.volume === undefined ? 0.9 : Math.max(0, Math.min(1, +opts.volume));
    return tr.finish(vol, 0, isLoop(id) ? 0.004 : 0.01);
  }

  function wav(samples, rate, bits) {
    rate = rate || 22050;
    bits = bits === 16 ? 16 : 8;
    var bytes = bits / 8, n = samples.length;
    var buf = new Uint8Array(44 + n * bytes);
    var dv = new DataView(buf.buffer);
    function str(o, s) { for (var i = 0; i < s.length; i++) buf[o + i] = s.charCodeAt(i); }
    str(0, 'RIFF'); dv.setUint32(4, 36 + n * bytes, true); str(8, 'WAVE');
    str(12, 'fmt '); dv.setUint32(16, 16, true); dv.setUint16(20, 1, true); dv.setUint16(22, 1, true);
    dv.setUint32(24, rate, true); dv.setUint32(28, rate * bytes, true); dv.setUint16(32, bytes, true);
    dv.setUint16(34, bits, true); str(36, 'data'); dv.setUint32(40, n * bytes, true);
    for (var i = 0; i < n; i++) {
      var v = Math.max(-1, Math.min(1, samples[i]));
      if (bits === 8) buf[44 + i] = Math.round(v * 127 + 128);
      else dv.setInt16(44 + i * 2, Math.round(v * 32767), true);
    }
    return buf;
  }

  return {categories: CATEGORIES, render: render, wav: wav, isMusic: isMusic, isLoop: isLoop,
    ids: Object.keys(MAKERS)};
});
