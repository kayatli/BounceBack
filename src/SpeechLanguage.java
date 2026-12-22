package org.accessible.bounceback;

import java.util.Locale;

// Choose a language for this speech connection only. Never change device preferences.
final class SpeechLanguage {
    enum Result { MATCH, ENGLISH, UNAVAILABLE }
    interface Engine {
        Locale current();
        boolean select(Locale requested,boolean network);
        default boolean currentNeedsNetwork(){return false;}
    }

    static boolean matches(Locale actual,Locale requested){
        return actual!=null && !requested.getLanguage().isEmpty()
            && actual.getLanguage().equals(requested.getLanguage())
            && (requested.getScript().isEmpty() || actual.getScript().isEmpty()
                || requested.getScript().equals(actual.getScript()));
    }

    static Result choose(Engine engine,Locale translation,Locale preferred){
        Locale regional=matches(preferred,translation) && !preferred.getCountry().isEmpty()
            && (translation.getCountry().isEmpty() || translation.getCountry().equals(preferred.getCountry()))
            ?preferred:translation;
        if(matches(engine.current(),translation) || select(engine,regional))return Result.MATCH;
        if(!translation.getLanguage().equals("en") && select(engine,Locale.ENGLISH))return Result.ENGLISH;
        return Result.UNAVAILABLE;
    }

    private static boolean select(Engine engine,Locale requested){
        Locale base=new Locale.Builder().setLanguage(requested.getLanguage()).setScript(requested.getScript()).build();
        // Prefer a local voice in another region to one that needs connectivity.
        for(boolean network:new boolean[]{false,true}){
            if(matches(engine.current(),requested) && engine.currentNeedsNetwork()==network)return true;
            if(engine.select(requested,network) && matches(engine.current(),requested))return true;
            if(!base.equals(requested) && engine.select(base,network) && matches(engine.current(),base))return true;
        }
        return false;
    }
}
