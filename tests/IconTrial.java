package org.accessible.bounceback;

import android.app.Activity;
import android.app.Instrumentation;
import android.content.Context;
import android.graphics.Bitmap;
import android.graphics.Canvas;
import android.graphics.Color;
import android.graphics.drawable.AdaptiveIconDrawable;
import android.graphics.drawable.Drawable;
import android.os.Build;
import android.os.Bundle;
import android.util.Base64;
import java.io.ByteArrayOutputStream;

// Render the packaged resource with the device launcher mask, without opening a screen.
public final class IconTrial extends Instrumentation {
    @Override public void onCreate(Bundle args) { start(); }

    private static void render(Drawable icon, int size, String name, Bundle result) {
        Bitmap bitmap = Bitmap.createBitmap(size, size, Bitmap.Config.ARGB_8888);
        icon.setBounds(0, 0, size, size);
        icon.draw(new Canvas(bitmap));
        for (int y : new int[]{36, 64}) {
            if (bitmap.getPixel(size / 2, size * y / 100) != 0xff00634f)
                throw new AssertionError("Missing speech bubble at " + size);
        }
        if (bitmap.getPixel(size / 2, size / 2) != Color.WHITE)
            throw new AssertionError("Missing white crossbar");
        ByteArrayOutputStream data = new ByteArrayOutputStream();
        bitmap.compress(Bitmap.CompressFormat.PNG, 100, data);
        result.putString(name, Base64.encodeToString(data.toByteArray(), Base64.NO_WRAP));
    }

    @Override public void onStart() {
        Bundle result = new Bundle();
        try {
            Context context = getTargetContext();
            AdaptiveIconDrawable icon = (AdaptiveIconDrawable)context.getPackageManager()
                .getApplicationIcon(context.getPackageName());
            if (Build.VERSION.SDK_INT >= 33 && icon.getMonochrome() == null)
                throw new AssertionError("Missing monochrome mark");
            render(icon, 512, "large", result);
            render(icon, 48, "small", result);
            render(icon, 32, "tiny", result);
            AdaptiveIconDrawable square = (AdaptiveIconDrawable)context.getDrawable(R.mipmap.ic_launcher);
            Bitmap bitmap = Bitmap.createBitmap(720, 720, Bitmap.Config.ARGB_8888);
            Canvas canvas = new Canvas(bitmap);
            square.setBounds(0, 0, 720, 720);
            for (Drawable layer : new Drawable[]{square.getBackground(), square.getForeground()}) {
                layer.setBounds(-180, -180, 900, 900);
                layer.draw(canvas);
            }
            ByteArrayOutputStream data = new ByteArrayOutputStream();
            bitmap.compress(Bitmap.CompressFormat.PNG, 100, data);
            result.putString("square", Base64.encodeToString(data.toByteArray(), Base64.NO_WRAP));
            result.putString("icon", "PASS");
            finish(Activity.RESULT_OK, result);
        } catch (Throwable failure) {
            result.putString("failure", failure.toString());
            finish(Activity.RESULT_CANCELED, result);
        }
    }
}
