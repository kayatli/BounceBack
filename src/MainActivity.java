package org.accessible.bounceback;

import android.app.*;
import android.content.*;
import android.content.res.Configuration;
import android.content.res.Resources;
import android.graphics.*;
import android.graphics.drawable.*;
import android.os.*;
import android.speech.tts.TextToSpeech;
import android.speech.tts.UtteranceProgressListener;
import android.view.*;
import android.view.accessibility.*;
import android.widget.*;
import java.lang.ref.WeakReference;
import java.util.*;
import static org.accessible.bounceback.Recovery.*;

public class MainActivity extends Activity implements Touch.Menu {
    // Reading order also includes non-interactive setup instructions.
    final List<TextView> stops=new ArrayList<>();
    final List<Button> buttons=new ArrayList<>();
    final List<String> descriptions=new ArrayList<>();
    final Map<Button,String> values=new HashMap<>();
    static final int SHORTCUT_TITLE=R.string.shortcut_title;
    private static final String RATE = "rate";
    static final String VIBRATION = "buzz";
    private static final int SPEECH_START_TIMEOUT_MS = 5000;

    // Keep existing preference IDs stable across updates.
    enum Speed {
        SYSTEM(0, R.string.speed_system, 1f),
        SLOW(1, R.string.speed_slower, .75f),
        FAST(2, R.string.speed_faster, 1.25f),
        FASTEST(3, R.string.speed_fastest, 1.5f);

        final int id;
        final int label;
        final float multiplier;

        Speed(int id, int label, float multiplier) {
            this.id = id;
            this.label = label;
            this.multiplier = multiplier;
        }

        Speed next() {
            Speed[] all = values();
            return all[(ordinal() + 1) % all.length];
        }
    }

    Speed selectedSpeed() {
        int saved = options.getInt(RATE, Speed.SYSTEM.id);
        for (Speed speed : Speed.values()) {
            if (speed.id == saved) return speed;
        }
        return Speed.SYSTEM;
    }

    AccessibilityManager manager;
    LinearLayout list;
    TextView heading;
    static final int WELCOME=R.string.welcome;
    boolean welcomePending=true;
    String windowWelcome;
    SharedPreferences options;
    Touch touch;
    ShortcutSetup shortcuts;
    PermissionGuide guide;
    TextToSpeech voice;
    private Resources englishResources;
    private boolean fallbackAnnounced,renderedWelcome;
    private Notice renderedNotice;
    private boolean renderedUrgent;
    private String renderedReader;

    @Override public Resources getResources(){
        return englishResources==null?super.getResources():englishResources;
    }

    private void useEnglish(boolean enabled){
        if(enabled==(englishResources!=null))return;
        if(enabled){
            Configuration override=new Configuration();
            override.setLocale(Locale.ENGLISH);
            englishResources=getBaseContext().createConfigurationContext(override).getResources();
        }else englishResources=null;
        getWindow().getDecorView().setLayoutDirection(getResources().getConfiguration().getLayoutDirection());
    }

    Locale interfaceLanguage(){
        return Locale.forLanguageTag(super.getResources().getString(R.string.speech_language));
    }

    SpeechLanguage.Result chooseVoice(Locale language){
        Locale preferred=super.getResources().getConfiguration().getLocales().get(0);
        return SpeechLanguage.choose(new AndroidSpeech(voice),language,preferred);
    }

