package org.accessible.bounceback;
import static org.accessible.bounceback.ShortcutChange.*;
import static org.accessible.bounceback.ShortcutChange.Result.*;
import java.util.*;

public class ShortcutChecks {
    static final class Fake implements Store {
        Map<String,String> data=new HashMap<>();
        int writes,failAt=-1;
        boolean failBackup=false,mutateOnFailure=false;
        ShortcutChange undo;
        public String read(String k){return data.get(k);}
        public boolean write(String k,String v){
            if(++writes==failAt){
                if(mutateOnFailure)data.put(FIELDS[PIXEL][0],"other");
                return false;
            }
            data.put(k,v);return true;
        }
        public boolean remember(int id,String[] old,String[] next){
            if(failBackup)return false;
            undo=new ShortcutChange(id,next,old,true);return true;
        }
        public void forget(int id){undo=null;}
    }
    public static void main(String[] args){
        String self="org.accessible.bounceback/org.accessible.bounceback.MainActivity";
        for(int id:new int[]{BUTTON,SWIPE,VOLUME}){
            for(boolean share:new boolean[]{false,true}){
                Fake f=new Fake();
                String key=FIELDS[id][0];
                f.data.put(key,TestReaders.GOOGLE);
                ShortcutChange edit=assign(id,snapshot(f,id),self,share);
                assert f.writes==0 && edit.apply(f)==SAVED;
                assert includes(f.read(key),self) && includes(f.read(key),TestReaders.GOOGLE)==share;
                assert f.undo.apply(f)==RESTORED && f.read(key).equals(TestReaders.GOOGLE);
                f.data.put(key,TestReaders.SAND);
                assert edit.apply(f)==STALE && f.read(key).equals(TestReaders.SAND);
            }
        }
        Fake f=new Fake();
        ShortcutChange first=assign(PIXEL,snapshot(f,PIXEL),self,false);
        for(int n=1;n<=4;n++){
            f=new Fake();f.failAt=n;
            assert first.apply(f)==FAILED && Arrays.equals(snapshot(f,PIXEL),new String[4]);
        }
        f=new Fake();f.failBackup=true;
        assert first.apply(f)==FAILED && f.writes==0;
        f=new Fake();f.failAt=3;f.mutateOnFailure=true;
        assert first.apply(f)==PARTIAL && "other".equals(f.read(FIELDS[PIXEL][0]));
        f=new Fake();
        assert first.apply(f)==SAVED;
        assert Arrays.equals(snapshot(f,PIXEL),new String[]{self,self,"launch","1"});
        assert f.undo.apply(f)==RESTORED && Arrays.equals(snapshot(f,PIXEL),new String[4]);
        String[] old={"previous/.App","some-shortcut","launch","1"};
        for(int i=0;i<4;i++)f.data.put(FIELDS[PIXEL][i],old[i]);
        assert assign(PIXEL,old,self,false).apply(f)==SAVED;
        f.data.put(FIELDS[PIXEL][1],"new assignment");
        assert f.undo.apply(f)==STALE;
        f.data.put(FIELDS[PIXEL][1],self);
        assert f.undo.apply(f)==RESTORED && Arrays.equals(snapshot(f,PIXEL),old);
        for(int id:new int[]{BUTTON,SWIPE,VOLUME}){
            Fake other=new Fake();
            String key=FIELDS[id][0];
            other.data.put(key,TestReaders.GOOGLE+":"+self+":"+TestReaders.BACK);
            ShortcutChange removal=removeSelf(id,snapshot(other,id),self);
            assert removal.apply(other)==RESTORED;
            assert (TestReaders.GOOGLE+":"+TestReaders.BACK).equals(other.read(key));
            assert removal.apply(other)==STALE;
            assert removeSelf(id,snapshot(other,id),self)==null;
        }
        assert removeSelf(PIXEL,old,self)==null;
        assert "0".equals(removeSelf(PIXEL,new String[]{self,self,"launch","1"},self).after[3]);
        System.out.println("PASS unassign preserves other targets and refuses stale removal");
        System.out.println("PASS assignment, share, replace, stale edits, failed writes, rollback and restore");
    }
}
