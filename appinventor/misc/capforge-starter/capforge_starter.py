#!/usr/bin/env python3
# Copyright 2026 the CapForge Studio contributors. Apache License 2.0.
"""CapForge Starter: lets CapForge Studio (in the browser) talk to an Android
phone plugged in by USB, or to an Android emulator, through adb.

It replaces App Inventor's aiStarter. It listens only on 127.0.0.1:8004, uses
only the Python standard library and answers the same requests that the editor
sends (/ping/, /utest/, /ucheck/, /echeck/, /replstart/<device>, /reset/,
/start/, /emulatorreset/). It also answers the browser's Private Network Access
check, so the editor can reach it from https://iagolirapasssos.github.io.
"""
import json
import os
import platform
import re
import shutil
import subprocess
import sys
import threading
from http.server import BaseHTTPRequestHandler, ThreadingHTTPServer
from urllib.parse import unquote

VERSION = '2026.12.1'
PORT = 8004
COMPANION_PACKAGES = ['io.github.iagolirapasssos.capforgecompanion', 'edu.mit.appinventor.aicompanion3']
# Only these web pages may use the starter. Self-hosted editors can add theirs
# with CAPFORGE_ORIGINS="https://my.site,https://other.site".
ALLOWED_ORIGINS = ['https://iagolirapasssos.github.io'] + [
    o.strip().rstrip('/') for o in os.environ.get('CAPFORGE_ORIGINS', '').split(',') if o.strip()]
LOCAL_ORIGIN = re.compile(r'^https?://(localhost|127\.0\.0\.1)(:\d+)?$')

if getattr(sys, 'frozen', False):
    HERE = getattr(sys, '_MEIPASS', os.path.dirname(sys.executable))
else:
    HERE = os.path.dirname(os.path.abspath(__file__))

EXE = '.exe' if os.name == 'nt' else ''


def find_adb():
    """Bundled platform-tools first, then the Android SDK, then the PATH."""
    candidates = [
        os.path.join(HERE, 'platform-tools', 'adb' + EXE),
        os.path.join(os.path.dirname(sys.executable), 'platform-tools', 'adb' + EXE),
    ]
    for var in ('ANDROID_HOME', 'ANDROID_SDK_ROOT'):
        if os.environ.get(var):
            candidates.append(os.path.join(os.environ[var], 'platform-tools', 'adb' + EXE))
    for c in candidates:
        if os.path.isfile(c):
            return c
    return shutil.which('adb')


def find_emulator():
    for var in ('ANDROID_HOME', 'ANDROID_SDK_ROOT'):
        if os.environ.get(var):
            c = os.path.join(os.environ[var], 'emulator', 'emulator' + EXE)
            if os.path.isfile(c):
                return c
    home = os.path.expanduser('~')
    for c in (os.path.join(home, 'Android', 'Sdk', 'emulator', 'emulator' + EXE),
              os.path.join(home, 'Library', 'Android', 'sdk', 'emulator', 'emulator'),
              os.path.join(os.environ.get('LOCALAPPDATA', ''), 'Android', 'Sdk', 'emulator', 'emulator.exe')):
        if os.path.isfile(c):
            return c
    return shutil.which('emulator')


ADB = find_adb()
DEVICE_RE = re.compile(r'^[A-Za-z0-9._:\-]+$')


def adb(*args, timeout=20):
    if not ADB:
        raise RuntimeError('adb not found')
    return subprocess.run([ADB] + list(args), capture_output=True, text=True, timeout=timeout)


def devices(emulator):
    try:
        out = adb('devices').stdout.splitlines()
    except Exception as e:  # noqa: BLE001
        print('Could not list devices:', e)
        return None
    for line in out[1:]:
        parts = line.split()
        if len(parts) >= 2 and parts[1] == 'device':
            is_emu = parts[0].startswith('emulator-')
            if is_emu == emulator:
                return parts[0]
    return None


def companion_package(device):
    try:
        out = adb('-s', device, 'shell', 'pm', 'list', 'packages').stdout
    except Exception:  # noqa: BLE001
        return COMPANION_PACKAGES[0]
    for p in COMPANION_PACKAGES:
        if 'package:' + p in out:
            return p
    m = re.search(r'package:(\S*(?:capforgecompanion|aicompanion)\S*)', out)
    return m.group(1) if m else COMPANION_PACKAGES[0]


