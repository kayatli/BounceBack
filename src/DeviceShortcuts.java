package org.accessible.bounceback;

import android.app.KeyguardManager;
import android.content.*;
import android.os.Build;
import android.provider.Settings;
import java.util.*;

class DeviceShortcuts implements ShortcutChange.Store {
    final MainActivity activity;
    final SharedPreferences prefs;
    final String self;
    DeviceShortcuts(MainActivity a){
        activity=a;
        prefs=a.getSharedPreferences("shortcutHistory",Context.MODE_PRIVATE);
        self=new ComponentName(a,MainActivity.class).flattenToString();
    }
    boolean available(int id){
        if(!Recovery.allowed(activity) || activity.getSystemService(KeyguardManager.class).isDeviceLocked())return false;
        return supported(id);
    }
    boolean tileUnavailable;
    boolean tileSupported(){
        if(tileUnavailable || Build.VERSION.SDK_INT<33)return false;
        try{
            android.content.pm.ServiceInfo tile=activity.getPackageManager().getServiceInfo(
                new ComponentName(activity,ReaderTile.class),0);
            return tile.enabled && tile.exported && "android.permission.BIND_QUICK_SETTINGS_TILE".equals(tile.permission)
                && activity.getSystemService(android.app.StatusBarManager.class)!=null;
        }catch(android.content.pm.PackageManager.NameNotFoundException | RuntimeException unavailable){return false;}
    }
    boolean supported(int id){
        try{return targetAvailable(id);}catch(RuntimeException unavailable){return false;}
    }
    private boolean targetAvailable(int id){
        if(id==ShortcutChange.PIXEL)return Build.MANUFACTURER.equalsIgnoreCase("Google") &&
            Build.MODEL.startsWith("Pixel") && new Intent("com.google.android.settings.gestures.QUICK_TAP_SETTINGS")
                .setPackage("com.android.settings").resolveActivity(activity.getPackageManager())!=null;
        if(id==ShortcutChange.SWIPE && Build.VERSION.SDK_INT<36)return false;
        Intent i=new Intent(Intent.ACTION_MAIN).addCategory(Intent.CATEGORY_ACCESSIBILITY_SHORTCUT_TARGET)
            .setPackage(activity.getPackageName());
        for(android.content.pm.ResolveInfo r:activity.getPackageManager().queryIntentActivities(i,0)){
            if(r.activityInfo!=null && r.activityInfo.exported &&
                r.activityInfo.name.equals(MainActivity.class.getName()) &&
                activity.getPackageName().equals(r.activityInfo.packageName))return true;
        }
        return false;
    }
    public String read(String key){return Settings.Secure.getString(activity.getContentResolver(),key);}
    public boolean write(String key,String value){
        for(int id=1;id<ShortcutChange.FIELDS.length;id++)
            if(Arrays.asList(ShortcutChange.FIELDS[id]).contains(key) && available(id))
                return Settings.Secure.putString(activity.getContentResolver(),key,value);
        return false;
    }
    public boolean remember(int id,String[] old,String[] next){
        SharedPreferences.Editor edit=prefs.edit().putBoolean("saved"+id,true);
        for(int i=0;i<old.length;i++){
            edit.putString("old"+id+"."+i,old[i]);
            edit.putString("next"+id+"."+i,next[i]);
        }
        return edit.commit();
    }
    public void forget(int id){
        SharedPreferences.Editor edit=prefs.edit().remove("saved"+id);
        for(int i=0;i<ShortcutChange.FIELDS[id].length;i++){
            edit.remove("old"+id+"."+i);edit.remove("next"+id+"."+i);
        }
        edit.commit();
    }
    ShortcutChange restore(int id,String[] now){
        if(!prefs.getBoolean("saved"+id,false))return null;
        String[] old=new String[now.length];
        for(int i=0;i<now.length;i++){
            if(!Objects.equals(now[i],prefs.getString("next"+id+"."+i,null)))return null;
            old[i]=prefs.getString("old"+id+"."+i,null);
        }
        return new ShortcutChange(id,now,old,true);
    }
}
