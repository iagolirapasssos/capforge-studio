// -*- mode: java; c-basic-offset: 2; -*-
// Copyright © 2016 Massachusetts Institute of Technology. All rights reserved.

/**
 * @license
 * @fileoverview Visual blocks editor for MIT App Inventor
 * Color definitions for blocks
 *
 * @author mckinney@mit.edu (Andrew F. McKinney)
 * @author ewpatton@mit.edu (Evan W. Patton)
 */

'use strict';

Blockly.utils.colour.setHsvSaturation(0.7);
Blockly.CONTROL_CATEGORY_HUE = "#B18E35";  // [177, 143, 53]
Blockly.LOGIC_CATEGORY_HUE = "#77AB41";  // [119, 171, 65]
Blockly.MATH_CATEGORY_HUE = "#3F71B5";  // [63, 113, 181]
Blockly.TEXT_CATEGORY_HUE = "#B32D5E";  // [179, 45, 94]
Blockly.LIST_CATEGORY_HUE = "#49A6D4";  // [73, 166, 212]
Blockly.COLOR_CATEGORY_HUE = "#7D7D7D";  // [125, 125, 125]
Blockly.VARIABLE_CATEGORY_HUE = "#D05F2D";  // [208, 95, 45]
Blockly.PROCEDURE_CATEGORY_HUE = "#7C5385";  // [124, 83, 133]
Blockly.DICTIONARY_CATEGORY_HUE = "#2D1799"; // [45, 23, 153]
Blockly.MATRIX_CATEGORY_HUE = "#008B8B"; // [0, 139, 139]

/**
 * CapForge Studio block palettes, one for the light theme and one for the dark
 * theme. applyBlockPalette is called before a blocks workspace is created, so
 * the blocks built for it take the colors of the current theme.
 */
Blockly.CAPFORGE_PALETTES = {
  light: {
    CONTROL: "#C9861C", LOGIC: "#43A047", MATH: "#3D74DB", TEXT: "#D6336C",
    LIST: "#1F95CC", COLOR: "#667085", VARIABLE: "#E8622C", PROCEDURE: "#8A55D6",
    DICTIONARY: "#5A48D1", MATRIX: "#11978F", GET: "#27A174", SET: "#18784F"
  },
  dark: {
    CONTROL: "#B97F27", LOGIC: "#479A4C", MATH: "#4D7ACB", TEXT: "#C24876",
    LIST: "#338FBC", COLOR: "#6F7685", VARIABLE: "#CF6238", PROCEDURE: "#7E5BBE",
    DICTIONARY: "#5F52C0", MATRIX: "#1D8C87", GET: "#2F9670", SET: "#227354"
  }
};

Blockly.applyBlockPalette = function(dark) {
  var p = Blockly.CAPFORGE_PALETTES[dark ? 'dark' : 'light'];
  Blockly.CONTROL_CATEGORY_HUE = p.CONTROL;
  Blockly.LOGIC_CATEGORY_HUE = p.LOGIC;
  Blockly.MATH_CATEGORY_HUE = p.MATH;
  Blockly.TEXT_CATEGORY_HUE = p.TEXT;
  Blockly.LIST_CATEGORY_HUE = p.LIST;
  Blockly.COLOR_CATEGORY_HUE = p.COLOR;
  Blockly.VARIABLE_CATEGORY_HUE = p.VARIABLE;
  Blockly.PROCEDURE_CATEGORY_HUE = p.PROCEDURE;
  Blockly.DICTIONARY_CATEGORY_HUE = p.DICTIONARY;
  Blockly.MATRIX_CATEGORY_HUE = p.MATRIX;
  if (Blockly.ComponentBlock) {
    Blockly.ComponentBlock.COLOUR_EVENT = p.CONTROL;
    Blockly.ComponentBlock.COLOUR_METHOD = p.PROCEDURE;
    Blockly.ComponentBlock.COLOUR_GET = p.GET;
    Blockly.ComponentBlock.COLOUR_SET = p.SET;
    Blockly.ComponentBlock.COLOUR_COMPONENT = p.GET;
  }
};
Blockly.applyBlockPalette(false);
