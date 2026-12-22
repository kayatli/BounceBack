# BounceBack

**English** · [User guide](GUIDE.md) · [Help translate BounceBack](CONTRIBUTING.md#translate-bounceback)

BounceBack lets you switch quickly between screen readers on Android. When you choose a different screen reader in automatic mode, BounceBack turns off your current screen reader and turns on the one you chose.

## Features

- **Rapid switching.** Use a shortcut to open BounceBack and switch directly from the list in automatic mode.
- **Easy to use.** Choose a screen reader from a simple list and adjust a few settings to suit your preferences.
- **Automatic unmuting.** When BounceBack opens, it can restore muted media volume to 65%. It also checks separate accessibility volume when an enabled service requests it.
- **Self-voicing.** When touch exploration is off, BounceBack can read its menus aloud using Android text-to-speech.
- **Speech recovery.** If a screen reader fails to start, BounceBack tries to restart your previous screen reader.

## When BounceBack can help

- One screen reader handles a particular app better. Use a launch shortcut to switch before opening that app.
- Your screen reader stops speaking. If touch exploration is off, BounceBack can read the list aloud so you can choose another screen reader.
- Your phone’s media volume is at zero. Opening BounceBack can restore sound without a trip through Android settings.

## Quick start

You can try manual mode on Android 11 or later without a computer.

**Important.** Keep a separate shortcut to a working screen reader. [Volume restoration](GUIDE.md#volume-on-opening) is on by default and can make other audio audible, including through headphones.

1. [Install BounceBack](GUIDE.md#install-bounceback) on your phone.
2. Open **BounceBack** from your app list.
3. Choose **Skip setup**.
4. Choose a different screen reader.
5. If prompted, choose **Open settings**. Turn on the selected screen reader in Android Accessibility settings. Once you hear it speaking, turn off the previous screen reader.

Self-voicing stops when you leave BounceBack. If you need speech in Android settings, turn on a screen reader before leaving the app.

To switch directly from BounceBack, [enable automatic switching](GUIDE.md#enable-automatic-switching). This optional setup requires a trusted computer and permission to change protected Android settings. Read [privacy and permissions](PRIVACY.md) first.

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
