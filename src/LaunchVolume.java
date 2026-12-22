package org.accessible.bounceback;

final class LaunchVolume {
    static final String KEY="restoreMutedVolume";
    static final boolean DEFAULT=true;
    enum Channel { MEDIA, ACCESSIBILITY }
    enum Result { UNCHANGED, RESTORED, BLOCKED }
    interface Audio {
        int volume(Channel channel);
        int minimum(Channel channel);
        int maximum(Channel channel);
        boolean muted(Channel channel);
        boolean fixed();
        void set(Channel channel,int level);
    }
    static Result restore(Audio audio,Channel channel){
        try{
            if(!audio.muted(channel) && audio.volume(channel)>0)return Result.UNCHANGED;
            int max=audio.maximum(channel);
            if(max<1 || audio.fixed())return Result.BLOCKED;
            int target=Math.max(Math.max(1,audio.minimum(channel)),Math.round(max*0.65f));
            if(target>max)return Result.BLOCKED;
            // A positive absolute level unmutes without first replaying the old volume.
            audio.set(channel,target);
            if(audio.muted(channel) || audio.volume(channel)==0)return Result.BLOCKED;
            return Result.RESTORED;
        }catch(RuntimeException denied){return Result.BLOCKED;}
    }
    static Channel check(Audio audio,boolean enabled,boolean separate){
        if(!enabled)return null;
        Result media=restore(audio,Channel.MEDIA);
        Result access=separate?restore(audio,Channel.ACCESSIBILITY):Result.UNCHANGED;
        if(access==Result.BLOCKED)return Channel.ACCESSIBILITY;
        if(media==Result.BLOCKED)return Channel.MEDIA;
        return null;
    }
}
