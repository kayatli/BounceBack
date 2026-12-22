package org.accessible.bounceback;

import android.app.*;
import android.os.*;
import android.view.*;
import android.view.accessibility.*;
import android.accessibilityservice.AccessibilityServiceInfo;
import android.provider.Settings;

// Only exercise a single, already assigned BounceBack shortcut. Never change settings.
public final class LaunchTrial extends Instrumentation {
    static final String TARGET="org.accessible.bounceback/org.accessible.bounceback.MainActivity";
    String mode;
    @Override public void onCreate(Bundle args){mode=args.getString("mode");start();}
    boolean press(AccessibilityNodeInfo node){
        if(node==null || !"com.android.systemui".contentEquals(String.valueOf(node.getPackageName())))return false;
        if(node.isVisibleToUser() && node.isClickable() &&
           ("BounceBack".equals(String.valueOf(node.getContentDescription())) ||
            "BounceBack".equals(String.valueOf(node.getText()))))
            return node.performAction(AccessibilityNodeInfo.ACTION_CLICK);
        for(int i=0;i<node.getChildCount();i++)if(press(node.getChild(i)))return true;
        return false;
    }
    void swipe(UiAutomation ui){
        android.util.DisplayMetrics d=getTargetContext().getResources().getDisplayMetrics();
        MotionEvent.PointerProperties[] ids=new MotionEvent.PointerProperties[3];
        MotionEvent.PointerCoords[] p=new MotionEvent.PointerCoords[3];
        for(int i=0;i<3;i++){
            ids[i]=new MotionEvent.PointerProperties();ids[i].id=i;ids[i].toolType=MotionEvent.TOOL_TYPE_FINGER;
            p[i]=new MotionEvent.PointerCoords();p[i].pressure=1;p[i].x=d.widthPixels*(0.35f+0.15f*i);
        }
        long start=SystemClock.uptimeMillis();
        for(int i=0;i<22;i++){
            int count=i<3?i+1:Math.min(3,22-i);
            int action=i==0?MotionEvent.ACTION_DOWN:i==21?MotionEvent.ACTION_UP:
                i<3?MotionEvent.ACTION_POINTER_DOWN|((count-1)<<8):
                i>=19?MotionEvent.ACTION_POINTER_UP|((count-1)<<8):MotionEvent.ACTION_MOVE;
            for(MotionEvent.PointerCoords point:p)point.y=d.heightPixels-4-Math.max(0,Math.min(16,i-2))*d.heightPixels/48f;
            MotionEvent e=MotionEvent.obtain(start,SystemClock.uptimeMillis(),action,count,ids,p,0,0,1,1,0,0,InputDevice.SOURCE_TOUCHSCREEN,0);
            try{if(!ui.injectInputEvent(e,true))throw new AssertionError("input rejected");}
            finally{e.recycle();}
            SystemClock.sleep(12);
        }
    }
    @Override public void onStart(){
        Bundle out=new Bundle();
        try{
            android.content.Context c=getTargetContext();
            boolean button="button".equals(mode);
            if(!c.getPackageName().endsWith(".uitest") || (!button && !"swipe".equals(mode))
                || c.getSystemService(KeyguardManager.class).isDeviceLocked()
                || !c.getSystemService(AccessibilityManager.class).isTouchExplorationEnabled()
                || !TARGET.equals(Settings.Secure.getString(c.getContentResolver(),
                    button?"accessibility_button_targets":"accessibility_gesture_targets")))
                throw new AssertionError("test preconditions");
            UiAutomation ui=getUiAutomation(UiAutomation.FLAG_DONT_SUPPRESS_ACCESSIBILITY_SERVICES);
            if(button){
                AccessibilityServiceInfo info=ui.getServiceInfo();
                info.flags|=AccessibilityServiceInfo.FLAG_RETRIEVE_INTERACTIVE_WINDOWS;
                ui.setServiceInfo(info);
                SystemClock.sleep(500);
                boolean clicked=false;
                for(AccessibilityWindowInfo w:ui.getWindows())
                    if(w.getType()==AccessibilityWindowInfo.TYPE_SYSTEM && press(w.getRoot())){clicked=true;break;}
                if(!clicked)throw new AssertionError("no clickable BounceBack SystemUI button");
            }else swipe(ui);
            out.putString("input",mode+" sent");
        }catch(Throwable e){out.putString("failure",e.toString());}
        finish(Activity.RESULT_OK,out);
    }
}
