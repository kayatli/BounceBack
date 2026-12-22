package org.accessible.bounceback;

import android.content.ComponentName;
import android.content.Intent;
import android.provider.Settings;
import android.view.View;
import android.widget.Button;
import android.widget.LinearLayout;
import android.widget.TextView;
import java.util.Set;

// Reader selection and the handoff to Android Accessibility settings.
final class ReaderMenu {
    private static final int MISSING=R.string.reader_missing;
    private final MainActivity a;
    private String returnReader = "";
    String manualReader = "";

    ReaderMenu(MainActivity activity) {
        a = activity;
    }

    boolean manualPending() {
        return !manualReader.isEmpty();
    }

    String manualLabel() {
        if (!manualPending()) return null;
        ServiceCatalog catalog = new ServiceCatalog(a);
        if (catalog.visible.contains(manualReader)) return catalog.label(manualReader);
        manualReader = "";
        a.error = a.getString(MISSING);
        return null;
    }

    void showManual(String label) {
        String id = manualReader;
        a.page(a.getString(R.string.manual_title));
        a.info(a.getString(R.string.manual_speech_warning));
        a.info(a.getString(R.string.manual_find, label));
        a.symbol(a.primaryButton(a.getString(R.string.open_settings), () -> openSettings(id)), R.drawable.ic_open_in_new);
        a.button(a.getString(R.string.cancel), a::back);
    }

    void cancelManual() {
        returnReader = manualReader;
        manualReader = "";
        a.render(true);
    }

    private void openSettings(String id) {
        manualReader = "";
        returnReader = id;
        ComponentName component = ComponentName.unflattenFromString(id);
        if (component == null || !new ServiceCatalog(a).visible.contains(id)) {
            a.error = a.getString(MISSING);
        } else {
            Intent details = new Intent("android.settings.ACCESSIBILITY_DETAILS_SETTINGS")
                .putExtra(Intent.EXTRA_COMPONENT_NAME, component.flattenToString());
            if (a.launchSettings(details)) return;
            if (a.launchSettings(new Intent(Settings.ACTION_ACCESSIBILITY_SETTINGS))) return;
            a.error = a.getString(R.string.accessibility_unavailable);
        }
        a.render();
    }

    private static final int UNCLEAR=R.string.reader_unclear;

    private void feedback(String message) {
        TextView text = a.info(message);
        a.errorSymbol(text);
        if (a.explore) {
            // Reserve the full message height while the reader list regains focus.
            // Reassigning identical text during that focus change can go unheard.
            text.setVisibility(View.INVISIBLE);
            text.postDelayed(() -> {
                if (!text.isAttachedToWindow()) return;
                text.setText("");
                text.setVisibility(View.VISIBLE);
                AndroidUi.publishStatus(text, message);
            }, 500);
        }
    }

    private LinearLayout pendingScreen;
    private ServiceCatalog beforeSwitch;

    private void keepList(LinearLayout screen, ServiceCatalog catalog) {
        pendingScreen = screen;
        beforeSwitch = catalog;
    }

    // Keep the original buttons attached while the user waits. Never request
    // focus on another row just to announce that recovery succeeded.
    boolean updateInPlace(boolean waiting) {
        if (pendingScreen == null) return false;
        LinearLayout screen = pendingScreen;
        if (waiting && screen.isAttachedToWindow()) {
            if (!a.busy) AndroidUi.showSwitching(screen, a);
            return true;
        }
        pendingScreen = null;
        ServiceCatalog old = beforeSwitch;
        beforeSwitch = null;
        if (!screen.isAttachedToWindow() || !a.readerActive() || Recovery.notice == null
                || !a.automaticAvailable()) return false;
        ServiceCatalog now = new ServiceCatalog(a);
        if (!old.visible.equals(now.visible) || !old.labels.equals(now.labels)
                || !old.active().equals(now.active()) || !now.consistent(current(now), true)) return false;
        AndroidUi.showStatus(screen, Recovery.notice.text(a), a,
            Recovery.urgent ? R.drawable.ic_error : R.drawable.ic_warning);
        Recovery.dismiss();
        return true;
    }

    void show(LinearLayout screen) {
        a.text(a.getString(R.string.app_name), true);
        a.intro = "";
        ServiceCatalog catalog = new ServiceCatalog(a);
        Set<String> active = catalog.active();
        String from = current(catalog);
        boolean consistent = catalog.consistent(from, a.explore);
        if (!a.error.isEmpty()) {
            feedback(a.error);
            a.error = "";
        }
        if (!Recovery.focusReader.isEmpty()) returnReader = Recovery.focusReader;
        if (Recovery.notice == null && consistent && a.explore && catalog.exploring.contains(from) && catalog.visible.contains(from))
            Recovery.remember(a, from);
        if (!a.automaticAvailable()) a.guide.manualOptions();
        else if (!consistent) a.info(a.getString(UNCLEAR));

        int start = a.buttons.size();
        boolean focusActive = !catalog.visible.contains(returnReader)
            && active.size() == 1 && !a.opensAtTop();
        for (String id : catalog.visible) {
            boolean on = active.contains(id);
            String name = catalog.label(id);
            int row = a.buttons.size();
            if (id.equals(returnReader) || (on && focusActive)) a.index = row;
            a.button(on ? a.getString(R.string.active_label, name) : name, name, on,
                () -> select(screen, id, from, consistent, on));
            if (on) {
                Button button = a.buttons.get(row);
                a.symbol(button, R.drawable.ic_check_circle);
                button.setTag(MainActivity.Kind.ACTIVE);
                a.value(button, a.getString(R.string.state_active));
            }
        }
        returnReader = "";
        a.groupControls(start, a.buttons.size());
        if (catalog.visible.isEmpty())
            a.info(a.getString(R.string.no_readers));
        a.button(a.getString(R.string.settings), R.drawable.ic_settings, a::openSettings);
    }

    private String current(ServiceCatalog catalog) {
        try {
            return catalog.current(Recovery.raw(a));
        } catch (IllegalArgumentException invalid) {
            return null;
        }
    }

    private void select(LinearLayout screen, String id, String from, boolean consistent, boolean wasActive) {
        // A reader may have changed outside BounceBack while the list was open.
        ServiceCatalog now = new ServiceCatalog(a);
        if (now.active().contains(id)) {
            String message = a.getString(R.string.already_active, now.label(id));
            AndroidUi.showStatus(screen, message, a);
            if (!a.explore) a.announce(message);
        } else if (wasActive || !now.visible.contains(id)) {
            if (!now.visible.contains(id)) a.error = a.getString(MISSING);
            returnReader = id;
            a.render();
        } else if (!a.automaticAvailable()) {
            Recovery.dismiss();
            if (a.readerActive()) openSettings(id);
            else {
                manualReader = id;
                a.render();
            }
        } else if (!consistent) {
            a.announce(a.getString(UNCLEAR));
        } else {
            if (a.explore) keepList(screen, now);
            a.switchNow(from, id);
        }
    }
}
