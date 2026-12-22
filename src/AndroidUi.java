package org.accessible.bounceback;

import android.graphics.Insets;
import android.os.Build;
import android.view.View;
import android.view.Window;
import android.view.WindowInsets;
import android.view.WindowInsetsController;
import android.view.accessibility.AccessibilityNodeInfo.CollectionInfo;
import android.view.accessibility.AccessibilityNodeInfo.CollectionItemInfo;
import android.view.accessibility.AccessibilityManager;
import android.widget.LinearLayout;
import android.widget.TextView;

final class AndroidUi {
    private AndroidUi() {}

    // A polite live region speaks without moving accessibility focus off the button.
    static void showStatus(LinearLayout screen, String message, MainActivity activity) {
        showStatus(screen,message,activity,R.drawable.ic_info);
    }

    static void showStatus(LinearLayout screen, String message, MainActivity activity, int icon) {
        Status status = addStatus(screen, activity, icon);
        publishStatus(status, message);
        status.clearAfterTimeout();
    }

    static void showSwitching(LinearLayout screen, MainActivity activity) {
        // The result replaces this line, even if startup takes longer than a normal notice.
        Status status = addStatus(screen, activity, R.drawable.ic_info);
        status.setImportantForAccessibility(View.IMPORTANT_FOR_ACCESSIBILITY_NO);
        status.setText(activity.getString(R.string.switching));
    }

    static View recoveryStatus(LinearLayout screen, String message, MainActivity activity, int icon) {
        Status status = addStatus(screen, activity, icon);
        // Initial focus already includes this message. A live region would read it twice.
        status.setImportantForAccessibility(View.IMPORTANT_FOR_ACCESSIBILITY_NO);
        status.setText(message);
        status.clearAfterTimeout();
        return status;
    }

    private static Status addStatus(LinearLayout screen, MainActivity activity, int icon) {
        View last = screen.getChildAt(screen.getChildCount() - 1);
        if (last instanceof Status) screen.removeView(last);
        Status status = new Status(screen);
        if (icon == R.drawable.ic_error) activity.errorSymbol(status);
        else if (icon == R.drawable.ic_warning) activity.warningSymbol(status);
        else activity.symbol(status, icon);
        status.setTextColor(icon == R.drawable.ic_info ? activity.accent : activity.fg);
        screen.addView(status, new LinearLayout.LayoutParams(-1, -2));
        return status;
    }

    static void publishStatus(TextView status, String message) {
        status.setAccessibilityLiveRegion(View.ACCESSIBILITY_LIVE_REGION_POLITE);
        status.setText(message);
    }

    private static final class Status extends TextView implements Runnable {
        Status(LinearLayout screen) {
            super(screen.getContext());
            setTextSize(18);
        }

        void clearAfterTimeout() {
            int delay = getContext().getSystemService(AccessibilityManager.class)
                .getRecommendedTimeoutMillis(3000, AccessibilityManager.FLAG_CONTENT_TEXT);
            postDelayed(this, delay);
        }

        @Override public void run() {
            if (getParent() instanceof LinearLayout) ((LinearLayout)getParent()).removeView(this);
        }

        @Override protected void onDetachedFromWindow() {
            removeCallbacks(this);
            super.onDetachedFromWindow();
        }
    }

    static void useDarkIcons(Window window) {
        window.getDecorView().post(() -> {
            WindowInsetsController controller = window.getInsetsController();
            if (controller == null) return;
            int flags = WindowInsetsController.APPEARANCE_LIGHT_STATUS_BARS
                    | WindowInsetsController.APPEARANCE_LIGHT_NAVIGATION_BARS;
            controller.setSystemBarsAppearance(flags, flags);
        });
    }

    static void padContent(View view, WindowInsets insets, int edge, int top, int bottom) {
        Insets bars = insets.getInsets(WindowInsets.Type.systemBars()
                | WindowInsets.Type.displayCutout() | WindowInsets.Type.ime());
        view.setPadding(edge + bars.left, top + bars.top, edge + bars.right, bottom + bars.bottom);
    }

    static CollectionInfo controlList(int count) {
        if (Build.VERSION.SDK_INT >= 35) {
            return new CollectionInfo.Builder().setRowCount(count).setColumnCount(1)
                    .setHierarchical(false).build();
        }
        return CollectionInfo.obtain(count, 1, false);
    }

    static CollectionItemInfo controlRow(int row) {
        if (Build.VERSION.SDK_INT >= 33) {
            return new CollectionItemInfo.Builder().setRowIndex(row).setRowSpan(1)
                    .setColumnIndex(0).setColumnSpan(1).setHeading(false).setSelected(false).build();
        }
        return CollectionItemInfo.obtain(row, 1, 0, 1, false, false);
    }
}
