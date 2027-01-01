# Releasing Roam

Roam, "A field journal for the curious." The app ID is `app.roam.journal` on Android, iOS and macOS.
It can never change once the app is published. Kotlin packages are still named `com.example.roam`;
that name is internal and no store sees it as the app's identity.

## Versioning

`gradle.properties` holds the identity for every platform:

| Property | Meaning | Used as |
|---|---|---|
| `roam.version` | `MAJOR.MINOR.PATCH`, major at least 1 | Android `versionName`, desktop version, version in Settings and exports |
| `roam.buildNumber` | Whole number, increased for every store upload | Android `versionCode`, macOS build |
| `roam.applicationId` | App ID | Android application ID, macOS bundle ID |

Repeat all three in `iosApp/Config.xcconfig`. `./gradlew check` fails if they differ. Windows only
installs an update over an older version if `roam.version` has increased.

## Build

| Output | Command | Found in |
|---|---|---|
| Android App Bundle (Play) | `./gradlew :app:bundleRelease` | `app/build/outputs/bundle/release` |
| Android APK | `./gradlew :app:assembleRelease` | `app/build/outputs/apk/release` |
| macOS DMG (on a Mac) | `./gradlew :shared:packageReleaseDmg` | `shared/build/compose/binaries/main-release/dmg` |
| Windows MSI (on Windows) | `gradlew :shared:packageReleaseMsi` | `shared/build/compose/binaries/main-release/msi` |
| iOS | Open `iosApp/Roam.xcodeproj` in Xcode 16 or later, then Product > Archive | Xcode Organizer |

- **Desktop** packaging needs a JDK 17 or later that has `jpackage`; Android Studio's does not. Pass
  it with `-Proam.packagingJdk=/path/to/jdk`, or set that property in `~/.gradle/gradle.properties`.
  The DMG only runs on the processor type it was built on (Apple silicon or Intel).
- **Tests**: `./gradlew check`. Without Xcode the iOS test linking tasks fail; the rest still runs
  with `--continue`.
- **Icons** are all drawn by `java release/icons/IconGenerator.java`, run from the project root on macOS.
  `release/icons/play-store-512.png` is the Play listing icon.

## Signing

Nothing here belongs in Git; `.gitignore` covers the usual file types.

### Android

Create the upload key once, and back it up with its passwords:

    keytool -genkeypair -v -keystore roam-upload.jks -alias roam -keyalg RSA -keysize 4096 -validity 10000

Then create `keystore.properties` in the project root. A relative `storeFile` starts from there.

    storeFile=/path/outside/the/project/roam-upload.jks
    storePassword=...
    keyAlias=roam
    keyPassword=...

Without this file release builds succeed but are unsigned. Enrol in Play App Signing, so that a lost
upload key can be replaced.

### iOS

Needs the Apple Developer Program and the app ID `app.roam.journal`. Put the team in
`iosApp/Local.xcconfig`; Xcode then manages certificates and profiles. Roam needs no entitlements.

    DEVELOPMENT_TEAM = XXXXXXXXXX

### macOS

Outside the App Store, Gatekeeper blocks apps that are not signed and notarized. This needs a
"Developer ID Application" certificate in the keychain. In `~/.gradle/gradle.properties`:

    compose.desktop.mac.sign=true
    compose.desktop.mac.signing.identity=Your Name (XXXXXXXXXX)
    compose.desktop.mac.notarization.appleID=...
    compose.desktop.mac.notarization.password=an app-specific password
    compose.desktop.mac.notarization.teamID=XXXXXXXXXX

Then run `./gradlew :shared:notarizeReleaseDmg`.

### Windows

An unsigned MSI triggers a SmartScreen warning. With a code-signing certificate:

    signtool sign /fd SHA256 /tr http://timestamp.digicert.com /td SHA256 /a Roam-1.0.0.msi

## Checklist

1. Update `roam.version` and `roam.buildNumber`, and the same in `iosApp/Config.xcconfig`.
2. Run `./gradlew check`.
3. Build and sign each platform.
4. On a real device for each platform: first launch, write an entry, add a photo from the library and
   the camera, search, switch the theme and relaunch, export, then import that archive.
5. Install over the previous version and check that the journal is still there.
6. Check that `PRIVACY.md` still describes the app.
7. Keep the Android `mapping.txt` and the iOS dSYMs of the release, to read crash reports.
8. Tag the commit.

## Before the first store submission

- Build and run the iOS app. Its Xcode project was written without Xcode and has never been built.
- Build and test the MSI on Windows, which has not been done either.
- Move any journal kept in a test build: builds with the old ID `com.example.roam` are a separate app.
  Export from the old one and import into the new one.
- Publish `PRIVACY.md` at a public address, with a contact; both stores require the link.
- Google Play: developer account, Data safety form, content rating, screenshots, feature graphic. New
  personal accounts must also run a closed test first.
- App Store: App Store Connect record, App Privacy answers, screenshots, support address, age rating.
- Confirm that the name "Roam" is available in each store, and that it is not someone's trademark in
  this category.

## Known limitations

- iOS and Windows builds are untested, as above. The app has no crash reporting, so problems only
  show up in the stores' own consoles.
- Desktop has no camera. HEIC photos may not display there.
- Deleted entries stay in the database, with their photos, and cannot be restored or purged in the app.
- Android's automatic backup stops at 25 MB, so a journal with many photos is not backed up. The
  export in Settings is the reliable backup.
- On Android 11 and lower, and on iOS, the launch screen follows the system theme, not the one chosen
  in Settings.
