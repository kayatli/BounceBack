package org.accessible.bounceback;

import android.view.*;
import android.os.*;

final class Touch {
    interface Menu {
        void explore(int x,int y,boolean firstContact);
        void step(int d);
        void activate();
        void back();
    }
    final Menu menu;
    final float density;
    final Handler h=new Handler(Looper.getMainLooper());
    final Gestures g=new Gestures();
    int x,y;
    long last=-1000;
    float tapX,tapY;
    boolean ongoing,pairEnded,exploring;
    Touch(Menu menu,float d){this.menu=menu;density=d;}
    final Runnable repeat=()->stepZero();
    private void stepZero(){last=-1000;menu.step(0);}
    private void hover(){menu.explore(x,y,!exploring);exploring=true;}
    void reset(){h.removeCallbacksAndMessages(null);ongoing=false;last=-1000;}
    void handle(MotionEvent e){
        int a=e.getActionMasked();
        long now=e.getEventTime();
        x=(int)e.getRawX();y=(int)e.getRawY();
        if(a==MotionEvent.ACTION_CANCEL){reset();return;}
        if(a==MotionEvent.ACTION_DOWN){
            if(now-last>ViewConfiguration.getDoubleTapTimeout())last=-1000;
            h.removeCallbacksAndMessages(null);
            ongoing=true;pairEnded=exploring=false;
            g.begin(x/density,y/density,now,false);
            // Allow the full tap window for the second contact. A moving
            // horizontal finger may still be completing a flick.
            h.postDelayed(()->{
                if(g.max>14 && Math.abs(g.x-g.x0)>1.8f*Math.abs(g.y-g.y0))
                    h.postDelayed(this::hover,110);
                else hover();
            },last<0?160:270);
            return;
        }
        if(!ongoing)return;
        if(a==MotionEvent.ACTION_POINTER_DOWN){
            h.removeCallbacksAndMessages(null);last=-1000;
            if(e.getPointerCount()!=2 || pairEnded || g.pair){g.invalid=true;return;}
            g.begin((e.getX(0)+e.getX(1))/(2*density),(e.getY(0)+e.getY(1))/(2*density),now,true);
            return;
        }
        if(g.pair && !pairEnded && e.getPointerCount()==2){
            for(int i=0;i<e.getHistorySize();i++)
                g.move((e.getHistoricalX(0,i)+e.getHistoricalX(1,i))/(2*density),
                       (e.getHistoricalY(0,i)+e.getHistoricalY(1,i))/(2*density));
            g.move((e.getX(0)+e.getX(1))/(2*density),(e.getY(0)+e.getY(1))/(2*density));
            if(a==MotionEvent.ACTION_POINTER_UP)pairEnded=true;
        } else if(!g.pair){
            for(int i=0;i<e.getHistorySize();i++)
                g.move((e.getHistoricalX(i)+x-e.getX())/density,(e.getHistoricalY(i)+y-e.getY())/density);
            g.move(x/density,y/density);
            if(a==MotionEvent.ACTION_MOVE && !g.invalid && (exploring ||
                (now-g.start>=55 && Math.abs(g.y-g.y0)>16 &&
                 Math.abs(g.x-g.x0)<1.8f*Math.abs(g.y-g.y0))))hover();
        }
        if(a!=MotionEvent.ACTION_UP)return;
        ongoing=false;
        h.removeCallbacksAndMessages(null);
        Gestures.Action result=g.end(now);
        if(result==Gestures.Action.TAP && !exploring){
            if(now-last<=ViewConfiguration.getDoubleTapTimeout()+80 &&
                Math.hypot(g.x-tapX,g.y-tapY)<=90){
                last=-1000;menu.activate();
            }else{
                last=now;tapX=g.x;tapY=g.y;
                h.postDelayed(repeat,ViewConfiguration.getDoubleTapTimeout());
            }
            return;
        }
        last=-1000;
        switch(result){
            case BACK: menu.back();break;
            case PREVIOUS: if(!exploring)menu.step(-1);break;
            case NEXT: if(!exploring)menu.step(1);break;
            default: if(!g.pair && !g.invalid && !exploring)hover();
        }
    }
}
