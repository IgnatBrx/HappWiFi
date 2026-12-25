![HappWiFi for Android 12 and later](docs/horizon.svg)

# HappWiFi

HappWiFi turns HAPP VPN off when you join your home Wi-Fi and back on when you switch to mobile data or another Wi-Fi network. This is useful if your home router already handles VPN traffic.

You need Android 12 or later and [HAPP](https://happ.info/) with a working connection. Keep your subscription and server settings in HAPP. HappWiFi is an independent project and requires no root access, Shizuku or MacroDroid.

## Downloads

| Build | Interface | Installation |
| --- | --- | --- |
| [1.2 preview APK](https://github.com/IgnatBrx/HappWiFi/raw/refs/heads/main/download/HappWiFi-1.2-preview.apk) | English and Russian, automatic | Separate app named **HappWiFi 1.2** with mobile fallback support |
| [1.1 preview APK](https://github.com/IgnatBrx/HappWiFi/raw/refs/heads/main/download/HappWiFi-1.1-preview.apk) | English and Russian, selected automatically by Android | Installs separately with its own settings |
| [1.0 APK](https://github.com/IgnatBrx/HappWiFi/raw/refs/heads/main/download/HappWiFi-1.0.apk) | Russian | Previous release |

**Run automation in only one version at a time.** Each preview has a separate package, temporary signing key and independent settings. Add your home networks again after installation.

## Set up version 1.2

1. Connect to your home Wi-Fi and turn on the VPN manually in HAPP.
2. Open **Home networks**. Tap **+ Current** or type one Wi-Fi name per line. If your router uses different names for each band, add both. Tap **Save**.
3. Tap **Turn on**. On first use, confirm the HAPP test only if HAPP is your only VPN. **The test disconnects your VPN and leaves it off.** Wait about 10 seconds for the result.
4. Tap **Turn on** again. Enable location services and grant precise location access while using the app so Android can provide the Wi-Fi name. Tap **Turn on** again if prompted.
5. Check that the top-right badge says **On**. Switch to mobile data and back to home Wi-Fi. Press and hold the VPN status card to review the event log.

The badge shows whether automation is running. The card shows the VPN state reported by Android. Tap **Turn off** to stop automation before editing networks.

## Network rules

| Network change | Default behavior |
| --- | --- |
| Join a saved home network with validated Internet access | Turn VPN off after 2.5 seconds |
| Switch to mobile data or another Wi-Fi network outside the home list | Turn VPN on after 5 seconds |
| Switch between saved home networks | Keep the current VPN state |
| Android switches to mobile data while Wi-Fi remains connected | Turn VPN on after 5 seconds |
| Lose connectivity or encounter an unreadable Wi-Fi name | Send no command |

Version 1.2 checks the default network reported by Android. If a VPN reports both Wi-Fi and cellular transports and the route is unclear, the app waits before disconnecting. Hold the status card to check for **Mobile data · Wi-Fi still connected** in the log.

A manual change stays in effect until you cross the home network boundary or restart automation. If the VPN state does not change within 12 seconds of a command, automation stops to avoid repeated toggles.

## Limits and privacy

- **Only save trusted, distinctive network names.** Matching uses the exact, case-sensitive Wi-Fi name (SSID). An unrelated network with the same name can also cause the VPN to disconnect.
- Traffic can travel outside the VPN during transitions. HappWiFi does not check server availability or block traffic when the VPN is down.
- Android reports the system VPN state. Use only HAPP and keep HappWiFi inside the VPN if you use split tunneling.
- Restart automation after a reboot, update or force stop. If monitoring stops unexpectedly, check your phone's background activity restrictions.
- HappWiFi runs a foreground service and uses no Internet permission, analytics or location coordinates. The local log holds up to 200 events and may include home network names, timestamps, VPN state and screen lock status. You can clear the log. Remove private details before [reporting an issue](https://github.com/IgnatBrx/HappWiFi/issues). Never post subscription links.

## Compatibility

HappWiFi uses an unofficial HAPP widget command that may change between versions. An earlier build worked with HAPP 4.13.0 (`su.happ.proxyutility`), including while the screen was locked. The app also supports testing `com.happproxy`. See [AutoVPN Trigger](https://github.com/pathetixx/autovpn-trigger) for background on this approach.

## Build and test on Windows

Install JDK 17, Android SDK Platform 35 and Build Tools 35. Set `ANDROID_HOME` to the SDK directory and run these commands from the project root in PowerShell.

```powershell
javac --release 8 -encoding UTF-8 -d checks src/Rule.java src/History.java Test.java
java -ea -cp checks local.home.happwifi.Test
.\build.ps1 -Sdk $env:ANDROID_HOME
```

The script creates `HappWiFi.apk` using the regular package name. On the first build it generates a local signing key. Keep `local.p12` and `local.pass` private and backed up. Android requires the original signing key for in-place updates.

## APK checksums

| Version | SHA-256 |
| --- | --- |
| 1.2 preview | `a424bc42e0688b84b3d7df5c11790f94ea0ac0465d540bf9d1161cee987a218d` |
| 1.1 preview | `c38c0840c0861e40aa4ac804aa57ef00ffeb52531ed02a07de7c755d6e446740` |
| 1.0 | `410569b0863daabfe8b47bd605727d778d949282eeff9646184644522a98b88a` |
