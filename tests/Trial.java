package org.accessible.bounceback;
import android.app.*;
import android.content.*;
import android.os.*;
import android.view.*;
import android.view.accessibility.AccessibilityNodeInfo;
import android.widget.*;

public final class Trial extends Instrumentation {
    private boolean previewManual;
    private boolean localesOnly;
    @Override public void onCreate(Bundle b){
        previewManual=b!=null && "manual".equals(b.getString("preview"));
        localesOnly=b!=null && "yes".equals(b.getString("locales"));
        start();
    }
    static void check(boolean ok,String msg){if(!ok)throw new AssertionError(msg);}
    void checkSymbol(TextView view,boolean expected){
        android.graphics.drawable.Drawable icon=view.getCompoundDrawablesRelative()[0];
        check((icon!=null)==expected,"unexpected icon state on "+view.getText());
        if(expected){
            MainActivity m=(MainActivity)a;
            int size=icon.getBounds().width();
            check(size>=m.dp(24) && size<=m.dp(32) && size==icon.getBounds().height(),"icon bounds "+view.getText());
            if(m.getResources().getConfiguration().fontScale>=2f)check(size==m.dp(32),"large icon "+view.getText());
        }
    }
    Activity a;
    Button get(View v,String label){
        if(v instanceof Button && v.getContentDescription().toString().startsWith(label))return (Button)v;
        if(v instanceof ViewGroup){
            ViewGroup g=(ViewGroup)v;
            for(int i=0;i<g.getChildCount();i++){
                Button b=get(g.getChildAt(i),label);
                if(b!=null)return b;
            }
        }
        return null;
    }
    void verify(String text,boolean tap){
        Throwable[] err={null};
        runOnMainSync(()->{
            try {
                Button b=get(a.getWindow().getDecorView(),text);
                check(b!=null,"Missing "+text);
                check(b.getHeight()>=b.getResources().getDisplayMetrics().density*((text.equals("Back") || text.equals("Close"))?52:72),"small "+text);
                if(tap)check(b.performClick(),"click "+text);
            }catch(Throwable t){err[0]=t;}
        });
        if(err[0]!=null)throw new AssertionError(err[0]);
        if(tap)SystemClock.sleep(250);
    }
    void checkToggle(String name,boolean expected,boolean tap){
        runOnMainSync(()->{
            Button b=get(a.getWindow().getDecorView(),name);
            if(!(b instanceof Switch)){bad="Missing switch "+name;return;}
            AccessibilityNodeInfo node=b.createAccessibilityNodeInfo();
            if(!Switch.class.getName().contentEquals(node.getClassName()) || !node.isCheckable() ||
               node.isChecked()!=expected || !name.contentEquals(node.getContentDescription()))
                bad="Switch semantics "+name;
        });
        check(bad==null,bad);
        verify(name,tap);
    }
    void collection(int start,int count){
        runOnMainSync(()->{
            MainActivity m=(MainActivity)a;
            for(int i=0;i<m.buttons.size();i++){
                Button b=m.buttons.get(i);
                AccessibilityNodeInfo node=b.createAccessibilityNodeInfo();
                AccessibilityNodeInfo.CollectionItemInfo item=node.getCollectionItemInfo();
                if(node.getContentDescription().toString().matches("(?s).*\\d+ of \\d+.*"))bad="Hard-coded position "+i;
                if(i<start || i>=start+count){
                    if(item!=null || m.description(i).matches(".*\\d+ of \\d+$"))bad="Extra row "+i;
                    continue;
                }
                AccessibilityNodeInfo.CollectionInfo group=((View)b.getParent()).createAccessibilityNodeInfo().getCollectionInfo();
                if(group==null || group.getRowCount()!=count || group.getColumnCount()!=1 ||
                    item==null || item.getRowIndex()!=i-start || item.getColumnIndex()!=0)
                    bad="Wrong metadata for "+b.getText();
                if(!m.description(i).endsWith(", "+(i-start+1)+" of "+count))bad="Position order "+m.description(i);
                if(b instanceof CheckBox && (!node.isCheckable() || node.isChecked()!=((CheckBox)b).isChecked() ||
                    !CheckBox.class.getName().contentEquals(node.getClassName())))bad="Checkbox semantics";
            }
        });
        check(bad==null,bad);
    }
    void absent(String name){
        runOnMainSync(()->{if(get(a.getWindow().getDecorView(),name)!=null)bad="Unexpected "+name;});
        check(bad==null,bad);
    }
    void checkActiveFeedback(Button active,String name){
        ViewGroup screen=(ViewGroup)((MainActivity)a).buttons.get(0).getParent();
        int children=screen.getChildCount();
        for(int repeat=0;repeat<2;repeat++){
            runOnMainSync(active::performClick);
            waitForIdleSync();
            runOnMainSync(()->{
                View status=screen.getChildAt(screen.getChildCount()-1);
                if(screen.getChildCount()!=children+1 || !(status instanceof TextView) ||
                        status.getAccessibilityLiveRegion()!=View.ACCESSIBILITY_LIVE_REGION_POLITE ||
                        !(name+" is already active.").contentEquals(((TextView)status).getText()))
                    bad="Missing or duplicate active reader feedback";
                if(!active.isAttachedToWindow() || a.isFinishing())bad="Active row replaced";
            });
            check(bad==null,bad);
        }
    }
    void checkRecoveryStatus(MainActivity reopened,String label,String failed){
        String restoredMessage=failed+" could not start. "+label+" is active again.";
        SystemClock.sleep(900);
        absent("Dismiss");
        check(Recovery.notice==null,"recovery message should be consumed once");
        ViewGroup root=(ViewGroup)reopened.buttons.get(0).getParent();
        View status=root.getChildAt(root.getChildCount()-1);
        check(status instanceof TextView && restoredMessage.contentEquals(((TextView)status).getText())
            && status.getAccessibilityLiveRegion()==View.ACCESSIBILITY_LIVE_REGION_NONE,"duplicate recovery announcement");
        Button attempted=get(root,failed);
        runOnMainSync(()->{
            String spoken=attempted.createAccessibilityNodeInfo().getContentDescription().toString();
            if(!spoken.equals(restoredMessage))bad="Recovery order "+spoken;
        });
        check(bad==null,bad);
        check(attempted.isAccessibilityFocused(),"recovery focus");
        int timeout=reopened.getSystemService(android.view.accessibility.AccessibilityManager.class)
            .getRecommendedTimeoutMillis(3000,android.view.accessibility.AccessibilityManager.FLAG_CONTENT_TEXT);
        SystemClock.sleep(timeout);
        check(!status.isAttachedToWindow() && attempted.isAccessibilityFocused(),"recovery timeout or focus");
        runOnMainSync(()->{
            if(!failed.contentEquals(attempted.createAccessibilityNodeInfo().getContentDescription()))
                bad="Recovery message still on reader button";
        });
        check(bad==null,bad);
    }
    void checkUnmovedFocus(Context c,String failed,String working){
        a=startActivitySync(new Intent(c,RecoveryPreview.class)
            .addFlags(Intent.FLAG_ACTIVITY_NEW_TASK|Intent.FLAG_ACTIVITY_CLEAR_TASK));
        SystemClock.sleep(450);
        MainActivity preview=(MainActivity)a;
        Button attempted=get(a.getWindow().getDecorView(),failed);
        runOnMainSync(()->attempted.performAccessibilityAction(AccessibilityNodeInfo.ACTION_ACCESSIBILITY_FOCUS,null));
        SystemClock.sleep(300);
        check(attempted.isAccessibilityFocused(),"preview initial focus");
        verify(failed,true);
        check(preview.busy && attempted.isAccessibilityFocused(),"focus moved during switch");
        SystemClock.sleep(1600);
        ViewGroup screen=(ViewGroup)preview.buttons.get(0).getParent();
        View message=screen.getChildAt(screen.getChildCount()-1);
        check(!preview.busy && attempted.isAttachedToWindow() && attempted.isAccessibilityFocused()
            && failed.contentEquals(attempted.getContentDescription()),"focus changed after recovery");
        check(message instanceof TextView && message.getAccessibilityLiveRegion()==View.ACCESSIBILITY_LIVE_REGION_POLITE
            && (failed+" could not start. "+working+" is active again.").contentEquals(((TextView)message).getText()),
            "recovery announcement on unchanged screen");
    }
    void checkTranslations(Context c,Bundle result){
        check(c.getSharedPreferences("options",0).edit().putBoolean(ShortcutSetup.SEEN,true).commit(),"skip setup");
        try{
            for(String tag:new String[]{"en-XA","ar-XB"}){
                Large.localeTag=tag;
                a=startActivitySync(new Intent(c,Large.class).addFlags(Intent.FLAG_ACTIVITY_NEW_TASK|Intent.FLAG_ACTIVITY_CLEAR_TASK));
                SystemClock.sleep(650);
                Large m=(Large)a;
                String label=m.getString(R.string.settings);
                check(!label.equals("Settings"),"missing test translation "+tag);
                check(m.list.getLayoutDirection()==(tag.equals("ar-XB")?View.LAYOUT_DIRECTION_RTL:View.LAYOUT_DIRECTION_LTR),"layout direction "+tag);
                check(m.getString(R.string.spoken_position,label,1,3).contains(label),"spoken position "+tag);
                layout();
                runOnMainSync(m::openSettings);
                SystemClock.sleep(450);
                check(label.contentEquals(m.heading.getText()),"translated settings title "+tag);
                layout();
                result.putString("locale_"+tag,"PASS 200% text and narrow rows");
            }
        }finally{Large.localeTag=null;}
        checkLanguageFallback(c,result);
    }
    void checkLanguageFallback(Context c,Bundle result){
        VoicePreview.simulateLanguage=true;
        try{
            runOnMainSync(()->Recovery.notice=new Recovery.Notice(R.string.reader_restored,"First","Second"));
            a=startActivitySync(new Intent(c,VoicePreview.class).addFlags(Intent.FLAG_ACTIVITY_NEW_TASK|Intent.FLAG_ACTIVITY_CLEAR_TASK));
            VoicePreview m=(VoicePreview)a;
            for(int i=0;i<120 && m.words.isEmpty();i++)SystemClock.sleep(50);
            waitForIdleSync();
            check(m.words.startsWith("No voice is available for Arabic.") &&
                m.words.contains("First could not start. Second is active again."),"fallback greeting "+m.words);
            runOnMainSync(m::openSettings);
            waitForIdleSync();
            check("Settings".contentEquals(m.heading.getText()) && !m.words.contains("No voice") &&
                m.list.getLayoutDirection()==View.LAYOUT_DIRECTION_LTR,"English session");
            runOnMainSync(()->{m.simulatedReader=true;m.readerChanged.onTouchExplorationStateChanged(true);});
            waitForIdleSync();
            check(m.voice==null && !"Settings".contentEquals(m.heading.getText()) &&
                m.list.getLayoutDirection()==View.LAYOUT_DIRECTION_RTL,"restore screen reader language");
            runOnMainSync(()->{
                m.simulatedReader=false;
                m.simulatedChoice=SpeechLanguage.Result.UNAVAILABLE;
                m.readerChanged.onTouchExplorationStateChanged(false);
            });
            for(int i=0;i<160 && m.voice!=null;i++)SystemClock.sleep(50);
            waitForIdleSync();
            check(m.choices==3 && m.voice==null && m.list.getChildAt(1) instanceof Button,"missing voices retry");
            runOnMainSync(()->{m.simulatedChoice=SpeechLanguage.Result.MATCH;m.list.getChildAt(1).performClick();});
            for(int i=0;i<120 && !m.ready;i++)SystemClock.sleep(50);
            waitForIdleSync();
            check(m.ready && m.choices==4 && m.words.contains(m.getString(R.string.settings)),"retry translated speech "+m.words);
            runOnMainSync(()->{m.stopVoice();m.finish();});
            result.putString("locale_fallback","PASS one announcement, English recovery, reader language, unavailable voices and manual retry");
        }finally{VoicePreview.simulateLanguage=false;}
    }
    void checkHome(){
        runOnMainSync(()->{
            MainActivity m=(MainActivity)a;
            Button close=m.buttons.get(0);
            ViewGroup screen=(ViewGroup)close.getParent();
            TextView title=m.heading;
            if(!"Close".contentEquals(close.getContentDescription()) || screen.getChildAt(0)!=close ||
                (screen.getChildAt(1)!=title && m.list.getChildAt(0)!=title) || !title.isAccessibilityHeading() ||
                !"BounceBack".contentEquals(title.getText()))bad="Expected Close then BounceBack heading";
            if(java.util.Collections.frequency(m.descriptions,"Close")!=1)bad="Close count";
        });
        check(bad==null,bad);
        MainActivity home=(MainActivity)a;
        for(Button row:home.buttons){
            boolean expected=row.getTag()==MainActivity.Kind.ACTIVE ||
                row.getTag()==MainActivity.Kind.CLOSE || "Settings".contentEquals(row.getText());
            checkSymbol(row,expected);
            if(row.getTag()==MainActivity.Kind.ACTIVE)
                check(row.getText().toString().endsWith("\nActive"),"active status on separate line");
        }
        int setup=home.descriptions.indexOf(a.getString(PermissionGuide.LABEL));
        int action=home.stops.indexOf(home.buttons.get(setup));
        check(setup==1 && action>=3 &&
            home.guide.status().contentEquals(home.stops.get(action-3).getText()) &&
            a.getString(PermissionGuide.MANUAL_STEPS).contentEquals(home.stops.get(action-2).getText()) &&
            a.getString(PermissionGuide.AUTOMATIC_BENEFIT).contentEquals(home.stops.get(action-1).getText()),
            "manual status, instructions, benefit, setup button");
        collection(2,new ServiceCatalog(a).visible.size());
    }
    void checkBack(){
        runOnMainSync(()->{
            MainActivity host=(MainActivity)a;
            Button b=host.buttons.get(0);
            if(!"Back".contentEquals(b.getContentDescription()) ||
                ((ViewGroup)b.getParent()).getChildAt(0)!=b ||
                b.getParent() instanceof ScrollView || b.getTop()>=host.list.getHeight() ||
                b.getWidth()>=host.getResources().getDisplayMetrics().widthPixels/2)
                bad="Back is not the first pinned control";
        });
        check(bad==null,bad);
    }
    void choice(String name,int position,String warning){
        absent("Back");
        String spoken=name;
        collection(0,5);
        runOnMainSync(()->{
            Button b=get(a.getWindow().getDecorView(),name);
            if(b==null || !name.contentEquals(b.getText()) || !spoken.contentEquals(b.getContentDescription()))
                bad="Unexpected visible or spoken label for "+name;
        });
        check(bad==null,bad);
        verify(spoken,true);checkBack();
        absent("Open Accessibility settings");
        absent("Settings");absent("Try again");
        if(warning!=null){
            runOnMainSync(()->{
                MainActivity activity=(MainActivity)a;
                String heading=activity.heading.getText().toString();
                if(!heading.equals(name) || !activity.intro.contains("Warning. In use by "+warning))bad="Missing warning for "+name;
            });
            check(bad==null,bad);
        }
    }
    String bad;
    // TalkBack may need time to attach. Only the initial empty sample is optional.
    // Losing focus after it has landed must fail the check.
    static boolean stableFocus(String history, int index) {
        String expected = Integer.toString(index);
        return history.equals(expected) || history.equals("-" + expected);
    }

