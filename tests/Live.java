package org.accessible.bounceback;
import android.app.*;
import android.content.*;
import android.os.*;
import android.view.*;
import android.widget.*;
import android.accessibilityservice.AccessibilityServiceInfo;
import android.view.accessibility.AccessibilityManager;
import android.provider.Settings;
import java.util.*;
public class Live extends Instrumentation {
    final List<String> services=Arrays.asList(TestReaders.BACK,TestReaders.GOOGLE,TestReaders.SAND);
    ServiceCatalog catalog;
    final String pkg="org.accessible.bounceback";
    Context c;
    Bundle result=new Bundle();
    Activity page;
    String current(){
        return Settings.Secure.getString(c.getContentResolver(),Settings.Secure.ENABLED_ACCESSIBILITY_SERVICES);
    }
    boolean stable(String id){
        AccessibilityManager m=c.getSystemService(AccessibilityManager.class);
        List<AccessibilityServiceInfo> l=m.getEnabledAccessibilityServiceList(-1);
        String enabled=current();
        if(enabled==null || enabled.isEmpty() || enabled.contains(":"))return false;
        return id.equals(Readers.canonical(enabled)) && m.isTouchExplorationEnabled() && l.size()==1 &&
            Readers.canonical(l.get(0).getId()).equals(id) && (l.get(0).flags&AccessibilityServiceInfo.FLAG_REQUEST_TOUCH_EXPLORATION_MODE)!=0;
    }
    Button find(View v,String name){
        if(v instanceof Button && name.equals(((Button)v).getText().toString()))return (Button)v;
        if(v instanceof ViewGroup){
            ViewGroup g=(ViewGroup)v;
            for(int i=0;i<g.getChildCount();i++){
                Button b=find(g.getChildAt(i),name);
                if(b!=null)return b;
            }
        }
        return null;
    }
    void click(String name,boolean required){
        boolean[] clicked={false};
        runOnMainSync(()->{
            if(page.isFinishing() || !page.hasWindowFocus())return;
            Button b=find(page.getWindow().getDecorView(),name);
            if(b!=null && b.isShown())clicked[0]=b.performClick();
        });
        if(required && !clicked[0])throw new IllegalStateException("Missing button "+name);
    }
    void step(String from,String to,int n){
        if(!stable(from))throw new IllegalStateException("Unexpected source");
        page=startActivitySync(new Intent().setClassName(pkg,pkg+".MainActivity").addFlags(Intent.FLAG_ACTIVITY_NEW_TASK));
        SystemClock.sleep(1350);
        if(!stable(from))throw new IllegalStateException("Source changed");
        String label=catalog.label(to);
        long start=SystemClock.elapsedRealtime();
        click(label,true);
        int count=0,overlap=0;
        while(SystemClock.elapsedRealtime()-start<16000){
            if(c.getSystemService(AccessibilityManager.class).getEnabledAccessibilityServiceList(-1).size()>1)overlap++;
            count=stable(to)?count+1:0;
            if(count>=6 && page.isFinishing()){
                result.putString("pair"+n,catalog.label(from)+" to "+label+
                    " stableMs="+(SystemClock.elapsedRealtime()-start)+" overlapSamples="+overlap);
                SystemClock.sleep(1800);
                if(!stable(to))throw new IllegalStateException("Lost connection");
                return;
            }
            SystemClock.sleep(100);
        }
        throw new IllegalStateException("Did not settle on "+label);
    }
    @Override public void onCreate(Bundle b){start();}
    @Override public void onStart(){
        c=getTargetContext();
        catalog=new ServiceCatalog(c);
        String original=null;
        for(String id:services)if(stable(id))original=id;
        if(original==null){
            result.putString("failure","One known active screen reader required");
            finish(Activity.RESULT_CANCELED,result);
            return;
        }
        List<String> others=new ArrayList<>(services);
        others.remove(original);
        String b=others.get(0),s=others.get(1);
        String[] route={original,b,s,original,s,b,original};
        try{
            for(int i=1;i<route.length;i++)step(route[i-1],route[i],i);
        }catch(Throwable e){
            result.putString("failure",e.toString());
            try{
                if(stable(b)||stable(s)){
                    if(page!=null)runOnMainSync(()->page.finish());
                    SystemClock.sleep(700);
                    step(Readers.canonical(current()),original,7);
                }
            }catch(Throwable t){result.putString("return",t.toString());}
        }
        boolean restored=stable(original);
        result.putBoolean("restored",restored);
        finish(restored && !result.containsKey("failure") ? Activity.RESULT_OK : Activity.RESULT_CANCELED,result);
    }
}
