package org.accessible.bounceback;
import static org.accessible.bounceback.Readers.*;
import static org.accessible.bounceback.TestReaders.*;
public class Checks {
    static final String NEW="example.reader/.Service";
    static final java.util.Set<String> ids=java.util.Set.of(GOOGLE,SAND,BACK,NEW);
    static String current(String raw){return Readers.current(raw,ids);}
    static String replace(String raw,String from,String to){return Readers.replace(raw,from,to,ids);}
    static void rejects(Runnable r) {
        try {r.run();throw new AssertionError("Expected refusal");}
        catch(IllegalArgumentException ok) {}
    }
    public static void main(String[] args) {
        assert sameBoot(0,0) && sameBoot(17,17);
        assert !sameBoot(17,18) && !sameBoot(-1,18) && !sameBoot(-1,-1) && !sameBoot(18,-1);
        assert progress(false,true,true)==Progress.COMPLETE;
        assert progress(true,false,true)==Progress.RESTORE;
        System.out.println("PASS boot identity, missing or stale switch records and deadline connection checks");
        assert detected(true,true) && !detected(false,true) && !detected(true,false) && !detected(false,false);
        var visible=java.util.Set.of(NEW,"org.example/.Other");
        var bound=java.util.Set.of(BACK,"org.example/.Other");
        assert active(ids,visible,bound,java.util.Set.of(BACK)).equals(java.util.Set.of(BACK));
        assert active(ids,visible,bound,java.util.Set.of()).isEmpty();
        assert replace("org.example/.Other:"+NEW,NEW,"").equals("org.example/.Other");
        String other="org.example/.Other:com.google.android.marvin.talkback/com.google.android.accessibility.selecttospeak.SelectToSpeakService";
        String full="com.google.android.marvin.talkback/com.google.android.marvin.talkback.TalkBackService";
        assert current(full).equals(GOOGLE);
        assert current(other).isEmpty();
        assert rollback(SAND,BACK,SAND,true,ids)==Rollback.WRITE;
        assert rollback("",BACK,SAND,true,ids)==Rollback.WRITE;
        assert rollback(SAND,BACK,SAND,false,ids)==Rollback.DENIED;
        assert rollback(SAND,BACK,SAND,true,java.util.Set.of(SAND))==Rollback.MISSING;
        assert rollback(GOOGLE,BACK,SAND,true,ids)==Rollback.EXTERNAL;
        assert rollback(GOOGLE,BACK,SAND,false,java.util.Set.of())==Rollback.EXTERNAL;
        assert rollback(BACK,BACK,SAND,false,ids)==Rollback.UNCHANGED;
        assert rollback("","",SAND,false,ids)==Rollback.UNCHANGED;
        assert rollback(SAND,"",SAND,true,ids)==Rollback.WRITE;
        assert fallback(BACK,GOOGLE,SAND,ids,ids).equals(BACK);
        assert fallback("",SAND,BACK,ids,ids).equals(SAND);
        assert fallback("",NEW,BACK,ids,ids).equals(NEW);
        assert fallback("",SAND,SAND,ids,ids).isEmpty();
        assert fallback("","",BACK,ids,ids).isEmpty();
        assert fallback("",NEW,BACK,ids,java.util.Set.of(GOOGLE)).isEmpty();
        assert fallback("",NEW,BACK,java.util.Set.of(GOOGLE),ids).isEmpty();
        assert fallback(BACK,SAND,GOOGLE,java.util.Set.of(SAND),ids).isEmpty();
        System.out.println("PASS previous reader, remembered service, hidden, missing, same target and no history");
        System.out.println("PASS rollback after removal, revoked permission, external change and failed startup");
        assert replace(other,"",BACK).equals(other+":"+BACK);
        for(String target:ids){
            String requested=replace(other,"",target);
            var only=java.util.Set.of(target);
            assert connected(requested,"",target,ids,only,only,true);
            assert !connected(requested,"",target,ids,only,only,false);
            assert !connected(requested,"",target,ids,only,java.util.Set.of(),true);
            assert !connected(other,"",target,ids,only,only,true);
            assert replace(requested,target,"").equals(other);
            if(!target.equals(GOOGLE)){
                assert connected(requested,GOOGLE,target,ids,only,only,true);
                assert !connected(requested,GOOGLE,target,ids,java.util.Set.of(GOOGLE,target),only,true);
                assert replace(requested,target,GOOGLE).equals(other+":"+GOOGLE);
            }
        }
        System.out.println("PASS no-reader startup, missing touch, stale state, fallback and unrelated services");
        for(String from:ids) for(String to:ids) {
            String before=other+":"+from;
            String after=replace(before,from,to);
            assert after.equals(other+":"+to);
            assert replace(after,to,from).equals(before);
        }
        int pairs=0;
        for(String source:ids)for(String target:ids){
            if(source.equals(target))continue;
            String before=other+":"+source;
            String requested=replace(before,source,target);
            var running=java.util.Set.of(target,"org.example/.Other");
            var exploring=java.util.Set.of(target);
            assert connected(requested,source,target,ids,running,exploring,true);
            assert !connected(requested,source,target,ids,java.util.Set.of(source,target),exploring,true);
            assert !connected(before,source,target,ids,running,exploring,true);
            assert !connected(requested,source,target,ids,running,exploring,false);
            assert !connected(requested,source,target,ids,running,java.util.Set.of(),true);
            assert !connected(requested,source,target,ids,java.util.Set.of(),exploring,true);
            assert progress(false,true,false)==Progress.WAIT;
            assert progress(true,false,false)==Progress.WAIT;
            assert progress(true,true,false)==Progress.COMPLETE;
            assert progress(false,true,true)==Progress.COMPLETE;
            for(boolean transientConnection:new boolean[]{false,true}){
                boolean prior=false;
                String state=requested+":org.other/.Added";
                for(int ms=0;ms<=12000;ms+=200){
                    boolean ready=transientConnection && ms==600;
                    Progress p=progress(prior,ready,ms>=12000);
                    assert p==(ms<12000?Progress.WAIT:Progress.RESTORE);
                    if(p==Progress.RESTORE)state=replace(state,target,source);
                    prior=ready;
                }
                assert state.equals(other+":org.other/.Added:"+source);
            }
            pairs++;
        }
        System.out.println("PASS "+pairs+" directed pairs, disconnect, overlap, transient loss and failed startup");
        rejects(()->replace(NEW,"",NEW));
        rejects(()->replace(BACK+":"+NEW,BACK,NEW));
        rejects(()->replace(BACK,SAND,GOOGLE));
        rejects(()->replace(BACK,BACK,"other/.Fake"));
        rejects(()->replace(BACK+":"+GOOGLE,BACK,SAND));
        rejects(()->replace("broken:"+BACK,BACK,SAND));
        rejects(()->replace(SAND+":"+GOOGLE,SAND,BACK));
        assert replace(full+":"+GOOGLE,GOOGLE,BACK).equals(BACK);
        System.out.println("PASS reader pairs, recovery, aliases, no reader, unrelated services, conflicting, stale and malformed state");
    }
}
