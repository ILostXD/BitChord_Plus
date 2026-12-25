<img src="Banner.png" alt="BitChord+ on five screens: an artist page for Don Toliver, two album pages, the player and Essential Albums" width="100%" />

<p align="center">
  <a href="https://github.com/ILostXD/BitChord_Plus/releases/latest"><b>Download for Android</b></a>
  &nbsp;&nbsp;·&nbsp;&nbsp;
  <a href="#your-own-server">Your own server</a>
  &nbsp;&nbsp;·&nbsp;&nbsp;
  <a href="#features">Features</a>
  &nbsp;&nbsp;·&nbsp;&nbsp;
  <a href="https://github.com/ILostXD/BitChord_Plus_Companion">Companion</a>
</p>

<p align="center">
  <a href="https://github.com/ILostXD/BitChord_Plus/releases/latest"><img src="https://img.shields.io/github/v/release/ILostXD/BitChord_Plus?label=release&color=fa233b" alt="Latest release"></a>
  <a href="https://github.com/ILostXD/BitChord_Plus/releases"><img src="https://img.shields.io/github/downloads/ILostXD/BitChord_Plus/total?color=555" alt="Downloads"></a>
  <a href="LICENSE"><img src="https://img.shields.io/github/license/ILostXD/BitChord_Plus?color=555" alt="License"></a>
</p>

BitChord+ is an Android music player built on [BitChord](https://github.com/TeamBitChord/BitChord) by Kushagra Singh. It plays YouTube Music next to your own Navidrome or Subsonic library, on pages that take their colour from the artwork. With the optional [Companion](https://github.com/ILostXD/BitChord_Plus_Companion) service, it can also add music to your server for you.

<table>
  <tr>
    <td width="25%" valign="top"><img src="docs/screenshots/artist.webp" alt="Artist page for Don Toliver with a large portrait, play button and newest album" width="100%" /></td>
    <td width="25%" valign="top"><img src="docs/screenshots/album.webp" alt="ASTROWORLD album page tinted by its cover" width="100%" /></td>
    <td width="25%" valign="top"><img src="docs/screenshots/player.webp" alt="Now Playing screen showing Hi-Res Lossless" width="100%" /></td>
    <td width="25%" valign="top"><img src="docs/screenshots/essentials.webp" alt="Essential Albums on Travis Scott's page" width="100%" /></td>
  </tr>
  <tr>
    <td valign="top"><b>Artist pages</b><br/><sub>Full-height portraits and motion artwork, with the newest or next release up front.</sub></td>
    <td valign="top"><b>Album pages</b><br/><sub>Colour from the cover, plus genre, year and the quality your server holds.</sub></td>
    <td valign="top"><b>Player</b><br/><sub>Animated covers, word-synced lyrics, and light or dark to match the artwork.</sub></td>
    <td valign="top"><b>Essential Albums</b><br/><sub>Apple Music's picks for an artist, where it has them.</sub></td>
  </tr>
</table>

## Your own server

<table>
  <tr>
    <td width="25%" valign="top"><img src="docs/screenshots/requests.webp" alt="Requests page listing albums added to the library" width="100%" /></td>
    <td width="25%" valign="top"><img src="docs/screenshots/request-settings.webp" alt="Request settings for singles and whole albums" width="100%" /></td>
    <td width="50%" valign="top">

Add your Navidrome or Subsonic server under **Sources** and its library, playlists and favourites show up in the app, in up to 24-bit FLAC.

[**BitChord+ Companion**](https://github.com/ILostXD/BitChord_Plus_Companion) runs next to the server and adds:

- **Requests.** Ask for a song or album and it lands in your library. It searches Soulseek, plus Qobuz or deemix if you set them up, lossless by default.
- **A library check.** Before downloading, it compares what you already have and asks when unsure.
- **Pre-Save.** Upcoming albums get a countdown and download on release day.
- **Playlist sync**, with missing songs requested for you.
- **Singles to albums.** Optionally swaps your singles for the album versions, playlists included.
- **Listen Together** on your own server.

In the app, enter the Companion address on your Navidrome source.

</td>
  </tr>
</table>

## Features

<table>
  <tr>
    <td width="33%" valign="top">

**Playback**

- Hi-Res lossless from your server or a module source, YouTube Music as fallback
- Gapless playback and crossfade up to 12 seconds
- Automix (beta) with beat matching
- DLNA / UPnP speakers, TVs and receivers
- Bit-perfect output to a USB DAC
- Offline downloads with metadata
- Local music files
- Speed control, skip silence, sleep timer, equalizer

</td>
    <td width="33%" valign="top">

**Look and feel**

- Animated album covers
- Glass tab bar and controls
- Lock screen player
- Full-screen player on tablets and in landscape
- Blurred, Apple Music or classic album backgrounds
- App icons in glass, clear and neon
- Tab bar and mini player sizes

</td>
    <td width="33%" valign="top">

**Library and accounts**

- Google sign-in for your own recommendations
- Playlist import from Spotify or your server
- Last.fm and ListenBrainz scrobbling
- Discord Rich Presence
- Listen Together with a code
- Filter for AI-generated music
- Replay Year and Google Drive backup

</td>
  </tr>
</table>

## Download

Get the APK from [the latest release](https://github.com/ILostXD/BitChord_Plus/releases/latest). Most phones want **arm64-v8a**; **universal** runs on anything with Android 8 or newer. Your browser or file manager needs permission to install unknown apps.

BitChord+ installs **beside** the original BitChord and updates itself from this repository.

## Based on BitChord

Most of what makes this app good is Kushagra Singh's and the BitChord contributors' work, including the lyrics, Automix and USB DAC engines. Each BitChord release gets merged into BitChord+, and Settings shows which one you are on. This version is based on [BitChord 1.12](https://github.com/TeamBitChord/BitChord/releases/tag/v1.12). If you don't need the server features, use [the original](https://github.com/TeamBitChord/BitChord).

Lyrics animation credit goes to [binimum](https://github.com/binimum/am-lyrics). The AI-music filter uses the [AI-Music-Labeler](https://github.com/oguilleux/AI-Music-Labeler) dataset (MIT). The Automix model is downloaded from BitChord's releases the first time you turn Automix on.

## Disclaimer

BitChord+ is an independent third-party player. It is **not** affiliated with, endorsed by or connected to Google, YouTube or Apple.

- **No media hosting.** BitChord+ does not host or store copyrighted music. It is an interface to local storage, public or signed-in APIs, and servers you run.
- **Your server, your files.** Companion downloads only what you ask for, into your library. You are responsible for making sure that is allowed where you live.
- **Fair use.** Use it for personal and educational purposes, within your local copyright law and YouTube's Terms of Service.

Licensed under [GPLv3](LICENSE), like BitChord. Any distribution must come with the corresponding source under the same license. See the [Google Drive backup privacy policy](PRIVACY.md).
