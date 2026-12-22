package org.accessible.bounceback;

import android.content.res.ColorStateList;
import android.graphics.drawable.Drawable;
import android.graphics.drawable.InsetDrawable;
import android.text.SpannableString;
import android.text.Spanned;
import android.text.style.ForegroundColorSpan;
import android.widget.Button;
import android.widget.CheckBox;
import android.widget.Switch;
import static org.accessible.bounceback.MainActivity.*;

// Build settings controls using the same focus and speech handling as the reader list.
final class SettingsPage {
    private final MainActivity a;

    SettingsPage(MainActivity activity) {
        a = activity;
    }

    private void styleValue(Button b,String label,String value){
        String full=label+"\n"+value;
        SpannableString styled=new SpannableString(full);
        styled.setSpan(new ForegroundColorSpan(a.accent),label.length()+1,
            full.length(),Spanned.SPAN_EXCLUSIVE_EXCLUSIVE);
        b.setText(styled);
    }

    private void choice(String label,int icon,String current,Runnable action){
        a.button(label,icon,action);
        Button b=a.buttons.get(a.buttons.size()-1);
        b.setTag(Kind.CHOICE);
        a.value(b,current);
        styleValue(b,label,current);
    }

    private void toggle(String key,String label,int icon,boolean defaultValue){
        boolean val=a.options.getBoolean(key,defaultValue);
        int pos=a.buttons.size();
        Switch control=new Switch(a);
        control.setChecked(val);
        control.setShowText(false);
        int[][] states={{android.R.attr.state_checked},{}};
        control.setThumbTintList(new ColorStateList(states,
            new int[]{a.accent,a.dark?0xffcedbec:0xff465a72}));
        control.setTrackTintList(new ColorStateList(states,
            new int[]{a.dark?0xff396f69:0xff9bdacb,a.dark?0xff50637d:0xffbac8d9}));
        control.setSwitchPadding(a.dp(10));
        a.addControl(control,label,label,false,()->{
            if(!a.explore)a.select(pos,false);
        });
        a.symbol(control,icon);
        styleValue(control,label,val?a.getString(R.string.on_label):a.getString(R.string.off_label));
        control.setOnCheckedChangeListener((b,checked)->{
            if(!a.resumed || !a.buttons.contains(b))return;
            a.options.edit().putBoolean(key,checked).apply();
            styleValue(control,label,checked?a.getString(R.string.on_label):a.getString(R.string.off_label));
        });
    }

    void managePage(){
        a.page(a.getString(R.string.manage_readers));
        a.info(a.getString(R.string.checked_services));
        a.info(a.getString(R.string.hide_service_help));
        ServiceCatalog catalog=new ServiceCatalog(a);
        for(String id:catalog.labels.keySet()){
            String name=catalog.label(id);
            CheckBox box=new CheckBox(a);
            Drawable mark=box.getButtonDrawable();
            if(mark!=null){
                boolean rtl=a.getResources().getConfiguration().getLayoutDirection()==android.view.View.LAYOUT_DIRECTION_RTL;
                box.setButtonDrawable(new InsetDrawable(mark,a.dp(rtl?4:12),0,a.dp(rtl?12:4),0));
            }
            box.setButtonTintList(ColorStateList.valueOf(a.accent));
            box.setChecked(catalog.visible.contains(id));
            a.addControl(box,name,name,false,()->{
                catalog.choices.edit().putBoolean(id,box.isChecked()).apply();
                if(!a.explore)a.say(a.description(a.buttons.indexOf(box)));
            });
        }

        if(catalog.labels.isEmpty())a.info(a.getString(R.string.no_services));
    }

    void optionsPage(){
        a.page(a.getString(R.string.settings));
        Speed speed = a.selectedSpeed();
        choice(a.getString(R.string.voice_speed), R.drawable.ic_speed, a.getString(speed.label), () -> a.changeSpeed(speed.next()));
        toggle(HINTS,a.getString(R.string.voice_hints),R.drawable.ic_record_voice_over,HINTS_DEFAULT);
        toggle(LaunchVolume.KEY,a.getString(R.string.restore_volume),R.drawable.ic_volume_up,LaunchVolume.DEFAULT);
        toggle(VIBRATION,a.getString(R.string.vibration),R.drawable.ic_vibration,true);
        boolean top=a.opensAtTop();
        String focus=top?a.getString(R.string.focus_top):a.getString(R.string.focus_active);
        choice(a.getString(R.string.opening_focus),R.drawable.ic_center_focus_strong,focus,()->{
            a.openingPreferenceChanged=true;
            a.options.edit().putBoolean(TOP,!top).apply();a.render(true);
        });
        a.button(a.getString(R.string.manage_readers),R.drawable.ic_checklist,()->{a.managing=true;a.render();});
        a.button(a.getString(SHORTCUT_TITLE),R.drawable.ic_bolt, () -> a.shortcuts.open());
        a.index=Math.min(a.returnIndex,a.buttons.size()-1);
    }
}
