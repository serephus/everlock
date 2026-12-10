# Everlock

Everlock is a minimalist, Everforest-themed Android client for TTLock smart locks.
It signs in with a normal TTLock account, lists the eKeys shared with that account,
and unlocks locks over Bluetooth using TTLock's SDK.

> No credentials are committed to this repository. TTLock client credentials are
> injected at build time; the resulting APK contains them, so publish source — not
> APKs built with your real credentials.

## Configuration

Get `client_id` / `client_secret` from your app at <https://cnopen.ttlock.com>.
Inject them at build time, either as environment variables:

```console
TTLOCK_CLIENT_ID=... \
TTLOCK_CLIENT_SECRET=... \
nix run .#apk
```

or in the gitignored `local.properties`:

```properties
TTLOCK_CLIENT_ID=...
TTLOCK_CLIENT_SECRET=...
TTLOCK_BASE_URL=https://cnapi.ttlock.com/
```

You can also pass Gradle properties (`-PTTLOCK_CLIENT_ID=...`). Precedence is
environment → Gradle property → `local.properties` → dummy placeholder. Without
credentials the app builds but login reports a configuration error.

The “回调地址” on cnopen is a server-side event webhook, not an OAuth redirect URI,
and is not needed for this mobile-only app.

## Toolchain

| Component | Version |
| --- | --- |
| JDK | 21 |
| Gradle | 9.9.3 (nixpkgs `gradle_9`) |
| Android Gradle Plugin | 9.2.1 |
| Kotlin | 2.4.21 |
| compileSdk / targetSdk | 37.1 / 37 |
| minSdk | 26 |
| Compose BOM | 2025.12.01 |

There is no Gradle wrapper. Everything runs the Gradle from this flake, so nothing
is downloaded from `services.gradle.org`. Keep `platformVersions` /
`buildToolsVersions` in `flake.nix`, `gradle/libs.versions.toml` and
`app/build.gradle.kts` (`compileSdk`, `buildToolsVersion`) in sync when bumping
any of these.

## Common commands

Inside `nix develop`:

```console
gradle assembleDebug         # build the debug APK
gradle bundleRelease         # build the release AAB (for Google Play)
gradle installDebug          # install on a connected device/emulator
gradle lintDebug
gradle testDebugUnitTest
```

Or through the flake apps (they locate the repo root, so they work from any
subdirectory):

```console
nix run .#build-debug                # assembleDebug, copy to ./everlock-debug.apk
nix run .#build-release              # assembleRelease, copy to ./everlock-release.apk
nix run .#build-bundle               # bundleRelease, copy to ./everlock-release.aab
nix run .#install-debug              # build, install, launch on the connected phone
nix run .#install-release            # build, re-sign, install, launch (see Signing)
nix run .#install-release -- --pkcs11  # ... re-signed with a YubiKey
nix run .#sign -- --pkcs11           # re-sign an APK or AAB with a YubiKey
nix run .#publish -- --pkcs11        # build, sign and upload the AAB to Play
nix run .#lint
nix run .#test
nix run .#clean
```

The build apps take an optional output path, e.g.
`nix run .#build-release -- /tmp/everlock.apk`. `.#apk` builds the debug APK
(and is the default app, so `nix run .` does too); `.#release`, `.#bundle` and
`.#install` remain as aliases for `build-release`, `build-bundle` and
`install-debug`.

## App bundle (AAB)

Google Play takes an Android App Bundle (`.aab`) instead of an APK, and lets
Play generate split APKs per device:

```console
nix run .#build-bundle               # bundleRelease, copy to ./everlock-release.aab
```

