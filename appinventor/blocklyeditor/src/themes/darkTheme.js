/**
 * @license
 * Copyright 2021 Google LLC
 * SPDX-License-Identifier: Apache-2.0
 */

/**
 * @fileoverview Dark theme.
 */

goog.provide('AI.Blockly.Themes.darkTheme');
/**
 * Dark theme.
 */
Blockly.Themes.darkTheme = Blockly.Theme.defineTheme('dark', {
  base: Blockly.Themes.Classic,
  fontStyle: {family: 'Inter, system-ui, -apple-system, "Segoe UI", Roboto, sans-serif', weight: '600', size: 11},
  startHats: true,
  componentStyles: {
    workspaceBackgroundColour: '#161a22',
    toolboxBackgroundColour: 'blackBackground',
    toolboxForegroundColour: '#fff',
    flyoutBackgroundColour: '#1d222c',
    flyoutForegroundColour: '#ccc',
    flyoutOpacity: 1,
    scrollbarColour: '#797979',
    insertionMarkerColour: '#fff',
    insertionMarkerOpacity: 0.3,
    scrollbarOpacity: 0.4,
    cursorColour: '#d0d0d0',
    blackBackground: '#333',
  },
});

/**
 * CapForge light theme: the classic layout with a softer workspace, the
 * CapForge font and hats on event blocks.
 */
Blockly.Themes.capforgeLight = Blockly.Theme.defineTheme('capforgeLight', {
  base: Blockly.Themes.Classic,
  fontStyle: {family: 'Inter, system-ui, -apple-system, "Segoe UI", Roboto, sans-serif', weight: '600', size: 11},
  startHats: true,
  componentStyles: {
    workspaceBackgroundColour: '#f7f8fb',
    flyoutBackgroundColour: '#eceff5',
    flyoutOpacity: 1,
    scrollbarColour: '#b8bfcc',
    scrollbarOpacity: 0.6,
    insertionMarkerColour: '#3b6cf6',
    insertionMarkerOpacity: 0.3
  }
});
