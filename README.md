<div align="center">

<img src="docs/img/icon.png" width="104" alt="">

# Jyot

**An always-on display for Android phones that never got one, including LCD and budget phones.**

[![Release](https://img.shields.io/github/v/release/amit-tiwari26/jyot?color=e8641e&label=release)](https://github.com/amit-tiwari26/jyot/releases/latest)
[![Downloads](https://img.shields.io/github/downloads/amit-tiwari26/jyot/total?color=b3203a&label=downloads)](https://github.com/amit-tiwari26/jyot/releases)
[![Stars](https://img.shields.io/github/stars/amit-tiwari26/jyot?color=ffb13d&label=stars)](https://github.com/amit-tiwari26/jyot/stargazers)
[![Licence](https://img.shields.io/badge/licence-MIT-0f5e63)](LICENSE)
![Android](https://img.shields.io/badge/Android-5%2B-6a1650)

### [Download Jyot.apk](https://github.com/amit-tiwari26/jyot/releases/latest/download/Jyot.apk)

3 MB. Free, no ads, no account, no internet permission.<br>
Want updates by themselves? [Add Jyot to Obtainium](https://apps.obtainium.imranr.dev/redirect?r=obtainium://add/https://github.com/amit-tiwari26/jyot). · [Website](https://amit-tiwari26.github.io/jyot/)

</div>

| Opening | Home | Clocks | Style |
|:---:|:---:|:---:|:---:|
| <img src="docs/img/opening.webp" width="190" alt="Clocks light up, a hero brings a lamp, it catches fire and the app opens from its light"> | <img src="docs/img/app-home.webp" width="190" alt="Home screen"> | <img src="docs/img/app-clocks.webp" width="190" alt="Clock gallery"> | <img src="docs/img/app-style.webp" width="190" alt="Style screen"> |

## Anime clocks

Seven original characters made for Jyot, each standing in front of the time, and one clock with the whole crew.

| Roshan | Toli | Samar | Agnika |
|:---:|:---:|:---:|:---:|
| <img src="docs/img/roshan.webp" width="190" alt="The time behind Roshan, who carries a lit lamp"> | <img src="docs/img/toli.webp" width="190" alt="The whole crew on a hill against the sun"> | <img src="docs/img/samar.webp" width="190" alt="The time behind Samar, a young sailor"> | <img src="docs/img/agnika.webp" width="190" alt="The time behind Agnika, a swordswoman"> |

| Megh | Gopu | Chandrika | Vajra |
|:---:|:---:|:---:|:---:|
| <img src="docs/img/megh.webp" width="190" alt="The time behind Megh in a storm"> | <img src="docs/img/gopu.webp" width="190" alt="The time behind Gopu with his kite"> | <img src="docs/img/chandrika.webp" width="190" alt="The time behind Chandrika and a blue moon"> | <img src="docs/img/vajra.webp" width="190" alt="The time behind Vajra, a guardian robot"> |

## Depth clocks

The time stands behind something real. Four scenes are drawn in, and you can build your own from any photo.

| Kamal | Himalaya | Ghat | Sheher |
|:---:|:---:|:---:|:---:|
| <img src="docs/img/kamal.webp" width="190" alt="The time above a glowing lotus lamp"> | <img src="docs/img/himalaya.webp" width="190" alt="The time behind snow peaks"> | <img src="docs/img/ghat.webp" width="190" alt="The time behind temple spires"> | <img src="docs/img/sheher.webp" width="190" alt="The time behind city towers"> |

**Build your own:** open Clocks, pick a photo, and Jyot lifts the person, pet or thing out of it and places the time behind. Fix the edges with a brush, choose the font, colour, size and height, then use it as your always-on clock.

## What you get

- 37 original clocks in 12 colours, with size, position, seconds and Hindi numerals
- Date and battery under the clock
- Your own words or photo behind the time
- Opens bright, then dims after 30 seconds, 5 minutes, 10 minutes or never
- Liquid glass interface with 7 themes. It adjusts its effects to the phone's strength
- Stops at low battery, on a timer, during quiet hours, or when the phone is in a pocket (that last one starts off on OPPO, realme, OnePlus and vivo, whose sensor is often unreliable)
- Comes back by itself if the phone closes it, and tries again at every lock
- Works as Android's own screen saver while charging, a route phone makers do not block

## Setup

1. Install the APK and turn Jyot on.
2. Allow the permissions it lists. If "Display over other apps" is greyed out, open App info, tap ⋮, then **Allow restricted settings**.
3. Follow the extra step for your phone's brand, then lock your phone.

### The clock does not show?

Open **Settings → Clock not showing?** in Jyot. It lists what happened at your last locks and why. If the steps do not help, tap **Copy report** and paste it into a [new issue](https://github.com/amit-tiwari26/jyot/issues/new). The report has your phone model, Android version, Jyot's settings and those results.

## Privacy

Jyot has no internet permission, so it cannot load an ad or send anything out. It does not ask for notification, SMS or accessibility access.

The automatic cutout uses Google's ML Kit, which runs on the phone. Google Play services fetches that tool once, the first time you use it. Your photo is not uploaded. It needs Android 7 and Google Play services; without them you can still paint the cutout by hand.

## Battery

An LCD keeps its backlight on, so an always-on clock costs more there than on AMOLED. Let the clock dim soon and keep its dimmed brightness low. After an hour of use off the charger, the Home screen shows the cost measured on your phone.

## Limits

- The clock is a very dim screen above the lock screen, not the hardware mode AMOLED phones have.
- Some makers stop background apps. Jyot tries three ways to open, and if all are blocked it shows the steps for your phone's brand.
- iPhone is not possible: Apple does not let apps draw on a locked screen.

## Build

JDK 17 or newer and Android SDK 35, then `./gradlew assembleDebug`. The app is plain Java with one library, ML Kit subject segmentation.

[MIT licence](LICENSE). Fonts (Anek Devanagari, Rozha One, Kalam, Chakra Petch) are under the SIL Open Font License; see `app/src/main/assets/fonts/licenses`.
