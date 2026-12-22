package org.accessible.bounceback.audiotest;
import android.app.*;
import android.content.*;
import android.media.AudioManager;
import android.os.*;
import android.widget.TextView;
public class AudioProbe extends Activity {
    boolean started;
    public void onCreate(Bundle b){
        super.onCreate(b);
        TextView t=new TextView(this);
        t.setText("BounceBack media check");setContentView(t);
    }
    public void onWindowFocusChanged(boolean focus){
        super.onWindowFocusChanged(focus);
        if(!focus || started)return;
        started=true;
        getWindow().getDecorView().postDelayed(()->{
            if(!hasWindowFocus()){finish();return;}
            AudioManager a=getSystemService(AudioManager.class);
            int s=AudioManager.STREAM_MUSIC;
            int before=a.getStreamVolume(s);
            boolean restore=getIntent().getBooleanExtra("restore",false);
            if(a.getStreamMaxVolume(s)==25 && (restore?(before==0||before==16):before==21)){
                a.setStreamVolume(s,restore?21:0,0);
            }
            getWindow().getDecorView().postDelayed(this::finish,600);
        },200);
    }
}
