package org.accessible.bounceback;

import java.util.*;

// Decisions depend on component identifiers, never on translated warning text.
final class Assignments {
    static final Assignments UNKNOWN=new Assignments(false,null);
    static final Assignments OWN=new Assignments(true,null);
    final boolean own;
    final String otherNames;
    private Assignments(boolean own,String names){this.own=own;otherNames=names;}
    boolean conflict(){return otherNames!=null;}

    static Assignments describe(String raw,String self,Map<String,String> labels,String fallback){
        if(raw==null || raw.trim().isEmpty())return UNKNOWN;
        Set<String> names=new LinkedHashSet<>();
        boolean other=false;
        for(String component:raw.split(":")){
            if(component.isEmpty())continue;
            try{
                String id=Readers.canonical(component);
                if(!id.equals(Readers.canonical(self)))other=true;
                names.add(labels.getOrDefault(id,fallback));
            }catch(IllegalArgumentException invalid){
                other=true;
                names.add(fallback);
            }
        }
        if(names.isEmpty())return UNKNOWN;
        return other?new Assignments(false,String.join(", ",names)):OWN;
    }

    static Assignments quickTap(String enabled,String action,String app,String shortcut,String self,String fallback){
        if(!"1".equals(enabled))return UNKNOWN;
        if("launch".equals(action) && self.equals(app) && self.equals(shortcut))return OWN;
        return new Assignments(false,fallback);
    }
}
