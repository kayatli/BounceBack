package org.accessible.bounceback;
import android.content.*;
import android.content.res.Configuration;

// Apply only to the isolated activity. Leave the phone's font and theme alone.
public class Large extends MainActivity {
    static boolean night;
    static String localeTag;
    boolean automatic;
    String requested;
    @Override boolean automaticAvailable(){return automatic;}
    @Override void switchNow(String from,String id){requested=id;}
    int greetings;
    @Override public boolean dispatchPopulateAccessibilityEvent(android.view.accessibility.AccessibilityEvent event){
        boolean populated=super.dispatchPopulateAccessibilityEvent(event);
        if(event.getText().contains(getString(WELCOME)))greetings++;
        return populated;
    }
    @Override protected void attachBaseContext(Context base){
        Configuration cfg=new Configuration(base.getResources().getConfiguration());
        cfg.fontScale=2f;
        if(localeTag!=null)cfg.setLocale(java.util.Locale.forLanguageTag(localeTag));
        cfg.uiMode=(cfg.uiMode & ~Configuration.UI_MODE_NIGHT_MASK) |
            (night?Configuration.UI_MODE_NIGHT_YES:Configuration.UI_MODE_NIGHT_NO);
        super.attachBaseContext(base.createConfigurationContext(cfg));
    }
}
