package org.accessible.bounceback;

import android.os.Bundle;
import android.os.SystemClock;

// Simulate only the failed handoff. The real reader stays connected throughout.
public final class RecoveryPreview extends MainActivity {
    @Override public void onCreate(Bundle state) {
        super.onCreate(state);
        if (Recovery.allowed(this)) throw new IllegalStateException("Preview requires isolation");
        shortcuts.visible = false;
    }

    @Override boolean automaticAvailable() { return true; }

    @Override void switchNow(String from, String id) {
        Recovery.dismiss();
        Recovery.success = false;
        if (from == null || from.isEmpty() || !Recovery.connected(this, from)) {
            error = "For this test, open BounceBack with one screen reader active.";
            render();
            return;
        }
        // Enter the production verification phase without writing Android settings.
        long deadline = SystemClock.elapsedRealtime() + Recovery.TIME;
        Recovery.prefs(this).edit().clear().putString("from", from).putString("to", id)
            .putString("restoring", from).putInt("boot",Recovery.bootCount(this)).putLong("until", deadline).apply();
        render();
        android.content.Context app = getApplicationContext();
        Recovery.handler.postDelayed(() -> Recovery.check(app, deadline, false), 1000);
    }
}
