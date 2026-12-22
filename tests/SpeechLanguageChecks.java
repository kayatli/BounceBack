package org.accessible.bounceback;

import java.util.*;
import static org.accessible.bounceback.SpeechLanguage.Result.*;

public class SpeechLanguageChecks implements SpeechLanguage.Engine {
    Locale active;
    final List<Locale> attempts=new ArrayList<>();
    final List<Locale> available;

    SpeechLanguageChecks(Locale current,Locale... voices){
        active=current;
        available=Arrays.asList(voices);
    }
    public Locale current(){return active;}
    final Set<Locale> online=new HashSet<>();
    public boolean currentNeedsNetwork(){return online.contains(active);}
    public boolean select(Locale requested,boolean network){
        attempts.add(requested);
        for(Locale locale:available){
            if(online.contains(locale)!=network)continue;
            if(locale.equals(requested) || (requested.getCountry().isEmpty() && SpeechLanguage.matches(locale,requested))){
                active=locale;
                return true;
            }
        }
        return false;
    }
    SpeechLanguage.Result choose(){return SpeechLanguage.choose(this,Locale.FRENCH,Locale.CANADA_FRENCH);}
    public static void main(String[] args){
        SpeechLanguageChecks keep=new SpeechLanguageChecks(Locale.FRANCE,Locale.CANADA_FRENCH);
        assert keep.choose()==MATCH && keep.attempts.isEmpty();
        SpeechLanguageChecks regional=new SpeechLanguageChecks(null,Locale.FRANCE,Locale.CANADA_FRENCH);
        assert regional.choose()==MATCH && regional.active.equals(Locale.CANADA_FRENCH);
        SpeechLanguageChecks other=new SpeechLanguageChecks(Locale.GERMAN,Locale.FRANCE);
        assert other.choose()==MATCH && other.attempts.equals(List.of(Locale.CANADA_FRENCH,Locale.FRENCH));
        SpeechLanguageChecks english=new SpeechLanguageChecks(Locale.GERMAN,Locale.UK);
        assert english.choose()==ENGLISH && english.active.equals(Locale.UK);
        SpeechLanguageChecks existing=new SpeechLanguageChecks(Locale.US,Locale.UK);
        assert existing.choose()==ENGLISH && existing.active.equals(Locale.US);
        assert new SpeechLanguageChecks(null).choose()==UNAVAILABLE;
        assert new SpeechLanguageChecks(Locale.GERMAN){
            @Override public boolean select(Locale requested,boolean network){return true;}
        }.choose()==UNAVAILABLE;
        assert SpeechLanguage.choose(new SpeechLanguageChecks(Locale.FRANCE),Locale.ENGLISH,Locale.FRANCE)==UNAVAILABLE;
        SpeechLanguageChecks local=new SpeechLanguageChecks(null,Locale.CANADA_FRENCH,Locale.FRANCE);
        local.online.add(Locale.CANADA_FRENCH);
        assert local.choose()==MATCH && local.active.equals(Locale.FRANCE);
        SpeechLanguageChecks networkOnly=new SpeechLanguageChecks(null,Locale.CANADA_FRENCH,Locale.US);
        networkOnly.online.add(Locale.CANADA_FRENCH);
        assert networkOnly.choose()==MATCH && networkOnly.active.equals(Locale.CANADA_FRENCH);
        SpeechLanguageChecks fallback=new SpeechLanguageChecks(Locale.US,Locale.US,Locale.UK);
        fallback.online.add(Locale.US);
        assert fallback.choose()==ENGLISH && fallback.active.equals(Locale.UK);
        keep.online.add(Locale.FRANCE);
        assert keep.choose()==MATCH && keep.attempts.isEmpty();
        System.out.println("PASS preferred voice, offline priority, region, online-only voice, English fallback, missing and mismatched voices");
    }
}