    boolean startingSpeech,ready,resumed,explore,busy,dark,settings,managing;
    // Initial button and self-voicing cursor use different lists. Headings and
    // instructions participate in reading order, never in control numbering.
    int index,cursor,session,fg,bg,accent,card,returnIndex;
    static final String TOP="startAtTop";
    boolean opensAtTop(){return options.getBoolean(TOP,true);}
    String intro,error="";
    boolean launchFeedback,openingPreferenceChanged,menuVisible,hadPermission;
    final SettingsPage preferences = new SettingsPage(this);
    final ReaderMenu readers = new ReaderMenu(this);
    final AccessibilityManager.TouchExplorationStateChangeListener readerChanged=active->{
        if(!resumed || busy || active==explore)return;
        if(active)stopVoice();
        render();
    };
    final Runnable monitor=new Runnable(){
        public void run(){
            if(!resumed)return;
            expire(MainActivity.this);
            boolean waiting=!target(MainActivity.this).isEmpty();
            if(busy && !waiting && success){success=false;dismiss();finish();return;}
            boolean permission=allowed(MainActivity.this);
            if(!waiting && permission!=hadPermission){
                hadPermission=permission;
                render();
            }else if(busy!=waiting || (!waiting && explore!=readerActive()))render();
            handler.postDelayed(this,250);
        }
    };
    @Override public void onCreate(Bundle b){
        super.onCreate(b);
        launchFeedback=b==null;
        if(b!=null)welcomePending=b.getBoolean("welcomePending",true);
        options=getSharedPreferences("options",0);
        guide=new PermissionGuide(this,b);
        shortcuts=new ShortcutSetup(this);
        manager=getSystemService(AccessibilityManager.class);
        touch=new Touch(this,getResources().getDisplayMetrics().density);
        dark=(getResources().getConfiguration().uiMode & Configuration.UI_MODE_NIGHT_MASK)
            ==Configuration.UI_MODE_NIGHT_YES;
        fg=dark?0xfff4f8ff:0xff12233a;bg=dark?0xff0b1421:0xfff3f6fa;
        accent=dark?0xff68f1d0:0xff00634f;card=dark?0xff1c2c40:0xffffffff;
        if (!dark) AndroidUi.useDarkIcons(getWindow());
        if(Build.VERSION.SDK_INT>=33)getOnBackInvokedDispatcher().registerOnBackInvokedCallback(
            android.window.OnBackInvokedDispatcher.PRIORITY_DEFAULT,this::back);
    }
    @Override protected void onSaveInstanceState(Bundle out){
        guide.save(out);
        out.putBoolean("welcomePending",welcomePending);
        super.onSaveInstanceState(out);
    }
    @Override public boolean dispatchPopulateAccessibilityEvent(AccessibilityEvent event){
        boolean handled=super.dispatchPopulateAccessibilityEvent(event);
        // Supply the launch wording through the window event. Never speak over a reader.
        if(windowWelcome!=null && event.getEventType()==AccessibilityEvent.TYPE_WINDOW_STATE_CHANGED){
            event.getText().clear();
            event.getText().add(windowWelcome);
            windowWelcome=null;
            return true;
        }
        return handled;
    }
    @Override protected void onNewIntent(Intent intent){
        super.onNewIntent(intent);
        // Android pauses a foreground activity before delivering another launch.
        // Only a full stop (e.g. Home) ends the previous visible session.
        if(menuVisible){
            if(!busy && target(this).isEmpty())closeMenu();
        }else welcomePending=true;
    }
    @Override protected void onResume(){
        super.onResume();
        if(isFinishing())return;
        if(readerActive())useEnglish(false);
        menuVisible=true;resumed=true;expire(this);
        hadPermission=guide.available();
        if(success && busy){success=false;dismiss();finish();return;}
        manager.addTouchExplorationStateChangeListener(readerChanged);
        boolean opening=launchFeedback && target(this).isEmpty();
        launchFeedback=false;
        if(opening && options.getBoolean(LaunchVolume.KEY,LaunchVolume.DEFAULT) &&
            checkSelfPermission(android.Manifest.permission.MODIFY_AUDIO_SETTINGS)==
                android.content.pm.PackageManager.PERMISSION_GRANTED){
            try{
                LaunchVolume.Channel blocked=LaunchVolume.check(new AndroidAudio(this),true,AndroidAudio.separateVolume(manager));
                if(blocked!=null)error=getString(blocked==LaunchVolume.Channel.MEDIA?
                    R.string.media_volume_check:R.string.accessibility_volume_check);
            }catch(RuntimeException unavailable){error=getString(R.string.volume_check);}
        }
        render();handler.postDelayed(monitor,250);
        if(opening && !busy){
            View root=list;
            root.post(()->{if(resumed && !busy && root.isAttachedToWindow())pulse();});
        }
    }
    @Override protected void onPause(){
        manager.removeTouchExplorationStateChangeListener(readerChanged);
        resumed=false;handler.removeCallbacks(monitor);touch.reset();stopVoice();super.onPause();
    }
    @Override protected void onStop(){
        menuVisible=false;
        useEnglish(false);
        fallbackAnnounced=false;
        super.onStop();
        launchFeedback=true;
    }
    boolean readerActive(){return manager.isTouchExplorationEnabled();}
    String prompt="";
    boolean retrying,replayFocus;
    String speakingId,replay;
    Runnable speechTimer;
    void cancelSpeechTimer(){
        if(speechTimer!=null)handler.removeCallbacks(speechTimer);
        speechTimer=null;
    }
    void watchSpeech(int generation,String id,long delay){
        cancelSpeechTimer();
        speechTimer=()->{
            if(session==generation && Objects.equals(id,speakingId))speechFailed();
        };
        handler.postDelayed(speechTimer,delay);
    }
    static final int HINT_DELAY=800;
    static final String HINTS="selfVoiceHints";
    static final boolean HINTS_DEFAULT=true;
    long utterance;
    String focusId;
    Runnable pendingHint;
    void cancelHint(){
        focusId=null;
        if(pendingHint!=null)handler.removeCallbacks(pendingHint);
        pendingHint=null;
    }
    void completed(String id){
        if(id==null || !id.equals(focusId))return;
        pendingHint=()->{
            if(!id.equals(focusId) || !resumed || busy || !ready || readerActive())return;
            if(cursor>=stops.size() || !(stops.get(cursor) instanceof Button))return;
            String hint=hintFor((Button)stops.get(cursor));
            if(hint!=null)say(hint,false);
        };
        handler.postDelayed(pendingHint,HINT_DELAY);
    }
    void startVoice(){
        final int generation=++session;
        startingSpeech=true;
        watchSpeech(generation,null,SPEECH_START_TIMEOUT_MS);
        try{
            // The speech service may still be connecting after this screen closes.
            WeakReference<MainActivity> owner=new WeakReference<>(this);
            voice=new TextToSpeech(getApplicationContext(),status->handler.post(()->{
                MainActivity activity=owner.get();
                if(activity!=null)activity.voiceInitialized(generation,status);
            }));
        }catch(RuntimeException unavailable){
            // Let the opening screen finish building before showing a failure.
            handler.post(()->{if(session==generation)speechFailed();});
        }
    }
    void voiceInitialized(int generation,int status){
        if(session!=generation || !startingSpeech || !resumed || readerActive())return;
        cancelSpeechTimer();
        startingSpeech=false;
        if(status!=TextToSpeech.SUCCESS || voice==null){speechFailed();return;}
        try{
            Locale language=interfaceLanguage();
            SpeechLanguage.Result choice=chooseVoice(language);
            if(choice==SpeechLanguage.Result.UNAVAILABLE){speechFailed();return;}
            boolean fallback=choice==SpeechLanguage.Result.ENGLISH;
            if(fallback!=(englishResources!=null)){
                // Rebuild the same page before speaking. Never replay words from the previous language.
                useEnglish(fallback);
                replay=null;
                welcomePending|=renderedWelcome;
                if(renderedNotice!=null && notice==null){
                    notice=renderedNotice;urgent=renderedUrgent;focusReader=renderedReader;
                }
                render();
                if(session!=generation || busy || readerActive())return;
            }
            int result=voice.setOnUtteranceProgressListener(new UtteranceProgressListener(){
                public void onStart(String id){handler.post(()->{
                    if(generation==session && id.equals(speakingId))
                        watchSpeech(generation,id,Math.max(30000L,250L*replay.length()));
                });}
                public void onDone(String id){handler.post(()->{
                    if(generation!=session || !id.equals(speakingId))return;
                    cancelSpeechTimer();speakingId=null;retrying=false;completed(id);
                });}
                public void onError(String id){handler.post(()->speechError(generation,id));}
            });
            if(result==TextToSpeech.ERROR){speechFailed();return;}
            Speed speed = selectedSpeed();
            if (speed != Speed.SYSTEM) voice.setSpeechRate(speed.multiplier);
            ready=true;
            if(fallback && !fallbackAnnounced){
                fallbackAnnounced=true;
                String warning=getString(R.string.english_fallback,language.getDisplayLanguage(Locale.ENGLISH));
                say(getString(R.string.spoken_pair,warning,prompt));
            }else if(retrying && replay!=null)say(replay,replayFocus);
            else say(prompt);
        }catch(RuntimeException unavailable){speechFailed();}
    }
    void speechError(int generation,String id){
        if(session==generation && id!=null && id.equals(speakingId))speechFailed();
    }
    void stopVoice(){
        cancelHint();cancelSpeechTimer();speakingId=null;replay=null;
        session++;ready=false;startingSpeech=false;retrying=false;
        TextToSpeech engine=voice;voice=null;
        if(engine!=null){
            try{engine.setOnUtteranceProgressListener(null);}catch(RuntimeException ignored){}
            try{engine.stop();}catch(RuntimeException ignored){}
            try{engine.shutdown();}catch(RuntimeException ignored){}
        }
    }
    void speechFailed(){
        String words=replay;
        boolean again=retrying;
        stopVoice();
        touch.reset();
        if(!resumed || busy || isFinishing() || readerActive())return;
        if(!again){
            retrying=true;replay=words;startVoice();return;
        }
        // Standard touch controls remain usable when the system cannot speak.
        TextView warning=new TextView(this);
        warning.setText(getString(R.string.speech_unavailable));
        warning.setTextColor(fg);warning.setTextSize(18);
        warningSymbol(warning);
        Button retry=new Button(this);
        styleControl(retry,getString(R.string.retry_speech),getString(R.string.retry_speech),false,true);
        retry.setOnClickListener(v->{if(resumed && !busy)render();});
        list.addView(warning,0);list.addView(retry,1);
        list.post(()->{if(warning.isAttachedToWindow())warning.requestRectangleOnScreen(
            new Rect(0,0,warning.getWidth(),warning.getHeight()),true);});
    }
    int speakText(String words,String id){
        return voice.speak(words,TextToSpeech.QUEUE_FLUSH,null,id);
    }
    void say(String words){say(words,true);}
    void say(String words,boolean focus){
        cancelHint();
        if(!ready || voice==null || readerActive() || busy || !resumed)return;
        String id="menu-"+(++utterance);
        if(focus && options.getBoolean(HINTS,HINTS_DEFAULT))focusId=id;
        speakingId=id;replay=words;replayFocus=focus;
        watchSpeech(session,id,SPEECH_START_TIMEOUT_MS);
        try{
            if(speakText(words,id)==TextToSpeech.ERROR)speechFailed();
        }catch(RuntimeException unavailable){speechFailed();}
    }
    void copyToClipboard(ClipData clip){
        getSystemService(ClipboardManager.class).setPrimaryClip(clip);
    }
    void announce(String words){
        if(explore || !ready)Toast.makeText(this,words,Toast.LENGTH_SHORT).show();
        else say(words,false);
    }
    void pulse(){
        if(options.getBoolean(VIBRATION,true))list.performHapticFeedback(HapticFeedbackConstants.VIRTUAL_KEY);
    }
    void readStop(TextView v){
        if(v instanceof Button)say(description(buttons.indexOf(v)));
        else if(v.isAccessibilityHeading())say(getString(R.string.spoken_heading,v.getText()),false);
        else say(v.getText().toString(),false);
    }
    void select(int i,boolean scroll){
        if(i>=0 && i<buttons.size())selectStop(stops.indexOf(buttons.get(i)),scroll);
    }
    void selectStop(int i,boolean scroll){
        if(i<0 || i>=stops.size())return;
        if(i!=cursor)pulse();
        cursor=i;
        for(int n=0;n<stops.size();n++)stops.get(n).setSelected(n==i);
        TextView v=stops.get(i);
        if(scroll)v.requestRectangleOnScreen(new Rect(0,0,v.getWidth(),v.getHeight()),true);
        readStop(v);
    }
    public void explore(int x,int y,boolean firstContact){
        Rect r=new Rect();
        int[] p=new int[2];
        for(int i=0;i<stops.size();i++){
            TextView v=stops.get(i);
            v.getLocationOnScreen(p);
            if(v.getLocalVisibleRect(r) && r.contains(x-p[0],y-p[1])){
                if(i!=cursor)selectStop(i,false);
                else if(firstContact)readStop(v);
                return;
            }
        }
    }
    public void step(int d){selectStop(Math.max(0,Math.min(stops.size()-1,cursor+d)),true);}
    public void activate(){
        if(cursor<stops.size() && stops.get(cursor) instanceof Button)stops.get(cursor).performClick();
    }
    @Override public boolean dispatchTouchEvent(MotionEvent e){
        if (busy) return true;
        boolean selfVoicing = !readerActive();
        if (selfVoicing && startingSpeech) return true;
        if (selfVoicing && ready) {
            if(e.getActionMasked()==MotionEvent.ACTION_DOWN ||
                e.getActionMasked()==MotionEvent.ACTION_POINTER_DOWN)cancelHint();
            touch.handle(e);return true;
        }
        return super.dispatchTouchEvent(e);
    }
    int dp(int n){return Math.round(n*getResources().getDisplayMetrics().density);}
    TextView text(String s,boolean heading){
        TextView t=new TextView(this);t.setText(s);t.setTextSize(heading?30:18);t.setSingleLine(false);
        if(heading){
            this.heading=t;
            t.setTypeface(Typeface.DEFAULT_BOLD);
            t.setScreenReaderFocusable(true);
            stops.add(t);
            if(!explore)highlightText(t);
        }
        t.setTextColor(heading?fg:dark?0xffcedbec:0xff344961);t.setAccessibilityHeading(heading);
        t.setPadding(0,dp(6),0,dp(heading?18:14));
        if(!heading)list.addView(t,new LinearLayout.LayoutParams(-1,-2));
        return t;
    }
    TextView instruction(String words){
        TextView t=text(words,false);
        t.setScreenReaderFocusable(true);
        t.setImportantForAccessibility(View.IMPORTANT_FOR_ACCESSIBILITY_YES);
        t.setMinHeight(dp(48));
        t.setPadding(dp(6),dp(8),dp(6),dp(12));
        t.setLineSpacing(0,1.10f);
        highlightText(t);
        stops.add(t);
        return t;
    }
    void subheading(String title){
        TextView t=instruction(title);
        t.setAccessibilityHeading(true);
        t.setTypeface(Typeface.DEFAULT_BOLD);
        t.setTextColor(fg);
        t.setTextSize(22);
    }
    void highlightText(TextView t){
        StateListDrawable focus=new StateListDrawable();
        focus.addState(new int[]{android.R.attr.state_selected},shape(dark?0xff123e3c:0xffdbf6ed,accent,2));
        t.setBackground(focus);
    }
    GradientDrawable shape(int fill,int line,int thick){
        GradientDrawable d=new GradientDrawable();d.setColor(fill);
        d.setCornerRadius(dp(16));d.setStroke(dp(thick),line);return d;
    }
    void button(String label,String speech,boolean active,Runnable action){
        addControl(new Button(this),label,speech,active,action);
    }
    // Compound drawables share the label's accessibility node and touch target.
    void symbol(TextView control,int resource){
        symbol(control,resource,control.getCurrentTextColor()==bg ? bg : accent);
    }
    void warningSymbol(TextView control){
        symbol(control,R.drawable.ic_warning,dark?0xffffc857:0xff874900);
    }
    void errorSymbol(TextView control){
        symbol(control,R.drawable.ic_error,dark?0xffffaaa5:0xffa32125);
    }
    private void symbol(TextView control,int resource,int tint){
        Drawable icon=getDrawable(resource).mutate();
        icon.setTint(tint);
        // Grow from 24 to 32 dp without squeezing multiline labels on narrow screens.
        float scale=getResources().getConfiguration().fontScale;
        int size=dp(24+Math.round(8*Math.max(0f,Math.min(1f,scale-1f))));
        icon.setBounds(0,0,size,size);
        control.setCompoundDrawablePadding(dp(12));
        control.setCompoundDrawablesRelative(icon,null,null,null);
    }
    void button(String label,int resource,Runnable action){
        Button control=new Button(this);
        addControl(control,label,label,false,action);
        symbol(control,resource);
    }
    enum Kind { CHOICE, ACTIVE, CLOSE }
    void value(Button b,String state){
        values.put(b,state);
        b.setStateDescription(state);
    }
    // Use the same controls and row order as Android, even when no service is running.
    String description(int i){
        Button b=buttons.get(i);
        String role=getString(R.string.role_button),state=values.get(b);
        if(b instanceof Switch){
            role=getString(R.string.role_switch);
            state=((Switch)b).isChecked()?getString(R.string.state_on):getString(R.string.state_off);
        }else if(b instanceof CheckBox){
            role=getString(R.string.role_checkbox);
            state=((CheckBox)b).isChecked()?getString(R.string.state_checked):getString(R.string.state_unchecked);
        }
        String words=state==null?getString(R.string.spoken_control,descriptions.get(i),role)
            :getString(R.string.spoken_state,descriptions.get(i),role,state);
        if(b.getParent() instanceof ControlList){
            ControlList rows=(ControlList)b.getParent();
            words=getString(R.string.spoken_position,words,rows.indexOfChild(b)+1,rows.getChildCount());
        }
        return words;
    }
    static final class ControlList extends LinearLayout {
        ControlList(Context context){
            super(context);
            setOrientation(VERTICAL);
            setImportantForAccessibility(IMPORTANT_FOR_ACCESSIBILITY_YES);
        }
        @Override public void onInitializeAccessibilityNodeInfo(AccessibilityNodeInfo info){
            super.onInitializeAccessibilityNodeInfo(info);
            info.setCollectionInfo(AndroidUi.controlList(getChildCount()));
        }
    }
    void groupControls(int start,int end){
        if(end<=start)return;
        ControlList rows=new ControlList(this);
        int at=list.indexOfChild(buttons.get(start));
        for(int n=start;n<end;n++){
            Button b=buttons.get(n);
            list.removeView(b);
            rows.addView(b);
        }
        list.addView(rows,at,new LinearLayout.LayoutParams(-1,-2));
    }
    String hintFor(Button b){
        if(b instanceof CheckBox)return ((CheckBox)b).isChecked()?
            getString(R.string.hint_uncheck):getString(R.string.hint_check);
        if(b instanceof Switch)return getString(R.string.hint_toggle);
        if(b.getTag()==Kind.CHOICE)return getString(R.string.hint_change);
        if(b.getTag()==Kind.ACTIVE)return getString(R.string.hint_active);
        if(b.getTag()==Kind.CLOSE)return getString(R.string.hint_close);
        return getString(R.string.hint_activate);
    }
    private void styleControl(Button b,String label,String speech,boolean active,boolean primary){
        b.setText(label);b.setContentDescription(speech);b.setTextSize(21);b.setSingleLine(false);b.setEllipsize(null);b.setAllCaps(false);
        b.setTextColor(primary?bg:active?accent:fg);b.setGravity(Gravity.START|Gravity.CENTER_VERTICAL);
        b.setTypeface(Typeface.DEFAULT_BOLD);
        int vertical=dp(12);
        b.setPadding(dp(20),vertical,dp(20),vertical);b.setMinHeight(dp(76));
        b.setFilterTouchesWhenObscured(true);
        StateListDrawable states=new StateListDrawable();
        int tint=dark?0xff123e3c:0xffdbf6ed;
        for(int state:new int[]{android.R.attr.state_focused,android.R.attr.state_selected,android.R.attr.state_pressed})
            states.addState(new int[]{state},shape(primary?fg:tint,active?fg:accent,4));
        states.addState(new int[]{},primary?shape(accent,accent,0):
            shape(active?tint:card,active?accent:dark?0xff7891ac:0xff73859b,active?2:1));
        b.setBackground(states);
    }
    void addControl(Button b,String label,String speech,boolean active,Runnable action){
        addControl(b,label,speech,active,false,action);
    }
    Button primaryButton(String label,Runnable action){
        Button control=new Button(this);
        addControl(control,label,label,false,true,action);
        return control;
    }
    private void addControl(Button b,String label,String speech,boolean active,boolean primary,Runnable action){
        styleControl(b,label,speech,active,primary);
        b.setOnClickListener(v -> {
            int position = buttons.indexOf(b);
            if (!resumed || busy || position < 0) return;
            // Save the actual row, independent of the number or order of settings.
            if (settings && !managing && !shortcuts.visible && !guide.visible() && position > 0) {
                returnIndex = position;
            }
            cancelHint();
            pulse();
            action.run();
        });
        list.addView(b,new LinearLayout.LayoutParams(-1,-2));buttons.add(b);stops.add(b);descriptions.add(speech);
        ((LinearLayout.LayoutParams)b.getLayoutParams()).bottomMargin=dp(10);
    }
    void button(String label,Runnable action){button(label,label,false,action);}
    void page(String name){intro=getString(R.string.page_heading,name)+" ";text(name,true);}
    TextView info(String msg){intro+=msg+" ";return instruction(msg);}
    // Keep the title below the navigation control. On short displays or at
    // large font scales let it scroll if pinning it would crowd the controls.
    void attachHeading(LinearLayout screen,ScrollView scroll){
        Configuration config=getResources().getConfiguration();
        int width=dp(Math.min(560,Math.max(1,config.screenWidthDp-40)));
        heading.measure(View.MeasureSpec.makeMeasureSpec(width,View.MeasureSpec.EXACTLY),
            View.MeasureSpec.makeMeasureSpec(0,View.MeasureSpec.UNSPECIFIED));
        LinearLayout.LayoutParams params=new LinearLayout.LayoutParams(-1,-2);
        if(heading.getMeasuredHeight()+dp(80+280)<=dp(config.screenHeightDp))
            screen.addView(heading,params);
        else list.addView(heading,0,params);
        // Keep the scrollbar in the side gutter without narrowing the rows.
        LinearLayout.LayoutParams viewport=new LinearLayout.LayoutParams(-1,0,1);
        viewport.setMarginEnd(-dp(8));
        scroll.setPaddingRelative(0,0,dp(8),0);
        screen.addView(scroll,viewport);
    }
    void render(){render(false);}
    void render(boolean brief){render(brief,null);}
    void returnTo(String label){render(true,label);}
    private void addNavigation(LinearLayout screen, boolean readerList) {
        if(readerList)button(getString(R.string.close),this::closeMenu);
        else button(getString(R.string.back),this::back);
        Button nav=buttons.get(0);
        list.removeView(nav);
        symbol(nav,readerList?R.drawable.ic_close:R.drawable.ic_arrow_back);
        if(readerList)nav.setTag(Kind.CLOSE);
        nav.setTextSize(19);
        nav.setMinHeight(dp(60));nav.setMinimumHeight(dp(60));
        nav.setPadding(dp(16),dp(10),dp(16),dp(10));
        LinearLayout.LayoutParams params=new LinearLayout.LayoutParams(-2,-2);
        params.gravity=Gravity.START;
        params.bottomMargin=dp(8);
        screen.addView(nav,params);
    }

