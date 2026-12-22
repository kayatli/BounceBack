package org.accessible.bounceback;

import android.app.*;
import android.content.*;
import android.content.pm.PackageManager;
import android.provider.Settings;
import android.os.*;
import android.view.accessibility.AccessibilityManager;
import java.util.*;

public final class Recovery extends BroadcastReceiver {
    static final long TIME=12000;
    static final String KEY=Settings.Secure.ENABLED_ACCESSIBILITY_SERVICES;
    static final Handler handler=new Handler(Looper.getMainLooper());
    // Resolve the wording when displayed, after self-voicing has chosen its language.
    static final class Notice {
        final int resource;
        final String[] names;
        Notice(int resource,String... names){this.resource=resource;this.names=names;}
        String text(Context c){
            String[] args=names.clone();
            for(int i=0;i<args.length;i++)if(args[i]==null)args[i]=c.getString(R.string.screen_reader);
            return c.getString(resource,(Object[])args);
        }
    }
    static Notice notice;
    static boolean urgent;
    static String focusReader="";
    private static final String LAST="lastConnectedReader";
    static void remember(Context c,String id){
        SharedPreferences history=c.getSharedPreferences("options",0);
        if(!id.isEmpty() && !id.equals(history.getString(LAST,"")))history.edit().putString(LAST,id).apply();
    }
    static String remembered(Context c){
        return c.getSharedPreferences("options",0).getString(LAST,"");
    }
    static void dismiss(){
        notice=null;urgent=false;focusReader="";
    }
    static boolean success;
    static SharedPreferences prefs(Context c){return c.getSharedPreferences("recovery",0);}
    // A process cannot survive a reboot. Cache a successful read so the foreground
    // monitor does not query the settings provider every 250 milliseconds.
    private static int boot=-1;
    static int bootCount(Context c){
        if(boot<0){
            try{boot=Settings.Global.getInt(c.getContentResolver(),Settings.Global.BOOT_COUNT,-1);}
            catch(RuntimeException unavailable){return -1;}
        }
        return boot;
    }
    private static boolean currentSwitch(Context c){
        if(target(c).isEmpty())return false;
        // elapsedRealtime deadlines have no meaning across boots. Older records
        // without a boot count also cannot safely authorize a settings write.
        if(Readers.sameBoot(prefs(c).getInt("boot",-1),bootCount(c)))return true;
        prefs(c).edit().clear().commit();
        c.getSystemService(AlarmManager.class).cancel(alarm(c));
        success=false;
        dismiss();
        return false;
    }
    static String target(Context c){return prefs(c).getString("to","");}
    static String prior(Context c){return prefs(c).getString("from","");}
    static boolean allowed(Context c){
        return c.checkSelfPermission("android.permission.WRITE_SECURE_SETTINGS")==PackageManager.PERMISSION_GRANTED;
    }
    static String raw(Context c) {
        String s=Settings.Secure.getString(c.getContentResolver(),KEY);
        return s==null?"":s;
    }
    private static Set<String> candidates(ServiceCatalog r,String from,String to){
        Set<String> ids=new HashSet<>(r.active());
        ids.addAll(r.detected);
        ids.removeIf(id->r.bound.contains(id) && !r.visible.contains(id) && !r.exploring.contains(id));
        if(!from.isEmpty())ids.add(from);
        if(!to.isEmpty())ids.add(to);
        return ids;
    }
    static boolean connected(Context c,String id) {
        try {
            ServiceCatalog r=new ServiceCatalog(c);
            String from=prior(c);
            return Readers.connected(raw(c),from,id,candidates(r,from,id),r.bound,r.exploring,
                c.getSystemService(AccessibilityManager.class).isTouchExplorationEnabled());
        } catch(RuntimeException unavailable){return false;}
    }
    private static PendingIntent alarm(Context c) {
        return PendingIntent.getBroadcast(c,0,new Intent(c,Recovery.class),PendingIntent.FLAG_IMMUTABLE);
    }
    private static void scheduleDeadline(Context c,long until){
        c.getSystemService(AlarmManager.class).setAndAllowWhileIdle(
            AlarmManager.ELAPSED_REALTIME_WAKEUP,until,alarm(c));
    }
    static long remaining(Context c) {
        long left=prefs(c).getLong("until",0)-SystemClock.elapsedRealtime();
        return left>TIME?0:left;
    }
    private static void done(Context c,Notice status) { done(c,status,true); }
    private static void done(Context c,Notice status,boolean error) {
        if(status!=null)focusReader=target(c);
        prefs(c).edit().clear().commit();
        c.getSystemService(AlarmManager.class).cancel(alarm(c));
        notice=status;
        urgent=error;
    }
    private static boolean write(Context c,String from,String to) {
        ServiceCatalog r=new ServiceCatalog(c);
        if(!allowed(c) || (!to.isEmpty() && !r.labels.containsKey(to))) return false;
        String before=raw(c);
        String after=Readers.replace(before,from,to,candidates(r,from,to));
        if(!raw(c).equals(before)) return false;
        return Settings.Secure.putString(c.getContentResolver(),KEY,after);
    }
    static void start(Context activity,String expected,String to) {
        Context c=activity.getApplicationContext();
        if(currentSwitch(c)) return;
        success=false;dismiss();
        boolean attempted=false;
        try {
            ServiceCatalog r=new ServiceCatalog(c);
            focusReader=to;
            if(!r.visible.contains(to)){
                notice=new Notice(R.string.reader_missing);return;
            }
            int currentBoot=bootCount(c);
            if(currentBoot<0 || !allowed(c) || c.getSystemService(KeyguardManager.class).isDeviceLocked()
                || r.bound.contains(to) || expected.equals(to)
                || !expected.equals(r.current(raw(c)))
                || !r.consistent(expected,c.getSystemService(AccessibilityManager.class).isTouchExplorationEnabled()))
                throw new IllegalStateException();
            // Reject a pending or conflicting service before arming recovery.
            String before=raw(c);
            String after=Readers.replace(before,expected,to,candidates(r,expected,to));
            long until=SystemClock.elapsedRealtime()+TIME;
            if(!expected.isEmpty() && r.exploring.contains(expected) && c.getSystemService(AccessibilityManager.class).isTouchExplorationEnabled())remember(c,expected);
            if(!prefs(c).edit().clear().putString("from",expected).putString("to",to)
                    .putInt("boot",currentBoot).putLong("until",until).commit()) throw new IllegalStateException();
            scheduleDeadline(c,until);
            handler.postDelayed(()->check(c,until,false),150);
            if(!before.equals(raw(c)))throw new IllegalStateException();
            attempted=true;
            if(!Settings.Secure.putString(c.getContentResolver(),KEY,after))throw new IllegalStateException();
        } catch(RuntimeException e) {
            if(attempted)undo(c);
            else if(!target(c).isEmpty())done(c,new Notice(R.string.cancelled_unchanged));
            else {urgent=true;notice=allowed(c)?new Notice(R.string.switch_failed):new Notice(R.string.automatic_failed);}
        }
    }
    static void check(Context c,long until,boolean previous){
        if(prefs(c).getLong("until",0)!=until || !currentSwitch(c))return;
        String to=target(c);
        if(to.isEmpty())return;
        String restoring=prefs(c).getString("restoring","");
        if(!restoring.isEmpty()){
            verifyRestore(c,to,restoring,until,previous);
            return;
        }
        boolean ready=connected(c,to);
        switch(Readers.progress(previous,ready,remaining(c)<=0)){
            case COMPLETE:
                remember(c,to);
                success=true;
                dismiss();
                done(c,null,false);
                break;
            case RESTORE:
                undo(c);
                break;
            case WAIT:
                handler.postDelayed(()->check(c,until,ready),200);
                break;
        }
    }
    // Keep the failed target and the restoration separate. A restore timeout must
    // never launch another reader or re-enable the original failed target.
    private static void verifyRestore(Context c,String failed,String restore,long until,boolean previous){
        try{
            ServiceCatalog r=new ServiceCatalog(c);
            String enabled=raw(c);
            Set<String> ids=candidates(r,failed,restore);
            if(!restore.equals(Readers.current(enabled,ids))){
                done(c,new Notice(R.string.outside_change),false);
                return;
            }
            boolean ready=Readers.connected(enabled,failed,restore,ids,r.bound,r.exploring,
                c.getSystemService(AccessibilityManager.class).isTouchExplorationEnabled());
            Readers.Progress progress=Readers.progress(previous,ready,remaining(c)<=0);
            if(progress==Readers.Progress.COMPLETE){
                remember(c,restore);
                Notice message=prefs(c).getBoolean("cancelled",false)
                    ?new Notice(R.string.cancel_restored,r.label(restore))
                    :new Notice(R.string.reader_restored,r.labels.get(failed),r.label(restore));
                done(c,message,false);
            }else if(progress==Readers.Progress.RESTORE)done(c,new Notice(R.string.unverified_recovery));
            else handler.postDelayed(()->check(c,until,ready),200);
        }catch(RuntimeException unavailable){done(c,new Notice(R.string.unverified_recovery));}
    }
    static void undo(Context c){undo(c,false);}
    static void undo(Context c,boolean cancelled) {
        if(!currentSwitch(c) || prefs(c).contains("restoring"))return;
        String to=target(c),source=prior(c);
        try {
            ServiceCatalog r=new ServiceCatalog(c);
            String from=source.isEmpty() && !cancelled?
                Readers.fallback(source,remembered(c),to,r.labels.keySet(),r.visible):source;
            Set<String> ids=candidates(r,source,to);
            if(!from.isEmpty())ids.add(from);
            String now=Readers.current(raw(c),ids);
            if(source.isEmpty() && !now.equals(to)){
                done(c,now.isEmpty()?new Notice(R.string.no_active):
                    new Notice(R.string.external_change),false);
                return;
            }
            switch(Readers.rollback(now,from,to,allowed(c),r.labels.keySet())){
                case EXTERNAL:
                    done(c,new Notice(R.string.external_change),false);return;
                case MISSING:
                    done(c,new Notice(R.string.previous_missing));return;
                case DENIED:
                    done(c,new Notice(R.string.restore_failed));return;
                case UNCHANGED:
                    boolean verified=Readers.connected(raw(c),to,from,ids,r.bound,r.exploring,
                        c.getSystemService(AccessibilityManager.class).isTouchExplorationEnabled());
                    if(verified)remember(c,from);
                    done(c,from.isEmpty()?new Notice(R.string.previous_missing):verified?
                        new Notice(R.string.still_active,r.label(from)):new Notice(R.string.unverified_recovery),!verified);return;
                case WRITE: break;
            }
            if(from.isEmpty()){
                if(write(c,now,"") && Readers.current(raw(c),ids).isEmpty()){
                    done(c,cancelled?new Notice(R.string.switch_cancelled):new Notice(R.string.start_failed,r.labels.get(to)),!cancelled);
                    return;
                }
            }else{
                long until=SystemClock.elapsedRealtime()+TIME;
                if(!prefs(c).edit().putString("restoring",from).putBoolean("cancelled",cancelled).putLong("until",until).commit()){
                    done(c,new Notice(R.string.unverified_recovery));return;
                }
                scheduleDeadline(c,until);
                if(write(c,now,from)){
                    handler.postDelayed(()->check(c,until,false),150);
                    return;
                }
            }
        } catch(RuntimeException ignored){}
        done(c,new Notice(R.string.restore_failed));
    }
    static void expire(Context c) {
        if(currentSwitch(c) && remaining(c)<=0)check(c,prefs(c).getLong("until",0),false);
    }
    @Override public void onReceive(Context c,Intent i){expire(c);}
}
