package org.accessible.bounceback;
import android.app.*;
import android.content.*;
import android.os.*;
import android.view.*;
import android.speech.tts.UtteranceProgressListener;

public final class VoiceTrial extends Instrumentation {
    MainActivity m;
    volatile int starts;
    volatile boolean ready;
    int x,y;
    void check(boolean ok,String message){if(!ok)throw new AssertionError(message);}
    @Override public void onCreate(Bundle b){start();}
    void event(int action,int dx,int dy){
        runOnMainSync(()->{
            long t=SystemClock.uptimeMillis();
            MotionEvent e=MotionEvent.obtain(t,t,action,x+m.dp(dx),y+m.dp(dy),0);
            m.dispatchTouchEvent(e);e.recycle();
        });
    }
    void point(int i){
        runOnMainSync(()->{
            android.graphics.Rect r=new android.graphics.Rect();
            m.buttons.get(i).getGlobalVisibleRect(r);
            x=r.centerX();y=r.centerY();
        });
        check(x>0 && y>0,"not visible");
    }
    void tap(){event(0,0,0);SystemClock.sleep(45);event(1,0,0);}
    @Override public void onStart(){
        Bundle result=new Bundle();
        try{
            Context c=getTargetContext();
            check(c.getPackageName().endsWith(".uitest") && !Recovery.allowed(c),"test copy required");
            c.getSharedPreferences("options",0).edit().putBoolean(ShortcutSetup.SEEN,true).commit();
            m=(MainActivity)startActivitySync(new Intent(c,MainActivity.class).addFlags(Intent.FLAG_ACTIVITY_NEW_TASK|Intent.FLAG_ACTIVITY_CLEAR_TASK));
            for(int i=0;i<240 && !ready;i++){
                SystemClock.sleep(75);
                runOnMainSync(()->ready=m.resumed && m.ready && !m.explore && m.voice!=null);
            }
            check(ready,"TTS unavailable");
            runOnMainSync(()->m.voice.setOnUtteranceProgressListener(new UtteranceProgressListener(){
                public void onStart(String id){starts++;}
                public void onDone(String id){}
                public void onError(String id){}
            }));
            SystemClock.sleep(1400);
            point(0);event(0,0,0);SystemClock.sleep(420);event(1,0,0);
            SystemClock.sleep(600);check(starts>0 && m.cursor==0,"repeat focused control");
            event(0,0,0);event(1,90,0);SystemClock.sleep(850);check(m.stops.get(m.cursor)==m.heading,"next");
            event(0,0,0);event(1,-90,0);SystemClock.sleep(850);check(m.cursor==0,"previous");
            point(1);event(0,0,0);SystemClock.sleep(150);point(2);event(2,0,0);event(1,0,0);
            SystemClock.sleep(800);check(m.stops.get(m.cursor)==m.buttons.get(2),"explore");
            int settings=m.buttons.size()-1;
            point(settings);event(0,0,0);SystemClock.sleep(375);event(1,0,0);
            check(m.stops.get(m.cursor)==m.buttons.get(settings),"focus settings");
            SystemClock.sleep(550);tap();SystemClock.sleep(105);tap();SystemClock.sleep(900);
            check(m.settings,"activate settings");
            event(0,0,0);event(2,0,80);event(1,-85,80);SystemClock.sleep(650);
            check(!m.settings && m.stops.get(m.cursor)==m.buttons.get(settings) && starts>=5,"angle or speech");
            result.putString("selfVoice","PASS repeat, flicks, exploration, double tap, angle, TTS starts "+starts);
        }catch(Throwable t){result.putString("failure",t.toString());}
        // Remain in the test window until the reader returns.
        for(int i=0;i<190 && m!=null && !m.manager.isTouchExplorationEnabled();i++)SystemClock.sleep(100);
        if(m!=null){
            SystemClock.sleep(480);
            runOnMainSync(()->result.putBoolean("handoff",m.explore && !m.ready && m.voice==null));
        }
        finish(Activity.RESULT_OK,result);
    }
}
