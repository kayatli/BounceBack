package org.accessible.bounceback;

import java.util.*;

final class Readers {
    static String canonical(String id) {
        int split=id.indexOf('/');
        if(split<1 || split!=id.lastIndexOf('/') || split==id.length()-1)
            throw new IllegalArgumentException();
        String pkg=id.substring(0,split);
        String type=id.substring(split+1);
        return type.startsWith(pkg+".") ? pkg+"/"+type.substring(pkg.length()) : id;
    }
    static boolean detected(boolean spoken,boolean touch){return spoken && touch;}
    static Set<String> active(Set<String> detected,Set<String> visible,Set<String> bound,Set<String> exploring){
        Set<String> result=new HashSet<>();
        for(String id:bound){
            if((detected.contains(id) && visible.contains(id)) ||
               (exploring.contains(id) && (detected.contains(id) || visible.contains(id))))
                result.add(id);
        }
        return result;
    }
    static boolean connected(String raw,String from,String to,Set<String> candidates,
            Set<String> bound,Set<String> exploring,boolean touch) {
        return !to.isEmpty() && touch && bound.contains(to) && exploring.contains(to)
            && !bound.contains(from) && Collections.disjoint(bound,except(candidates,to))
            && to.equals(current(raw,candidates));
    }
    private static Set<String> except(Set<String> ids,String target){
        Set<String> others=new HashSet<>(ids);
        others.remove(target);
        return others;
    }
    enum Progress { WAIT, COMPLETE, RESTORE }
    static boolean sameBoot(int saved,int current){return saved>=0 && saved==current;}
    // Only a switch that began in self-voicing may use remembered speech.
    static String fallback(String prior,String last,String failed,Set<String> installed,Set<String> visible){
        String candidate=prior.isEmpty()?last:prior;
        if(candidate.isEmpty() || candidate.equals(failed) || !installed.contains(candidate))return "";
        if(prior.isEmpty() && !visible.contains(candidate))return "";
        return candidate;
    }
    enum Rollback { UNCHANGED, EXTERNAL, DENIED, MISSING, WRITE }
    static Rollback rollback(String now,String prior,String target,boolean allowed,Set<String> installed){
        if(!now.isEmpty() && !now.equals(target) && !now.equals(prior))return Rollback.EXTERNAL;
        if(!prior.isEmpty() && !installed.contains(prior))return Rollback.MISSING;
        if(now.equals(prior))return Rollback.UNCHANGED;
        return allowed?Rollback.WRITE:Rollback.DENIED;
    }
    static Progress progress(boolean previous,boolean ready,boolean expired){
        if(ready && (previous || expired))return Progress.COMPLETE;
        return expired?Progress.RESTORE:Progress.WAIT;
    }
    // A missing reader is distinct from an ambiguous or malformed configuration.
    static String current(String raw,Set<String> readers) {
        String result="";
        for(String part:raw.split(":",-1)) {
            if(part.isEmpty()) continue;
            String id=canonical(part);
            if(!readers.contains(id)) continue;
            if(!result.isEmpty() && !id.equals(result)) throw new IllegalArgumentException();
            result=id;
        }
        return result;
    }
    static String replace(String raw,String expected,String target,Set<String> readers) {
        if((!target.isEmpty() && !readers.contains(target)) || !current(raw,readers).equals(expected))
            throw new IllegalArgumentException();
        List<String> parts=new ArrayList<>();
        for(String part:raw.split(":"))
            if(!part.isEmpty() && !expected.equals(canonical(part))) parts.add(part);
        if(!target.isEmpty())parts.add(target);
        return String.join(":",parts);
    }
}