def replstart(device):
    if not DEVICE_RE.match(device):
        return
    adb('-s', device, 'forward', 'tcp:8001', 'tcp:8001')
    if device.startswith('emulator-'):
        adb('-s', device, 'shell', 'input', 'keyevent', '82')
    pkg = companion_package(device)
    adb('-s', device, 'shell', 'am', 'start', '-a', 'android.intent.action.VIEW',
        '-n', pkg + '/.Screen1', '--ez', 'rundirect', 'true')


def start_emulator():
    emu = find_emulator()
    if not emu:
        print('No Android emulator found. Install Android Studio and create a virtual device.')
        return
    avds = subprocess.run([emu, '-list-avds'], capture_output=True, text=True).stdout.split()
    if not avds:
        print('No virtual device found. Create one in Android Studio (Device Manager).')
        return
    print('Starting emulator', avds[0])
    subprocess.Popen([emu, '-avd', avds[0]], stdout=subprocess.DEVNULL, stderr=subprocess.DEVNULL)


def stop_all():
    try:
        dev = devices(True)
        if dev:
            adb('-s', dev, 'emu', 'kill')
    except Exception:  # noqa: BLE001
        pass
    try:
        adb('kill-server')
    except Exception:  # noqa: BLE001
        pass


class Handler(BaseHTTPRequestHandler):
    server_version = 'CapForgeStarter/' + VERSION

    def allowed(self):
        origin = self.headers.get('Origin')
        if not origin:
            return True  # Not a web page (for example curl on this computer).
        return origin in ALLOWED_ORIGINS or bool(LOCAL_ORIGIN.match(origin))

    def cors(self):
        origin = self.headers.get('Origin')
        if not origin or not self.allowed():
            return
        self.send_header('Access-Control-Allow-Origin', origin)
        self.send_header('Vary', 'Origin')
        self.send_header('Access-Control-Allow-Headers', 'origin, content-type')
        self.send_header('Access-Control-Allow-Methods', 'GET, OPTIONS')
        self.send_header('Access-Control-Allow-Private-Network', 'true')

    def reply(self, body=None):
        data = b'' if body is None else json.dumps(body).encode()
        self.send_response(200)
        self.cors()
        self.send_header('Content-Type', 'application/json' if body is not None else 'text/plain')
        self.send_header('Content-Length', str(len(data)))
        self.end_headers()
        self.wfile.write(data)

    def do_OPTIONS(self):  # noqa: N802
        self.send_response(204)
        self.cors()
        self.send_header('Content-Length', '0')
        self.end_headers()

    def do_GET(self):  # noqa: N802
        if not self.allowed():
            self.send_response(403)
            self.end_headers()
            return
        path = unquote(self.path.split('?')[0])
        if not path.endswith('/'):
            path += '/'
        if path == '/ping/':
            return self.reply({'status': 'OK', 'version': VERSION, 'adb': bool(ADB)})
        if path in ('/utest/', '/ucheck/', '/echeck/'):
            dev = devices(path == '/echeck/')
            if dev:
                return self.reply({'status': 'OK', 'device': dev, 'version': VERSION})
            return self.reply({'status': 'NO', 'version': VERSION})
        if path.startswith('/replstart/'):
            dev = path[len('/replstart/'):].strip('/')
            try:
                replstart(dev)
            except Exception as e:  # noqa: BLE001
                print('Could not start the Companion:', e)
            return self.reply()
        if path == '/start/':
            threading.Thread(target=start_emulator, daemon=True).start()
            return self.reply()
        if path == '/emulatorreset/':
            threading.Thread(target=stop_all, daemon=True).start()
            return self.reply()
        if path == '/reset/':
            stop_all()
            return self.reply({'status': 'OK', 'version': VERSION})
        self.send_response(404)
        self.cors()
        self.end_headers()

    def log_message(self, fmt, *args):
        sys.stdout.write('%s\n' % (fmt % args))


def main():
    print('CapForge Starter', VERSION)
    print('System:', platform.system(), platform.machine())
    print('adb:', ADB or 'NOT FOUND (install Android platform-tools)')
    print('Listening on http://127.0.0.1:%d  (keep this window open while you use USB or the emulator)' % PORT)
    try:
        server = ThreadingHTTPServer(('127.0.0.1', PORT), Handler)
    except OSError:
        print('Port %d is busy. Close aiStarter or another CapForge Starter and try again.' % PORT)
        if os.name == 'nt':
            input('Press Enter to close...')
        sys.exit(1)
    try:
        server.serve_forever()
    except KeyboardInterrupt:
        pass
    finally:
        stop_all()


if __name__ == '__main__':
    main()
