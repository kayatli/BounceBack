# Contributing to BounceBack

- [Report a problem](#report-a-problem)
- [Submit a change](#submit-a-change)
- [Translate BounceBack](#translate-bounceback)
- [Development build](#development-build)
- [Isolated device checks](#isolated-device-checks)
- [Accessibility and compatibility checklist](#accessibility-and-compatibility-checklist)
- [Release checklist](#release-checklist)

## Report a problem

Use the [bug report template](.github/ISSUE_TEMPLATE/bug_report.md) to describe what happened. Include the BounceBack version, phone model, Android version, screen reader or self-voicing mode, steps, expected behavior and what you heard or saw. For layout issues include font size, display size, theme and magnification. Redact personal information and service lists. Use [private reporting](SECURITY.md) for security concerns.

## Submit a change

Before changing code, reproduce the issue in an isolated build where possible. Keep unrelated accessibility services and shortcuts intact. Preserve focus order, spoken roles and states. Avoid adding list positions to standalone actions.

Run the [local tests](#development-build) and describe the device checks performed. Distinguish simulated speech and gestures from what a person heard or performed. Never include signing material, device logs, generated APKs or personal settings in a change.

Submit only material you have the right to contribute under GPL-3.0-only.

## Translate BounceBack

English is the source language. To volunteer, open a GitHub issue with the language, region if relevant, and whether you can translate, review or test speech. You can suggest wording for a single message by including the English text, your translation and where you encountered it.

### App and self-voicing

1. Copy [the English strings](res/values/strings.xml) into a new language directory. For example, use `res/values-fr/strings.xml` for French or `res/values-pt-rBR/strings.xml` for Brazilian Portuguese. Remove entries marked `translatable="false"`.
2. Set `speech_language` to the language tag, such as `fr` or `pt-BR`. This helps self-voicing choose a compatible voice. Voice availability depends on the phone.
3. Keep string names, line breaks such as `\n`, and numbered placeholders such as `%1$s` and `%2$d`. Move placeholders as needed for natural speech. Read the comments above the strings for context.
4. Use the full local term for “screen reader” consistently. Keep BounceBack and installed screen reader names unchanged. Read headings, roles, states, positions and instructions aloud together.
5. Run `./tests/CheckTranslations.ps1` in PowerShell 7. The build and GitHub workflow also run this check. Submit a pull request for review by a fluent speaker. Keep incomplete app translations in drafts until all entries are present.

Test on a device using the translation with both a screen reader and self-voicing. Check large text, navigation direction, spoken feedback and the copied prompt. Report any checks you could not run. The [isolated tests](#isolated-device-checks) also simulate expanded text and right-to-left layouts. They cannot judge pronunciation or translation quality.

### User documentation

Translate the [README](README.md) and [user guide](GUIDE.md) in `docs/<locale>/`, for example `docs/fr-FR/GUIDE.md`. Preserve commands, permission names and package identifiers exactly. Match the setup prompt to the translated app. Check heading links, link to the other translated document when available and use `../../` for files in the repository root. Add a link using the language’s own name beside **English** in each corresponding English document and link back to English from the translation.

### Crowdin setup for maintainers

The [Crowdin configuration](crowdin.yml) maps the app strings and both user documents. After publication, connect the GitHub repository to a Crowdin project with English as its source language. Select the target languages, review the [file mappings](https://support.crowdin.com/developer/configuration-file/) and send reviewed translations back as pull requests. Check documentation links and the speech language tag before merging. Keep credentials outside the repository.

## Development build

Use Windows and PowerShell 7. Install a JDK 21 distribution, Android SDK Platform 36 and Build Tools 36.0.0. For device testing install Platform Tools. Set JAVA_HOME to the JDK root and ANDROID_HOME to the SDK root. Build tools, intermediate files and APKs stay inside the checkout in the ignored work and outputs directories.

From the project root run

```powershell
$paths = @{ AndroidSdk = $env:ANDROID_HOME; Jdk = $env:JAVA_HOME }
pwsh -NoProfile -File ./build.ps1 -AndroidSdk $env:ANDROID_HOME -Jdk $env:JAVA_HOME
```

The build runs the local assertion suites, compiles the app and verifies the locally signed APK in ./outputs. Each invocation removes its own temporary build directory when it finishes. It creates a development-only keystore in `./work/reader-sdk` when needed. The preview password is public. Never use that key for distribution. The scripts do not install anything.

For device tests, add the Platform Tools directory to your command search path so PowerShell can run `adb`.

## Isolated device checks

In the same PowerShell session, build the disposable app with

```powershell
./build.ps1 @paths -Target Trial -SeparateTrial
```

This produces `./work/gesture-checks.apk` without audio or secure settings permissions. The example below uses TalkBack with touch exploration on. For [self-voicing](#self-voicing-profile), follow the instructions in that section before running the example. The full UI suite assumes Pixel shortcut support and TalkBack, Backtalk and SandFly installed and visible. Tests take over the foreground. Use a fresh checks installation for each suite. Verify the device serial and check the disposable package is absent first.

```powershell
adb devices
$serial = Read-Host "Test device serial"
$checks = "org.accessible.bounceback.checks.uitest"
$existing = adb -s $serial shell pm list packages $checks
if ($LASTEXITCODE -ne 0 -or $existing) { throw "Check device and existing test package" }
adb -s $serial install ./work/gesture-checks.apk
if ($LASTEXITCODE -ne 0) { throw "Install failed" }
try {
    adb -s $serial shell am instrument -w -e mode reader "$checks/org.accessible.bounceback.ProfileTrial"
} finally {
    adb -s $serial uninstall $checks
}
```

ProfileTrial requires Android 11 or newer. Keep the phone awake and unlocked throughout. The default `reader` mode requires touch exploration. For the UI suite replace ProfileTrial with Trial and omit `-e mode reader`. Check for failure output and the final toggle=PASS. The separate Live and Audio targets are for supervised tests that can interrupt speech or affect device settings. They are outside the default test process.

To run only the language checks, use `adb -s $serial shell am instrument -w -e locales yes "$checks/org.accessible.bounceback.Trial"` in the isolated installation above. Look for `locale_en-XA=PASS`, `locale_ar-XB=PASS` and `locale_fallback=PASS` with no failure. These test languages are compiled only for Trial. The fallback check simulates voice availability and captures speech requests. Confirm actual pronunciation separately with a fluent speaker. Run the full suite in English because it checks exact English wording.

### Self-voicing profile

This test checks whether BounceBack finishes speaking and releases resources each time it closes. It also records memory use and measures how much processor time BounceBack uses while idle.

#### Run the test

1. Use a spare phone with touch exploration already off, working text-to-speech and an independent way to restore spoken access. The test checks this mode before opening BounceBack and leaves accessibility settings unchanged.
2. Follow the [isolated device checks](#isolated-device-checks). Replace only the line inside the `try` block with the following command. Keep the installation and cleanup steps in place.

   ```powershell
   adb -s $serial shell am instrument -w -e mode self "$checks/org.accessible.bounceback.ProfileTrial"
   ```

3. Keep the phone awake and unlocked. Listen to confirm that you can hear the prompts. The test can detect when the speech engine reports completion, but it cannot tell whether the sound was audible.

#### Read the results

Look for `mode=self`, `completedPages=46` and `profile=PASS`. The test opens BounceBack, visits Settings, returns to the main screen and closes the app 15 times. That accounts for 45 spoken pages. One final launch brings the total to 46. Each page allows up to 60 seconds for speech to finish.

Even when the test passes, review these results.

- **Memory.** Check `cycle3`, `cycle9`, `cycle15` and `finalMemory`. The `retained` count shows how many closed screens are still in memory. Investigate if that count keeps rising.
- **Idle processor use.** Compare `cpuMs` with `elapsedMs` during the two 30-second samples. BounceBack is open and silent during `visible` and closed during `closedIdle`. These measurements cover only BounceBack’s process. They exclude external speech services and cannot establish battery drain. See [battery testing](#accessibility-and-compatibility-checklist) for a separate check.

### Supervised interruption and switching

Use a test phone with a working independent way to restore speech. For the handoff check, follow the isolated installation procedure above with touch exploration on. Replace the instrumentation command with the following command.

```powershell
adb -s $serial shell am instrument -w "$checks/org.accessible.bounceback.HandoffTrial"
```

After `reader=PASS`, turn off the screen reader. After `speaking=PASS`, turn it on again. Each stage allows 25 seconds. Check for `returned=PASS` and `settled=PASS`. The test observes the real text-to-speech engine and checks for cleanup after the screen reader returns. It cannot restore a screen reader by itself.

The Live target operates on the installed development app with automatic switching enabled. Use matching development signatures and start with exactly one of TalkBack, Backtalk or SandFly running. All three must be installed and visible. The test visits every directed pair, starting and ending with the original screen reader. Check for all six pairs, no failure and `restored=true`. Verify the actual service and speech independently afterward. Never include the instrumentation packages in a distribution.

### Supervised recovery check

`./build.ps1 @paths -Target RecoveryCheck` builds a separate test package in `work/recovery-check.apk`. The instrumentation actually interrupts the active screen reader for about 12 seconds by choosing a service that refuses to connect. Use a supervised, unlocked test phone with one active screen reader, a verified independent volume shortcut to that screen reader, a connected recovery computer and a matching development signature. The installed BounceBack build needs automatic switching enabled. Keep an independent means of restoring the original screen reader if instrumentation stops.

The test checks for loss of touch exploration, reconnection, a recovery message and a cleared pending switch. An emergency restoration does not count as a pass. Verify the original screen reader and audible speech independently, remove the temporary package `org.accessible.bounceback.recoverycheck` and recheck the shortcuts.

## Accessibility and compatibility checklist

The main test device is a Pixel 9 Pro running Android 17. Reports from other manufacturers and Android versions are especially useful. Keep personal information and raw logs out of public reports.

- [ ] Check that self-voicing starts when touch exploration stops and releases the speech engine when the screen reader returns.
- [ ] Compare matched unplugged idle and navigation sessions with the same screen brightness, screen reader and duration. Capture Android battery estimates and report uncertainty.
- [ ] Test first launch with a new user on a second phone. Verify manual mode before granting permission. Check the automatic setup instructions with and without an artificial intelligence assistant.
- [ ] Listen to permission feedback, opening focus, immediate switching, recovery and Close with TalkBack, Backtalk, SandFly and self-voicing. Record device and version. Verify physical gestures separately.
- [ ] Ask low-vision testers to find the active screen reader, change a setting and cancel the manual-mode prompt. Try increased display size together with large text, full-screen and window magnification, light and dark themes, landscape and a small display. Check that focus stays visible, especially after scrolling and returning.
- [ ] Verify shortcut conflicts, physical activation, unassignment and speech recovery with an independent working shortcut. Use a spare device for disruptive checks.

Record the device, Android version, screen reader version and whether speech was heard. In a failed switch, check the error is announced first, focus stays on the attempted screen reader and the message clears automatically. Include the restore time and whether emergency intervention was needed.

## Release checklist

1. Review changes and increment versionCode and versionName in AndroidManifest.xml. Run the local and device suites and [accessibility and compatibility checks](#accessibility-and-compatibility-checklist). Record the source revision and tool versions.
2. Create an aligned, unsigned app with the following command. This path skips preview signing.

```powershell
./build.ps1 @paths -UnsignedRelease
```

3. Choose a long-term signing identity before publishing. Keep the private key outside this repository with a tested secure backup. A new certificate normally cannot update a preview installation signed with another key. Keep a dedicated test device available and preserve access to speech.
4. Follow [Android app signing](https://developer.android.com/studio/publish/app-signing) and [apksigner](https://developer.android.com/tools/apksigner). On a trusted signing machine supply a separate output path and let the tool prompt for secrets. Set the version to match the manifest.

```powershell
$version = ([xml](Get-Content -Raw ./AndroidManifest.xml)).manifest.versionName
$signer = Join-Path $env:ANDROID_HOME 'build-tools/36.0.0/apksigner.bat'
$unsigned = "./outputs/BounceBack-$version-unsigned.apk"
$signed = "./outputs/BounceBack-$version-release.apk"
if (Test-Path $signed) { throw "Choose an unused output path" }
$store = Read-Host "Path to the release keystore"
& $signer sign --ks $store --out $signed $unsigned
if ($LASTEXITCODE) { throw "Signing failed" }
& $signer verify --verbose --print-certs $signed
if ($LASTEXITCODE) { throw "Verification failed" }
Get-FileHash -Algorithm SHA256 $signed
```

5. Compare the certificate fingerprint with the approved release identity. Verify a fresh installation and an upgrade before distribution. Review APK permissions. Publish the signed app with its checksum, matching complete source including build scripts, GPLv3 license, [user guide](GUIDE.md), known limitations and [changelog](CHANGELOG.md). Exclude preview artifacts and all keys.
6. Configure a private security reporting channel and verify documentation links before announcing a public beta.
