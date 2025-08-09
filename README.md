<h1 align="center">Octo</h1>
<div align="center">
    An unofficial FLOSS <a href="https://octopus.energy" target="_blank" rel="noopener noreferrer">Octopus Energy</a> agile tariff monitor built with privacy in mind
</div>
<br />
<div align="center">
    <img src="https://ci.codeberg.org/api/badges/13136/status.svg" alt="CI Status" align="center" />&nbsp;
    <img src="https://shields.rbtlog.dev/simple/dev.bg.octo?style=flat-square" alt="Reproducibility" />
</div>

## About
Octo is aimed at users who want a friendly way to see their electricity data, without sacrificing privacy.

The official app contains non-free dependencies which are unideal for those wanting libre software. [Exodus Privacy Report](https://reports.exodus-privacy.eu.org/en/reports/energy.octopus.octopusenergy.android/latest/)

Octo only uses dependencies licensed under permissive or copyleft licenses & at most requires 5 permissions (only `INTERNET` required for basic functionality).

## Features
- [x] See half-hourly agile prices
- [x] See usage (needs API key)
- [x] Price notifications (local or ntfy)
- [x] Calculate cheapest time to run an appliance
- [x] Home screen widgets

## Installation
<div>
    <a href="https://apt.izzysoft.de/fdroid/index/apk/dev.bg.octo" rel="noopener noreferrer" target=_blank><img src="./assets/IzzyOnDroidButtonGreyBorder.svg" height="100" alt="Get it on IzzyOnDroid"></a>&nbsp;&nbsp;&nbsp;
    <a href="https://codeberg.org/bg443/Octo/releases" rel="noopener noreferrer" target=_blank><img src="./assets/Codeberg.svg" height=100 alt="Get it on Codeberg" /></a>
    <a href="https://codeberg.org/bg443/Octo/releases.rss" rel="noopener noreferrer" target=_blank><img src="./assets/RSS.svg" width=128 height=100 alt="Follow with RSS" /></a>
    <a href="https://github.com/ImranR98/Obtainium" rel="noopener noreferrer" target="_blank"> <img src="./assets/Obtainium.png" alt="Get it on Obtainium" /></a>
</div>

## Setup
See [setup](./docs/setup.md)

## Screenshots
<div align="center">
<img src="fastlane/metadata/android/en-US/images/phoneScreenshots/1.jpg" alt="" loading="lazy" width="30%" />
<img src="fastlane/metadata/android/en-US/images/phoneScreenshots/2.jpg" alt="" loading="lazy" width="30%" />
<img src="fastlane/metadata/android/en-US/images/phoneScreenshots/3.jpg" alt="" loading="lazy" width="30%" />
</div>

## Privacy
### Network Requests
Octo is required to talk to Octopus' API in order to get tariff data, which is fetched from:
- https://api.octopus.energy

Requests to the Octopus API are kept to a minimum (1 per ~24h) as the app utilises a multi-tiered cache.

If you choose to use [ntfy](https://ntfy.sh/) as your notification delivery method, Octo will make network requests to your chosen ntfy instance.

Providing an API key will let you see your usage, and a network request is issued for each time period (day, week, etc.), but subsequently cached until trimmed.

Octo makes no other network requests.

### Permissions
Octo requires the following permissions:
- `INTERNET` - required to talk to the Octopus Energy API & configured ntfy instance (optional)
- `POST_NOTIFICATIONS` - >= API 33 (Android 13/Tiramisu) requires this to send notifications
- `SCHEDULE_EXACT_ALARM`/`USE_EXACT_ALARM` - required to schedule notifications when you use the local notification provider
- `RECEIVE_BOOT_COMPLETED` - note: this is [not enabled](./app/src/main/AndroidManifest.xml#L72) by default, but will [enable itself](./app/src/main/java/dev/bg/octo/ui/screens/settings/SettingsScreen.kt#L189) when you enable local notification provider as alarms do not persist through a reboot

## License
<img src="./assets/GPLv3_Logo.svg" height=100 />
<br>

Octo is Free Software [licensed](./LICENSE) under the copyleft GNU GPL v3 License.