<p align="center">
  <img src="appinventor/appengine/war/static/images/capforge-icon-192.png" width="96" alt="CapForge Studio">
</p>

<h1 align="center">CapForge Studio</h1>

<p align="center">
  Build Android and iOS apps with blocks, right in the browser.<br>
  <a href="https://iagolirapasssos.github.io/capforge-studio/"><b>Open CapForge Studio</b></a> ·
  <a href="https://github.com/iagolirapasssos/capforge-studio/releases/tag/companion">Download CapForge Companion</a> ·
  <a href="https://github.com/iagolirapasssos/capforge">CapForge</a> ·
  <a href="https://buy.stripe.com/14A8wO2Efb9teHd2JK04802">Donate</a>
</p>

---

**CapForge Studio** is an independent, block-based app builder in the spirit of Kodular and Niotron. It started from the open-source [MIT App Inventor](https://appinventor.mit.edu) code and now follows its own path: it runs entirely in the browser with no backend, and it compiles apps on GitHub Actions in each user's own account through [CapForge](https://github.com/iagolirapasssos/capforge).

## Contents

- [Features](#features)
- [Using CapForge Studio](#using-capforge-studio)
- [How it works](#how-it-works)
- [How apps are built without an external server](#how-apps-are-built-without-an-external-server)
- [Building from source](#building-from-source)
- [Self-hosting on your own web server](#self-hosting-on-your-own-web-server)
- [Security checklist](#security-checklist)
- [Setting up the build pipeline (CapForge)](#setting-up-the-build-pipeline-capforge)
- [Companion app](#companion-app)
- [Keeping up with store SDK requirements](#keeping-up-with-store-sdk-requirements)
- [Repository layout](#repository-layout)
- [Contributing](#contributing)
- [Credits and license](#credits-and-license)

## Features

- **Browser only.** Projects are stored in the browser (IndexedDB). No account, no server and no Java on the user's machine.
- **APK, AAB and IPA builds** on GitHub Actions, in a private repository of the user's own account, using the user's own GitHub token (kept only in that browser).
- **Real iOS support:** generates the Apple certificate signing request (CSR) in the editor and signs the IPA with the user's provisioning profile.
- **Extension editor** (Projects > Extension editor) with working examples for Android (Java) and iOS (Swift).
- **Web simulator** (Connect > Web simulator) that runs the screens and blocks in a phone frame, alongside the Companion.
- **Own Companion app** (`io.github.iagolirapasssos.capforgecompanion`) for live testing on a phone. Extensions and media are sent over the live connection, so nothing has to be hosted.
- **Full Project Properties:** app name, icon, version code and name, editable **package name**, and an **App hash** button with the SHA-1, SHA-256 and MD5 of the signing certificate (for Firebase and Google Sign-In).
- **Modern look**, light or dark, with themed block colours; rounded corners, borders and shadows on visible components; drag and drop of images and documents into Media; the Delete key removes the selected component.
- UI in 20 languages and a built-in help page.

## Using CapForge Studio

1. Open [CapForge Studio](https://iagolirapasssos.github.io/capforge-studio/) and create a project.
2. Design the screens in the Designer and add the logic in Blocks.
3. To test, use Connect > Web simulator, or install the [CapForge Companion](https://github.com/iagolirapasssos/capforge-studio/releases/tag/companion) and use Connect > AI Companion.
4. To build the app, open the Build menu and pick APK, AAB or iOS. The first time, the Build with CapForge dialog asks for a GitHub token (classic, with the `repo` and `workflow` scopes). The file is offered for download when the build finishes.

The signing key (`android.keystore`) is kept in the private build repository. Never make that repository public.

## How it works

```
 Browser (static site)                         GitHub (user's own account)
 ┌──────────────────────────────┐   REST API   ┌──────────────────────────────┐
 │ GWT editor + Blockly         │ ───────────▶ │ private build repo           │
 │ projects in IndexedDB        │              │  └─ CapForge workflow        │
 │ GitHub token in localStorage │ ◀─────────── │     builds APK / AAB / IPA   │
 └──────────────────────────────┘   artifacts  └──────────────────────────────┘
          │ WebRTC (signalling via rendezvous server)
          ▼
   CapForge Companion on the phone
```

- The editor is compiled with GWT in **local mode** (`-Dlocal.services=true`). Every server call is answered in the browser by `appinventor/appengine/war/static/js/ai-local-store.js` and a service worker (`ai-local-sw.js`).
- There is **no backend to run**. A self-hosted copy is a folder of static files.
- Builds are started through the GitHub REST API with the user's token. Nothing passes through your server.
- The Companion connects over WebRTC. The two sides find each other through a rendezvous server and, when needed, a TURN relay (see [Companion app](#companion-app)).

## How apps are built without an external server

CapForge Studio has no build server of its own. Every APK, AAB or IPA is compiled on GitHub Actions, inside a private repository in the user's own GitHub account, and the editor talks to GitHub straight from the browser. This is what happens when you press **Build**:

1. **Your token stays in the browser.** The Build with CapForge dialog asks once for a classic GitHub token with the `repo` and `workflow` scopes. It is saved only in that browser's `localStorage` and is sent only to `api.github.com`.
2. **A private build repository is created.** On the first build of a project, the editor calls the GitHub REST API to create a private repository in your account (named with the prefix from the dialog, `ai-app-` by default).
3. **The project and the workflow are pushed.** The editor exports the project as an `.aia` file (screens, blocks, media and extensions, read from IndexedDB) and commits it, together with the CapForge build workflow (`.github/workflows/appinventor-build.yml`), through the Git Data API. No Git client is needed.
4. **The signing key is your own.** For Android, the app is signed with the `android.keystore` that the editor keeps for you (Project Properties shows its SHA-1, SHA-256 and MD5). It travels only to your private repository, so every new version installs over the old one. For iOS, the editor makes the certificate signing request (CSR) in the browser, and the build uses your Apple certificate and `.mobileprovision` profile.
5. **The build runs on GitHub's computers.** The editor starts the workflow with `workflow_dispatch`. The runner downloads the CapForge Studio build server (`BuildServer.tar.gz`, built from this repository and published in the [CapForge](https://github.com/iagolirapasssos/capforge) releases) and compiles the project with Java, the Android SDK and, for iOS, the newest Xcode on a macOS runner. The same build server that MIT runs on its servers runs here, on a runner of your account.
6. **Big SDKs are fetched only when the app needs them.** If the project has AdMob, Start.io, Unity Ads, In App Billing, Computer Vision or Google Play Games components, the workflow downloads the newest version of that SDK from Google's Maven repository or the vendor's for that build only. They never pass through CapForge Studio.
7. **The file comes back to the browser.** The workflow saves the APK, AAB or IPA on a branch of the private repository. The editor follows the run through the API, reads the file from that branch with the same token and offers it as a download. The build log stays in the repository's Actions tab.

**What this costs.** GitHub Actions minutes are free for public repositories and have a free monthly quota for private ones on every GitHub plan. An Android build usually takes a few minutes of a Linux runner. macOS runners (iOS builds) count more minutes per minute in private repositories.

**What never leaves your account.** Projects stay in the browser, the token stays in the browser, and the keystore, the build logs and the built apps stay in your private repository. Whoever hosts the site (GitHub Pages here, or your own web server) only serves static files and never sees any of it.

## Building from source

Requirements: JDK 11 or newer (17 recommended), Apache Ant 1.10, Python 3, Git and about 4 GB of RAM.

```bash
git clone --recurse-submodules https://github.com/iagolirapasssos/capforge-studio.git
cd capforge-studio/appinventor
ant MakeAuthKey                         # one time; creates a local key the build expects
cd appengine
ant -Dlocal.services=true               # compiles the browser-only editor (several minutes)
local/build-site.sh ../../_site         # writes the static site to _site/
```

For a quick look on your own machine:

```bash
cd ../../_site && python3 -m http.server 8765
```

Then open http://localhost:8765/. `localhost` counts as a secure context, so the service worker runs there. For anything else, use HTTPS as described below.

To iterate on the client only, `ant -Dlocal.services=true YaClientApp && ant CopyToBuildWarPost` followed by `local/build-site.sh` is faster.

## Self-hosting on your own web server

The output of `build-site.sh` is plain static files. Any web server or CDN can host it.

### Requirements

- **HTTPS is required.** Service workers, IndexedDB persistence, the clipboard and WebRTC only work in a secure context. Plain HTTP works only on `localhost`.
- **Give it its own origin**, for example `studio.example.com`. Do not put it on a domain that also serves user-uploaded or third-party content: anything that runs script on the same origin can read the projects and the GitHub tokens that users saved.
- Serve `index.html`, `ai-local-sw.js` and every file under `ode/` and `static/` with the correct MIME types (`.js` as `text/javascript`, `.wasm` as `application/wasm`, `.json` as `application/json`).
- Make sure `ai-local-sw.js` is served from the site root, with no redirect, so it can control the whole site.
- Keep the hidden `.nojekyll` file if you deploy to GitHub Pages.

### Caching

- Files named `*.cache.js` under `ode/` have content hashes in their names: cache them for a year (`Cache-Control: public, max-age=31536000, immutable`).
- `index.html`, `ai-local-sw.js`, `*.nocache.js` and `help.html` must not be cached long (`Cache-Control: no-cache`), otherwise users keep running an old editor after you deploy.

### Example: nginx

```nginx
server {
    listen 443 ssl http2;
    server_name studio.example.com;

    ssl_certificate     /etc/letsencrypt/live/studio.example.com/fullchain.pem;
    ssl_certificate_key /etc/letsencrypt/live/studio.example.com/privkey.pem;
    ssl_protocols TLSv1.2 TLSv1.3;

    root /var/www/capforge-studio;
    index index.html;

    # Security headers (see the checklist below before tightening the CSP).
    add_header Strict-Transport-Security "max-age=31536000; includeSubDomains" always;
    add_header X-Content-Type-Options "nosniff" always;
    add_header Referrer-Policy "strict-origin-when-cross-origin" always;
    add_header Permissions-Policy "camera=(), microphone=(), geolocation=(), payment=()" always;
    add_header Cross-Origin-Opener-Policy "same-origin-allow-popups" always;
    add_header X-Frame-Options "SAMEORIGIN" always;

    location ~* \.cache\.(js|css|png|gif)$ {
        add_header Cache-Control "public, max-age=31536000, immutable" always;
        add_header Strict-Transport-Security "max-age=31536000; includeSubDomains" always;
        add_header X-Content-Type-Options "nosniff" always;
        try_files $uri =404;
    }
    location ~* (^/index\.html$|^/ai-local-sw\.js$|\.nocache\.js$) {
        add_header Cache-Control "no-cache" always;
        add_header Strict-Transport-Security "max-age=31536000; includeSubDomains" always;
        add_header X-Content-Type-Options "nosniff" always;
        try_files $uri =404;
    }
    location / {
        try_files $uri $uri/ =404;
    }

    # Never serve dotfiles or build leftovers.
    location ~ /\.(?!well-known) { deny all; }
}

server {
    listen 80;
    server_name studio.example.com;
    return 301 https://$host$request_uri;
}
```

### Example: Caddy

```caddy
studio.example.com {
    root * /var/www/capforge-studio
    file_server
    encode gzip zstd

    header {
        Strict-Transport-Security "max-age=31536000; includeSubDomains"
        X-Content-Type-Options "nosniff"
        Referrer-Policy "strict-origin-when-cross-origin"
        Permissions-Policy "camera=(), microphone=(), geolocation=(), payment=()"
        Cross-Origin-Opener-Policy "same-origin-allow-popups"
        X-Frame-Options "SAMEORIGIN"
    }
    @immutable path_regexp \.cache\.(js|css|png|gif)$
    header @immutable Cache-Control "public, max-age=31536000, immutable"
    @fresh path /index.html /ai-local-sw.js *.nocache.js
    header @fresh Cache-Control "no-cache"
}
```

Caddy gets and renews the TLS certificate by itself.

### Example: Apache (`.htaccess`)

```apache
Header always set Strict-Transport-Security "max-age=31536000; includeSubDomains"
Header always set X-Content-Type-Options "nosniff"
Header always set Referrer-Policy "strict-origin-when-cross-origin"
Header always set Permissions-Policy "camera=(), microphone=(), geolocation=(), payment=()"
Header always set Cross-Origin-Opener-Policy "same-origin-allow-popups"
Header always set X-Frame-Options "SAMEORIGIN"
<FilesMatch "\.cache\.(js|css|png|gif)$">
  Header set Cache-Control "public, max-age=31536000, immutable"
</FilesMatch>
<FilesMatch "(index\.html|ai-local-sw\.js|\.nocache\.js)$">
  Header set Cache-Control "no-cache"
</FilesMatch>
RewriteEngine On
RewriteCond %{HTTPS} off
RewriteRule ^ https://%{HTTP_HOST}%{REQUEST_URI} [R=301,L]
```

### Example: Docker

```dockerfile
FROM nginx:1.27-alpine
COPY _site/ /usr/share/nginx/html/
COPY nginx.conf /etc/nginx/conf.d/default.conf
```

Put TLS in front of the container (a reverse proxy or a load balancer), and use the nginx settings above for `nginx.conf`.

### Example: GitHub Pages, Netlify, Cloudflare Pages

- **GitHub Pages:** fork the repository, then go to Settings > Pages and set Source to **GitHub Actions**. The `pages.yml` workflow builds and publishes the site on every push to `master`. Turn on **Enforce HTTPS**.
- **Netlify / Cloudflare Pages:** use the build command from [Building from source](#building-from-source) with publish directory `_site`, or upload the folder that `build-site.sh` wrote. Add the headers above in `_headers`.

### Content Security Policy

A CSP is the best defence for the tokens kept in `localStorage`. Start in report-only mode, watch the browser console, then enforce it. A starting point:

```
Content-Security-Policy:
  default-src 'self';
  script-src 'self' 'unsafe-eval' 'unsafe-inline';
  style-src 'self' 'unsafe-inline' https://fonts.googleapis.com;
  font-src 'self' data: https://fonts.gstatic.com;
  img-src 'self' data: blob: https:;
  media-src 'self' data: blob:;
  connect-src 'self' blob: data: https://api.github.com https://github.com https://*.githubusercontent.com https://rendezvous.appinventor.mit.edu wss:;
  worker-src 'self' blob:;
  frame-src 'self' blob: data:;
  object-src 'none';
  base-uri 'self';
  form-action 'self';
  frame-ancestors 'self'
```

GWT and Blockly need `'unsafe-eval'` and inline styles. If you run your own rendezvous server, put its address in `connect-src` instead of the default one.

## Security checklist

Before opening your instance to other people:

- [ ] Served only over **HTTPS**, with HSTS and an HTTP-to-HTTPS redirect.
- [ ] On a **dedicated origin** that serves nothing else, especially no user uploads.
- [ ] Security headers set (`X-Content-Type-Options`, `Referrer-Policy`, `Permissions-Policy`, `X-Frame-Options` or `frame-ancestors`).
- [ ] A **Content Security Policy** in place, at least in report-only mode.
- [ ] No third-party analytics, ads or tag managers added to `index.html`. Any script on the page can read the users' tokens.
- [ ] Your server and CDN logs do not store query strings longer than needed. (The editor never puts tokens in URLs, but keep logs lean anyway.)
- [ ] Only files from `build-site.sh` are deployed: no `.git`, no `build/` folder, no `WEB-INF`, no keystores, no `.env` files.
- [ ] You build from a commit you have reviewed, and you pin it (tag or commit hash) for production.
- [ ] You tell your users:
  - their projects live in their browser, so clearing site data deletes them unless they export `.aia` backups;
  - to create a GitHub token only for CapForge (classic, scopes `repo` and `workflow`), give it an expiry date, and revoke it when they stop using the service;
  - to keep their build repository **private**, because it holds their signing keys.

Things CapForge Studio already does for you:

- The GitHub token never leaves the user's browser except in direct HTTPS calls to `api.github.com`.
- Builds run in the user's own GitHub account. Your server never sees source code, keys or built apps.
- Signing keys and iOS certificates are stored only in the user's private build repository.

## Setting up the build pipeline (CapForge)

Builds run in [CapForge](https://github.com/iagolirapasssos/capforge). On the first build of each project, the editor creates a private repository in the user's account (named with the prefix set in the Build with CapForge dialog, `ai-app-` by default), pushes the project and the build workflow, and starts it.

The workflow and the build server it downloads are set in `appinventor/appengine/war/static/js/capforge/appinventor-workflow.js` (`AI_WORKFLOW_YAML` and `AI_BUILDSERVER_URL`). To run builds from your own infrastructure, fork CapForge, review its workflows, publish your own `BuildServer.tar.gz` release, change those two values to point to your fork, and rebuild the site.

The build server image is produced by the `appinventor-buildserver.yml` workflow from this repository's `master` branch, and the iOS player by `appinventor-ios-player.yml`.

iOS builds need an Apple Developer account. In the Build with CapForge dialog, generate the CSR, upload it to the Apple Developer portal to get the certificate, create a provisioning profile for the app's bundle ID, and add both to the dialog. Details are in [README.ios.md](README.ios.md).

## Companion app

The **CapForge Companion** is built by the `companion.yml` workflow and published in the `companion` release. To sign it with your own key, add the repository secret `COMPANION_KEYSTORE_BASE64` (a base64-encoded keystore). Without it, the workflow uses a throwaway key, and users have to uninstall the old Companion before they install a new one.

The editor and the Companion meet through a **rendezvous server** and talk over WebRTC. By default this is the public MIT server (`rendezvous.appinventor.mit.edu`) and its TURN relay. For a private or production deployment, run your own: the server is open source at [mit-cml/rendezvous](https://github.com/mit-cml/rendezvous). Then change `rendezvous2` and `iceservers` in `appinventor/blocklyeditor/src/replmgr.js`, and the matching values in the Companion, and rebuild both.

## Keeping up with store SDK requirements

Google Play and the App Store raise their minimum SDKs every year.

- **Android:** apps target the API level in `TARGET_SDK_VERSION` (`appinventor/components/src/com/google/appinventor/components/common/YaVersion.java`), now 36, which meets Google Play's requirement from 31 August 2026.
- **iOS:** every iOS build (the Companion, the iOS player and app builds in CapForge) selects the newest stable Xcode on GitHub's macOS runners, so apps are built with the newest iOS SDK that the App Store asks for.
- **Weekly check:** the `sdk-watch.yml` workflow runs every Monday. It opens an issue when Google releases a newer Android platform or a new major Xcode reaches the runners, with the steps to update.

## Repository layout

| Path | What it is |
| --- | --- |
| `appinventor/appengine` | The editor (GWT client) and the static-site build (`local/`). |
| `appinventor/appengine/war/static/js/ai-*.js` | Browser-only services: local store, CapForge builds, iOS signing, extension editor, simulator. |
| `appinventor/blocklyeditor` | Blocks editor, themes and the Companion connection (`replmgr.js`). |
| `appinventor/components` | Android component runtime. |
| `appinventor/components-ios` | iOS component runtime (Swift). |
| `appinventor/buildserver` | Build server used by the CapForge workflows. |
| `.github/workflows` | `pages.yml` (site), `companion.yml` (Companion), `ant.yml` (CI). |

## Contributing

The main branch is `master`. Open pull requests against it. Every push there publishes the site with `pages.yml` and, when the Companion changes, rebuilds it with `companion.yml`.

Please run the client build (`ant -Dlocal.services=true YaClientApp`) before sending a pull request, and never commit tokens, keystores or certificates.

The original MIT instructions for running the full App Inventor server are in [README.mit-app-inventor.md](README.mit-app-inventor.md).

## Credits and license

CapForge Studio is based on [MIT App Inventor](https://github.com/mit-cml/appinventor-sources), © Google and the Massachusetts Institute of Technology, and is distributed under the same [Apache License 2.0](LICENSE). CapForge Studio is not a product of MIT and is not endorsed by MIT. "MIT App Inventor" is a trademark of MIT.
