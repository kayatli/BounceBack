package org.accessible.bounceback;

import java.util.*;

// This is the entire list of settings the shortcut editor is allowed to touch.
final class ShortcutChange {
    static final int BUTTON=1,SWIPE=2,VOLUME=3,PIXEL=4;
    static final String[][] FIELDS={{},{"accessibility_button_targets"},
        {"accessibility_gesture_targets"},{"accessibility_shortcut_target_service"},
        {"columbus_launch_app","columbus_launch_app_shortcut","columbus_action","columbus_enabled"}};
    interface Store {
        String read(String key);
        boolean write(String key,String value);
        boolean remember(int id,String[] before,String[] after);
        void forget(int id);
    }
    enum Result {SAVED,RESTORED,STALE,FAILED,PARTIAL}
    final int id;
    final String[] before,after;
    final boolean restoring;
    ShortcutChange(int id,String[] old,String[] next,boolean restore){
        if(id<1 || id>4 || old.length!=FIELDS[id].length || old.length!=next.length)
            throw new IllegalArgumentException();
        this.id=id;before=old.clone();after=next.clone();restoring=restore;
    }
    static String[] snapshot(Store s,int id){
        String[] out=new String[FIELDS[id].length];
        for(int i=0;i<out.length;i++)out[i]=s.read(FIELDS[id][i]);
        return out;
    }
    static boolean includes(String list,String self){
        if(list==null)return false;
        for(String value:list.split(":")){
            try{if(Readers.canonical(value).equals(Readers.canonical(self)))return true;}
            catch(IllegalArgumentException ignored){}
        }
        return false;
    }
    // With no matching history, remove only this app from the current targets.
    static ShortcutChange removeSelf(int id,String[] current,String self){
        if(id==PIXEL){
            if(!Arrays.equals(current,new String[]{self,self,"launch","1"}))return null;
            return new ShortcutChange(id,current,new String[]{null,null,null,"0"},true);
        }
        if(!includes(current[0],self))return null;
        List<String> remaining=new ArrayList<>();
        for(String entry:current[0].split(":"))
            if(!entry.isEmpty() && !includes(entry,self))remaining.add(entry);
        return new ShortcutChange(id,current,new String[]{String.join(":",remaining)},true);
    }
    static ShortcutChange assign(int id,String[] before,String self,boolean share){
        if(id==PIXEL)return new ShortcutChange(id,before,new String[]{self,self,"launch","1"},false);
        String list=before[0];
        if(share && includes(list,self))throw new IllegalArgumentException();
        String next=share && list!=null && !list.isEmpty()?list+":"+self:self;
        return new ShortcutChange(id,before,new String[]{next},false);
    }
    // Refuse stale plans. Preserve a copy before writing. If a later write fails,
    // roll back only fields still holding the exact values written by this edit.
    Result apply(Store store){
        String[] fields=FIELDS[id];
        boolean[] touched=new boolean[fields.length];
        boolean journaled=false;
        try{
            if(!Arrays.equals(before,snapshot(store,id)))return Result.STALE;
            if(!restoring && !store.remember(id,before,after))return Result.FAILED;
            journaled=true;
            for(int n=0;n<fields.length;n++){
                int i=restoring && id==PIXEL && !"1".equals(after[3])?fields.length-1-n:n;
                if(Objects.equals(before[i],after[i]))continue;
                if(!Objects.equals(before[i],store.read(fields[i])))throw new IllegalStateException();
                touched[i]=true;
                if(!store.write(fields[i],after[i]) || !Objects.equals(after[i],store.read(fields[i])))
                    throw new IllegalStateException();
            }
            if(!Arrays.equals(after,snapshot(store,id)))throw new IllegalStateException();
            if(restoring)store.forget(id);
            return restoring?Result.RESTORED:Result.SAVED;
        }catch(RuntimeException failure){
            if(!journaled)return Result.FAILED;
            try{
                for(int i=fields.length-1;i>=0;i--)
                    if(touched[i] && Objects.equals(after[i],store.read(fields[i])))
                        store.write(fields[i],before[i]);
                if(!Arrays.equals(before,snapshot(store,id)))return Result.PARTIAL;
                if(!restoring)store.forget(id);
                return Result.FAILED;
            }catch(RuntimeException ignored){return Result.PARTIAL;}
        }
    }
}
