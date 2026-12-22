# Luma Juegos

Keep your games, consoles and play history together.

**[Get started](#install)** · [Español](docs/README.es.md) · [Contact](https://github.com/Santiagoc57/LumaJuegos/issues/new?title=Contact%20%7C%20Luma%20Juegos) · [![CI](https://github.com/Santiagoc57/LumaJuegos/actions/workflows/build.yml/badge.svg)](https://github.com/Santiagoc57/LumaJuegos/actions/workflows/build.yml)

**Try it.** Connect IGDB, look up one game and choose a console. Mark it as playing and check your library before importing a whole shelf.

<img src="docs/assets/social-preview.png" width="480" alt="Luma Juegos · Android · Game library">

## Install

You need Android 8 or later, internet access for catalog lookups and your own credentials. The interface is in Spanish.

1. Sign in to GitHub and open a successful [Android build](https://github.com/Santiagoc57/LumaJuegos/actions/workflows/build.yml). Download the `LumaJuegos-APK` artifact if available.
2. Extract the archive and install the APK on a test device. If the artifact has expired, build from source below.

## Your first game

1. In **Ajustes → Base de juegos (IGDB)** enter your Twitch client ID and secret for [IGDB](https://www.igdb.com/). Choose **Guardar y probar**.
2. Search for a title, choose the console and record your progress. You can track hours, scores, copy format and loans.
3. Open the library and filter by status. If search fails, test the IGDB connection again.

## Data and backups

The library lives on your phone. Use **Guardar copia** before changing devices and **Restaurar** to recover it. Configure credentials separately. Photo import sends the selected image to OpenAI to identify games. Confirm the list before adding titles. AI analysis and summaries may incur API charges.

## Build and test

Use JDK 21, Gradle 8.7 and Android SDK 34 from the project root.

```sh
gradle :app:testDebugUnitTest :app:assembleDebug
```

Find the test APK at `app/build/outputs/apk/debug/app-debug.apk`. The Actions workflow falls back to debug signing when no release key is configured.

## Contact and contributions

Interested in Luma Juegos or a collaboration? [Feel free to contact me on GitHub](https://github.com/Santiagoc57/LumaJuegos/issues/new?title=Contact%20%7C%20Luma%20Juegos).

[Report a bug](https://github.com/Santiagoc57/LumaJuegos/issues/new?template=bug.md) or [suggest a feature](https://github.com/Santiagoc57/LumaJuegos/issues/new?template=feature.md). For a first contribution, try the setup guide and send a correction for any step that was unclear.

Issues are public. Leave out personal data and credentials. If this helped, consider a star or [explore my other projects](https://github.com/Santiagoc57?tab=repositories).
