package org.accessible.bounceback;

import android.app.Activity;
import android.app.Instrumentation;
import android.content.Context;
import android.content.Intent;
import android.os.Bundle;
import android.os.SystemClock;

// Observe a supervised reader interruption. Only the operator changes reader state.
public final class HandoffTrial extends Instrumentation {
    private MainActivity menu;
    private final Bundle results = new Bundle();

    @Override public void onCreate(Bundle args) { start(); }

    private void await(String stage, boolean reader) {
        long start = SystemClock.elapsedRealtime();
        boolean[] matched = {false};
        while (SystemClock.elapsedRealtime() - start < 25000) {
            runOnMainSync(() -> {
                if (!menu.resumed || !menu.hasWindowFocus() || menu.isFinishing()) return;
                if (menu.readerActive() != reader || menu.explore != reader) return;
                matched[0] = reader
                    ? menu.voice == null && !menu.ready && menu.speechTimer == null && menu.pendingHint == null
                    : menu.ready && menu.voice != null && menu.voice.isSpeaking() && menu.speakingId != null;
            });
            if (matched[0]) {
                results.putString(stage, "PASS");
                sendStatus(1, new Bundle(results));
                return;
            }
            SystemClock.sleep(50);
        }
        throw new IllegalStateException("Timed out waiting for " + stage);
    }

    @Override public void onStart() {
        try {
            Context c = getTargetContext();
            if (!c.getPackageName().endsWith(".checks.uitest") || Recovery.allowed(c)
                || c.checkSelfPermission(android.Manifest.permission.MODIFY_AUDIO_SETTINGS) == 0)
                throw new IllegalStateException("Unprivileged checks package required");
            c.getSharedPreferences("options", 0).edit().putBoolean(ShortcutSetup.SEEN, true).apply();
            menu = (MainActivity)startActivitySync(new Intent(c, MainActivity.class)
                .addFlags(Intent.FLAG_ACTIVITY_NEW_TASK));
            await("reader", true);
            await("speaking", false);
            await("returned", true);
            SystemClock.sleep(MainActivity.HINT_DELAY + 500);
            await("settled", true);
        } catch (Throwable failure) {
            results.putString("failure", failure.toString());
        } finally {
            if (menu != null) runOnMainSync(menu::finish);
        }
        finish(results.containsKey("failure") ? Activity.RESULT_CANCELED : Activity.RESULT_OK, results);
    }
}
