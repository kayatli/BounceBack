package org.accessible.bounceback;

import android.content.*;
import android.content.pm.*;
import android.os.Build;
import android.provider.Settings;
import android.graphics.Typeface;
import android.text.SpannableString;
import android.text.Spanned;
import android.text.style.ForegroundColorSpan;
import android.text.style.StyleSpan;
import android.widget.LinearLayout;
import android.widget.TextView;
import static org.accessible.bounceback.ShortcutChange.*;

final class ShortcutSetup {
    static final String SEEN="launchSetupSeen";
    static final int SKIP=R.string.skip_setup;
    static final int NEXT=R.string.next;
    static final int WELCOME=R.string.setup_welcome;
    static final int RECOVERY_HELP=R.string.recovery_shortcut_help;
    static final int MENU=0;
    private static final String QUICK="com.google.android.settings.gestures.QUICK_TAP_SETTINGS";
    private static final int[] LABEL={MainActivity.SHORTCUT_TITLE,R.string.shortcut_button,
        R.string.shortcut_swipe,R.string.shortcut_volume,R.string.shortcut_tap};
    final MainActivity a;
    final DeviceShortcuts device;
    ShortcutChange pending;
    int outcome;
    boolean visible,manual;
    int page;
    ShortcutSetup(MainActivity activity){this(activity,new DeviceShortcuts(activity));}
    ShortcutSetup(MainActivity activity, DeviceShortcuts store){
        a=activity;device=store;
        visible=!a.options.getBoolean(SEEN,false);
    }
    void open(){visible=true;page=MENU;clear();a.render();}
    void clear(){pending=null;outcome=0;manual=false;}
    void leave(){
        visible=false;page=MENU;clear();
        a.options.edit().putBoolean(SEEN,true).apply();
        a.render();
    }
    void back(){
        if(page==MENU)leave();
        else {String opener=a.getString(LABEL[page]);clear();page=MENU;a.returnTo(opener);}
    }
    private Intent quick(){return new Intent(QUICK).setPackage("com.android.settings");}
    private boolean available(Intent intent){
        ResolveInfo r;
        try{r=a.getPackageManager().resolveActivity(intent,PackageManager.MATCH_DEFAULT_ONLY);}
        catch(RuntimeException unavailable){return false;}
        return r!=null && r.activityInfo!=null && r.activityInfo.exported &&
            (r.activityInfo.permission==null || a.checkSelfPermission(r.activityInfo.permission)==PackageManager.PERMISSION_GRANTED);
    }
    private void launch(){
        try {
            a.startActivity(page==PIXEL?quick():new Intent(Settings.ACTION_ACCESSIBILITY_SETTINGS));
            // Keep the setup page available when the user returns from Android.
            clear();
        }catch(ActivityNotFoundException | SecurityException e){
            a.announce(a.getString(R.string.settings_unavailable));
        }
    }
    private void choice(int id){
        int icon;
        switch(id){
            case BUTTON: icon=R.drawable.ic_accessibility_new;break;
            case SWIPE: icon=R.drawable.ic_swipe_up;break;
            case VOLUME: icon=R.drawable.ic_volume_up;break;
            case PIXEL: icon=R.drawable.ic_touch_app;break;
            default: throw new IllegalArgumentException("Unknown shortcut");
        }
        a.button(a.getString(LABEL[id]),icon,()->{page=id;clear();a.render();});
    }
    private void welcome(boolean choices){
        a.page(a.getString(WELCOME));
        String step=a.getString(R.string.step_one);
        String instruction=choices?a.getString(R.string.choose_shortcut):a.getString(R.string.app_list_next);
        TextView intro=a.info(step+" "+instruction);
        // Keep the step and its instruction together as a single reading stop.
        SpannableString text=new SpannableString(step+"\n"+instruction);
        text.setSpan(new StyleSpan(Typeface.BOLD),0,step.length(),Spanned.SPAN_EXCLUSIVE_EXCLUSIVE);
        text.setSpan(new ForegroundColorSpan(a.accent),0,step.length(),Spanned.SPAN_EXCLUSIVE_EXCLUSIVE);
        intro.setText(text);
        intro.setPadding(a.dp(6),a.dp(4),a.dp(6),a.dp(18));
    }
    private void confirm(ShortcutChange plan,boolean share){
        if(plan!=pending || page!=plan.id)return;
        pending=null;
        if(share)plan=assign(page,plan.before,device.self,true);
        if(!device.available(page)){manual=true;outcome=R.string.shortcut_setup_unavailable;}
        else switch(plan.apply(device)){
            case SAVED:
                outcome=0;
                break;
            case RESTORED: back();return;
            case STALE: outcome=R.string.shortcut_changed;break;
            case PARTIAL: manual=true;outcome=R.string.shortcut_unverified;break;
            default: manual=true;outcome=R.string.shortcut_save_failed;
        }
        a.render();
    }
    private Assignments describe(String[] values){
        if(values==null)return Assignments.UNKNOWN;
        if(page!=PIXEL){
            java.util.Map<String,String> labels=new ServiceCatalog(a).labels;
            labels.put(Readers.canonical(device.self),a.getString(R.string.app_name));
            return Assignments.describe(values[0],device.self,labels,a.getString(R.string.other_feature));
        }
        return Assignments.quickTap(values[3],values[2],values[0],values[1],device.self,a.getString(R.string.other_tap));
    }
    private void prompt(ShortcutChange plan){
        Assignments state=describe(plan.before);
        boolean conflict=state.conflict();
        a.page(a.getString(LABEL[page]));
        if(conflict){
            a.warningSymbol(a.info(a.getString(R.string.shortcut_conflict,state.otherNames)));
            if(page==PIXEL)a.info(a.getString(R.string.replace_tap));
            else a.info(a.getString(R.string.sharing_help));
            if(page==VOLUME)a.info(a.getString(RECOVERY_HELP));
        }else a.info(a.getString(R.string.confirm_shortcut,a.getString(LABEL[page])));
        a.button(a.getString(R.string.cancel),this::back);
        if(conflict && page!=PIXEL)a.button(a.getString(R.string.share_shortcut),()->confirm(plan,true));
        a.button(conflict?a.getString(R.string.replace_assignment):a.getString(R.string.assign_shortcut),()->confirm(plan,false));
    }
    private void unassign(ShortcutChange plan){
        if(plan==null || page!=plan.id || !device.available(page)){
            outcome=R.string.unassign_failed;
            manual=true;a.render();return;
        }
        switch(plan.apply(device)){
            case RESTORED: back();return;
            case STALE: outcome=R.string.shortcut_changed;break;
            default: outcome=R.string.removal_unverified;
        }
        a.render();
    }
    private void fallback(Assignments state){
        a.page(a.getString(LABEL[page]));
        a.info(a.getString(R.string.manual_shortcut));
        if(outcome!=0)a.info(a.getString(outcome));
        if(state.conflict())
            a.warningSymbol(a.info(a.getString(R.string.shortcut_conflict_manual,state.otherNames)));
        if(page==PIXEL){
            a.info(a.getString(R.string.enable_tap));
            a.info(a.getString(R.string.tap_open_app));
            a.info(a.getString(R.string.tap_choose_app));
        }else{
            a.info(a.getString(R.string.choose_accessibility_shortcut));
            if(page==BUTTON)a.info(a.getString(R.string.choose_button));
            if(page==SWIPE)a.info(a.getString(R.string.choose_swipe));
            if(page==VOLUME){a.info(a.getString(R.string.choose_volume));a.info(a.getString(R.string.preserve_shortcut));}
        }
        if(!a.explore)a.info(a.getString(R.string.manual_return));
        a.button(a.getString(R.string.settings),R.drawable.ic_open_in_new,this::launch);
        a.button(a.getString(R.string.try_again),()->{
            clear();
            if(!device.available(page)){
                manual=true;outcome=R.string.shortcut_still_unavailable;
            }
            a.render();
        });
        firstRunActions();
    }
    private void firstRunActions(){
        if(a.settings)return;
        a.primaryButton(a.getString(NEXT),a.guide::open);
        a.button(a.getString(SKIP),this::leave);
    }
    private static final int APP_LIST=R.string.open_app_list;
    void show(){
        if(page==MENU){
            boolean button=device.supported(BUTTON);
            boolean swipe=Build.VERSION.SDK_INT<36?button:device.supported(SWIPE);
            boolean volume=device.supported(VOLUME);
            boolean pixel=device.supported(PIXEL) && available(quick());
            boolean tile=device.tileSupported();
            boolean choices=button || swipe || volume || pixel || tile;
            if(a.settings){
                a.page(a.getString(LABEL[MENU]));
                a.info(choices?a.getString(R.string.choose_launch):a.getString(APP_LIST));
                a.instruction(a.getString(RECOVERY_HELP));
            }else welcome(choices);
            int firstChoice=a.buttons.size();
            if(button)choice(BUTTON);
            if(swipe)choice(SWIPE);
            if(volume)choice(VOLUME);
            if(pixel)choice(PIXEL);
            if(tile)a.button(a.getString(R.string.add_tile),R.drawable.ic_grid_view,a::addTile);
            a.groupControls(firstChoice,a.buttons.size());
            if(!a.settings && a.buttons.size()>firstChoice){
                LinearLayout.LayoutParams last=(LinearLayout.LayoutParams)
                    a.buttons.get(a.buttons.size()-1).getLayoutParams();
                last.bottomMargin=a.dp(20);
            }
            firstRunActions();

            return;
        }
        if(pending!=null){prompt(pending);return;}
        String[] current=null;
        try{
            current=snapshot(device,page);
            if(page==SWIPE && Build.VERSION.SDK_INT<36 && (current[0]==null || current[0].isEmpty()))
                current=snapshot(device,BUTTON);
        }catch(SecurityException unavailable){current=null;}
        Assignments state=describe(current);
        boolean assigned=current!=null && (page==PIXEL?state.own:includes(current[0],device.self));
        boolean canEdit=device.available(page);
        if(manual || current==null || (!assigned && !canEdit)){fallback(state);return;}
        if(!assigned && outcome==0){
            pending=assign(page,current,device.self,false);
            prompt(pending);return;
        }
        if(outcome!=0){
            a.page(a.getString(LABEL[page]));
            a.info(a.getString(outcome));
            a.button(a.getString(R.string.return_shortcuts),this::back);
            return;
        }
        a.page(a.getString(LABEL[page]));
        a.info(a.getString(R.string.shortcut_assigned));
        if(a.settings)a.primaryButton(a.getString(R.string.continue_action),()->{
            if(!a.guide.visitingSettings())a.settings=false;
            leave();
        });
        else firstRunActions();
        if(!canEdit){
            a.button(a.getString(R.string.settings),R.drawable.ic_open_in_new,this::launch);
            return;
        }
        ShortcutChange saved=device.restore(page,current);
        ShortcutChange remove=saved!=null?saved:removeSelf(page,current,device.self);
        a.button(a.getString(R.string.unassign),()->unassign(remove));
    }
}
