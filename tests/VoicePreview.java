package org.accessible.bounceback;
import android.os.SystemClock;
import android.view.*;
import android.content.Context;
import android.content.res.Configuration;
import android.graphics.Rect;
import android.widget.ScrollView;
import static org.accessible.bounceback.Trial.check;

// Exercise the real TTS and touch code without disabling the user's reader.
public final class VoicePreview extends MainActivity {
    android.content.ClipData copied;
    @Override void copyToClipboard(android.content.ClipData clip){copied=clip;}
    final java.util.List<android.content.Intent> settingsAttempts=new java.util.ArrayList<>();
    @Override boolean launchSettings(android.content.Intent intent){
        settingsAttempts.add(intent);
        return false;
    }
    static boolean large;
    static boolean simulateLanguage;
    boolean simulatedReader;
    SpeechLanguage.Result simulatedChoice=SpeechLanguage.Result.ENGLISH;
    int choices;
    @Override java.util.Locale interfaceLanguage(){
        return simulateLanguage?java.util.Locale.forLanguageTag("ar"):super.interfaceLanguage();
    }
    @Override SpeechLanguage.Result chooseVoice(java.util.Locale language){
        if(!simulateLanguage)return super.chooseVoice(language);
        choices++;
        return simulatedChoice;
    }
    @Override protected void attachBaseContext(Context base){
        if(simulateLanguage){
            Configuration cfg=new Configuration(base.getResources().getConfiguration());
            cfg.setLocale(java.util.Locale.forLanguageTag("ar-XB"));
            base=base.createConfigurationContext(cfg);
        }else if(large){
            Configuration cfg=new Configuration(base.getResources().getConfiguration());
            cfg.fontScale=2f;
            base=base.createConfigurationContext(cfg);
        }
        super.attachBaseContext(base);
    }
    void scrub(Trial t,int direction,int legs){
        t.runOnMainSync(()->{
            long start=SystemClock.uptimeMillis();
            MotionEvent.PointerProperties[] ids=new MotionEvent.PointerProperties[2];
            MotionEvent.PointerCoords[] points=new MotionEvent.PointerCoords[2];
            for(int i=0;i<2;i++){
                ids[i]=new MotionEvent.PointerProperties();
                ids[i].id=i;ids[i].toolType=MotionEvent.TOOL_TYPE_FINGER;
                points[i]=new MotionEvent.PointerCoords();
                points[i].y=dp(300+i*65);points[i].pressure=1;
            }
            int second=1<<MotionEvent.ACTION_POINTER_INDEX_SHIFT;
            for(int n=0;n<legs+4;n++){
                int action=n==0?MotionEvent.ACTION_DOWN:n==1?MotionEvent.ACTION_POINTER_DOWN|second:
                    n==legs+2?MotionEvent.ACTION_POINTER_UP|second:n==legs+3?MotionEvent.ACTION_UP:MotionEvent.ACTION_MOVE;
                int leg=Math.max(0,Math.min(legs,n-1));
                for(MotionEvent.PointerCoords p:points)p.x=dp(170+direction*80*(leg%2));
                MotionEvent e=MotionEvent.obtain(start,start+n*85,action,n==0||n==legs+3?1:2,
                    ids,points,0,0,1,1,0,0,InputDevice.SOURCE_TOUCHSCREEN,0);
                dispatchTouchEvent(e);e.recycle();
            }
        });
        SystemClock.sleep(250);
    }
    void visible(Trial t){
        t.waitForIdleSync();
        View v=stops.get(cursor);
        Rect rect=new Rect();
        check(v.isSelected() && v.getLocalVisibleRect(rect) && rect.height()==v.getHeight(),
            "clipped "+words+" "+rect+" height "+v.getHeight());
    }
    void navigation(Trial t,DeviceShortcuts sandbox){
        t.verify("Settings",true);
        ScrollView scroll=(ScrollView)list.getParent();
        check(getResources().getConfiguration().fontScale==2f && scroll.getScrollY()==0,"large initial");
        for(int i=1;i<stops.size();i++){t.flick(this,1);visible(t);check(cursor==i,"forward");}
        check(scroll.getScrollY()>0,"no overflow");
        for(int i=cursor-1;i>=1;i--){t.flick(this,-1);visible(t);check(cursor==i,"reverse");}
        check(scroll.getScrollY()==0,"scroll to top");
        t.runOnMainSync(()->shortcuts=new ShortcutSetup(this,sandbox));
        t.verify(getString(SHORTCUT_TITLE),true);
        t.verify("Hold both volume buttons",true);
        t.flick(this,1);t.flick(this,1);
        check(words.startsWith("Warning. In use by") && focusId==null,"warning "+words);
        scrub(t,1,2);
        check(shortcuts.page==ShortcutChange.VOLUME,"partial scrub went back");
        scrub(t,1,3);
        check(words.startsWith("Hold both volume buttons, button"),"shortcut return "+words);
        visible(t);
        scrub(t,-1,3);
        check(words.contains(getString(SHORTCUT_TITLE)+", button"),"settings return "+words);
        visible(t);
        t.verify("Back",true);
        check(words.equals("Settings, button"),"home return");
        visible(t);
    }
    boolean silentBeforeFinish;
    @Override public void finish(){
        silentBeforeFinish=voice==null && !ready && pendingHint==null && focusId==null;
        super.finish();
    }
    void testClose(Trial t,boolean playing){
        t.runOnMainSync(()->{hint="";select(0,true);});
        boolean[] activated={false};
        for(int i=0;i<400 && !activated[0];i++){
            SystemClock.sleep(20);
            t.runOnMainSync(()->{
                if(playing ? hint.equals("Double tap to close BounceBack.") && voice.isSpeaking()
                           : pendingHint!=null && hint.isEmpty()){
                    activated[0]=true;
                    activate();
                }
            });
        }
        check(activated[0],"Close hint state not reached, playing="+playing);
        check(silentBeforeFinish && isFinishing(),"speech still active at finish");
        SystemClock.sleep(HINT_DELAY+100);
        check(playing || hint.isEmpty(),"late Close hint");
    }
    volatile long spoken;
    int failedRequests;
    boolean stall;
    @Override int speakText(String text,String id){
        if(simulateLanguage)return android.speech.tts.TextToSpeech.SUCCESS;
        if(stall)return android.speech.tts.TextToSpeech.SUCCESS;
        if(failedRequests>0){failedRequests--;return android.speech.tts.TextToSpeech.ERROR;}
        return super.speakText(text,id);
    }
    void checkFailures(Trial t){
        t.runOnMainSync(()->{
            stall=true;select(0,true);
            int old=session;String stale=speakingId;
            step(1);
            speechError(old,stale);
            if(session!=old)return;
            stall=false;
            speechError(old,speakingId);
        });
        waitForSpeech(t);
        check(words.equals("BounceBack, heading") && cursor==1 && focusId==null,"async retry "+words);
        t.runOnMainSync(()->{stall=true;select(0,true);});
        // Keep both attempts stalled even if reconnecting to the engine is slow.
        for(int i=0;i<320 && voice!=null;i++)SystemClock.sleep(50);
        t.runOnMainSync(()->stall=false);
        t.waitForIdleSync();
        check(voice==null && !startingSpeech && pendingHint==null && speechTimer==null,"stall fallback");
        t.runOnMainSync(()->list.getChildAt(1).performClick());
        waitForSpeech(t);
        t.runOnMainSync(()->{failedRequests=2;select(0,true);});
        for(int i=0;i<100 && (startingSpeech || voice!=null);i++)SystemClock.sleep(50);
        t.waitForIdleSync();
        check(!ready && !startingSpeech && voice==null && failedRequests==0,"bounded retry");
        t.runOnMainSync(()->list.getChildAt(1).performClick());
        waitForSpeech(t);
    }
    void waitForSpeech(Trial t){
        for(int i=0;i<220;i++){
            boolean[] done={false};
            t.runOnMainSync(()->done[0]=ready && !retrying && speakingId==null);
            if(done[0])return;
            SystemClock.sleep(50);
        }
        throw new AssertionError("no speech after retry "+words);
    }
    volatile String words="";
    @Override boolean readerActive(){return simulatedReader;}
    volatile long finished,hintAt;
    volatile String hint="";
    @Override void completed(String id){
        if(id!=null && id.equals(focusId))finished=SystemClock.uptimeMillis();
        super.completed(id);
    }
    @Override void say(String text,boolean focus){
        if(focus){spoken=SystemClock.uptimeMillis();words=text;}
        else if(text.startsWith("Double tap")){hintAt=SystemClock.uptimeMillis();hint=text;}
        else words=text;
        super.say(text,focus);
    }
    @Override public void setContentView(View view){
        view.setImportantForAccessibility(View.IMPORTANT_FOR_ACCESSIBILITY_NO_HIDE_DESCENDANTS);
        super.setContentView(view);
    }
}
