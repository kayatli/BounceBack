package org.accessible.bounceback;
import static org.accessible.bounceback.Gestures.Action.*;
public class MotionChecks {
    public static void main(String[] args){
        Gestures g=new Gestures();
        g.begin(100,100,0,false);g.move(99,165);g.move(48,166);assert g.end(490)==BACK;
        g.begin(100,100,0,false);g.move(150,170);assert g.end(300)==NONE;
        g.begin(100,100,0,false);g.move(45,102);assert g.end(210)==PREVIOUS;
        g.begin(100,100,0,false);g.move(200,102);assert g.end(210)==NEXT;
        assert g.end(600)==NONE;
        g.begin(100,100,0,false);g.move(102,104);assert g.end(100)==TAP;
        for(int d:new int[]{-1,1}){
            g.begin(100,100,0,true);g.move(100+d*80,100);g.move(100,126);
            assert g.end(450)==NONE;
            g.move(100+d*65,130);assert g.end(650)==BACK;
            assert g.end(1600)==NONE;
            g.invalid=true;assert g.end(650)==NONE;
        }
        g.begin(100,100,0,true);g.move(101,210);assert g.end(200)==NONE;
        System.out.println("PASS angle, scrub, tap, flicks, slow exploration, partial and cancelled gestures");
    }
}
