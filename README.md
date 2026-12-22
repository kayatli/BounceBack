# BounceBack

**English** · [User guide](GUIDE.md) · [Help translate BounceBack](CONTRIBUTING.md#translate-bounceback)

BounceBack is an open-source Android app that allows users to switch screen readers quickly and easily. When a different screen reader is selected in automatic mode, BounceBack turns off the current screen reader and activates the new one immediately. This is particularly useful when one screen reader works better than another in a specific app. BounceBack can also help users recover from a loss of speech through its built-in self-voicing and speech recovery features.

## Features

- **One shortcut for multiple screen readers.** Open BounceBack and choose from a list without having to remember a separate gesture for each screen reader.
- **Automatic switching.** In automatic mode, selecting a different screen reader turns off the current one and starts the one you chose.
- **Speech recovery.** If the selected screen reader fails to start, BounceBack tries to restore your previous screen reader.
- **Self-voicing.** When touch exploration is off, BounceBack reads its menus aloud so you can navigate even when no screen reader is running.
- **Automatic unmuting.** When you open BounceBack, it can restore muted media volume to about 65%. It also checks separate accessibility volume when an enabled service requests it.

## Quick start

Automatic switching lets you choose a screen reader from the list and switch immediately. You need a trusted computer, a data cable and permission to change protected Android settings. Read [Privacy and permissions](PRIVACY.md) before granting access.

**Before you start**, test a separate shortcut that turns on a working screen reader. [Volume restoration](GUIDE.md#volume-on-opening) is on by default and may make other audio audible, including through headphones.

1. [Download BounceBack for Android](https://github.com/kayatli/BounceBack/releases/download/v1.0.0/BounceBack-1.0.0-release.apk), [install it](GUIDE.md#install-bounceback) and open it from your app list.
2. On the welcome screen, choose a launch shortcut if you want one. Select **Next**.
3. Follow the [computer setup instructions](GUIDE.md#set-up-with-android-debug-bridge) to grant the permission.
4. In BounceBack, select **Check permissions**. Look or listen for “Permission granted. Automatic switching is ready.” Select **Next**, then **Finish**.
5. Choose a different screen reader from the list. BounceBack turns off the current screen reader and starts the one you chose.

**If you cannot complete setup**, choose **Skip setup** to use [manual mode](GUIDE.md#manual-mode). You can select **Set up automatic switching** from the screen reader list later.

## Compatibility

BounceBack requires Android 11 or later. Testing has focused on a Pixel 9 Pro running Android 17 with TalkBack, Backtalk and SandFly. Shortcut options vary by phone. See [screen reader requirements and limitations](GUIDE.md#compatibility).

## Help improve BounceBack

BounceBack is an open-source accessibility project. You can help by sharing how it works on your phone, suggesting clearer wording or contributing code. You do not need programming experience to report a problem or suggest an improvement.

- [Read the user guide](GUIDE.md)
- [Find answers to frequently asked questions](GUIDE.md#frequently-asked-questions)
- [Troubleshoot speech, switching and shortcuts](GUIDE.md#troubleshooting-and-removal)
- [Report a problem or contribute](CONTRIBUTING.md)
- [Report a security concern privately](SECURITY.md)
- [Read the changelog](CHANGELOG.md)

## License

BounceBack is licensed under the [GNU General Public License, version 3 only](LICENSE) (GPL-3.0-only).

The internal control icons in `res/drawable/ic_*.xml` are [Google Material Symbols Outlined](https://github.com/google/material-design-icons/tree/master/symbols/web), converted from 24 px SVGs to Android vectors and tinted by the app. They are distributed under the [Apache License 2.0](res/raw/material_symbols_license.txt).