    private void showSwitching() {
        stopVoice();
        TextView status = new TextView(this);
        status.setImportantForAccessibility(View.IMPORTANT_FOR_ACCESSIBILITY_NO_HIDE_DESCENDANTS);
        status.setBackgroundColor(bg);
        status.setTextColor(fg);
        status.setTextSize(22);
        status.setGravity(Gravity.CENTER);
        status.setText(getString(R.string.switching));
        setContentView(status);
    }

    private void showScreen(LinearLayout screen, Button first, View status, String lead) {
        boolean opening=!hasWindowFocus();
        if(explore){
            stopVoice();
            // Make the initial target visible to the reader during its first window scan.
            first.setFocusedByDefault(true);
            first.setScreenReaderFocusable(true);
        }
        // Use one delegate so the initial focus request never masks the row metadata.
        for(Button b:buttons){
            final boolean initial=explore && b==first;
            b.setAccessibilityDelegate(new View.AccessibilityDelegate(){
                boolean includeMessage=initial && status!=null;
                @Override public void sendAccessibilityEvent(View v,int type){
                    if(type==AccessibilityEvent.TYPE_VIEW_ACCESSIBILITY_FOCUS_CLEARED)includeMessage=false;
                    super.sendAccessibilityEvent(v,type);
                }
                @Override public void onInitializeAccessibilityNodeInfo(View v,AccessibilityNodeInfo info){
                    super.onInitializeAccessibilityNodeInfo(v,info);
                    if(includeMessage && status.getParent()!=null)
                        info.setContentDescription(lead.contains(info.getContentDescription())?
                            lead.trim():lead+info.getContentDescription());
                    if(v.getParent() instanceof ControlList){
                        ControlList rows=(ControlList)v.getParent();
                        info.setCollectionItemInfo(AndroidUi.controlRow(rows.indexOfChild(v)));
                    }
                    if(initial && Build.VERSION.SDK_INT>=34)info.setRequestInitialAccessibilityFocus(true);
                }
            });
        }
        setContentView(screen);
        if(explore){
            // During in-app navigation transfer focus once, after the new page attaches.
            if(!opening || Build.VERSION.SDK_INT<34)first.post(()->{
                if(resumed && first.isAttachedToWindow() && !first.isAccessibilityFocused())
                    first.performAccessibilityAction(AccessibilityNodeInfo.ACTION_ACCESSIBILITY_FOCUS,null);
            });
        }else{
            first.setSelected(true);
            first.post(()->{if(first.isAttachedToWindow())first.requestRectangleOnScreen(
                new Rect(0,0,first.getWidth(),first.getHeight()),true);});
            if (ready) say(prompt);
        }
    }

