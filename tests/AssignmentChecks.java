package org.accessible.bounceback;
import static org.accessible.bounceback.Assignments.*;
public class AssignmentChecks {
    public static void main(String[] args){
        String self="org.accessible.bounceback/.MainActivity";
        String full="com.google.android.marvin.talkback/com.google.android.marvin.talkback.TalkBackService";
        java.util.Map<String,String> labels=java.util.Map.of(
            TestReaders.GOOGLE,"TalkBack",TestReaders.BACK,"Custom label",
            TestReaders.SAND,"SandFly","com.example/.Other","BounceBack");
        assert describe(null,self,labels,"other").equals(UNKNOWN);
        assert describe("",self,labels,"other").equals(UNKNOWN);
        assert describe(self,self,labels,"other").equals(OWN);
        assert describe(full,self,labels,"other").otherNames.equals("TalkBack");
        assert describe(TestReaders.BACK,self,labels,"other").otherNames.equals("Custom label");
        assert describe(TestReaders.SAND,self,labels,"other").otherNames.equals("SandFly");
        assert describe(full+":"+self,self,labels,"other").conflict();
        assert describe("com.example/.Other",self,labels,"other").conflict();
        assert describe("unknown",self,labels,"other").conflict();
        assert quickTap("1","launch",self,self,self,"other").equals(OWN);
        assert quickTap("1","screenshot",null,null,self,"other").conflict();
        assert !quickTap("0","launch",null,null,self,"other").conflict();
        assert quickTap(null,null,null,null,self,"other").equals(UNKNOWN);
        assert describe(full,self,labels,"autre").conflict();
        System.out.println("PASS assignment warnings, aliases, shared shortcuts, unknowns and Quick Tap");
    }
}
