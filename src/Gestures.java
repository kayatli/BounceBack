package org.accessible.bounceback;

// Coordinates in dp. Never commit an action on a finger-down event.
final class Gestures {
    enum Action { NONE, TAP, PREVIOUS, NEXT, BACK }
    float x0,y0,x,y,max,turnX,turnY,peak;
    int direction,legs;
    long start;
    boolean pair,invalid,down;
    void begin(float a,float b,long t,boolean two){
        x0=x=peak=turnX=a; y0=y=turnY=b; start=t;
        direction=legs=0;max=0;pair=two;invalid=down=false;
    }
    void move(float a,float b){
        x=a;y=b;max=Math.max(max,Math.max(Math.abs(a-x0),Math.abs(b-y0)));
        if(pair){
            if(direction==0){
                if(Math.abs(a-peak)>=32){direction=a>peak?1:-1;legs=1;peak=a;}
            }else if((a-peak)*direction>0) peak=a;
            else if((peak-a)*direction>=32){legs++;direction=-direction;peak=a;}
        }else if(b>turnY && Math.abs(a-x0)<Math.max(24,(b-y0)*0.55f)){
            turnX=a;turnY=b;down=b-y0>=42;
        }
    }
    Action end(long t){
        long dt=t-start;
        if(invalid || dt<0)return Action.NONE;
        if(pair)return dt<=1450 && legs>=3 ? Action.BACK:Action.NONE;
        if(down && dt<=1000 && turnX-x>=42 && Math.abs(y-turnY)<(turnX-x)*0.65f)
            return Action.BACK;
        if(dt<=360 && Math.abs(x-x0)>=48 && Math.abs(x-x0)>1.8f*Math.abs(y-y0)
            && !down)return x>x0 ? Action.NEXT:Action.PREVIOUS;
        return max<=14 && dt<260 ? Action.TAP:Action.NONE;
    }
}
