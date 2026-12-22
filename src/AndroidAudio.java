package org.accessible.bounceback;

import android.accessibilityservice.AccessibilityServiceInfo;
import android.content.Context;
import android.media.AudioManager;
import android.view.accessibility.AccessibilityManager;
import static org.accessible.bounceback.LaunchVolume.Channel;

final class AndroidAudio implements LaunchVolume.Audio {
    private final AudioManager audio;
    AndroidAudio(Context c){audio=c.getSystemService(AudioManager.class);}
    static boolean separateVolume(AccessibilityManager manager){
        for(AccessibilityServiceInfo info:manager.getEnabledAccessibilityServiceList(
                AccessibilityServiceInfo.FEEDBACK_ALL_MASK))
            if((info.flags & AccessibilityServiceInfo.FLAG_ENABLE_ACCESSIBILITY_VOLUME)!=0)return true;
        return false;
    }
    private int stream(Channel c){
        return c==Channel.MEDIA?AudioManager.STREAM_MUSIC:AudioManager.STREAM_ACCESSIBILITY;
    }
    public int volume(Channel c){return audio.getStreamVolume(stream(c));}
    public int minimum(Channel c){return audio.getStreamMinVolume(stream(c));}
    public int maximum(Channel c){return audio.getStreamMaxVolume(stream(c));}
    public boolean muted(Channel c){return audio.isStreamMute(stream(c));}
    public boolean fixed(){return audio.isVolumeFixed();}
    public void set(Channel c,int level){audio.setStreamVolume(stream(c),level,0);}
}
