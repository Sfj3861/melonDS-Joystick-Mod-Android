# Persistent Android release signing

Android only accepts an APK as an update when it is signed with the same signing certificate as the installed app. A new random CI key on every build is therefore suitable only for test builds.

## Create the permanent key once

Run this on a trusted computer with a Java JDK installed:

```bash
keytool -genkeypair -v \
  -keystore melonds-release.keystore \
  -alias melonds \
  -keyalg RSA -keysize 3072 -validity 10000 \
  -dname "CN=melonDS Joystick Mod"
```

When prompted, choose a strong password and enter the **same password** for the keystore and the key. Keep the keystore file and password in a secure backup. If the keystore is lost, future APKs cannot update installations signed with it.

## Add the GitHub Actions secrets

Convert the keystore file to one line of Base64:

- Linux: `base64 -w 0 melonds-release.keystore`
- macOS: `base64 < melonds-release.keystore | tr -d '\n'`
- PowerShell: `[Convert]::ToBase64String([IO.File]::ReadAllBytes("melonds-release.keystore"))`

In the repository, open **Settings → Secrets and variables → Actions**, then create these repository secrets:

| Secret | Value |
|---|---|
| `MELONDS_KEYSTORE` | The one-line Base64 output |
| `MELONDS_KEYSTORE_PASSWORD` | The password used for both the keystore and key |

The signing alias must remain `melonds`. Never commit the keystore, its password, or the Base64 output to the repository, and never send them in a chat or issue.

## How CI uses the key

- Pull requests and feature branches use disposable test keys and do not publish releases.
- Builds from `master` use the persistent key when both secrets are configured.
- Release publication is disabled until the persistent key is available.
- Keep this key for the lifetime of the app. Replacing it breaks in-place updates for existing installations.