The raw output is `app/build/outputs/bundle/release/app-release.aab`. The AAB is
signed by Gradle with the `release` signing config when `keystore.properties`
exists, otherwise with the debug key (see [Signing](#signing)); Play rejects an
AAB signed with the debug key. To sign (or re-sign) it with your own keystore or
a YubiKey, pass it to the same signer used for APKs:

```console
nix run .#sign -- ./everlock-release.aab              # local keystore
nix run .#sign -- --pkcs11 ./everlock-release.aab     # YubiKey
```

To check an AAB locally, use `bundletool` to turn it into APKs:

```console
bundletool build-apks --bundle=app/build/outputs/bundle/release/app-release.aab \
  --output=/tmp/everlock.apks --mode=universal
```

## Publishing to Google Play

`nix run .#publish` builds the bundle, signs it with your key and uploads it
through the Play Developer API, so the YubiKey never leaves your machine and no
signing key is needed in CI:

```console
nix run .#publish -- --pkcs11                          # internal, completed
nix run .#publish -- --pkcs11 --status draft           # park it as a draft
nix run .#publish -- --pkcs11 --track production \
  --status inProgress --fraction 0.1 --release-name 1.2.0
nix run .#publish -- --pkcs11 --no-build ./everlock-release.aab
```

It runs `bundleRelease`, re-signs the AAB (removing Gradle's debug signature),
uploads it and updates the chosen track. The `versionCode` is taken from the
upload response, so bump it in `app/build.gradle.kts` for every release — the API
rejects duplicates.

Options: `--track` (`internal` default, `alpha`, `beta`, `production`),
`--status` (`completed` default, `draft`, `inProgress`, `halted`), `--fraction`,
`--release-name`, `--package`, `--no-build`, plus the signer flags `--pkcs11`,
`--alias`, `--slot`, `--lib`.

### One-time setup

1. In a Google Cloud project, enable the **Google Play Android Developer API**.
2. Create a **service account** and a JSON key for it.
3. In the Play Console, go to **Users and permissions**, invite the service
   account's email and grant release permissions (admin, or "Release to testing
   tracks" plus "Release apps to production"). Permissions can take a while to
   propagate.
4. Save the JSON key as `~/.config/everlock/play-service-account.json` with mode
   `600`, or point `PLAY_SERVICE_ACCOUNT` / `--service-account` at it.
5. The app must already exist in the Play Console — the API cannot create a new
   app, so the first AAB has to be uploaded manually once.

> The apps shell out to Gradle outside the Nix sandbox. Nixpkgs no longer provides
> `buildGradleAndroidApplication`, and a reproducible offline Gradle build would
> require vendoring every Maven artifact.

## NixOS notes

The dev shell exports
`GRADLE_OPTS=-Dorg.gradle.project.android.aapt2FromMavenOverride=$ANDROID_HOME/build-tools/37.0.0/aapt2`
because the aapt2 binary that AGP downloads from Maven is built for generic Linux
and cannot run on NixOS.

If you invoke Gradle outside the dev shell (for example from Android Studio, which
also needs to be pointed at the Nix Gradle instead of a wrapper), set the same
property yourself.

## Emulator

```console
nix develop .#emulator
avdmanager create avd -n everlock -k "system-images;android-37.0;google_apis_playstore;x86_64"
emulator -avd everlock
```

The emulator shell is only exposed on x86_64 hosts. Hardware acceleration needs
`/dev/kvm` (add your user to the `kvm` group on NixOS).

## Project identity

- Package / applicationId: `dev.serephus.everlock`
- Root project: `everlock` (`settings.gradle.kts`)
- App name: `Everlock` (`app/src/main/res/values/strings.xml`)

TTLock-specific classes (`TtlockConfig`, `TtlockApi`, `TtlockRepository`,
`TtlockBleUnlocker`) intentionally keep the TTLock name because they wrap the
TTLock platform/SDK.

## Dependencies

All versions are in `gradle/libs.versions.toml`. Add an entry there and reference
it as `libs.<alias>` in `app/build.gradle.kts`. Dependabot updates Gradle,
GitHub Actions and Nix inputs weekly.

## Repository settings

The flake also declares the GitHub repository itself through
[nixit](https://github.com/serephus/nixit) (`githubRepositories.everlock`):
description, topics, merge/auto-merge policy, rulesets and Actions defaults. The
repository is configured as **public** because no secrets are committed. The `pr`
ruleset requires a status check named `build`, which is why the CI job carries that
exact name.

## Signing

Debug builds work out of the box with the SDK's debug key. For release builds
create `keystore.properties` in the project root (gitignored) if you want Gradle
to sign them:

```properties
storeFile=release.jks
storePassword=...
keyAlias=...
keyPassword=...
```

Without it, `assembleRelease` and `bundleRelease` fall back to the debug key. That
is fine for local testing but not for publishing.

`nix run .#install-release` always re-signs the built APK with your own key
before installing it, so the debug-key fallback is replaced:

- by default with `~/.android/everlock-release.keystore` (created on first use,
  password `everlockapp`, override with `EVERLOCK_KEYSTORE` /
  `EVERLOCK_KEYSTORE_PASSWORD`), or
- with a PKCS#11 token such as a YubiKey when `--pkcs11` is passed.

Re-sign an existing APK or AAB without installing:

```console
nix run .#sign -- [--pkcs11] [APK|AAB]
```

Without an argument it signs `app/build/outputs/apk/release/app-release.apk`.
APKs go through `apksigner`; AABs are JARs, so they go through `jarsigner`
(Play's v1 JAR signature). The kind is inferred from the `.aab` extension, and
any signature Gradle already put on the bundle is removed before re-signing.
The PIN is prompted for and passed to the signer through the environment, so it
never shows up in `ps` or your shell history. `EVERLOCK_PKCS11_PIN` (e.g. from
`pass`), `EVERLOCK_PKCS11_LIB`, `EVERLOCK_PKCS11_SLOT` and
`EVERLOCK_PKCS11_ALIAS` can be set for scripting.

### YubiKey

The signing key lives in PIV slot `9c` (Digital Signature). Once per key:

```console
ykman piv keys generate --pin-policy once --algorithm RSA2048 9c pubkey.pem
ykman piv certificates generate --subject "CN=Everlock" 9c pubkey.pem
```

Then check what the token sees and sign:

```console
nix run .#sign -- --list
nix run .#sign -- --pkcs11 app/build/outputs/apk/release/app-release.apk
nix run .#sign -- --pkcs11 app/build/outputs/bundle/release/app-release.aab
nix run .#install-release -- --pkcs11
```

Android and Play accept RSA 2048/3072/4096 and EC P-256 keys; a P-384/P-521 key
cannot sign APKs or AABs. Use PIN policy `once` (not `always`) because Java's
PKCS#11 provider cannot re-enter the PIN for every signature. If signing fails
with `CKR_USER_NOT_LOGGED_IN`, regenerate the key with `--pin-policy once`.

On NixOS the token needs pcscd (`services.pcscd.enable = true`); the dev shell
provides `pcsc_scan`, `pkcs11-tool` and `ykman`. If touch policy is `always`,
touch the key once per signature scheme while it blinks.

## Layout

```text
flake.nix                  # devShells (default, emulator), apps, GitHub repo settings
flake.lock                 # nixpkgs, flake-utils, nixit pins
app/build.gradle.kts       # Android module, signing, dependencies
gradle/libs.versions.toml  # version catalog
app/src/main/kotlin/       # Compose UI (MainActivity, EverlockApp, screens, theme)
app/src/test/              # JVM unit tests
```
