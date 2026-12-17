// Copyright 2026 the App Inventor CapForge edition contributors
// Released under the Apache License, Version 2.0
//
// An extension project as CapForge CLI makes it with `capforge create`:
//
//   capforge.yml               version, min_sdk, libraries, assets
//   src/AndroidManifest.xml    permissions, services, activities
//   src/proguard-rules.pro     rules for `capforge build --optimize`
//   src/<package>/<Class>.java the extension (or .kt)
//   ios/<Class>.swift          the iOS side
//   assets/icon.png            the icon, and other files the extension ships
//   deps/                      local .jar and .aar libraries
//   README.md, AGENTS.md, CLAUDE.md
//
// The Java (or Kotlin) and Swift files are kept in ext.java and ext.swift; every
// other file is in ext.files, keyed by its path: {text} or {b64} for binary files.

export const ICON_B64 = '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';

export function configYml(version, minSdk, kotlin) {
  return `# This is the version name of your extension. You should update it everytime you
# publish a new version of your extension.
version: '${version || '1.0.0'}'

# The minimum Android SDK level your extension supports. Minimum SDK defined in
# AndroidManifest.xml is ignored, you should always define it here.
min_sdk: ${minSdk || 21}
${kotlin ? `
# Kotlin compiler settings.
kotlin:
  compiler_version: '2.4.20'
` : ''}
# External libraries your extension depends on. These can be local JARs / AARs
# stored in the "deps" directory or coordinates of remote Maven artifacts in
# <groupId>:<artifactId>:<version> format. AARs ship with their resources
# (layouts, drawables, etc.), renamed into the extension unless placed as shared.
#dependencies:
#- example.jar                 # Local JAR or AAR file stored in "deps" directory
#- com.example:foo-bar:1.2.3   # Coordinate of some remote Maven artifact

# Dependencies are resolved from Maven Central and Google's Maven repository. If
# the library you want to use is not available in these repositories, you can
# add additional repositories by specifying their URLs here.
#repositories:
#- https://jitpack.io

# Assets that your extension needs. Every asset file must be stored in the assets
# directory as well as declared here. Assets can be of any type.
#assets:
#- data.json

# Homepage of your extension. This may be the announcement thread on community
# forums or a link to your GitHub repository.
#homepage: https://github.com/example/my-extension

# Path to the license file of your extension. This should be a path to a local
# file or link to something hosted online.
#license: LICENSE.txt

# Where a library from dependencies goes: private (the default, renamed into
# the extension), shared (shipped unchanged as an AAR), provided (compiled
# against, not shipped) or exclude (never resolved). Keys are
# <groupId>:<artifactId>, or file names in the "deps" directory.
#libraries:
#  com.example:foo-bar: provided
`;
}

export function manifestXml(pkg) {
  return `<?xml version="1.0" encoding="utf-8"?>
<manifest xmlns:android="http://schemas.android.com/apk/res/android" package="${pkg}">

    <application>
        <!-- You can use any manifest tag that goes inside the <application> tag -->
        <!-- <service android:name="com.example.MyService"> ... </service> -->
    </application>

    <!-- Other than <application> level tags, you can use <uses-permission>, <uses-feature> & <queries> tags -->
    <!-- <uses-permission android:name="android.permission.SEND_SMS"/> -->
    <!-- <queries> ... </queries> -->

</manifest>
`;
}

export const PROGUARD = `# Prevents extension classes (annotated with \`@Extension\`) from being removed, renamed or repackaged.
-keep @com.google.appinventor.components.annotations.Extension public class * {
  public *;
}

# Prevents helper classes from being removed, renamed or repackaged
-keepnames class * implements com.google.appinventor.components.common.OptionList {
  *;
}

# App Inventor ships an old androidx.annotation. Libraries built against newer
# versions reference annotations it lacks, which are only needed to compile.
-dontwarn androidx.annotation.**
`;