    private void render(boolean brief,String restore){
        cancelHint();touch.reset();windowWelcome=null;
        if(startingSpeech)replay=null;
        if(readerActive()){
            useEnglish(false);
            fallbackAnnounced=false;
        }
        boolean waiting=!target(this).isEmpty();
        if(readers.updateInPlace(waiting)){
            busy=waiting;
            return;
        }
        buttons.clear();
        stops.clear();
        descriptions.clear();
        values.clear();
        index = cursor = 0;
        busy = waiting;
        if (busy) {
            showSwitching();
            return;
        }
        String manualLabel=readers.manualLabel();
        if(!readers.manualPending() && !error.isEmpty())brief=false;
        explore=readerActive();
        // Connect in parallel with service discovery and view construction.
        if(!explore && voice==null)startVoice();
        LinearLayout screen=new LinearLayout(this);
        screen.setOrientation(LinearLayout.VERTICAL);screen.setBackgroundColor(bg);
        ScrollView scroll=new ScrollView(this);scroll.setBackgroundColor(bg);
        list=new LinearLayout(this);list.setOrientation(LinearLayout.VERTICAL);scroll.addView(list);
        screen.setOnApplyWindowInsetsListener((v,i)->{
            int edge=Math.max(dp(20),(getResources().getDisplayMetrics().widthPixels-dp(560))/2);
            AndroidUi.padContent(v, i, edge, dp(10), dp(20));
            return i;
        });
        boolean setupRoot=!guide.visible() && shortcuts.visible && shortcuts.page==ShortcutSetup.MENU && !settings;
        boolean readerList=!guide.visible() && !shortcuts.visible && !settings
            && !readers.manualPending();
        boolean hasBack=!setupRoot && !readerList;
        if (hasBack || readerList) addNavigation(screen, readerList);
        boolean welcome=readerList && welcomePending;
        renderedWelcome=welcome;
        renderedNotice=null;
        if(readerList)welcomePending=false;
        if(explore && welcome)windowWelcome=getString(WELCOME);
        else if(explore && setupRoot && !brief)windowWelcome=getString(ShortcutSetup.WELCOME);
        if(guide.visible())guide.show();
        else if(shortcuts.visible)shortcuts.show();
        else if(managing)preferences.managePage();
        else if(settings)preferences.optionsPage();
        else if(manualLabel!=null)readers.showManual(manualLabel);
        else readers.show(screen);
        attachHeading(screen,scroll);
        if(settings && !guide.visible() && !shortcuts.visible)
            groupControls(hasBack?1:0,buttons.size());
        int restored=restore==null?-1:descriptions.lastIndexOf(restore);
        if(restored>=0)index=restored;
        Button first=buttons.get(index);
        cursor=stops.indexOf(first);
        String lead="";
        View status=null;
        if(readerList && notice!=null){
            // Use a single ordered utterance. Two separate accessibility events can
            // interrupt each other as the working reader regains focus.
            renderedNotice=notice;renderedUrgent=urgent;renderedReader=focusReader;
            String message=notice.text(this);
            lead=message+" ";
            status=AndroidUi.recoveryStatus(screen,message,this,urgent?R.drawable.ic_error:R.drawable.ic_warning);
            dismiss();
        }
        if (!explore) {
            if(readerList){
                prompt=description(index);
                if(!lead.isEmpty() || welcome)prompt=getString(R.string.spoken_pair,lead.isEmpty()?getString(WELCOME):lead.trim(),prompt);
                if(!brief && !intro.isEmpty())prompt=getString(R.string.spoken_intro,prompt,intro);
            }else prompt=(brief?"":intro)+description(index);
        }
        showScreen(screen, first,status,lead);
    }

