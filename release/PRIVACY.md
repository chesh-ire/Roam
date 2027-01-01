# Roam privacy disclosure

Applies to version 1.0.0.

**Roam keeps your journal on your device. It does not send it, or anything else, to us or anyone
else.** It has no account, advertising, analytics or crash reporting, and makes no network requests.
On Android it does not even request internet access.

## What is stored

- **Your journal**: entries, tags, collections, and recent searches, in a database in the app's private
  storage.
- **Your photographs**: Roam copies the photos you pick or take, and leaves the originals alone. Copies
  keep everything in the original file, which may include where and when it was taken.
- **Your preferences**: theme and sorting.

The database and photos are not separately encrypted. On desktop, they are ordinary files in your user
account's application data folder, and preferences are in the system's per-user settings.

## Permissions

- **Photos**: you choose them in the system's picker, so Roam only sees the ones you select.
- **Camera**: on iOS, Roam asks for access when you first take a photo. On Android, your camera app
  takes the photo and hands it to Roam.

## Copies that leave the app

- **Exports**: an archive holds the whole journal, including photos, unencrypted. It goes only where you
  send it. On Android and iOS, Roam keeps its own copy until the next export.
- **Imports**: on Android and iOS, a copy of the archive you chose may stay in temporary storage until
  the next import, or until the system clears it.
- **Device backups**: if you have them on, Android and iOS may include Roam's data in your Google or
  iCloud backup, under those companies' terms.

## Deleting your data

Deleting an entry hides it, but its text and photos stay in the app's storage. Uninstalling Roam on
Android or iOS removes everything on the device. On desktop, also delete the `Roam` folder in `~/Library/Application
Support` (macOS) or `%APPDATA%` (Windows).