export function readmeMd(name) {
  return `# ${name}

An App Inventor 2 extension created with [CapForge CLI](https://github.com/iagolirapasssos/capforge-cli).

## Building

Run \`capforge build\` in this directory. The extension is written to the \`out\`
directory as an \`.aix\` file, ready to import into App Inventor.

Run \`capforge build --optimize\` to also optimize and obfuscate the extension's code.

## Releasing

GitHub Actions builds the extension when a push or pull request changes it. To publish
a release, push a tag named after the version in \`capforge.yml\`, like \`v1.0.0\`.
The workflow attaches the \`.aix\` file and its documentation to the release.
`;
}

export const AGENTS_MD = `# Agent instructions

This is an MIT App Inventor extension built with CapForge CLI.

Before changing the extension, read \`.claude/skills/capforge/SKILL.md\`.
It explains how blocks, dropdowns, events, dependencies and resources work,
and the limits App Inventor imposes.

## Workflow

1. Run \`capforge build\` after every change and fix every error it reports.
2. Read \`out/<package>.md\` to check that the blocks match what was asked.
3. Tell the user what to test in App Inventor: \`capforge build\` can't run the
   extension.

## Rules

- Blocks are public methods of the \`@Extension\` class, annotated with
  \`@SimpleFunction\`, \`@SimpleProperty\` or \`@SimpleEvent\`. Use primitive
  types.
- Extensions are non-visible. To show a view, add it to an arrangement passed
  to a block.
- Dropdown enums go in a directory named \`helpers\`.
- Fire events on the main thread, never while \`Screen.Initialize\` runs.
- Declare every library in \`capforge.yml\`.
- Don't edit \`.capforge/\` or \`out/\`: CapForge CLI generates them.

## Project notes

Add conventions specific to this project here.
`;

