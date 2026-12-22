package org.accessible.bounceback;

import android.speech.tts.TextToSpeech;
import android.speech.tts.Voice;
import java.util.Locale;
import java.util.Set;

final class AndroidSpeech implements SpeechLanguage.Engine {
    private final TextToSpeech engine;
    private Set<Voice> voices;
    AndroidSpeech(TextToSpeech engine){this.engine=engine;}

    private static boolean installed(Voice voice){
        return voice!=null && !voice.getFeatures().contains(TextToSpeech.Engine.KEY_FEATURE_NOT_INSTALLED);
    }

    public Locale current(){
        try{
            Voice voice=engine.getVoice();
            return installed(voice)?voice.getLocale():null;
        }catch(RuntimeException unavailable){return null;}
    }

    public boolean currentNeedsNetwork(){
        try{
            Voice voice=engine.getVoice();
            return voice==null || voice.isNetworkConnectionRequired();
        }catch(RuntimeException unavailable){return true;}
    }

    public boolean select(Locale requested,boolean network){
        // setLanguage can start a download. Select only voices the engine lists as installed.
        try{
            if(voices==null)voices=engine.getVoices();
            if(voices==null)return false;
            for(Voice candidate:voices){
                if(!installed(candidate) || candidate.isNetworkConnectionRequired()!=network ||
                    !SpeechLanguage.matches(candidate.getLocale(),requested))continue;
                if(!requested.getCountry().isEmpty() && !requested.getCountry().equals(candidate.getLocale().getCountry()))continue;
                try{
                    if(engine.setVoice(candidate)==TextToSpeech.SUCCESS &&
                        SpeechLanguage.matches(current(),requested) && currentNeedsNetwork()==network)return true;
                }catch(RuntimeException unavailable){ /* Continue with the next voice. */ }
            }
        }catch(RuntimeException unavailable){return false;}
        return false;
    }
}
