# BounceBack changelog

## Unreleased

- Prepared the interface, self-voicing and user documentation for translation. English is the only language included so far.
- Self-voicing checks for a compatible installed voice. If a translated version has no matching voice, BounceBack uses English for both menus and speech for that session. If English is also unavailable, BounceBack offers **Retry speech** after one automatic retry.

The current development build targets Android 11 and later. See the [user guide](GUIDE.md) for installation and setup.

### Screen reader switching

- BounceBack discards unfinished switches after a phone restart. Recovery recognizes a screen reader that reconnects just as the waiting period ends.
- Choose a screen reader by its Android service name. A checkmark and the word **Active** identify the current screen reader.
- In manual mode, BounceBack opens Android Accessibility settings. When self-voicing is active, it explains how to find the selected screen reader before leaving the app. In automatic mode, choosing a different screen reader starts the switch immediately.
- Choosing the active screen reader announces its status and keeps focus on the button.
- If a switch fails, BounceBack tries to restore the previous screen reader. When none was active, it can try the last connected screen reader it remembers.
- After a successful recovery, the message names the failed screen reader first and clears automatically. BounceBack tries to keep focus on the button you chose.

### Navigation and setup

- When self-voicing needs a replacement voice, it prefers one that works offline in the same language.
- Self-voicing supports touch exploration, spoken headings, adjustable speed, optional hints and a **Retry speech** button if speech fails.
- Setup shows available launch shortcuts and offers Quick Settings tile setup on compatible Android 13 and newer devices.
- **Copy prompt** copies the text under the **Prompt** heading. Self-voicing confirms with “Copied.”
- Controls use scalable Material Symbols alongside text labels. Each icon shares the same navigation stop as its control.

### Known limitations

Testing has focused on a Pixel 9 Pro running Android 17 with TalkBack, Backtalk and SandFly. Shortcut availability and access to individual accessibility settings vary by device. BounceBack checks whether a screen reader connects, but cannot verify audible speech. Keep an independent screen reader shortcut available.

[Report a problem or contribute test results](CONTRIBUTING.md#report-a-problem).
