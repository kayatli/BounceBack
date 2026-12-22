# Privacy and permissions

BounceBack has no account, advertising, analytics or internet permission. The app reads installed accessibility service names, capabilities, connection status and shortcut assignments to display choices, detect conflicts and check switches. This information can reveal accessibility needs.

## What stays on the phone

- Private preferences store setup progress, appearance of screen readers in the list, speech and focus choices, and shortcut history used to restore assignments. BounceBack remembers the service identifier of the last connected screen reader on this device for recovery. Clearing app data or uninstalling BounceBack removes that record. A pending switch stores service identifiers, a recovery deadline and the phone’s restart count. BounceBack uses that count to discard unfinished switches after a restart.
- Android stores volume, enabled accessibility services and shortcuts separately. The app asks Android to exclude its private data from backup. Removing app data can erase the history needed to restore shortcuts. Unassign shortcuts inside BounceBack before removing it.
- Android diagnostic logs may include switch outcomes and screen reader names. Avoid posting raw device logs.

## What other services can receive

The active screen reader can read the interface. Self-voicing sends spoken text to the selected Android speech engine, which may use online features. Review that engine’s privacy settings.

Copy prompt places the displayed prompt on the system clipboard. You choose whether to paste it into another service. BounceBack does not contact an artificial intelligence service. Never send an assistant your unlock code, passwords, authorization keys or device identifiers.

## Device permissions

- **Modify audio settings** supports the optional volume restoration described in the [user guide](GUIDE.md#volume-on-opening). Changes persist outside the app.
- **Write secure settings** is optional and broad. The current implementation writes the enabled accessibility services list and specific shortcut or Pixel Quick Tap fields. Android does not restrict the grant to just these fields. Grant it only to a trusted build. Switching on a screen reader activates a separate accessibility service with its own access to your device.

## After setup

- **Recommended.** If you enabled **Allow from this source** just to install BounceBack, you can [turn it off for your browser or file manager](GUIDE.md#install-bounceback). BounceBack stays installed.
- **Recommended.** Turn off **USB debugging** when you no longer need it. BounceBack does not need a debugging connection for everyday use.
- **Required for automatic switching.** Leave **Write secure settings** granted to BounceBack while you use automatic mode. You can [remove the permission](GUIDE.md#turn-off-automatic-switching) to return to manual mode.
