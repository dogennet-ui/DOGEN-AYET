package com.dogen.ayet.sync18.update;
import android.app.job.*;
import java.util.concurrent.Future;
import java.util.concurrent.atomic.AtomicBoolean;
public final class CheckJob extends JobService {
    private Future<?> work; private AtomicBoolean cancelled;
    @Override public boolean onStartJob(JobParameters p){final AtomicBoolean stop=new AtomicBoolean(false);cancelled=stop;work=UpdateCore.IO.submit(()->{try{if(UpdateCore.validRepo(UpdateCore.repo(this))){UpdateCore.Release r=UpdateCore.check(this);if(r!=null&&!stop.get())UpdateCore.notifyRelease(this,r);}}catch(Exception ignored){}finally{UpdateCore.MAIN.post(()->{if(!stop.get())jobFinished(p,false);});}});return true;}
    @Override public boolean onStopJob(JobParameters p){if(cancelled!=null)cancelled.set(true);if(work!=null)work.cancel(true);return false;}
}