    String watchFocus(){
        StringBuilder history=new StringBuilder();
        for(int i=0;i<40;i++){
            runOnMainSync(()->{
                MainActivity m=(MainActivity)a;
                int id=-1;
                if(m.heading.isAccessibilityFocused())id=-2;
                for(int n=0;n<m.buttons.size();n++)if(m.buttons.get(n).isAccessibilityFocused())id=n;
                char value=id==-2?'H':id==-1?'-':(char)('0'+id);
                if(history.length()==0 || history.charAt(history.length()-1)!=value)history.append(value);
            });
            SystemClock.sleep(45);
        }
        check(!history.toString().endsWith("-"), "Lost focus on "+((MainActivity)a).heading.getText()+" "+history);
        return history.toString();
    }
    void open(Context c){
        a=startActivitySync(new Intent().setClassName(c,"org.accessible.bounceback.MainActivity")
            .addFlags(Intent.FLAG_ACTIVITY_NEW_TASK|Intent.FLAG_ACTIVITY_CLEAR_TASK));
        SystemClock.sleep(80);
    }
    void repeatLaunch(Context c,MainActivity menu,Intent launch){
        runOnMainSync(()->c.startActivity(launch.addFlags(Intent.FLAG_ACTIVITY_NEW_TASK)));
        for(int i=0;i<60 && !menu.isDestroyed();i++)SystemClock.sleep(50);
        check(menu.isFinishing() && menu.isDestroyed(),"repeat did not close "+launch);
        check(!menu.ready && menu.voice==null && menu.pendingHint==null,"speech after toggle");
    }
    void touch(MainActivity m,int action,int[] p){
        runOnMainSync(()->{
            long now=SystemClock.uptimeMillis();
            MotionEvent event=MotionEvent.obtain(now,now,action,p[0],p[1],0);
            m.dispatchTouchEvent(event);event.recycle();
        });
    }
    android.graphics.Bitmap sheet;
    void preview(int i){
        runOnMainSync(()->{
            MainActivity m=(MainActivity)a;
            View content=((ViewGroup)m.findViewById(android.R.id.content)).getChildAt(0);
            int w=260,h=600;
            if(sheet==null)sheet=android.graphics.Bitmap.createBitmap(w*4,h*4,android.graphics.Bitmap.Config.ARGB_8888);
            android.graphics.Canvas canvas=new android.graphics.Canvas(sheet);
            canvas.translate(w*(i%4),h*(i/4));
            float scale=Math.min((w-3f)/content.getWidth(),(h-3f)/content.getHeight());
            canvas.scale(scale,scale);
            content.draw(canvas);
            if(!m.heading.isAccessibilityHeading() || !m.heading.isShown() ||
                m.heading.getWidth()!=m.list.getWidth())bad="Heading layout "+m.heading.getText();
            for(Button b:m.buttons)if(b.getParent()==m.list && b.getWidth()!=m.list.getWidth())bad="body width";
        });
        check(bad==null,bad);
    }
    void sendPreview(){
        java.io.ByteArrayOutputStream out=new java.io.ByteArrayOutputStream();
        sheet.compress(android.graphics.Bitmap.CompressFormat.JPEG,92,out);
        // Large screen sheets can exceed the binder transaction limit as a single string.
        String encoded=android.util.Base64.encodeToString(out.toByteArray(),android.util.Base64.NO_WRAP);
        for(int offset=0;offset<encoded.length();offset+=32000){
            Bundle image=new Bundle();
            image.putString("preview",encoded.substring(offset,Math.min(offset+32000,encoded.length())));
            sendStatus(1,image);
        }
    }
    void instructions(int expected){
        collection(0,0);
        runOnMainSync(()->{
            MainActivity m=(MainActivity)a;
            int count=0;
            for(TextView v:m.stops){
                if(v instanceof Button || v.isAccessibilityHeading())continue;
                AccessibilityNodeInfo node=v.createAccessibilityNodeInfo();
                if(!node.isScreenReaderFocusable() || node.isClickable() || node.getCollectionItemInfo()!=null ||
                    node.getText()==null || node.getText().toString().contains("adb shell"))bad="Instruction semantics";
                if(v.getLayout()==null || v.getLayout().getHeight()>v.getHeight()-v.getTotalPaddingTop()-v.getTotalPaddingBottom()+2)
                    bad="Clipped instruction: "+v.getText()+" size "+v.getWidth()+"x"+v.getHeight()+
                        " text "+(v.getLayout()==null?"missing":v.getLayout().getWidth()+"x"+v.getLayout().getHeight());
                count++;
            }
            if(count!=expected)bad="Unexpected number of instruction stops "+count;
        });
        check(bad==null,bad);
    }
    void promptText(){
        MainActivity m=(MainActivity)a;
        instructions(m.explore?11:12);
        StringBuilder displayed=new StringBuilder();
        boolean inPrompt=false;
        for(TextView stop:m.stops){
            if(stop.isAccessibilityHeading() && "Prompt".contentEquals(stop.getText())){
                check(stop.getTypeface().isBold(),"prompt title should be bold");
                inPrompt=true;
                continue;
            }
            if(!inPrompt)continue;
            if(stop instanceof Button){
                check("Copy prompt".contentEquals(stop.getText()),"copy action after prompt");
                checkSymbol(stop,true);
                break;
            }
            check(!stop.isAccessibilityHeading(),"prompt body should be ordinary text");
            if(displayed.length()>0)displayed.append(' ');
            displayed.append(stop.getText());
        }
        check(((MainActivity)a).guide.prompt().contentEquals(displayed),"display and clipboard prompt differ");
    }
    void flick(MainActivity m,int direction){
        touch(m,0,new int[]{m.dp(150),m.dp(280)});
        touch(m,1,new int[]{m.dp(150+90*direction),m.dp(280)});
    }
    void layout(){
        runOnMainSync(()->{
            MainActivity m=(MainActivity)a;
            if(m.getResources().getConfiguration().fontScale!=2f || m.dark!=Large.night)bad="configuration";
            for(TextView stop:m.stops){
                checkTextBounds(m,stop);
                if(stop.getParent()!=m.list && !(stop.getParent() instanceof MainActivity.ControlList))continue;
                // A 320 dp window with the app's 20 dp margins, without changing phone settings.
                int width=stop.getMeasuredWidth();
                try{
                    measureRow(stop,m.dp(280));
                    checkTextBounds(m,stop);
                }finally{measureRow(stop,width);}
            }
        });
        check(bad==null,bad);
    }
    private void measureRow(TextView row,int width){
        // View.measure can reuse a cached size without rebuilding TextView's line breaks.
        row.forceLayout();
        row.measure(View.MeasureSpec.makeMeasureSpec(width,View.MeasureSpec.EXACTLY),
            View.MeasureSpec.makeMeasureSpec(0,View.MeasureSpec.UNSPECIFIED));
    }
    private void checkTextBounds(MainActivity m,TextView row){
        android.text.Layout layout=row.getLayout();
        if(layout==null || (row instanceof Button && (row.getMeasuredHeight()<m.dp(48) ||
                row.getMeasuredWidth()<m.dp(48))) ||
                layout.getHeight()>row.getMeasuredHeight()-row.getCompoundPaddingTop()-row.getCompoundPaddingBottom()+2)
            bad="vertical "+row.getText();
        else for(int i=0;i<layout.getLineCount();i++)
            if(layout.getEllipsisCount(i)>0 || layout.getLineMax(i)>layout.getWidth()+2)
                bad="width "+row.getText();
    }
    @Override public void onStart(){
        Bundle result=new Bundle();
        try {
            Context c=getTargetContext();
            check(c.getPackageName().endsWith(".uitest") && !Recovery.allowed(c),"isolated mode required");
            if(localesOnly){
                checkTranslations(c,result);
                finish(Activity.RESULT_OK,result);
                return;
            }
            if(previewManual){
                // Equivalent to Skip setup, without resetting other preview preferences.
                check(c.getSharedPreferences("options",0).edit().putBoolean(ShortcutSetup.SEEN,true).commit(),
                    "manual preview unavailable");
                result.putString("screen","manual mode");
                finish(Activity.RESULT_OK,result);
                return;
            }
            open(c);
            SystemClock.sleep(400);
            absent("Back");preview(0);collection(0,5);
            String original=Recovery.raw(c);
            MainActivity first=(MainActivity)a;
            check(a.getString(ShortcutSetup.WELCOME).contentEquals(first.heading.getText()),"welcome heading");
            check(first.stops.get(2)==first.buttons.get(0),"first shortcut should follow welcome text");
            for(int i=0;i<5;i++)checkSymbol(first.buttons.get(i),true);
            ShortcutSetup normal=first.shortcuts;
            runOnMainSync(()->{
                first.shortcuts=new ShortcutSetup(first,new DeviceShortcuts(first){
                    boolean supported(int id){return false;}
                    boolean tileSupported(){return false;}
                });
                first.shortcuts.open();
            });
            SystemClock.sleep(350);
            check(first.buttons.size()==2 && first.intro.contains("app list"),"no shortcut fallback");
            verify("Next",false);verify("Skip setup",false);
            runOnMainSync(()->{first.shortcuts=normal;first.render();});
            waitForIdleSync();
            SystemClock.sleep(350);
            verify("Next",true);checkBack();preview(12);promptText();
            verify("Check permissions",true);
            TextView permissionResult=first.stops.get(first.stops.indexOf(get(a.getWindow().getDecorView(),"Check permissions"))+1);
            check(((MainActivity)a).guide.permissionMessage(false).contentEquals(permissionResult.getText()),"visible permission result");
            if(first.explore)check(permissionResult.isAccessibilityFocused(),"permission result focus");
            check(first.guide.visible() && !Recovery.allowed(c),"missing grant accepted");
            check(((MainActivity)a).guide.permissionMessage(true).contains("granted") &&
                ((MainActivity)a).guide.permissionMessage(false).contains("not granted"),"status messages");
            verify("Next",true);preview(13);instructions(2);
            verify(a.getString(PermissionGuide.OPEN_SETTINGS),true);
            check(first.settings && first.heading.getText().toString().equals("Settings"),"Settings from guide");
            verify("Manage screen readers",true);verify("Back",true);verify("Back",true);
            check(first.descriptions.get(first.index).equals(a.getString(PermissionGuide.OPEN_SETTINGS)),"return to step 3");
            verify("Finish",false);
            verify("Back",true);verify("Check permissions",false);
            verify("Back",true);
            absent("Back");
            verify("Pixel Quick Tap",true);preview(1);
            verify("Settings",false);
            verify("Try again",false);
            verify("Next",true);verify("Check permissions",false);verify("Skip setup",false);
            verify("Back",true);verify("Try again",false);
            verify("Back",true);
            MainActivity host=(MainActivity)a;
            verify("Skip setup",true);
            String skipped=watchFocus();result.putString("afterSkip",skipped);
            check(!host.options.contains(MainActivity.TOP) && host.index==0 &&
                stableFocus(skipped, 0),"default focus after Skip");
            check(host.intro.contains("in manual mode") && !host.intro.contains(a.getString(PermissionGuide.MANUAL_STEPS)),"brief manual status");
            checkHome();
            verify("Set up automatic switching",true);
            verify("Skip setup",true);
            absent("Open Accessibility settings");
            runOnMainSync(()->{
                host.options.edit().putBoolean(PermissionGuide.SEEN,true).apply();
                host.render();
            });
            SystemClock.sleep(350);
            check(host.intro.contains("permission was removed"),"revocation guidance");
            checkHome();
            runOnMainSync(()->host.switchNow(TestReaders.GOOGLE,TestReaders.BACK));
            SystemClock.sleep(350);
            verify("Check permissions",false);verify("Skip setup",true);
            check(original.equals(Recovery.raw(c)) && Recovery.target(c).isEmpty(),"guide changed reader");
            runOnMainSync(()->host.options.edit().remove(PermissionGuide.SEEN).apply());
            result.putString("guide","PASS missing, prior grant removed, recheck, Back, manual mode, no reader changes");
            boolean[] denied={false};
            DeviceShortcuts sandbox=new DeviceShortcuts(host){
                final java.util.Map<String,String> fake=new java.util.HashMap<>();
                {
                    fake.put("accessibility_gesture_targets",TestReaders.BACK);
                    fake.put("accessibility_shortcut_target_service",TestReaders.GOOGLE);
                }
                public String read(String key){return fake.get(key);}
                public boolean write(String key,String value){if(denied[0])return false;fake.put(key,value);return true;}
                public boolean available(int id){return supported(id);}
            };
            runOnMainSync(()->{host.shortcuts=new ShortcutSetup(host,sandbox);host.shortcuts.open();});
            SystemClock.sleep(450);
            choice("Accessibility button",1,null);preview(2);
            verify("Assign shortcut",false);
            verify("Cancel",true);
            check(sandbox.read("accessibility_button_targets")==null,"cancel changed state");
            ServiceCatalog serviceNames=new ServiceCatalog(c);
            String talkBack=c.getSystemService(android.view.accessibility.AccessibilityManager.class)
                .getInstalledAccessibilityServiceList().stream()
                .filter(service->TestReaders.GOOGLE.equals(Readers.canonical(service.getId())))
                .findFirst().get().getResolveInfo().loadLabel(c.getPackageManager()).toString();
            check(talkBack.equals(serviceNames.label(TestReaders.GOOGLE)),"Android label changed");
            result.putString("serviceLabel",talkBack);
            choice("Swipe up from bottom",2,serviceNames.label(TestReaders.BACK));preview(3);
            verify("Share shortcut",true);preview(4);collection(0,0);
            absent("Open Accessibility settings");
            verify("Next",true);verify("Check permissions",false);verify("Back",true);
            check(host.descriptions.get(host.index).equals("Next"),"return from guide");
            verify("Unassign",true);
            check(TestReaders.BACK.equals(sandbox.read("accessibility_gesture_targets")),"swipe restore");
            choice("Hold both volume buttons",3,talkBack);
            verify("Replace assignment",true);
            verify("Next",false);verify("Skip setup",false);
            verify("Unassign",true);
            check(TestReaders.GOOGLE.equals(sandbox.read("accessibility_shortcut_target_service")),"volume restore");
            choice("Pixel Quick Tap",4,null);
            absent("Set up Quick Tap");
            verify("Assign shortcut",true);
            check("1".equals(sandbox.read("columbus_enabled")),"pixel enable");
            absent("Settings");absent("Try again");
            absent("Shortcut didn");
            verify("Skip setup",true);
            verify("Close",false);
            String continued=watchFocus();result.putString("continue",continued);
            check(host.index==0 && stableFocus(continued, 0),"default focus after Continue");
            check("1".equals(sandbox.read("columbus_enabled")),"Continue cleared assignment");
            verify("Settings",true);
            verify("BounceBack launch shortcut",true);
            verify("Pixel Quick Tap",true);
            verify("Unassign",true);
            check(sandbox.read("columbus_enabled")==null,"pixel restore");
            denied[0]=true;
            verify("Pixel Quick Tap",true);
            verify("Assign shortcut",true);
            verify("Settings",false);
            verify("Try again",false);
            checkBack();denied[0]=false;
            verify("Try again",true);
            verify("Assign shortcut",false);
            absent("Settings");
            verify("Back",true);
            verify("Add Quick Settings tile",false);
            verify("Back",true);
            verify("Back",true);
            verify("Settings",false);
            open(c);
            String initialFocus=watchFocus();
            check(stableFocus(initialFocus, 0),"default launch "+initialFocus);
            verify("Settings",true);
            check(((MainActivity)a).description(5).contains("Opening focus, button, Top of screen"),"default Opening focus label");
            verify("Opening focus",true);
            verify("Back",true);
            open(c);
            String active=watchFocus();
            result.putString("activeLaunch",active);
            MainActivity current=(MainActivity)a;
            int selected=current.index;
            checkHome();preview(5);
            check(selected>0 && current.description(selected).contains(", button, active, "),"active reader focus");
            check(stableFocus(active, selected),"unstable active launch");
            checkActiveFeedback(current.buttons.get(selected),current.descriptions.get(selected));
            check(stableFocus(watchFocus(),selected),"active feedback moved focus");
            runOnMainSync(()->current.buttons.get(0).performAccessibilityAction(
                android.view.accessibility.AccessibilityNodeInfo.ACTION_ACCESSIBILITY_FOCUS,null));
            String moved=watchFocus();result.putString("afterNavigation",moved);
            check(moved.equals("0"),"navigation lost focus");
            verify("Settings",true);
            checkBack();preview(6);
            collection(1,7);
            MainActivity settings=(MainActivity)a;
            for(Button row:settings.buttons)checkSymbol(row,true);
            result.putString("symbols","PASS navigation, active state, copy and settings");
            check(settings.description(6).equals("Manage screen readers, button, 6 of 7"),"sixth setting");
            check(settings.description(7).equals("BounceBack launch shortcut, button, 7 of 7"),"seventh setting");
            runOnMainSync(()->{
                settings.options.edit().putInt("rate",99).apply();
                settings.render();
            });
            waitForIdleSync();
            check(settings.description(1).contains("System default"),"invalid speed fallback");
            for(String label:new String[]{"Slower","Faster","Fastest","System default"}){
                verify("Self-voicing speed",true);
                check(settings.index==1 && settings.description(1).contains(label),"speed focus "+label);
            }
            result.putString("speed","PASS invalid value, four choices and focus retention");
            checkToggle(a.getString(R.string.restore_volume),true,true);
            checkToggle(a.getString(R.string.restore_volume),false,false);
            check("Settings".contentEquals(((MainActivity)a).heading.getText()),"Settings heading");
            verify("BounceBack launch shortcut",true);preview(7);
            check("BounceBack launch shortcut".contentEquals(((MainActivity)a).heading.getText()),"shortcut heading");
            checkBack();absent("Skip setup");absent("Next");
            verify("Pixel Quick Tap",false);
            verify("Back",true);
            check(settings.index==7,"launch shortcut return row");
            verify("Opening focus",true);
            verify("Back",true);
            String returned=watchFocus();result.putString("topAfterSettings",returned);
            check(stableFocus(returned, 0),"Close focus changed on return");
            open(c);
            String top=watchFocus();
            result.putString("topLaunch",top);
            check(stableFocus(top, 0),"unstable Close launch");
            checkHome();
            result.putString("home","PASS Close, BounceBack heading, reader numbering");
            verify("Settings",true);
            checkToggle(a.getString(R.string.restore_volume),false,true);
            checkToggle(a.getString(R.string.restore_volume),true,false);
            result.putString("volume","PASS on by default, opt-out persisted, re-enabled");
            verify("Opening focus",true);
            verify("Back",true);
            String restored=watchFocus();result.putString("activeAfterSettings",restored);
            check(stableFocus(restored, selected),"active focus changed on return");
            open(c);
            String again=watchFocus();result.putString("activeRelaunch",again);
            check(stableFocus(again, selected),"active preference not restored");
            MainActivity test=(MainActivity)a;
            String before=Recovery.raw(c);
            // Enter the same decision point after target validation. No permission to change services.
            ServiceCatalog catalog=new ServiceCatalog(c);
            String from=catalog.current(before);
            result.putString("detection",catalog.labels.size()+" services, "+catalog.visible+" exploring "+catalog.exploring);
            check(catalog.visible.equals(catalog.detected) && Recovery.connected(c,from),"active reader recognition");
            String other=catalog.labels.keySet().stream().filter(id->!catalog.visible.contains(id)).findFirst().get();
            verify("Settings",true);verify("Manage screen readers",true);checkBack();
            preview(8);collection(1,catalog.labels.size());
            check(test.buttons.size()==catalog.labels.size()+1,"missing checkbox");
            for(int i=1;i<test.buttons.size();i++)check(test.buttons.get(i) instanceof CheckBox,"checkbox type");
            verify(catalog.label(from),true);verify(catalog.label(other),true);
            verify("Back",true);verify("Back",true);
            absent(catalog.label(from));verify(catalog.label(other),false);
            open(c);SystemClock.sleep(450);
            absent(catalog.label(from));verify(catalog.label(other),false);
            ServiceCatalog changed=new ServiceCatalog(c);
            check(from.equals(changed.current(before)) && before.equals(Recovery.raw(c)),"hidden reader changed");
            verify("Settings",true);verify("Manage screen readers",true);
            verify(catalog.label(other),true);verify(catalog.label(from),true);
            verify("Back",true);verify("Back",true);
            check(new ServiceCatalog(c).visible.equals(catalog.visible),"restore list");
            result.putString("visibility","PASS hidden active, manual inclusion, relaunch, restore");
            MainActivity reopened=(MainActivity)a;
            String to=TestReaders.BACK.equals(from)?TestReaders.GOOGLE:TestReaders.BACK;
            runOnMainSync(()->{reopened.readers.manualReader="missing.reader/.Removed";reopened.render();});
            SystemClock.sleep(250);
            check(reopened.readers.manualReader.isEmpty() && reopened.intro.contains("no longer available")
                && before.equals(Recovery.raw(c)),"missing reader in manual mode");
            runOnMainSync(()->{
                int boot=Recovery.bootCount(c);
                check(boot>=0,"boot count unavailable");
                Recovery.prefs(c).edit().clear().putInt("boot",boot+1).putString("from",from)
                    .putString("to",to).putLong("until",SystemClock.elapsedRealtime()+5000).apply();
                Recovery.expire(c);
                check(Recovery.prefs(c).getAll().isEmpty() && Recovery.notice==null,"prior boot deadline");
                Recovery.prefs(c).edit().putString("to",to).putString("from",from).putLong("until",1).apply();
                Recovery.undo(c);
                check(Recovery.prefs(c).getAll().isEmpty() && Recovery.notice==null,"legacy pending switch");
                Recovery.prefs(c).edit().putInt("boot",boot).putString("from",from).putString("to","missing.reader/.Removed")
                    .putLong("until",SystemClock.elapsedRealtime()-1).apply();
                Recovery.expire(c);
            });
            check(Recovery.target(c).isEmpty() && before.equals(Recovery.raw(c)) &&
                Recovery.notice.text(c).equals(catalog.label(from)+" is still active."),"expired missing target "+Recovery.notice);
            result.putString("missingReader","PASS missing manual target and expired startup with original connected");
            check(from.equals(Recovery.remembered(c)),"remember connected reader");
            runOnMainSync(()->{
                long expired=SystemClock.elapsedRealtime()-1;
                Recovery.prefs(c).edit().putInt("boot",Recovery.bootCount(c)).putString("to",to).putString("restoring",from)
                    .putLong("until",expired).apply();
                Recovery.expire(c);
            });
            check(Recovery.target(c).isEmpty() && !Recovery.urgent && Recovery.notice!=null &&
                Recovery.notice.resource==R.string.reader_restored && before.equals(Recovery.raw(c)),"connected at deadline");
            result.putString("recoveryDeadline","PASS stale boot, missing boot, connected at deadline");
            runOnMainSync(()->{
                long deadline=SystemClock.elapsedRealtime()+10000;
                Recovery.prefs(c).edit().putInt("boot",Recovery.bootCount(c)).putString("to",to).putString("restoring",from)
                    .putLong("until",deadline).apply();
                reopened.render();
                Recovery.check(c,deadline,false);
            });
            SystemClock.sleep(650);
            check(Recovery.target(c).isEmpty() && !Recovery.success && !Recovery.urgent &&
                before.equals(Recovery.raw(c)),"restore verification");
            checkRecoveryStatus(reopened,catalog.label(from),catalog.label(to));
            result.putString("recovery","PASS verified restore, timeout, automatic removal, focus, no shortcut fallback");
            verify("Settings",true);
            checkToggle("Self-voicing hints",true,true);
            checkToggle("Self-voicing hints",false,false);
            open(c);
            SystemClock.sleep(350);
            verify("Settings",true);
            checkToggle("Self-voicing hints",false,true);
            checkToggle("Self-voicing hints",true,false);
            for(boolean night:new boolean[]{false,true}){
                Large.night=night;
                a=startActivitySync(new Intent(c,Large.class).addFlags(Intent.FLAG_ACTIVITY_NEW_TASK|Intent.FLAG_ACTIVITY_CLEAR_TASK));
                SystemClock.sleep(500);
                layout();checkHome();
                verify("Set up automatic switching",true);layout();promptText();
                if(!night)preview(14);
                verify("Next",true);layout();instructions(2);if(night)preview(15);
                verify("Finish",true);checkHome();
                Large simulated=(Large)a;
                runOnMainSync(()->{
                    simulated.options.edit().putBoolean("confirm",true).apply();
                    simulated.automatic=true;
                    simulated.render();
                });
                waitForIdleSync();
                if(!night)preview(9);
                checkActiveFeedback(get(simulated.getWindow().getDecorView(),catalog.label(from)),catalog.label(from));
                check(simulated.requested==null,"active reader restarted");
                verify(catalog.label(to),true);
                check(to.equals(simulated.requested) && before.equals(Recovery.raw(c)),"immediate switch");
                result.putString("automatic","PASS one activation with legacy confirmation enabled, simulated switch");
                runOnMainSync(()->{simulated.automatic=false;simulated.render();});
                waitForIdleSync();
                verify("Settings",true);layout();preview(night?11:10);
                verify("Manage screen readers",true);layout();verify("Back",true);
                verify("BounceBack launch shortcut",true);layout();verify("Back",true);
                check(((MainActivity)a).index==((MainActivity)a).buttons.size()-1,"shortcut return");
                result.putInt(night?"darkWindowGreetings":"lightWindowGreetings",((Large)a).greetings);
            }
            sendPreview();
            MainActivity last=(MainActivity)a;
            runOnMainSync(()->{
                Recovery.prefs(c).edit().putInt("boot",Recovery.bootCount(c)).putString("to",to).putLong("until",SystemClock.elapsedRealtime()+10000).apply();
                last.render();
            });
            SystemClock.sleep(450);
            check(last.busy && last.buttons.isEmpty() && last.voice==null,"controls or TTS during switch");
            ViewGroup root=last.findViewById(android.R.id.content);
            check(root.getChildAt(0).getImportantForAccessibility()==View.IMPORTANT_FOR_ACCESSIBILITY_NO_HIDE_DESCENDANTS,"switch exposed");
            runOnMainSync(()->Recovery.prefs(c).edit().clear().apply());
            SystemClock.sleep(450);
            check(!last.busy && before.equals(Recovery.raw(c)),"menu recovery");
            result.putString("switch","PASS silent pending state, no control, return after failure");
            runOnMainSync(()->last.options.edit().remove(MainActivity.TOP).apply());
            VoicePreview voice=(VoicePreview)startActivitySync(new Intent(c,VoicePreview.class).addFlags(Intent.FLAG_ACTIVITY_NEW_TASK|Intent.FLAG_ACTIVITY_CLEAR_TASK));
            for(int i=0;i<100 && voice.spoken==0;i++)SystemClock.sleep(50);
            check(voice.ready && voice.spoken>0 && voice.words.startsWith("BounceBack. Choose a screen reader. Close, button") && !voice.words.contains("BounceBack, heading"),"speech startup "+voice.words);
            result.putString("defaultFocus","PASS Close after Skip, Continue, launch and self-voicing startup, both explicit choices persisted");
            flick(voice,1);
            check(voice.words.equals("BounceBack, heading") && voice.heading.isSelected() && voice.focusId==null,"home heading "+voice.words);
            runOnMainSync(()->{voice.activate();voice.step(0);});
            check(voice.words.equals("BounceBack, heading") && !voice.isFinishing(),"repeat heading");
            flick(voice,1);
            String status=voice.guide.status();
            check(voice.words.equals(status) && voice.focusId==null,"manual status "+voice.words);
            flick(voice,1);
            check(voice.words.equals(a.getString(PermissionGuide.MANUAL_STEPS)) && voice.focusId==null,"manual instructions");
            flick(voice,1);
            check(voice.words.equals(a.getString(PermissionGuide.AUTOMATIC_BENEFIT)) && voice.focusId==null,"automatic benefit");
            flick(voice,1);
            check(voice.words.equals(a.getString(PermissionGuide.LABEL)+", button"),"manual setup after status");
            flick(voice,1);
            check(voice.words.endsWith("1 of "+catalog.visible.size()),"first reader after setup "+voice.words);
            flick(voice,-1);
            check(voice.words.equals(a.getString(PermissionGuide.LABEL)+", button"),"reverse to setup");
            flick(voice,-1);
            check(voice.words.equals(a.getString(PermissionGuide.AUTOMATIC_BENEFIT)),"reverse to benefit");
            flick(voice,-1);
            check(voice.words.equals(a.getString(PermissionGuide.MANUAL_STEPS)),"reverse to instructions");
            result.putString("manualOrder","PASS fresh and revoked status, two explanations, setup, reader positions and reverse swipes");
            flick(voice,-1);
            check(voice.words.equals(status),"reverse to status");
            flick(voice,-1);
            check(voice.words.equals("BounceBack, heading"),"reverse to heading");
            flick(voice,-1);
            check(voice.words.equals("Close, button"),"reverse to Close");
            SystemClock.sleep(350);
            int[] point=new int[2];
            runOnMainSync(()->{
                Button b=voice.buttons.get(0);
                b.getLocationOnScreen(point);point[0]+=b.getWidth()/2;point[1]+=b.getHeight()/2;
            });
            long down=SystemClock.uptimeMillis();
            touch(voice,0,point);
            SystemClock.sleep(225);
            touch(voice,1,point);
            long delay=voice.spoken-down;
            check(delay>=140 && delay<250,"hold response "+delay);
            touch(voice,0,point);SystemClock.sleep(75);
            runOnMainSync(()->{
                Button b=voice.buttons.get(3);
                b.getLocationOnScreen(point);point[0]+=b.getWidth()/2;point[1]+=b.getHeight()/2;
            });
            touch(voice,2,point);
            check(voice.stops.get(voice.cursor)==voice.buttons.get(3),"vertical exploration");
            touch(voice,1,point);
            check(voice.words.contains(", button, ") && voice.words.endsWith("2 of "+catalog.visible.size()),"reader type "+voice.words);
            runOnMainSync(()->voice.select(voice.buttons.size()-1,true));
            check(voice.words.equals("Settings, button"),"settings type");
            for(int wait=0;wait<180 && voice.hintAt==0;wait++)SystemClock.sleep(50);
            long gap=voice.hintAt-voice.finished;
            check(voice.hint.equals("Double tap to activate.") && gap>=MainActivity.HINT_DELAY-5,
                "delayed hint "+voice.hint+" gap "+gap);
            touch(voice,0,point);SystemClock.sleep(45);touch(voice,1,point);
            SystemClock.sleep(80);touch(voice,0,point);SystemClock.sleep(195);touch(voice,1,point);
            check(voice.settings,"slow double tap changed target");
            check(voice.words.equals("Settings, heading. Back, button"),"back role "+voice.words);
            flick(voice,1);
            check(voice.words.equals("Settings, heading") && voice.focusId==null,"Settings swipe");
            flick(voice,1);
            check(voice.description(1).equals("Self-voicing speed, button, System default, 1 of 7") && voice.hintFor(voice.buttons.get(1)).endsWith("to change."),"choice");
            check(voice.description(3).equals("Restore muted volume to 65%, switch, on, 3 of 7"),"volume speech");
            a=voice;
            for(String label:new String[]{"Slower","Faster","Fastest","System default"}){
                verify("Self-voicing speed",true);
                for(int i=0;i<100 && !voice.ready;i++)SystemClock.sleep(50);
                waitForIdleSync();
                check(voice.ready && voice.words.equals("Self-voicing speed, button, "+label+", 1 of 7"),
                    "self-voicing speed "+voice.words);
            }
            long lastHint=voice.hintAt;
            runOnMainSync(()->{
                voice.select(2,true);
                voice.completed(voice.focusId);
                voice.activate();
            });
            check(voice.words.equals("Self-voicing hints, switch, off, 2 of 7"),"off feedback");
            SystemClock.sleep(MainActivity.HINT_DELAY+150);
            check(voice.focusId==null && voice.pendingHint==null && voice.hintAt==lastHint,"hint after disabling");
            verify("Manage screen readers",true);
            runOnMainSync(()->{
                voice.select(1,true);
            });
            String state=voice.words;
            check(state.matches(".*?, checkbox, (checked|unchecked), 1 of "+catalog.labels.size()),"checkbox role "+state);
            result.putString("semantics","PASS native rows, switch and checkbox state, type before state and position");
            String priorHint=voice.hintFor(voice.buttons.get(1));
            runOnMainSync(()->voice.activate());
            check(!state.equals(voice.words) && !priorHint.equals(voice.hintFor(voice.buttons.get(1))),"checkbox state");
            check(voice.focusId==null && voice.hintAt==lastHint,"checkbox hint while disabled");
            runOnMainSync(()->voice.back());
            SystemClock.sleep(300);
            checkToggle("Self-voicing hints",false,true);
            for(int wait=0;wait<180 && voice.hintAt==lastHint;wait++)SystemClock.sleep(50);
            check(voice.hintAt>lastHint && voice.hint.equals("Double tap to toggle."),"hints did not resume");
            result.putString("hintSetting","PASS default on, persisted off, cancelled pending hint, roles retained, re-enabled");
            runOnMainSync(()->{
                voice.select(2,true);
                String oldId=voice.focusId;
                voice.completed(oldId);
                voice.select(3,true);
                voice.completed(oldId);
            });
            check(voice.pendingHint==null,"stale hint");
            result.putString("hints","PASS roles, checkbox feedback, stale cancellation, gap "+gap+" ms");
            runOnMainSync(()->{
                Recovery.prefs(c).edit().putInt("boot",Recovery.bootCount(c)).putString("to",to).putLong("until",SystemClock.elapsedRealtime()+10000).apply();
                voice.render();
            });
            SystemClock.sleep(350);
            check(voice.busy && voice.voice==null && !voice.ready && voice.buttons.isEmpty(),"self voice pending");
            runOnMainSync(()->voice.onNewIntent(new Intent(c,VoicePreview.class)));
            check(!voice.isFinishing() && voice.busy,"shortcut interrupted pending switch");
            runOnMainSync(()->Recovery.prefs(c).edit().clear().apply());
            SystemClock.sleep(550);
            a=voice;
            verify("Back",true);
            check(voice.words.equals("Settings, button"),"return to Settings "+voice.words);
            result.putString("welcome","PASS first speech before Close and no repeat on return");
            verify("Set up automatic switching",true);
            absent("Repeat instructions");
            check(!voice.words.contains("trusted computer"),"full page read on entry");
            flick(voice,1);
            check(voice.words.equals("Step 2 of 3. Automatic switching, heading"),"guide title");
            result.putString("headings","PASS home, reverse, repeat, no action, Settings, guide and numbering");
            flick(voice,1);
            check(voice.words.equals(a.getString(PermissionGuide.AUTOMATIC_HELP)),"automatic switching explanation");
            flick(voice,1);
            String one=voice.words;
            check(one.contains("trusted computer") && voice.focusId==null,"first instruction "+one);
            flick(voice,1);
            check(voice.words.contains("only speaks inside"),"screen reader reminder");
            flick(voice,1);
            check(voice.words.contains("Build number"),"developer options");
            flick(voice,1);
            check(voice.words.contains("USB debugging"),"debugging");
            flick(voice,1);
            check(voice.words.contains("data cable"),"connection");
            flick(voice,1);
            String two=voice.words;
            check(two.contains("Enable automatic switching") && two.contains("BounceBack user guide on GitHub") &&
                two.contains("artificial intelligence assistant"),"setup instructions");
            runOnMainSync(()->{voice.activate();voice.step(0);});
            check(voice.words.equals(two) && voice.cursor==8,"repeat instruction");
            flick(voice,-1);
            check(voice.words.contains("data cable"),"previous instruction");
            promptText();
            for(int i=0;i<2;i++)flick(voice,1);
            check(voice.words.equals("Prompt, heading"),"prompt heading "+voice.words);
            StringBuilder spokenPrompt=new StringBuilder();
            for(int i=0;i<2;i++){
                flick(voice,1);
                check(voice.focusId==null,"prompt has an action hint");
                if(i>0)spokenPrompt.append(' ');
                spokenPrompt.append(voice.words);
            }
            check(((MainActivity)a).guide.prompt().contentEquals(spokenPrompt),"spoken and copied text differ");
            flick(voice,1);
            check(voice.words.equals("Copy prompt, button"),"copy speech "+voice.words);
            runOnMainSync(voice::activate);
            check(voice.words.equals("Copied") && voice.focusId==null,"brief copy confirmation");
            check(voice.copied!=null && ((MainActivity)a).guide.prompt().contentEquals(
                voice.copied.getItemAt(0).getText()),"copy prompt contents");
            flick(voice,1);flick(voice,1);
            check(voice.words.contains("recommend turning off USB debugging") &&
                voice.words.contains("Automatic switching will still work."),"optional cleanup reminder");
            flick(voice,1);
            check(voice.words.equals("Check permissions, button"),"check speech");
            runOnMainSync(()->voice.activate());
            check(voice.words.equals(((MainActivity)a).guide.permissionMessage(false)),"check feedback");
            flick(voice,1);
            check(voice.words.equals("Next, button"),"next speech "+voice.words);
            result.putString("prompt","PASS setup prerequisites, two prompt sections, cleanup and status");
            verify("Next",true);
            check(voice.words.startsWith("Step 3 of 3."),"step 3");
            verify(a.getString(PermissionGuide.OPEN_SETTINGS),true);
            verify("BounceBack launch shortcut",true);verify("Back",true);verify("Back",true);
            check(voice.words.equals("BounceBack settings, button"),"return from Settings "+voice.words);
            verify("Back",true);
            check(voice.words.equals("Next, button"),"return to Next");
            verify("Next",true);verify("Finish",true);
            result.putString("walkthrough","PASS welcome, permissions, settings round trip, Finish, large text and self-voicing");
            check(voice.words.startsWith(a.getString(PermissionGuide.LABEL)+", button"),"return to setup");
            int activeRow=voice.descriptions.indexOf(catalog.label(from));
            runOnMainSync(()->{voice.select(activeRow,true);voice.activate();});
            check(voice.words.equals(catalog.label(from)+" is already active.") && voice.focusId==null &&
                voice.stops.get(voice.cursor)==voice.buttons.get(activeRow) && voice.settingsAttempts.isEmpty(),
                "self-voicing active feedback "+voice.words);
            result.putString("activeFeedback","PASS repeat, focus, manual, simulated automatic and self-voicing");
            String reason=catalog.label(to)+" could not start. ";
            runOnMainSync(()->{
                Recovery.focusReader=to;
                Recovery.notice=new Recovery.Notice(R.string.reader_restored,catalog.label(to),catalog.label(from));
                voice.render();
            });
            SystemClock.sleep(350);
            check(voice.words.startsWith(reason+catalog.label(from)) && voice.descriptions.get(voice.index).equals(catalog.label(to)),
                "self-voicing recovery order or focus "+voice.words);
            result.putString("order","PASS error before active reader in both modes");
            verify(catalog.label(to),true);
            check(voice.words.startsWith("Open Android Accessibility settings?") &&
                voice.words.contains("Self-voicing stops") && voice.words.contains("Look for "+catalog.label(to)) &&
                voice.settingsAttempts.isEmpty(),"warn before settings");
            verify("Cancel",true);
            check(voice.words.startsWith(catalog.label(to)+", button") && voice.settingsAttempts.isEmpty(),"cancel manual");
            verify(catalog.label(to),true);collection(0,0);verify("Open settings",true);
            check(voice.settingsAttempts.size()==2,"settings fallback count");
            Intent details=voice.settingsAttempts.get(0);
            check("android.settings.ACCESSIBILITY_DETAILS_SETTINGS".equals(details.getAction()) &&
                Readers.canonical(details.getStringExtra(Intent.EXTRA_COMPONENT_NAME)).equals(to),"service target");
            check(android.provider.Settings.ACTION_ACCESSIBILITY_SETTINGS.equals(voice.settingsAttempts.get(1).getAction())
                && voice.words.contains("settings are unavailable") && before.equals(Recovery.raw(c)),"manual fallback");
            result.putString("manual","PASS Next, Skip setup, speech warning, cancel, targeted intent and fallback");
            voice.testClose(this,false);
            VoicePreview.large=true;
            VoicePreview big=(VoicePreview)startActivitySync(new Intent(c,VoicePreview.class).addFlags(Intent.FLAG_ACTIVITY_NEW_TASK|Intent.FLAG_ACTIVITY_CLEAR_TASK));
            a=big;
            for(int i=0;i<100 && big.spoken==0;i++)SystemClock.sleep(50);
            big.navigation(this,sandbox);
            result.putString("navigation","PASS 200% scrolling both ways, warning, focus return, simulated two-finger scrub in both directions and partial rejection");
            big.testClose(this,true);
            result.putString("close","PASS pending and speaking hints stopped before finish");
            VoicePreview.large=false;
            VoicePreview speaking=(VoicePreview)startActivitySync(new Intent(c,VoicePreview.class)
                .addFlags(Intent.FLAG_ACTIVITY_NEW_TASK|Intent.FLAG_ACTIVITY_CLEAR_TASK));
            a=speaking;
            for(int i=0;i<100 && speaking.spoken==0;i++)SystemClock.sleep(50);
            check(speaking.ready,"no speech before toggle");
            speaking.checkFailures(this);
            result.putString("speechRecovery","PASS stale and asynchronous errors, stalled speech, bounded retry and manual retry");
            verify("Settings",true);
            repeatLaunch(c,speaking,new Intent(Intent.ACTION_MAIN).setClass(c,VoicePreview.class)
                .addCategory(Intent.CATEGORY_LAUNCHER).addFlags(Intent.FLAG_ACTIVITY_RESET_TASK_IF_NEEDED));
            open(c);
            SystemClock.sleep(350);
            verify("Settings",true);
            verify("Manage screen readers",true);
            repeatLaunch(c,(MainActivity)a,new Intent(c,MainActivity.class));
            open(c);
            SystemClock.sleep(350);
            repeatLaunch(c,(MainActivity)a,new Intent(c,MainActivity.class).addFlags(Intent.FLAG_ACTIVITY_CLEAR_TOP));
            check(before.equals(Recovery.raw(c)),"toggle changed reader");
            result.putString("toggle","PASS launcher from self-voicing Settings, accessibility from management, tile intent from home, pending switch protected");
            result.putString("response","PASS hold-to-request "+delay+"ms, drag, slow second tap, short feedback, silent switch");
            result.putString("large","PASS 200% light and dark, list, settings, management, shortcuts");
            result.putString("layout","PASS first run, Back placement, assignments, both preferences, navigation");
            checkUnmovedFocus(c,catalog.label(to),catalog.label(from));
            check(before.equals(Recovery.raw(c)),"preview changed services");
            result.putString("unmoved","PASS same focused button through simulated failure and recovery");
            checkTranslations(c,result);
        }catch(Throwable e){result.putString("failure",e.toString());}
        finish(Activity.RESULT_OK,result);
    }
}
