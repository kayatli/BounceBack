package org.accessible.bounceback;

// Deliberately decline binding. This test fixture cannot receive accessibility events.
public final class Unavailable extends android.app.Service {
    @Override public android.os.IBinder onBind(android.content.Intent intent) { return null; }
}
