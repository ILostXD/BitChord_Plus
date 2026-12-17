# BitChord+ Google Drive backup privacy policy

BitChord+ is an independent Android music player maintained through the [BitChord+ project](https://github.com/ILostXD/BitChord_Plus). This policy describes how its optional Google Drive backup feature handles Google user data.

## Data and access

When you connect Google Drive, Google Play services asks for your consent to the `drive.appdata` permission. This restricts access to the app's own hidden folder in your Google Drive. BitChord+ uses the Google Drive API to read your Google account's display name and email address so the app can show which account is connected and keep automatic backups tied to that account.

When backup is enabled, BitChord+ uploads its listening history used by Replay, backup-compatible app settings, and device identifiers, names, timestamps and file hashes used for synchronization. Authentication credentials, sign-in tokens and downloaded music files are excluded from these backups. BitChord+ reads and downloads the corresponding files and their metadata when you sync, view available backups or restore a device. It updates or deletes its own backup files as needed to reconcile listening history or when you remove a backup through the app.

## Use, storage and sharing

The data is used to back up your settings and listening data, restore a device, and combine Replay statistics across devices using the same connected Google account. The selected account information and synchronized copies are stored on your device. Backups are stored in the app's hidden folder in your Google Drive. The app obtains access tokens through Google Play services and sends Drive requests directly to Google over HTTPS. This feature does not send Drive backup contents or its access token to a BitChord+ server or use Google Drive data for advertising or sale.

Google processes and stores your backups according to its own terms and [privacy policy](https://policies.google.com/privacy). Other optional music, account, and server integrations in BitChord+ have separate connection flows.

## Managing and deleting your data

Google Drive backup is optional. Before connecting you can use the player without enabling backup. Set automatic sync to Off to stop scheduled uploads, or use Disconnect to withdraw the app's Google Drive authorization. You can also revoke access in your [Google Account connections](https://myaccount.google.com/connections).

Disconnecting preserves the backup files in your Drive. To delete a device's backup, remove it in the Google Drive backup screen. To remove the app's stored Drive data, open Google Drive on the web and use Settings, Manage apps, then the application's option to delete hidden app data. Local listening data and settings are managed separately on your device.

## Contact

For questions about Google Drive backup or this policy, contact the BitChord+ project at [bitchord-plus-support@googlegroups.com](mailto:bitchord-plus-support@googlegroups.com).
