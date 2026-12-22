package org.accessible.bounceback;
import static org.accessible.bounceback.LaunchVolume.*;

public class VolumeChecks implements Audio {
    int[] levels={0,13},maximum={25,15};
    boolean[] muted={false,false};
    boolean fixed,deny,ignore;
    int writes;
    public int minimum(Channel c){return c==Channel.MEDIA?0:1;}
    public int maximum(Channel c){return maximum[c.ordinal()];}
    public int volume(Channel c){return levels[c.ordinal()];}
    public boolean muted(Channel c){return muted[c.ordinal()];}
    public boolean fixed(){return fixed;}
    public void set(Channel c,int level){
        writes++;
        if(deny)throw new SecurityException();
        if(ignore)return;
        levels[c.ordinal()]=level;
        muted[c.ordinal()]=false;
    }
    public static void main(String[] args){
        for(boolean separate:new boolean[]{true,false}){
            VolumeChecks a=new VolumeChecks();
            assert DEFAULT;
            assert check(a,false,separate)==null && a.writes==0;
            assert check(a,true,separate)==null && a.levels[0]==16 && a.writes==1;
            a.levels[0]=1;
            assert check(a,true,separate)==null && a.levels[0]==1 && a.writes==1;
            a.levels[0]=25;a.muted[0]=true;
            assert check(a,true,separate)==null && !a.muted[0] && a.levels[0]==16;
            a.muted[1]=true;
            assert check(a,true,separate)==null && a.levels[1]==(separate?10:13);
            assert a.writes==(separate?3:2);
        }
        VolumeChecks a=new VolumeChecks();
        a.fixed=true;assert check(a,true,false)==Channel.MEDIA && a.writes==0;
        a.fixed=false;a.ignore=true;assert check(a,true,false)==Channel.MEDIA;
        a.ignore=false;a.deny=true;assert check(a,true,false)==Channel.MEDIA;
        a.levels[0]=21;a.muted[1]=true;
        assert check(a,true,true)==Channel.ACCESSIBILITY && a.levels[0]==21;
        a.deny=false;a.maximum[0]=1;a.levels[0]=0;
        assert check(a,true,false)==null && a.levels[0]==1;
        System.out.println("PASS launch volume, mute, zero, separate channels, opt-out, fixed and denied");
    }
}