export function javaSource(pkg, cls, desc) {
  const d = String(desc || `Extension component for ${cls}. Built with CapForge CLI.`).replace(/\\/g, '\\\\').replace(/"/g, '\\"');
  return `package ${pkg};

import com.google.appinventor.components.annotations.Extension;
import com.google.appinventor.components.annotations.SimpleFunction;
import com.google.appinventor.components.runtime.util.YailList;
import com.google.appinventor.components.runtime.ComponentContainer;
import com.google.appinventor.components.runtime.errors.YailRuntimeError;
import com.google.appinventor.components.runtime.AndroidNonvisibleComponent;

@Extension(
        description = "${d}",
        icon = "icon.png"
)
public class ${cls} extends AndroidNonvisibleComponent {

    public ${cls}(ComponentContainer container) {
        super(container.$form());
    }

    @SimpleFunction(description = "Returns the sum of the given list of integers.")
    public int SumAll(YailList listOfInts) {
        int sum = 0;

        for (final Object o : listOfInts.toArray()) {
            try {
                sum += Integer.parseInt(o.toString());
            } catch (NumberFormatException e) {
                throw new YailRuntimeError(e.toString(), "NumberFormatException");
            }
        }

        return sum;
    }
}
`;
}

export function swiftSource(cls) {
  return `import Foundation

/// iOS side of ${cls}. Keep the class name and every block name the same as in
/// the Android code.
@objc public class ${cls}: NonvisibleComponent {

  @objc public override init(_ container: ComponentContainer) {
    super.init(container)
  }

  /// Returns the sum of all integers from the given list.
  @objc public func SumAll(_ listOfInts: YailList) -> Int32 {
    var sum: Int32 = 0
    for item in listOfInts {
      if let number = item as? NSNumber {
        sum += number.int32Value
      }
    }
    return sum
  }
}
`;
}

/** The files of a new project besides the Java and Swift code. */
export function projectFiles(pkg, cls, opts = {}) {
  return {
    'capforge.yml': { text: configYml(opts.version, opts.minSdk, opts.kotlin) },
    'src/AndroidManifest.xml': { text: manifestXml(pkg) },
    'src/proguard-rules.pro': { text: PROGUARD },
    'assets/icon.png': { b64: ICON_B64 },
    'deps/.placeholder': { text: 'This directory stores your extension\'s local dependencies.\n' },
    'README.md': { text: readmeMd(cls) },
    'AGENTS.md': { text: AGENTS_MD },
    'CLAUDE.md': { text: '@AGENTS.md\n' },
  };
}

/** Where the main source goes in the project. */
export function javaPath(ext) {
  const kt = ext.language === 'kotlin' ? 'kt' : 'java';
  return `src/${(ext.package || 'com.example').split('.').join('/')}/${ext.className || 'Extension'}.${kt}`;
}
export function swiftPath(ext) { return `ios/${ext.className || 'Extension'}.swift`; }

const TEXT_EXT = /\.(java|kt|swift|ya?ml|xml|pro|txt|md|json|properties|gradle|html|css|js|csv|svg)$/i;
export function isText(path) {
  const name = path.split('/').pop();
  return TEXT_EXT.test(name) || name.startsWith('.') || !/\./.test(name);
}

export function b64ToBytes(b64) {
  const bin = atob(b64);
  const out = new Uint8Array(bin.length);
  for (let i = 0; i < bin.length; i++) out[i] = bin.charCodeAt(i);
  return out;
}
export function bytesToB64(bytes) {
  let bin = '';
  for (let i = 0; i < bytes.length; i += 0x8000) bin += String.fromCharCode.apply(null, bytes.subarray(i, i + 0x8000));
  return btoa(bin);
}

/** A top-level value of capforge.yml, such as version or min_sdk. */
export function ymlValue(yml, key) {
  const m = String(yml || '').match(new RegExp('^' + key + ':\\s*[\'"]?([^\'"#\\n]*)', 'm'));
  return m ? m[1].trim() : '';
}

/** The items of a top-level list of capforge.yml, such as dependencies or assets. */
export function ymlList(yml, key) {
  const lines = String(yml || '').split('\n');
  const start = lines.findIndex((l) => new RegExp('^' + key + ':\\s*(#.*)?$').test(l));
  if (start < 0) return [];
  const out = [];
  for (let i = start + 1; i < lines.length; i++) {
    const l = lines[i];
    if (/^\s*(#.*)?$/.test(l)) continue;
    const m = l.match(/^\s*-\s*['"]?([^'"#]+?)['"]?\s*(#.*)?$/);
    if (!m) break;
    out.push(m[1].trim());
  }
  return out;
}

/** Adds an item to a top-level list of capforge.yml, creating the list if needed. */
export function ymlAdd(yml, key, item) {
  if (ymlList(yml, key).includes(item)) return yml;
  const lines = String(yml || '').split('\n');
  let start = lines.findIndex((l) => new RegExp('^' + key + ':\\s*(#.*)?$').test(l));
  if (start < 0) {
    const commented = lines.findIndex((l) => new RegExp('^#' + key + ':').test(l));
    if (commented >= 0) { lines[commented] = key + ':'; start = commented; }
    else { lines.push('', key + ':'); start = lines.length - 1; }
  }
  let i = start + 1;
  while (i < lines.length && /^\s*-\s*\S/.test(lines[i])) i++;
  lines.splice(i, 0, '- ' + item);
  return lines.join('\n');
}

/** Removes an item from a top-level list of capforge.yml. */
export function ymlRemove(yml, key, item) {
  const lines = String(yml || '').split('\n');
  const start = lines.findIndex((l) => new RegExp('^' + key + ':\\s*(#.*)?$').test(l));
  if (start < 0) return yml;
  for (let i = start + 1; i < lines.length && /^\s*(-|#|$)/.test(lines[i]); i++) {
    const m = lines[i].match(/^\s*-\s*['"]?([^'"#]+?)['"]?\s*(#.*)?$/);
    if (m && m[1].trim() === item) { lines.splice(i, 1); break; }
  }
  return lines.join('\n');
}

/** The icon the @Extension annotation names, or ''. */
export function extensionIcon(java) {
  const m = String(java || '').match(/@Extension\s*\(([\s\S]*?)\)\s*(public|class|@)/);
  if (!m) return '';
  const i = m[1].match(/\bicon\s*=\s*"([^"]*)"/);
  return i ? i[1] : '';
}

/** Sets icon = "..." in the @Extension annotation. */
export function setExtensionIcon(java, icon) {
  const src = String(java || '');
  const m = src.match(/@Extension\s*\(([\s\S]*?)\)(\s*(public|class|@))/);
  if (!m) return src;
  let args = m[1];
  if (/\bicon\s*=\s*"[^"]*"/.test(args)) args = args.replace(/\bicon\s*=\s*"[^"]*"/, `icon = "${icon}"`);
  else args = args.replace(/\s*$/, '') + (args.trim() ? ',\n        ' : '') + `icon = "${icon}"\n`;
  return src.replace(m[0], `@Extension(${args})${m[2]}`);
}

/**
 * Reads a project zip (made by capforge create, Rush or this editor).
 * @returns {{package, className, language, java, swift, files}}
 */
export async function readProjectZip(data, JSZip) {
  const zip = await JSZip.loadAsync(data);
  const entries = Object.values(zip.files).filter((f) => !f.dir);
  // A zip of the folder has everything under one top folder.
  const tops = new Set(entries.map((f) => f.name.split('/')[0]));
  const strip = tops.size === 1 && entries.every((f) => f.name.includes('/')) ? [...tops][0] + '/' : '';
  const files = {};
  for (const f of entries) {
    let path = f.name.slice(strip.length);
    if (!path || /(^|\/)(\.git|\.rush|\.capforge|out|build|\.idea|\.gradle)\//.test(path) || /(^|\/)\.DS_Store$/.test(path)) continue;
    if (/\.(iml)$/.test(path)) continue;
    if (path === 'rush.yml' || path === 'rush.yaml') path = 'capforge.yml';
    files[path] = isText(path) ? { text: await f.async('string') } : { b64: bytesToB64(await f.async('uint8array')) };
  }
  if (!files['capforge.yml']) throw new Error('capforge.yml (or rush.yml) not found in the zip');
  const main = Object.keys(files).filter((p) => /^src\/.+\.(java|kt)$/.test(p))
    .find((p) => /@Extension\b|@DesignerComponent\b/.test(files[p].text || ''));
  if (!main) throw new Error('No Java or Kotlin class with @Extension in src/');
  const code = files[main].text;
  delete files[main];
  const pkg = (code.match(/^\s*package\s+([\w.]+)/m) || [])[1] || '';
  const cls = main.split('/').pop().replace(/\.(java|kt)$/, '');
  const swiftKey = `ios/${cls}.swift`;
  const swift = files[swiftKey] ? files[swiftKey].text : '';
  delete files[swiftKey];
  for (const p of ['src/AndroidManifest.xml', 'src/proguard-rules.pro']) {
    if (!files[p]) files[p] = { text: p.endsWith('.xml') ? manifestXml(pkg) : PROGUARD };
  }
  return { package: pkg, className: cls, language: main.endsWith('.kt') ? 'kotlin' : 'java', java: code, swift, files };
}

/** Every file of the project, for the build or a zip: [{path, content}]. */
export function projectEntries(ext) {
  const out = [{ path: javaPath(ext), content: ext.java || '' }];
  if ((ext.swift || '').trim()) out.push({ path: swiftPath(ext), content: ext.swift });
  for (const [path, f] of Object.entries(ext.files || {})) {
    out.push({ path, content: f.b64 != null ? b64ToBytes(f.b64) : f.text || '' });
  }
  return out;
}
