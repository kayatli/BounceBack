# BounceBack changelog

## 1.0.0

BounceBack lets you switch screen readers quickly on Android 11 and later. In automatic mode, choosing a different screen reader turns off the current one and starts the one you chose. This first release is available in English. See the [user guide](GUIDE.md) for installation and setup.

### Screen reader switching

- Choose a screen reader by its Android service name. A checkmark and the word **Active** identify the current screen reader.
- In automatic mode, choosing a different screen reader starts the switch immediately. If automatic switching is unavailable, use manual mode. BounceBack opens Android Accessibility settings. When self-voicing is active, it explains how to find the selected screen reader before leaving the app.
- Choosing the active screen reader announces its status and keeps focus on the button.
- If a switch fails, BounceBack tries to restore the previous screen reader. When none was active, it can try the last connected screen reader it remembers.
- After a successful recovery, the message names the failed screen reader first and clears automatically. BounceBack tries to keep focus on the button you chose.
- BounceBack discards unfinished switches after a phone restart. Recovery recognizes a screen reader that reconnects just as the waiting period ends.

### Navigation and setup

- When you open BounceBack, it can restore muted volume to about 65%. This option is on by default and can make other audio audible, including through headphones.
- Self-voicing supports touch exploration, spoken headings, adjustable speed, optional hints and a **Retry speech** button if speech fails.
- Self-voicing keeps a compatible preferred voice and favors offline voices when it needs a replacement.
- Setup shows available launch shortcuts and offers Quick Settings tile setup on compatible Android 13 and newer devices.
- **Copy prompt** copies the text under the **Prompt** heading. Self-voicing confirms with “Copied.”
- Controls use scalable Material Symbols alongside text labels. Each icon shares the same navigation stop as its control.

### Known limitations

Testing has focused on a Pixel 9 Pro running Android 17 with TalkBack, Backtalk and SandFly. Shortcut availability and access to individual accessibility settings vary by device. BounceBack checks whether a screen reader connects, but cannot verify audible speech. Keep an independent screen reader shortcut available.

[Report a problem or contribute test results](CONTRIBUTING.md#report-a-problem).
