// Copyright 2026 the App Inventor CapForge edition contributors
// Released under the Apache License, Version 2.0
//
// Language of the browser-only editor's own dialogs (CapForge builds, iOS signing,
// extension editor). App Inventor puts the chosen language in ?locale=, such as
// pt_BR or zh_CN; without it the browser's language is used.

import { STRINGS } from './ai-strings.js';

export function localeCode() {
  const raw = new URLSearchParams(location.search).get('locale') || navigator.language || 'en';
  const code = raw.replace('-', '_');
  if (/^zh/i.test(code)) {
    return /TW|HK|Hant/i.test(code) ? 'zh_TW' : 'zh_CN';
  }
  return code.split('_')[0].toLowerCase();
}

/** The strings for the current language, with English for anything missing. */
export function strings() {
  return Object.assign({}, STRINGS.en, STRINGS[localeCode()] || {});
}

/** Replaces {name} in a string with values[name]. */
export function fmt(text, values) {
  return String(text).replace(/\{(\w+)\}/g, (m, k) => (values && k in values ? values[k] : m));
}
