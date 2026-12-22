package org.accessible.bounceback;

import android.app.Activity;
import android.app.Instrumentation;
import android.content.Context;
import android.content.Intent;
import android.os.Bundle;
import android.os.Debug;
import android.os.SystemClock;
import java.lang.ref.WeakReference;
import java.util.ArrayList;
import java.util.List;

// Runs only in the disposable checks package. No screen reader selection or device writes.
public final class ProfileTrial extends Instrumentation {
    private final List<WeakReference<MainActivity>> closed=new ArrayList<>();
    private final Bundle results=new Bundle();
    private String mode;
    private int prompts;
    @Override public void onCreate(Bundle args){
        mode=args==null?"reader":args.getString("mode","reader");
        start();
    }

    private boolean matchesMode(MainActivity m){
        boolean reader="reader".equals(mode);
        return m.resumed && m.explore==reader && m.readerActive()==reader;
    }
    // Keep the app's own completion listener and watchdog in place.
    private long awaitPage(MainActivity m,long previous){
        long deadline=SystemClock.elapsedRealtime()+60000;
        long[] observed={0};
        do{
            runOnMainSync(()->{
                if(!matchesMode(m))observed[0]=-1;
                else if(m.ready && m.voice!=null && m.utterance>previous &&
                        m.speakingId==null && m.pendingHint==null)
                    observed[0]=m.utterance;
            });
            if(observed[0]<0)throw new IllegalStateException("Expected active mode "+mode);
            if("reader".equals(mode))return 0;
            if(observed[0]>0){
                prompts++;
                return observed[0];
            }
            SystemClock.sleep(100);
        }while(SystemClock.elapsedRealtime()<deadline);
        throw new IllegalStateException("Speech did not complete on page "+(prompts+1));
    }

    private MainActivity open(){
        Context c=getTargetContext();
        MainActivity m=(MainActivity)startActivitySync(new Intent(c,MainActivity.class)
            .addFlags(Intent.FLAG_ACTIVITY_NEW_TASK));
        waitForIdleSync();
        if(!m.resumed || m.busy || m.shortcuts.visible)throw new IllegalStateException("Unexpected page");
        return m;
    }
    private void close(MainActivity m){
        runOnMainSync(m::finish);
        for(int i=0;i<60 && !m.isDestroyed();i++)SystemClock.sleep(50);
        if(!m.isDestroyed() || m.resumed || m.voice!=null || m.pendingHint!=null ||
                m.speechTimer!=null || Recovery.handler.hasCallbacks(m.monitor))
            throw new IllegalStateException("Activity cleanup failed");
    }
    private void cycle(){
        MainActivity m=open();
        closed.add(new WeakReference<>(m));
        try{
            long home=awaitPage(m,0);
            runOnMainSync(m::openSettings);
            waitForIdleSync();
            long settings=awaitPage(m,home);
            runOnMainSync(m::back);
            waitForIdleSync();
            awaitPage(m,settings);
        }finally{close(m);}
    }
    private void snapshot(String name){
        SystemClock.sleep(1200);
        waitForIdleSync();
        for(int i=0;i<3;i++){
            Runtime.getRuntime().gc();
            System.runFinalization();
            SystemClock.sleep(250);
        }
        List<Integer> retained=new ArrayList<>();
        for(int i=0;i<closed.size();i++)if(closed.get(i).get()!=null)retained.add(i+1);
        Runtime rt=Runtime.getRuntime();
        results.putString(name,"closed="+closed.size()+" retained="+retained.size()+" cycles="+retained+
            " javaKiB="+((rt.totalMemory()-rt.freeMemory())/1024)+
            " nativeKiB="+Debug.getNativeHeapAllocatedSize()/1024+" pssKiB="+Debug.getPss());
        Bundle checkpoint=new Bundle();
        checkpoint.putString(name,results.getString(name));
        sendStatus(1,checkpoint);
    }
    private void idle(String name,MainActivity m){
        SystemClock.sleep(2000);
        long start=SystemClock.elapsedRealtime(), cpu=android.os.Process.getElapsedCpuTime();
        SystemClock.sleep(30000);
        long used=android.os.Process.getElapsedCpuTime()-cpu;
        if(m!=null && (!m.resumed || !m.hasWindowFocus()))throw new IllegalStateException("Lost focus");
        results.putString(name,"cpuMs="+used+" elapsedMs="+(SystemClock.elapsedRealtime()-start));
    }
    private void foreground(){
        MainActivity m=open();
        closed.add(new WeakReference<>(m));
        try{
            awaitPage(m,0);
            idle("visible",m);
            boolean[] valid={false};
            runOnMainSync(()->valid[0]=matchesMode(m) &&
                (m.explore || (m.ready && m.speakingId==null)));
            if(!valid[0])throw new IllegalStateException("Mode changed or speech unsettled during idle");
        }finally{close(m);}
    }
    @Override public void onStart(){
        try{
            Context c=getTargetContext();
            if(!"reader".equals(mode) && !"self".equals(mode))
                throw new IllegalArgumentException("Use -e mode reader or -e mode self");
            results.putString("mode",mode);
            if(c.getSystemService(android.view.accessibility.AccessibilityManager.class)
                    .isTouchExplorationEnabled()!="reader".equals(mode))
                throw new IllegalStateException("Touch exploration does not match "+mode);
            if(!c.getPackageName().endsWith(".checks.uitest") || Recovery.allowed(c)
                || c.checkSelfPermission(android.Manifest.permission.MODIFY_AUDIO_SETTINGS)==0)
                throw new IllegalStateException("Unprivileged checks build required");
            if(!c.getSharedPreferences("options",0).edit().putBoolean(ShortcutSetup.SEEN,true).commit())
                throw new IllegalStateException("Test preferences");
            for(int i=1;i<=15;i++){
                cycle();
                if(i==3 || i==9 || i==15)snapshot("cycle"+i);
            }
            foreground();
            idle("closedIdle",null);
            snapshot("finalMemory");
            if("self".equals(mode))results.putInt("completedPages",prompts);
            results.putString("profile","PASS");
            finish(Activity.RESULT_OK,results);
        }catch(Throwable e){
            results.putString("failure",e.toString());
            finish(Activity.RESULT_CANCELED,results);
        }
    }
}
