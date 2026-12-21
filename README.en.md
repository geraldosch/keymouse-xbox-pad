<h1 align="center">TecladoPad</h1>

<p align="center">
  <b>Keyboard and mouse on Xbox Cloud Gaming on your Samsung TV, with GTA 6 layouts ready.</b><br>
  No PC. No paid adapter. Just your Android phone and an OTG cable.
</p>

<p align="center">
  <a href="https://github.com/geraldosch/keymouse-xbox-pad/releases/latest"><b>⬇️ Download the APK</b></a> ·
  <a href="README.md">🇧🇷 Português</a>
</p>

<p align="center">
  <img src="docs/img/demo.gif" width="760" alt="Demo: keys and mouse lighting up controller buttons in on-foot, car and plane modes">
</p>

<p align="center"><sub>🎬 Video: <a href="docs/video/demo-horizontal.mp4">landscape</a> · <a href="docs/video/demo-vertical.mp4">vertical (phone)</a></sub></p>

TecladoPad is an Android app that makes your phone show up on the TV as a **Bluetooth controller**. Plug a keyboard and mouse into the phone through OTG: every key becomes a controller button and the mouse becomes the camera stick.

```
 Keyboard ─┐
           ├─ OTG cable/hub ─► PHONE ─── Bluetooth ───► Samsung TV (Xbox app)
 Mouse ────┘                (TecladoPad)                "sees a controller"
```

> ⚠️ **The app's interface is in Portuguese for now.** The buttons are simple (Conectar = Connect, Jogar = Play, Parar = Stop, Ajustes = Settings), and an English UI is planned.

> 🔒 **No internet access.** The app only asks for Bluetooth permission. Open source; every release lists the APK's SHA-256.

## Works / doesn't work

| ✅ Works | ❌ Doesn't work |
|---|---|
| Xbox app on **Samsung TVs from 2021 on** (GTA 6 arrived on Xbox Cloud Gaming on these TVs in December 2026) | Directly on an Xbox Series console or a PS5 |
| Xbox Cloud Gaming games that take a controller | Phones whose maker disabled the Bluetooth "HID device" feature |
| Android 9+ phone with OTG | |

You need the game (or the subscription) on your Xbox account. TecladoPad only replaces the controller.

## Why

| | **TecladoPad** | reWASD | XIM / Cronus | GIMX |
|---|---|---|---|---|
| Price | **Free** | from US$ 39.99 | paid hardware | free + adapter |
| Needs a PC | **No** | Yes | No | Yes |
| Works on the TV, no console | **Yes** | No | No | No |

- **Any key on any button**: tap the button on screen, press the key.
- **Real mouse aim**: the distance you move the mouse becomes the same camera turn, in any direction. The app skips the game's dead zone and undoes the stick curve. [How it works](docs/MOUSE.md) (Portuguese)
- **Guided calibration**: about 2 minutes, using only the Space bar.
- **3 GTA 6 layouts**: on foot, car, plane, using GTA V PC keys. **1 / 2 / 3** switch instantly; **F** enters a car and switches by itself.
- **Beeps on switch**: 1 on foot, 2 car, 3 plane, so you never look away from the TV.
- **Plane with mouse flight**, like GTA V on PC.
- **Special button**: mouse wheel click presses L3 + R3 together.
- **Auto-reconnect** (while the app is open).

## Quick start

1. Install the APK ([download](https://github.com/geraldosch/keymouse-xbox-pad/releases/latest)). Only download it from here.
2. Plug the keyboard and mouse into the phone (OTG adapter, plus a hub if they're separate, or a wireless combo with a single receiver).
3. In the app: **Conectar → Parear com a TV**. Allow Bluetooth and allow the phone to be visible (5 minutes).
4. On the TV, open the Bluetooth device list and pick **Xbox Wireless Controller** (that's the phone; its normal name comes back when you leave the app).
5. Open the game and tap **Jogar** (Play). **Parar** (Stop) releases the mouse.

Run **Ajustes → Calibrar no GTA** on your first session.

## Default keys (GTA 6, on foot)

WASD move · mouse camera · left/right click shoot/aim · Space jump · Shift sprint · Ctrl crouch · F enter vehicle · E interact · Q cover · Tab weapon wheel · 1/2/3 on foot/car/plane · wheel click L3+R3.

Full tables for car and plane: [docs/TECLAS.md](docs/TECLAS.md) (Portuguese, but the key/button columns are universal).

## Notes

- **Online:** using keyboard and mouse as a controller may break some games' rules online. Use at your own risk; story mode is recommended.
- Tested on a Samsung TV with the Xbox app. Results depend on the phone and the TV. Test reports are very welcome in the [issues](https://github.com/geraldosch/keymouse-xbox-pad/issues).
- Independent project, **not affiliated with Microsoft, Xbox, Samsung, Sony, Rockstar Games or Take-Two**. Trademarks belong to their owners and are mentioned only to describe compatibility.

---

<p align="center">Made by <b>G-Dev Studio</b> · <a href="https://play.google.com/store/apps/dev?id=5746445276587244354">Google Play</a> (coming soon)</p>
