# KeepSake

An offline Android journal with rich text, photos, voice notes, daily tasks and milestones. This independent edition of [KeepSake](https://github.com/parvgotnerfed-dev/keepsake) installs alongside the original. It has no account system. Both GitHub and F-Droid builds have no internet or installation permission. For updates, use the same distributor you installed from.

**[Version 3.2.3](https://github.com/parvgotnerfed-dev/KeepSake-FOSS/releases/tag/v3.2.3)** · Android 8.0+ · `io.github.parvgotnerfed_dev.keepsake.foss`

[Terms of service](TERMS_OF_SERVICE.md) · [Privacy policy](PRIVACY.md)

## New in 3.2.3

- **On this day** appears beside Recent memories only when earlier years have matching journal entries or milestones. It follows your journal day and excludes the vault.
- In **Settings → Sync and Backup → Encrypted backups**, set up daily or weekly local backups. Choose a folder and keep your passphrase safe. The first copy runs immediately. Android schedules later copies and may delay them. Use **Restore** with the saved .kps file and passphrase.
- After deleting a journal page, tap **Undo** within eight seconds to recover the saved page and its attachments. Locking the vault ends Undo for private pages. Milestones keep their existing recovery options.

## Also in 3.2.2

- Tap **Remind me** in **Settings → Preferences → Daily check-in** to show or hide the time, topics, test button and Android alert settings. Check-ins rearm when you reopen KeepSake. A delayed check-in can still arrive during the same journal day. Completed topics are skipped and tests do not use up the daily reminder.
- Journal and Milestones have separate searches. Tap **Your timeline** to collapse it. Choose **Cyberpunk**, **Neon skyline** or **Midnight ink** under Appearances.
- Long-press a task to edit it or set its priority, including from the widget panel. Open the bin in To-do or Milestones to restore deleted items. Deleted to-dos stay local and are excluded from backups.
- **Preferences → Allow screenshots and screen recording** controls capture for app and quick entry windows. Capture is allowed by default.

## Using KeepSake

- **Preferences → Always keep music on** lets you choose a track that repeats while KeepSake is open. Pause or choose Silent to turn this off. Tap **My day ends at** to use the 24-hour dial or type a time.
- In **Appearances → App icons**, Calculator, Weather and Files change your launcher label and icon. They leave Android settings and widgets identifiable. Use app lock for privacy.
- In **Aa**, select **Ink** or **Highlight**, drag around the wheel, adjust brightness and tap **Apply**.
- Tap **Recent memories** or its arrow to fold or expand your entries. Insights shows the active streak beside the month. Tap **Preview my Wrapped** for this quarter.
- Type `/` on a new line or after a space to open writing commands. Choose lists, a block quote, a divider, headings, indentation, alignment or files. Keep typing to leave a literal slash. **Aa** opens the font and size menus.
- Titles wrap to three visible lines with a 240-character limit. Photos and files appear at the cursor. Drag the handle above a card, or place the cursor first, tap the handle and choose **Move to cursor**. Choose **Write below** to resume writing under a card. Older attachments start below the original text.
- Open **Settings → Appearances** for UI skins, backgrounds, app icons and reduced motion. **Preferences** includes the 24-hour day boundary, app lock and removal of an empty vault’s PIN. **Sync and Backup → Encrypted backups** lets you export and restore a passphrase-protected snapshot manually. **About KeepSake** contains the privacy policy, terms of service and licenses. Donations are on the main Settings page.

- Open **My Day**, write, then tap **Save**. Pick a mood and tags if you like. The vault is in the top bar. Find your quarterly review in **Insights**.
- Add **My Day**, **To-do** and **Add milestone** from **Settings → Add homescreen widgets** or the Android widget picker. Tap **+** to add an item. Tap a task to toggle it or a milestone to edit or delete it. The gear adjusts each widget’s background from 0% to 100%. Tasks use bold text directly on the widget, with a shadow at low opacity. Both lists follow your journal day and are hidden by app lock. Vault entries stay private. For formatted notes and attachments, use the full editor. If your existing Milestones widget has room only for a count, tap it for the list or resize it to two rows.
- Turn on **Settings → Preferences → Lock KeepSake** for device authentication. Android 11+ offers strong biometrics or screen credentials. Earlier versions use Android screen credentials.
- The vault uses its own 6–16 digit PIN. Choose a long, unpredictable one. A fifth failed attempt starts a one-minute delay. Further failures double the delay up to a day. A successful unlock clears it. There is no automatic deletion. **A lost vault PIN means permanent loss of vault contents**, even from backups.

## Backups and migration

In the original KeepSake app, export an encrypted local .kps backup. Keep the passphrase and vault PIN. Install this app, open **Settings → Sync and Backup → Encrypted backups → Restore**, select the file and verify your entries before removing the old app. Restore replaces the destination journal. Make a separate backup of any existing entries first. Formats 1 and 2 are supported.

**Download readable ZIP** exports UTF-8 text, JSON, original attachments, tasks, wallpaper and settings. Vault content is excluded by default. This ZIP is unencrypted and intended for use outside KeepSake. Use .kps to restore. App lock settings stay on the device.

## Build from source

Install JDK 17, Android SDK Platform 36 and Build Tools 36.0.0. Point ANDROID_HOME to the SDK, then run the following commands.

```sh
./gradlew testDebugUnitTest assembleRelease
node tests/logic.test.js
# Optional UI tests with Python Playwright and an installed Chromium browser
CHROMIUM=/usr/bin/chromium python3 tests/ui.py
```

The unsigned APK is under app/build/outputs/apk/release/. There is no API key, signing credential, Google mobile service or proprietary SDK to configure. Google Maven hosts the open-source Android build plugin and AndroidX artifacts. The application has no runtime dependency on Play Services.

## F-Droid

The repository contains the Gradle project, a pinned wrapper, a [build recipe](fdroid/io.github.parvgotnerfed_dev.keepsake.foss.yml) for fdroiddata and English Fastlane metadata. The recipe pins the tested source revision, including the icon and six phone screenshots. The screenshots show the app’s journal interface with fictional sample entries. F-Droid reviews and signs its own builds. A GitHub-signed APK and an F-Droid-signed APK may require a backup, uninstall and restore to switch between them.

## Project information

[Privacy](PRIVACY.md) · [Support KeepSake](donation.md) · [Apache-2.0](LICENSE) · [Third-party notices](NOTICE)

Edit donation.md to update the donation page. After changing notices or privacy text, run `python3 tools/legal.py` to refresh the in-app copy. Never include journal entries, backups, screenshots containing personal information or signing files in bug reports.
