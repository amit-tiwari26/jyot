<img src="docs/img/icon.png" width="96" alt="">

# Jyot

Always-on display for Android phones that do not have one, including LCD and budget phones. Free, no ads, no internet permission.

**[Download Jyot.apk](https://github.com/amit-tiwari26/jyot/releases/latest/download/Jyot.apk)** (about 2 MB, Android 5 and newer)

<p><img src="docs/img/diya.webp" width="150" alt="Diya"> <img src="docs/img/pillar.webp" width="150" alt="Pillar"> <img src="docs/img/rangoli.webp" width="150" alt="Rangoli"> <img src="docs/img/drop.webp" width="150" alt="Boond"> <img src="docs/img/arena.webp" width="150" alt="Arena"></p>

## What you get

- 24 original clocks in 12 colours, with size, position, seconds and Hindi numerals
- Date and battery under the clock
- Your own words or photo behind the time
- Opens bright, then dims after 30 seconds, 5 minutes, 10 minutes or never
- Liquid glass interface with 7 themes. It adjusts its effects to the phone's strength
- Stops at low battery, on a timer, during quiet hours, or when the phone is in a pocket

## Setup

1. Install the APK and turn Jyot on.
2. Allow the permissions it lists. If "Display over other apps" is greyed out, open App info, tap ⋮, then **Allow restricted settings**.
3. Follow the extra step for your phone's brand, then lock your phone.

## Battery

An LCD keeps its backlight on, so an always-on clock costs more there than on AMOLED. Let the clock dim soon and keep its dimmed brightness low. After an hour of use off the charger, the Home screen shows the cost measured on your phone.

## Limits

- The clock is a very dim screen above the lock screen, not the hardware mode AMOLED phones have.
- Some makers stop background apps. Jyot tries three ways to open, and if all are blocked it shows the steps for your phone's brand.
- iPhone is not possible: Apple does not let apps draw on a locked screen.

## Build

JDK 17 or newer and Android SDK 35, then `./gradlew assembleDebug`. The app is plain Java with no libraries.

MIT licence. Fonts (Anek Devanagari, Rozha One, Kalam, Chakra Petch) are under the SIL Open Font License; see `app/src/main/assets/fonts/licenses`.
