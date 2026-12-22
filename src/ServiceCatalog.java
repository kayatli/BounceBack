package org.accessible.bounceback;

import android.accessibilityservice.AccessibilityServiceInfo;
import android.content.*;
import android.content.pm.*;
import android.view.accessibility.AccessibilityManager;
import java.util.*;

// A snapshot, never a package-name allowlist. Override keys identify one service,
// so two features provided by the same application remain independent.
final class ServiceCatalog {
    final Map<String,String> labels=new LinkedHashMap<>();
    final Set<String> visible=new LinkedHashSet<>();
    final Set<String> detected=new HashSet<>();
    final Set<String> bound=new HashSet<>();
    final Set<String> exploring=new HashSet<>();
    final SharedPreferences choices;

    private static String id(AccessibilityServiceInfo info){
        ResolveInfo resolve=info.getResolveInfo();
        ServiceInfo s=resolve==null?null:resolve.serviceInfo;
        if(s==null || s.packageName==null || s.name==null)return null;
        return new ComponentName(s.packageName,s.name).flattenToShortString();
    }
    ServiceCatalog(Context c){
        choices=c.getSharedPreferences("readerVisibility",Context.MODE_PRIVATE);
        AccessibilityManager manager=c.getSystemService(AccessibilityManager.class);
        Map<String,String> titles=new HashMap<>();
        Map<String,Integer> counts=new HashMap<>();
        for(AccessibilityServiceInfo info:manager.getInstalledAccessibilityServiceList()){
            String key=id(info);
            if(key==null || titles.containsKey(key))continue;
            CharSequence label=info.getResolveInfo().loadLabel(c.getPackageManager());
            String title=label==null?"":label.toString();
            if(title.trim().isEmpty())title=key;
            titles.put(key,title);
            counts.put(title,counts.getOrDefault(title,0)+1);
            if(Readers.detected((info.feedbackType & AccessibilityServiceInfo.FEEDBACK_SPOKEN)!=0,
                    (info.getCapabilities() & AccessibilityServiceInfo.CAPABILITY_CAN_REQUEST_TOUCH_EXPLORATION)!=0))
                detected.add(key);
        }
        List<String> order=new ArrayList<>(titles.keySet());
        order.sort(Comparator.comparing((String k)->titles.get(k),String.CASE_INSENSITIVE_ORDER)
            .thenComparing(k->k));
        for(String key:order){
            String name=titles.get(key);
            labels.put(key,counts.get(name)>1?name+" ("+key+")":name);
            if(choices.getBoolean(key,detected.contains(key)))visible.add(key);
        }
        for(AccessibilityServiceInfo info:manager.getEnabledAccessibilityServiceList(
                AccessibilityServiceInfo.FEEDBACK_ALL_MASK)){
            String key=id(info);
            if(key==null)continue;
            bound.add(key);
            if((info.flags & AccessibilityServiceInfo.FLAG_REQUEST_TOUCH_EXPLORATION_MODE)!=0)
                exploring.add(key);
        }
    }
    String label(String id){return labels.getOrDefault(id,id);}
    // A hidden reader can still be providing touch exploration. Preserve other
    // running tools even when their checkbox has been manually selected.
    Set<String> active(){
        return Readers.active(detected,visible,bound,exploring);
    }
    String current(String raw){return Readers.current(raw,active());}
    boolean consistent(String from,boolean touch){
        return from!=null && (from.isEmpty()?active().isEmpty() && !touch:
            active().equals(Collections.singleton(from)) && labels.containsKey(from));
    }
}
