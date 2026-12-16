package com.dogen.ayet.sync18.update;
import android.app.*;
import android.content.Intent;
import android.os.Bundle;
import android.view.*;
import android.webkit.*;
import java.lang.ref.WeakReference;
public final class UpdateApp extends Application implements Application.ActivityLifecycleCallbacks {
    private WeakReference<Activity> foreground=new WeakReference<>(null);
    private boolean busy; private long checked;
    private final java.util.WeakHashMap<WebView,Boolean> attached=new java.util.WeakHashMap<>();
    @Override public void onCreate(){super.onCreate();registerActivityLifecycleCallbacks(this);UpdateCore.schedule(this);}
    private boolean main(Activity a){return a.getClass().getName().equals(UpdateCore.PACKAGE+".MainActivity");}
    private WebView find(View v){if(v instanceof WebView)return (WebView)v;if(v instanceof ViewGroup){ViewGroup g=(ViewGroup)v;for(int i=0;i<g.getChildCount();i++){WebView w=find(g.getChildAt(i));if(w!=null)return w;}}return null;}
    public static final class Bridge {
        private final Activity activity;private final WebView view;
        Bridge(Activity a,WebView w){activity=a;view=w;}
        @JavascriptInterface public void open(){activity.runOnUiThread(()->{if(!activity.isFinishing()&&"file:///android_asset/index.html".equals(view.getUrl()))activity.startActivity(new Intent(activity,UpdateActivity.class));});}
    }
    private void attach(Activity a){if(!main(a)||a.isFinishing())return;try{WebView w=find(a.getWindow().getDecorView());if(w!=null&&!attached.containsKey(w)){w.addJavascriptInterface(new Bridge(a,w),"DogenUpdate");attached.put(w,true);w.loadUrl("file:///android_asset/index.html");}}catch(Exception ignored){}}
    @Override public void onActivityCreated(Activity a,Bundle state){if(main(a))UpdateCore.MAIN.post(()->attach(a));}
    @Override public void onActivityResumed(Activity a){if(!main(a))return;attach(a);foreground=new WeakReference<>(a);if(busy||System.currentTimeMillis()-checked<60000||!UpdateCore.validRepo(UpdateCore.repo(this)))return;busy=true;checked=System.currentTimeMillis();UpdateCore.IO.execute(()->{UpdateCore.Release r=null;try{r=UpdateCore.check(this);if(r!=null)UpdateCore.notifyRelease(this,r);}catch(Exception ignored){}final UpdateCore.Release release=r;UpdateCore.MAIN.post(()->{busy=false;Activity f=foreground.get();try{if(release!=null&&f!=null&&!f.isFinishing()&&(release.required(this)||UpdateCore.prefs(this).getLong("later",0)!=release.code)){UpdateCore.prefs(this).edit().putLong("later",release.code).apply();f.startActivity(new Intent(f,UpdateActivity.class));}}catch(Exception ignored){}});});}
    @Override public void onActivityPaused(Activity a){if(foreground.get()==a)foreground.clear();}
    @Override public void onActivityStarted(Activity a){} @Override public void onActivityStopped(Activity a){} @Override public void onActivitySaveInstanceState(Activity a,Bundle b){} @Override public void onActivityDestroyed(Activity a){}
}
