# CapForge Starter

CapForge Starter lets [CapForge Studio](https://github.com/iagolirapasssos/capforge-studio)
test your app on an Android phone plugged in by **USB**, or on an **Android emulator**.
It replaces App Inventor's aiStarter and includes `adb` (Android platform-tools).

You only need it for **Connect > USB** and **Connect > Emulator**. The AI Companion over Wi-Fi
and the web simulator work without it.

## Use it

1. Unzip the file for your system.
2. Run `CapForgeStarter` (`CapForgeStarter.exe` on Windows). Keep the window open.
3. On the phone, turn on **Developer options > USB debugging**, plug in the cable and accept the
   computer's key.
4. Open the CapForge Companion on the phone once, then in CapForge Studio choose **Connect > USB**.

### macOS

The app is not notarized by Apple. The first time, right-click `CapForgeStarter` and choose
**Open**, or run this in Terminal inside the unzipped folder:

```
xattr -dr com.apple.quarantine .
```

### Linux

If the phone is not listed, add a udev rule for your phone's vendor or run `adb devices` once
from the `platform-tools` folder and accept the key on the phone.

### Emulator

Install Android Studio and create a virtual device in **Device Manager**. CapForge Starter starts
the first virtual device it finds. Install the CapForge Companion on it from the Connect menu.

## Security

The starter listens only on `127.0.0.1:8004` (this computer). Only the CapForge Studio site and
pages on `localhost` may use it. If you host the editor yourself, start the starter with your
address allowed:

```
CAPFORGE_ORIGINS="https://my-editor.example.com" ./CapForgeStarter
```

---

## Português

1. Descompacte o arquivo do seu sistema e abra `CapForgeStarter` (no Windows, `CapForgeStarter.exe`).
   Deixe a janela aberta.
2. No celular, ative **Opções do desenvolvedor > Depuração USB**, conecte o cabo e aceite a chave do computador.
3. Abra o CapForge Companion no celular e, no CapForge Studio, escolha **Conectar > USB**.

No Mac, na primeira vez clique com o botão direito em `CapForgeStarter` e escolha **Abrir**.
