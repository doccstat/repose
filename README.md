# Repose

Pause a selected work profile and fully reboot an Android phone into **Before
First Unlock (BFU)**. Root enforcement runs independently of the settings app.

- Optional work-profile pause before **Restart** or **Power off** in Android’s power menu.
- Configurable time since the last unlock: always on, scheduled, or both.
- Independent, 24/7 failed-unlock threshold.
- Optional lock-screen panic PIN/password through Vector/LSPosed.
- SMS and HTTPS commands: plain passphrase, signed one-use commands, or both.
- Native Material settings, authenticated notification/Quick Settings controls,
  and credential-redacted diagnostic export.

## Install

Requires Android 13+, ARM64, Magisk or KernelSU, and a device screen lock.
Download **Repose.apk** and **Repose-module.zip** from the same
[release](https://github.com/doccstat/repose/releases/latest), install both, then
open Repose and select **Start root engine**. Choose the monitored user and optional
work profile under **Device and work profile**, then open a timer or security rule.
All triggers start disabled; **Save changes** applies your choices.

For credential-failure monitoring, activate the app's device-admin receiver. It
requests only `watch-login`, not device-owner access or data-wipe permission.
For another user's failures, install and activate the matching APK in that user.
For power-menu actions, authenticated-only unlock timing, biometric failures or a panic credential,
enable Repose's **System UI** scope in Vector/LSPosed and restart the framework.
The app reports hook availability under **Status and permissions**. Power-menu
support requires a System UI menu that uses Android’s status-bar power actions.

A full reboot clears temporary root. Enforcement becomes available again when
root and the module service are restored. A framework-only soft restart is **not
BFU** and is not a reboot action in Repose.

## Rules and controls

**Power menu:** In **Device and work profile**, select your work profile, enable
**Pause before Restart or Power off in the power menu**, then **Save changes**.
Opening or dismissing the menu does nothing. When you choose an action, Repose
checks that the profile is in quiet mode and has stopped before Android restarts
or powers off. **If pausing fails** lets you cancel or continue with that same
action. Without the root engine, the stock menu works normally.

**Any unlock** includes trusted-device unlocks. Credential/biometric-only options
require the hook plus an actual lock-screen dismissal. Screen wakes and storage
unlock restoration never restart a timer. A fresh installation has no timestamp
until it observes a qualifying unlock; framework/module restarts preserve the timer.

Each timer has an explicit duration and “wait until locked” option. Scheduled
windows use time pickers, selectable weekdays and a searchable time-zone list
with a device-zone option. Overnight windows belong to their start day; equal start/end
means 24 hours. Android/Java zone rules resolve DST gaps forward and overlaps to
the earlier offset.

**Snooze** affects both timers. **Skip** affects only the current or next scheduled
window. Failed-unlock and panic triggers bypass both. Profile-pause failure can
abort that attempt or continue to reboot, as selected. A failed attempt does not
disable protection: new triggers work immediately. The same expired timer is
not repeated on each check or when the service restarts; a new qualifying unlock
or the next scheduled window creates a new timer opportunity.

Panic credentials must differ from the real credential and fit the lock-screen
input form: at least four PIN digits or printable-ASCII password characters.
Passphrases received remotely support Unicode. Input is never trimmed, renamed
or normalized. Blank credential fields preserve the saved value; **Remove saved
credential** explicitly removes it on Save after disabling its dependent modes.
Edits stay in the screen until saved; Back offers to discard them. Rotation keeps
an open draft. If Android closes the app, re-enter unsaved credentials or explicitly
choose **Keep saved credentials**.

Enable SMS permission only when using SMS commands. The app does not become the
default SMS app or delete received messages. A plain passphrase can be replayed by
anyone who obtains it; signed commands have persistent one-use protection.
See [remote commands](docs/remote.md) for the sender and LastSignal inbox adapter.

## Diagnostics and builds

Use **Export diagnostics** in the toolbar menu or **Status and permissions**.
The status page also shows hook capabilities and notification access; SMS and
credential-monitoring access are requested beside their rules.
Reports include version, platform,
configuration, hook capabilities, errors and operation results; credentials,
command bodies, device identifiers and inbox URLs are excluded. Export is local
and never uploaded automatically. Root startup failures are also recorded in
`/data/adb/repose/startup.log`.

[Build and test](docs/build.md) · [Language support](docs/i18n.md)