    boolean automaticAvailable(){return guide.available();}
    void openSettings(){
        settings=true;
        openingPreferenceChanged=false;
        returnIndex=0;
        render();
    }
    // Some Android builds only expose the general accessibility screen.
    boolean launchSettings(Intent intent){
        try{
            startActivity(intent);
            return true;
        }catch(ActivityNotFoundException | SecurityException unavailable){
            return false;
        }
    }
    void switchNow(String from,String id){
        if(!guide.available()){guide.open();return;}
        stopVoice();
        start(this,from,id);render();
    }
    void changeSpeed(Speed speed) {
        options.edit().putInt(RATE, speed.id).apply();
        if (ready && voice != null) {
            // Reconnect to pick up Android's configured default rate.
            if (speed == Speed.SYSTEM) stopVoice();
            else {
                try {
                    if (voice.setSpeechRate(speed.multiplier) == TextToSpeech.ERROR) stopVoice();
                } catch (RuntimeException unavailable) {
                    stopVoice();
                }
            }
        }
        render(true);
    }

    private void closeMenu(){
        // Stop our TTS before requesting exit, without waiting for onPause.
        if(!explore)stopVoice();
        finish();
    }
    @Override public void onBackPressed(){back();}
    public void back(){
        if(!target(this).isEmpty()){undo(this,true);render();}
        else if(guide.visible())guide.back();
        else if(shortcuts.visible)shortcuts.back();
        else if(managing){managing=false;render();}
        else if(readers.manualPending())readers.cancelManual();
        else if(guide.visitingSettings())guide.returnFromSettings();
        else if(settings){settings=false;returnTo(openingPreferenceChanged?null:getString(R.string.settings));}
        else closeMenu();
    }
    void addTile(){
        if(!shortcuts.device.tileSupported())return;
        try{
            getSystemService(StatusBarManager.class).requestAddTileService(
            new ComponentName(this,ReaderTile.class),getString(R.string.app_name),
            Icon.createWithResource(this,R.drawable.reader),getMainExecutor(),result->{
                if(result==StatusBarManager.TILE_ADD_REQUEST_ERROR_NO_STATUS_BAR_SERVICE ||
                    result==StatusBarManager.TILE_ADD_REQUEST_ERROR_BAD_COMPONENT){
                    tileUnavailable();return;
                }
                if(resumed)announce(result==StatusBarManager.TILE_ADD_REQUEST_RESULT_TILE_ADDED?
                    getString(R.string.tile_added):result==StatusBarManager.TILE_ADD_REQUEST_RESULT_TILE_ALREADY_ADDED?
                    getString(R.string.tile_already_added):getString(R.string.tile_not_added));
            });
        }catch(RuntimeException unavailable){tileUnavailable();}
    }
    private void tileUnavailable(){
        shortcuts.device.tileUnavailable=true;
        if(resumed && shortcuts.visible){
            render(true);
            announce(getString(R.string.tile_unavailable));
        }
    }
}
