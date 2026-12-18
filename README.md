# AI Gamer ULTRA

Android starter project for the single stacking/puzzle game shown in the supplied gameplay capture.

## Build APK on GitHub
Every push to `main` triggers the Android build workflow. Open **Actions → Build Android APK**, wait for completion, then download the `AI-Gamer-ULTRA-debug-apk` artifact.

## Device setup
1. Install the APK on Android.
2. Open AI Gamer ULTRA and press START.
3. Enable its Accessibility service in Android Settings.
4. Return to the app/game. Press STOP to disable the automation state.

## Current status
This first build is a buildable Android foundation with START/STOP controls and Accessibility service registration. The game-specific computer-vision model, decision policy, and calibrated tap coordinates are not implemented yet. It will not autonomously play the game until those are developed and tested against representative gameplay captures. This starter build intentionally sends no taps.
