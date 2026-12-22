# BounceBack user guide

**English** · [About BounceBack](README.md) · [Help translate BounceBack](CONTRIBUTING.md#translate-bounceback)

BounceBack is an open-source Android app that allows users to switch screen readers quickly and easily. When a different screen reader is selected in automatic mode, BounceBack turns off the current screen reader and activates the new one immediately. This is particularly useful when one screen reader works better than another in a specific app. BounceBack can also help users recover from a loss of speech through its built-in self-voicing and speech recovery features.

## Features

- **One shortcut for multiple screen readers.** Open BounceBack and choose from a list without having to remember a separate gesture for each screen reader.
- **Automatic switching.** In automatic mode, selecting a different screen reader turns off the current one and starts the one you chose.
- **Speech recovery.** If the selected screen reader fails to start, BounceBack tries to restore your previous screen reader.
- **Self-voicing.** When touch exploration is off, BounceBack reads its menus aloud so you can navigate even when no screen reader is running.
- **Automatic unmuting.** When you open BounceBack, it can restore muted media volume to about 65%. It also checks separate accessibility volume when an enabled service requests it.

## Table of contents

- [Quick start](#quick-start)
- [Compatibility](#compatibility)
- [Install and open](#install-and-open)
- [Switch screen readers](#switch-screen-readers)
  - [Automatic mode](#automatic-mode)
  - [Manual mode](#manual-mode)
- [Navigate with self-voicing](#navigate-with-self-voicing)
  - [Which voice does BounceBack use?](#which-voice-does-bounceback-use)
- [Enable automatic switching](#enable-automatic-switching)
- [Settings](#settings)
- [Manage screen readers](#manage-screen-readers)
- [Launch shortcuts](#launch-shortcuts)
- [Volume on opening](#volume-on-opening)
- [Recovering speech](#recovering-speech)
  - [If a screen reader fails to start](#if-a-screen-reader-fails-to-start)
  - [If self-voicing fails](#if-self-voicing-fails)
- [Frequently asked questions](#frequently-asked-questions)
- [Troubleshooting and removal](#troubleshooting-and-removal)
  - [I cannot hear BounceBack](#i-cannot-hear-bounceback)
  - [My screen reader is missing](#my-screen-reader-is-missing)
  - [Automatic switching is not working](#automatic-switching-is-not-working)
  - [My shortcut does not work](#my-shortcut-does-not-work)
  - [My volume is still muted](#my-volume-is-still-muted)
  - [My phone does not appear on the computer](#my-phone-does-not-appear-on-the-computer)
  - [Turn off automatic switching](#turn-off-automatic-switching)
  - [Remove BounceBack](#remove-bounceback)

## Quick start

Automatic switching lets you choose a screen reader from the list and switch immediately. You need a trusted computer, a data cable and permission to change protected Android settings. Read [Privacy and permissions](PRIVACY.md) before granting access.

**Before you start**, test a separate shortcut that turns on a working screen reader. [Volume restoration](#volume-on-opening) is on by default and may make other audio audible, including through headphones.

1. [Download BounceBack for Android](https://github.com/kayatli/BounceBack/releases/download/v1.0.0/BounceBack-1.0.0-release.apk), [install it](#install-bounceback) and open it from your app list.
2. On the welcome screen, choose a launch shortcut if you want one. Select **Next**.
3. Follow the [computer setup instructions](#set-up-with-android-debug-bridge) to grant the permission.
4. In BounceBack, select **Check permissions**. Look or listen for “Permission granted. Automatic switching is ready.” Select **Next**, then **Finish**.
5. Choose a different screen reader from the list. BounceBack turns off the current screen reader and starts the one you chose.

**If you cannot complete setup**, choose **Skip setup** to use [manual mode](#manual-mode). You can select **Set up automatic switching** from the screen reader list later.

## Compatibility

- **Phone.** BounceBack requires Android 11 or later. The available shortcuts and names of Android settings vary by phone.
- **Screen readers.** Install the screen readers you want to use. BounceBack looks for spoken feedback and touch exploration. Automatic switching checks that the new screen reader connects and requests touch exploration. Touch exploration lets you move a finger across the screen to hear what is under it.
- **Self-voicing.** BounceBack needs a working Android text-to-speech engine to speak when touch exploration is off.

Testing has focused on a Pixel 9 Pro running Android 17 with TalkBack, Backtalk and SandFly. On that phone, we verified that BounceBack restored TalkBack when a test service refused to connect. We also verified that manual mode opened the main Accessibility screen. We have not verified direct navigation to an individual screen reader’s settings on a physical phone. Android can report a successful connection even when you cannot hear speech.

If you use another phone or screen reader, [tell us how it works for you](CONTRIBUTING.md#report-a-problem).

## Install and open

### Install BounceBack

1. Open the BounceBack installation file using your browser or file manager.
2. If Android asks for permission to install apps from this source, choose **Settings**. Turn on **Allow from this source** for the browser or file manager you used. Only do this if you trust the installation file.
3. Return to the installation screen and choose **Install**.

**Recommended after installation.** If you turned on **Allow from this source** just to install BounceBack, open Android settings and search for **Install unknown apps**. Choose the same browser or file manager and turn off **Allow from this source**. BounceBack stays installed.

### Open BounceBack

1. Open **BounceBack** from your app list.
2. **Optional.** Choose a [launch shortcut](#launch-shortcuts) on the welcome screen. The options depend on your phone.
3. Choose **Next** and follow the instructions to [enable automatic switching](#enable-automatic-switching). On the final screen, choose **BounceBack settings** to explore your options or **Finish** to open the screen reader list.

If you cannot set up automatic switching now, choose **Skip setup** to use [manual mode](#manual-mode). This keeps any shortcut you chose.

## Switch screen readers

You can explore the list without starting a switch. Choose the screen reader marked **Active** to hear its status. Focus stays on that button.

### Automatic mode

Choose a different screen reader. BounceBack immediately turns off the current screen reader and starts the one you chose. Once the new screen reader connects, BounceBack closes quietly.

While the switch is in progress, BounceBack pauses its own speech and ignores further button presses. Use Android **Back** to request recovery if needed. If speech does not return, see [Recovering speech](#recovering-speech).

### Manual mode

1. Choose a screen reader in BounceBack.
2. If BounceBack asks whether to open Android Accessibility settings, choose **Open settings**. BounceBack’s own voice stops when you leave the app. If you need speech in Android settings, choose **Cancel** and turn on a screen reader first.
3. If the main **Accessibility** screen opens, find and choose the screen reader you selected in BounceBack. If you already see the settings for that screen reader, continue to the next step.
4. Turn on the new screen reader. Once you hear it speaking, turn off the previous screen reader.
5. Use **Back** to return to BounceBack.

Android can restrict direct access to an individual screen reader’s settings. That is why you may need to choose the screen reader again in **Accessibility**.

## Navigate with self-voicing

When your screen reader is running with touch exploration, use its usual gestures. When touch exploration is off, BounceBack uses Android’s text-to-speech engine to speak inside the app. This is called **self-voicing**.

- **Explore** by sliding one finger across the screen.
- **Move forward** by swiping right. Swipe left to move back one item.
- **Repeat** the current item by tapping once.
- **Activate** the current control by double-tapping anywhere.
- **Go back** by swiping down and then left in one movement. You can also scrub left, right and left with two fingers.
- **Exit** by choosing **Close** or going back from the screen reader list. Speech and hints stop.

You can swipe to headings, instructions and warnings to hear them again. On the welcome screen, swipe left from the first option to hear the instructions and left again for the heading.

When you reach a control, BounceBack tells you its name, what it does and its position in the list. For example, you might hear “Vibration, switch, on, 4 of 7.”

### Which voice does BounceBack use?

BounceBack currently includes English only. Self-voicing keeps your preferred voice if it speaks the language shown in BounceBack. If it needs another voice, BounceBack first looks for an offline voice in the same language, starting with your region. If none is available, it tries a voice in that language that requires an internet connection.

For translated versions, if no matching voice is available, BounceBack looks for an English voice, preferring one that works offline. If it finds one, it announces the change once and uses English for both the menus and speech for that session. It checks again the next time you open the app. When your screen reader takes over, BounceBack returns to the usual interface language.

BounceBack does not download voices or change your phone’s language or preferred voice.

## Enable automatic switching

**Required for automatic switching.** You need a trusted computer, a data cable and permission to change protected Android settings. Manual mode works without them.

Choose **Next** on the welcome screen. If you already skipped setup, choose **Set up automatic switching** from the screen reader list.

**Important.** The permission called `WRITE_SECURE_SETTINGS` lets BounceBack change protected Android settings beyond screen reader selection. Android [reserves this permission for system use](https://developer.android.com/reference/android/Manifest.permission#WRITE_SECURE_SETTINGS). The computer setup worked on our test phone, but your phone may refuse the request. If so, use manual mode. Read [privacy and permissions](PRIVACY.md) and grant the permission only to a build you trust.

### Optional help from an artificial intelligence assistant

Choose **Copy prompt** under the **Prompt** heading. Paste the text into an assistant you trust and review it before sending. BounceBack never sends it for you. You can also copy the prompt here.

> Help me set up automatic switching in BounceBack, the Android screen reader switcher. Use Android Debug Bridge to grant android.permission.WRITE_SECURE_SETTINGS to org.accessible.bounceback. Guide me through each step, help me verify the permission, and explain how I can turn off USB debugging afterward.

### Set up with Android Debug Bridge

#### Prepare your computer

Download [Android SDK Platform-Tools](https://developer.android.com/tools/releases/platform-tools) for your computer. Extract the files and open a terminal in the folder containing `adb`.

#### Prepare your phone

Settings names and locations vary by phone. Use the search feature in Android settings if you cannot find an option.

1. Find **Build number** in Android settings. It is usually under **About phone** or **Software information**. Activate it seven times to enable [Developer options](https://developer.android.com/studio/debug/dev-options). Unlock your phone if asked.
2. Find **Developer options** and turn on **USB debugging**.
3. Keep your screen reader on. Connect only the phone you want to set up, using a data cable. Unlock it and approve debugging only for your trusted computer.

#### Grant the permission

Use the commands for your computer. Run the first command on its own. **Only run the second command if the first lists just your phone with the status `device`.** If you see `unauthorized` or no device, see [Troubleshooting and removal](#troubleshooting-and-removal).

##### Windows PowerShell

```powershell
.\adb.exe devices
.\adb.exe shell pm grant org.accessible.bounceback android.permission.WRITE_SECURE_SETTINGS
```

##### macOS or Linux

```sh
./adb devices
./adb shell pm grant org.accessible.bounceback android.permission.WRITE_SECURE_SETTINGS
```

#### Finish setup

1. Return to BounceBack and choose **Check permissions**. If Android closed the app, open it again.
2. Listen for “Permission granted. Automatic switching is ready.” If permission was not granted, you can [check the setup](#automatic-switching-is-not-working) or continue in manual mode.
3. Disconnect the cable. If you are still in the setup screens, choose **Next**, then **Finish**.

**Recommended for security.** Turn off **USB debugging** when you no longer need it. If you enabled **Developer options** only for this setup, you can turn those off too. These steps are optional. BounceBack checks its permission to change settings, so it does not need an ongoing debugging connection.

**Required for automatic switching.** Keep the **Write secure settings** permission granted to BounceBack. [Removing this permission](#turn-off-automatic-switching) returns the app to manual mode.

## Settings

- **Self-voicing speed** changes the app’s speech rate. Choose **System default** to use the Android rate.
- **Self-voicing hints** are on by default. Action hints follow speech after a short pause. Turning them off keeps labels, roles, states and positions audible.
- **Restore muted volume to 65%** controls [volume on opening](#volume-on-opening).
- **Vibration** controls feedback when opening BounceBack and activating controls. Android haptic preferences also apply.
- **Opening focus** starts on **Close** by default. Choose **Active screen reader** to start on its button when available. Leaving Settings previews your choice.
- **Manage screen readers** controls [which services appear](#manage-screen-readers).
- **BounceBack launch shortcut** opens [shortcut setup](#launch-shortcuts).

## Manage screen readers

Open **Settings** in BounceBack and choose **Manage screen readers**. Check a service to show it in the list. Clear its checkbox to hide it. Hiding a running screen reader leaves it on.

BounceBack refreshes the list each time you open or return to the app. It uses the names Android provides. If two services have the same name, BounceBack shows their identifiers to help you tell them apart.

If a screen reader is missing, look for it under **Manage screen readers**. BounceBack automatically lists services that support both spoken feedback and touch exploration. Adding another service to the list does not give it those features.

## Launch shortcuts

A launch shortcut opens BounceBack. Using it again while a menu is open closes the app. If a switch is in progress, BounceBack continues checking the new screen reader.

### Choose a shortcut

1. In BounceBack, open **Settings** and choose **BounceBack launch shortcut**.
2. Choose an option your phone offers. You may see an accessibility button, a swipe gesture, both volume buttons or a double-tap on the back of your phone.
3. Review the current assignment before you make a change. Keep a separate shortcut that turns on a screen reader directly.
4. Follow the instructions, then try the shortcut on your phone.

If BounceBack detects an existing assignment, review the warning before continuing. Choose **Cancel** to leave the shortcut unchanged.

- **Share shortcut**, when offered, keeps the existing choices and adds BounceBack. Android may show a menu. The double-tap shortcut on the back of the phone cannot be shared in BounceBack.
- **Replace assignment** assigns the shortcut to BounceBack alone. Avoid replacing your only way to turn on a screen reader.

### If setup opens Android settings

BounceBack needs the automatic switching permission to change shortcut assignments directly. If you see manual instructions, choose **Settings** and follow the steps on your phone. Test the shortcut yourself. **Try again** checks whether BounceBack can now set up the shortcut automatically.

Direct setup of a separate swipe gesture requires Android 16 or later and depends on your phone.

If no shortcuts are available, you can always open BounceBack from your app list.

### Add a Quick Settings tile

On supported phones running Android 13 or later, choose **Add Quick Settings tile** and follow the prompts. If that button is missing, open Android’s Quick Settings, choose the option to edit tiles and look for BounceBack.

### Remove a shortcut

Choose the shortcut. If **Unassign** is available, use it to restore a matching saved assignment or remove BounceBack from the shortcut. If the assignment has changed, review it again first.

If **Unassign** is missing, use **Settings** to change the assignment in Android. To remove a Quick Settings tile, edit the tiles in Android’s Quick Settings panel.

## Volume on opening

**Restore muted volume to 65%** is on by default. To turn it off, open **Settings** in BounceBack.

When you open BounceBack, it checks media volume. If the sound is muted or the volume is zero, BounceBack tries to raise it to the level closest to 65%. BounceBack also checks [separate accessibility volume](https://developer.android.com/reference/android/accessibilityservice/AccessibilityServiceInfo#FLAG_ENABLE_ACCESSIBILITY_VOLUME) when an enabled accessibility service requests it.

- Volume that is already above zero and unmuted stays as it is.
- The new level stays in effect after you leave BounceBack. Other audio may become audible, including through headphones.
- BounceBack does not directly adjust ringtone, alarm, notification or call volume.

Some phones limit which volume controls apps can change. If sound stays muted, check the volume controls in Android settings.

## Recovering speech

If you need speech right away, use the shortcut you set up to turn on your screen reader directly.

### If a screen reader fails to start

BounceBack waits up to 12 seconds for the selected screen reader to connect. If it fails, BounceBack tries to turn the previous screen reader back on.

If no screen reader was active, BounceBack can try the last screen reader it remembers using on this phone. It skips that screen reader if it is hidden, uninstalled or the one that just failed.

BounceBack checks the restored connection for up to another 12 seconds. It then stops trying. Android may delay these checks. A screen reader can connect without producing audible speech.

When recovery succeeds, BounceBack reports which screen reader failed to start and which one is active again. If it cannot confirm recovery, it shows a warning or error. The message clears automatically. BounceBack tries to keep focus on the button you chose if it is still available.

### If self-voicing fails

BounceBack retries its own speech once. If that fails, choose **Retry speech** to restart BounceBack’s voice. This does not turn a screen reader on or off. Standard touch controls remain available.

## Frequently asked questions

### Do I need a computer?

You need a trusted computer to set up automatic switching or remove its permission later. If you do not have access to a computer, you can use [manual mode](#manual-mode).

### Does BounceBack require root access?

No. Neither switching mode requires root access.

### Can I use BounceBack without a screen reader running?

Yes. When touch exploration is off, [self-voicing](#navigate-with-self-voicing) reads BounceBack’s menus aloud. It stops when you leave BounceBack.

### Does BounceBack need an internet connection?

BounceBack works offline. Your chosen speech engine may need an internet connection for some voices.

### What happens if a screen reader fails to start?

In automatic mode, BounceBack tries to restore the previous screen reader. If you need speech immediately, use your independent screen reader shortcut. See [Recovering speech](#recovering-speech) for details.

### Will BounceBack change my existing shortcuts?

Choosing a screen reader leaves your shortcuts alone. If you set up a launch shortcut, review the [assignment options](#choose-a-shortcut) before saving. Some shortcuts can only be replaced or left unchanged.

### Can I turn off USB debugging after setup?

Yes. BounceBack does not need USB debugging during normal use. Keep **Write secure settings** granted if you want automatic switching.

### Does BounceBack collect personal information?

BounceBack has no account, advertising, analytics or internet permission. It reads accessibility service information and saves settings on your phone, including the last connected screen reader for recovery. See [Privacy and permissions](PRIVACY.md) for what stays on your phone and what your speech engine can receive.

## Troubleshooting and removal

### I cannot hear BounceBack

1. If you need speech immediately, use the shortcut that turns on your screen reader directly.
2. Check whether a screen reader is running. When touch exploration is on, BounceBack relies on that screen reader for speech.
3. Check [media and accessibility volume](#my-volume-is-still-muted) and whether sound is going to headphones or a connected speaker.
4. If **Retry speech** appears, choose it to restart self-voicing. If you still hear nothing, check the selected text-to-speech engine in Android settings.

### My screen reader is missing

1. Check that the screen reader is installed and appears in Android Accessibility settings.
2. In BounceBack, open **Settings** and choose **Manage screen readers**.
3. Check the box beside the screen reader. Use **Back** to return to the list.

If the screen reader is still missing, [report the problem](CONTRIBUTING.md#report-a-problem) with the screen reader name and version.

### Automatic switching is not working

If BounceBack opens Android settings when you choose a screen reader, check whether the main screen says “You are in manual mode.”

1. Choose **Set up automatic switching**, then **Check permissions**.
2. If permission was not granted, follow [Enable automatic switching](#enable-automatic-switching). If your phone refuses the permission, use manual mode.
3. If permission was granted but the screen reader fails to start, check whether you can turn it on in Android Accessibility settings. Keep your independent shortcut available.

### My shortcut does not work

1. Open BounceBack from your app list.
2. Choose **Settings**, then **BounceBack launch shortcut**. Check which shortcut is assigned.
3. If BounceBack offers manual setup, follow the instructions in Android settings. Return to BounceBack and choose **Try again**.
4. Test the shortcut. If it still does not work, choose another available shortcut or use your app list.

### My volume is still muted

1. In BounceBack settings, check that **Restore muted volume to 65%** is on.
2. Close BounceBack and open it again. Moving between menus does not trigger the volume check.
3. If sound stays muted, adjust media volume in Android settings. If your phone has a separate accessibility volume, check that too. Some phones restrict which volume controls an app can change.

### My phone does not appear on the computer

Unlock your phone and look for a USB debugging prompt. If it is missing, check the data cable and your computer’s USB driver. See [Android Debug Bridge connection instructions](https://developer.android.com/tools/adb). If your phone does not allow the permission, you can still use manual mode.

### Turn off automatic switching

Wait until any switch has finished. Repeat the [computer setup steps](#set-up-with-android-debug-bridge). In the second command, replace `grant` with `revoke`. Disconnect the cable and reopen BounceBack to use manual mode. We recommend turning off USB debugging when you no longer need it.

### Remove BounceBack

Keep a separate shortcut to a working screen reader. Before uninstalling BounceBack, [unassign its shortcuts](#remove-a-shortcut) so it can restore the previous assignments.
