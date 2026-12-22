package org.accessible.bounceback;

import android.app.*;
import android.content.*;
import android.os.*;
import android.provider.Settings;
import android.view.*;
import android.view.accessibility.AccessibilityManager;
import android.widget.TextView;

// Run only under supervision with a separate emergency shortcut to the sole active reader.
public final class RecoveryCheck extends Live {
    private static final String TARGET="org.accessible.bounceback.recoverycheck/org.accessible.bounceback.Unavailable";
    private void require(boolean ok,String message){
        if(!ok)throw new IllegalStateException(message);
    }
    private boolean contains(View view,String words){
        if(view instanceof TextView && ((TextView)view).getText().toString()
            .replace("couldn’t","could not").contains(words))return true;
        if(view instanceof ViewGroup){
            ViewGroup group=(ViewGroup)view;
            for(int i=0;i<group.getChildCount();i++)if(contains(group.getChildAt(i),words))return true;
        }
        return false;
    }
    @Override public void onStart(){
        c=getTargetContext();
        String baseline=current();
        String original=null;
        boolean started=false;
        try{
            require(baseline!=null && !baseline.contains(":"),"Expected one reader");
            original=Readers.canonical(baseline);
            String shortcut=Settings.Secure.getString(c.getContentResolver(),"accessibility_shortcut_target_service");
            require(shortcut!=null && original.equals(Readers.canonical(shortcut)) && stable(original),"Check emergency shortcut and reader");
            require(!c.getSystemService(KeyguardManager.class).isDeviceLocked(),"Unlock the phone");
            require(c.checkSelfPermission("android.permission.WRITE_SECURE_SETTINGS")==0,"Automatic switching unavailable");
            require(!c.getSharedPreferences("recovery",0).contains("to"),"Switch already pending");
            catalog=new ServiceCatalog(c);
            require(catalog.visible.contains(TARGET) && "Recovery test".equals(catalog.label(TARGET)),"Test service unavailable");
            page=startActivitySync(new Intent().setClassName(pkg,pkg+".MainActivity").addFlags(Intent.FLAG_ACTIVITY_NEW_TASK));
            SystemClock.sleep(1300);
            require(stable(original) && !c.getSystemService(KeyguardManager.class).isDeviceLocked(),"Reader or lock changed");
            AccessibilityManager manager=c.getSystemService(AccessibilityManager.class);
            String expected="Recovery test could not start. "+catalog.label(original)+" is active again.";
            long start=SystemClock.elapsedRealtime(),disconnected=-1,reconnected=-1;
            started=true;
            click("Recovery test",true);
            boolean[] message={false};
            while(SystemClock.elapsedRealtime()-start<26000){
                long ms=SystemClock.elapsedRealtime()-start;
                if(disconnected<0 && TARGET.equals(current()) && !manager.isTouchExplorationEnabled()
                    && manager.getEnabledAccessibilityServiceList(-1).isEmpty()){
                    disconnected=ms;
                    result.putLong("disconnectedMs",ms);
                }
                if(disconnected>=0 && stable(original)){
                    if(reconnected<0)reconnected=ms;
                    if(!message[0])runOnMainSync(()->message[0]=contains(page.getWindow().getDecorView(),expected));
                    if(ms-reconnected>=4000)break;
                }else reconnected=-1;
                SystemClock.sleep(100);
            }
            result.putLong("reconnectedMs",reconnected);
            result.putBoolean("recoveryMessage",message[0]);
            require(disconnected>=0 && reconnected>=11500 && stable(original),"Unverified disconnect or recovery");
            require(!c.getSharedPreferences("recovery",0).contains("to") && !page.isFinishing(),"Recovery unfinished");
            require(message[0],"Recovery message missing");
            result.putString("recovery","PASS");
        }catch(Throwable e){result.putString("failure",e.toString());}
        finally{
            if(started){
                String now=current();
                if(TARGET.equals(now) || now==null || now.isEmpty()){
                    result.putBoolean("emergencyRestore",true);
                    Settings.Secure.putString(c.getContentResolver(),Settings.Secure.ENABLED_ACCESSIBILITY_SERVICES,baseline);
                    SystemClock.sleep(3000);
                }
                result.putBoolean("restored",stable(original));
            }
            finish(result.containsKey("failure")?Activity.RESULT_CANCELED:Activity.RESULT_OK,result);
        }
    }
}
