package org.accessible.bounceback;

import android.content.*;
import android.os.Bundle;
import android.widget.TextView;

// ShortcutSetup owns the welcome screen. This guide never grants permissions.
final class PermissionGuide {
    static final String SEEN="securePermissionSeen";
    static final int LABEL=R.string.setup_automatic;
    static final int MANUAL_STEPS=R.string.manual_steps;
    static final int AUTOMATIC_BENEFIT=R.string.automatic_benefit;
    static final int OPEN_SETTINGS=R.string.bounceback_settings;
    static final int AUTOMATIC_HELP=R.string.automatic_help;
    private static final int PERMISSIONS=2, FINISH=3;
    String[] promptParts(){
        return new String[]{
            a.getString(R.string.prompt_request, android.Manifest.permission.WRITE_SECURE_SETTINGS, "org.accessible.bounceback"),
            a.getString(R.string.prompt_steps)
        };
    }
    String prompt(){return String.join(" ",promptParts());}
    private final MainActivity a;
    private int step;
    private boolean fromShortcuts;
    private TextView permissionStatus;
    private boolean revokedAnnounced;

    PermissionGuide(MainActivity activity,Bundle state){
        a=activity;
        if(state!=null){
            step=state.getInt("permissionStep",0);
            fromShortcuts=state.getBoolean("guideFromShortcuts",false);
        }
    }
    void save(Bundle state){
        state.putInt("permissionStep",step);
        state.putBoolean("guideFromShortcuts",fromShortcuts);
    }
    boolean visible(){return step!=0 && !a.settings;}
    boolean visitingSettings(){return step==FINISH && a.settings;}
    boolean available(){
        boolean granted=Recovery.allowed(a);
        if(granted)revokedAnnounced=false;
        if(granted && !a.options.getBoolean(SEEN,false))a.options.edit().putBoolean(SEEN,true).apply();
        return granted;
    }
    String status(){
        return a.options.getBoolean(SEEN,false)?
            a.getString(R.string.manual_revoked):
            a.getString(R.string.manual_status);
    }
    void manualOptions(){
        // Announce the current mode on open. Let users swipe through the details.
        TextView mode=a.info(status());
        emphasize(mode);
        if(a.options.getBoolean(SEEN,false)){
            a.warningSymbol(mode);
            if(a.explore && !revokedAnnounced){
                mode.setAccessibilityLiveRegion(android.view.View.ACCESSIBILITY_LIVE_REGION_POLITE);
                mode.post(()->{
                    if(mode.isAttachedToWindow()){
                        mode.setText(status());
                        revokedAnnounced=true;
                    }
                });
            }
        }
        a.instruction(a.getString(MANUAL_STEPS));
        a.instruction(a.getString(AUTOMATIC_BENEFIT));
        a.button(a.getString(LABEL),this::open);
    }
    private void emphasize(TextView text){
        text.setTextColor(a.accent);
        text.setTypeface(android.graphics.Typeface.DEFAULT_BOLD);
    }
    void open(){
        fromShortcuts=a.shortcuts.visible;
        step=PERMISSIONS;
        a.render();
    }
    void back(){
        if(step==FINISH){
            step=PERMISSIONS;
            a.returnTo(a.getString(ShortcutSetup.NEXT));
        }else{
            step=0;
            a.returnTo(a.getString(fromShortcuts?ShortcutSetup.NEXT:LABEL));
        }
    }
    private void leave(){
        step=0;
        if(fromShortcuts)a.shortcuts.leave();
        else a.returnTo(a.getString(LABEL));
    }
    private void exploreSettings(){
        a.shortcuts.visible=false;
        a.openSettings();
    }
    void returnFromSettings(){
        a.settings=false;
        a.shortcuts.visible=fromShortcuts;
        a.returnTo(a.getString(OPEN_SETTINGS));
    }
    String permissionMessage(boolean granted){
        return granted?a.getString(R.string.permission_ready):
            a.getString(R.string.permission_missing);
    }
    private void check(){
        String message=permissionMessage(available());
        TextView result=permissionStatus;
        result.setText(message);
        if(!a.explore){
            a.selectStop(a.stops.indexOf(result),true);
            return;
        }
        result.post(()->{
            if(!a.resumed || !result.isAttachedToWindow())return;
            result.requestRectangleOnScreen(new android.graphics.Rect(0,0,result.getWidth(),result.getHeight()),true);
            result.performAccessibilityAction(
                android.view.accessibility.AccessibilityNodeInfo.ACTION_ACCESSIBILITY_FOCUS,null);
        });
    }
    private void copy(){
        try{
            a.copyToClipboard(ClipData.newPlainText(a.getString(R.string.clipboard_label),prompt()));
            a.announce(a.explore?a.getString(R.string.prompt_copied):a.getString(R.string.copied));
        }catch(RuntimeException unavailable){a.announce(a.getString(R.string.copy_failed));}
    }
    void show(){
        permissionStatus=null;
        if(step==FINISH){
            a.page(a.getString(R.string.setup_finish_title));
            a.instruction(a.getString(R.string.explore_settings));
            a.instruction(a.getString(R.string.finish_help));
            a.button(a.getString(OPEN_SETTINGS),R.drawable.ic_settings,this::exploreSettings);
            a.primaryButton(a.getString(R.string.finish),this::leave);
            return;
        }
        a.page(a.getString(R.string.setup_automatic_title));
        a.instruction(a.getString(AUTOMATIC_HELP));
        boolean granted=available();
        if(!granted){
            a.instruction(a.getString(R.string.permission_scope));
            if(!a.explore)a.instruction(a.getString(R.string.setup_speech_warning));
            a.instruction(a.getString(R.string.setup_developer));
            a.instruction(a.getString(R.string.setup_debugging));
            a.instruction(a.getString(R.string.setup_connect));
            a.instruction(a.getString(R.string.setup_instructions));
            a.subheading(a.getString(R.string.prompt_title));
            for(String part:promptParts())a.instruction(part);
            a.button(a.getString(R.string.copy_prompt),R.drawable.ic_content_copy,this::copy);
            a.instruction(a.getString(R.string.setup_verify));
            a.instruction(a.getString(R.string.setup_cleanup));
        }
        a.button(a.getString(R.string.check_permissions),this::check);
        permissionStatus=a.instruction(permissionMessage(granted));
        emphasize(permissionStatus);
        a.primaryButton(a.getString(ShortcutSetup.NEXT),()->{step=FINISH;a.render();});
        a.button(a.getString(ShortcutSetup.SKIP),this::leave);
    }
}
