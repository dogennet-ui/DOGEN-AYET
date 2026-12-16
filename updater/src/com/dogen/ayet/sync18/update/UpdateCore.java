package com.dogen.ayet.sync18.update;

import android.app.*;
import android.app.job.*;
import android.content.*;
import android.content.pm.*;
import android.os.*;
import android.util.Base64;
import org.json.JSONObject;
import java.io.*;
import java.net.*;
import java.nio.charset.StandardCharsets;
import java.security.*;
import java.security.cert.CertificateFactory;
import java.util.*;
import java.util.concurrent.*;

final class UpdateCore {
    static final String PACKAGE="com.dogen.ayet.sync18", CHANNEL="dogen_updates_v1", ASSET="DOGEN_AYET.apk";
    static final int JOB=20711, NOTICE=20712, MAX_META=128*1024;
    static final long MAX_APK=150L*1024*1024;
    static final ExecutorService IO=Executors.newSingleThreadExecutor();
    static final Handler MAIN=new Handler(Looper.getMainLooper());
    static final String REPO_PATTERN="[A-Za-z0-9][A-Za-z0-9-]{0,38}/[A-Za-z0-9_.-]{1,100}";
    static final String TAG_PATTERN="v[0-9]+(?:\\.[0-9]+){0,3}";
    interface Progress { void set(int percent); }
    static final class Release {
        String repo,tag,name,notes,sha; long code,min,size;
        boolean required(Context c) throws Exception {return version(c)<min;}
        String url(){return "https://github.com/"+repo+"/releases/download/"+tag+"/"+ASSET;}
    }
    static SharedPreferences prefs(Context c){return c.getSharedPreferences("dogen_update_v1",Context.MODE_PRIVATE);}
    static String defaultRepo(Context c){try(InputStream i=c.getAssets().open("update-repo.txt")){String r=new String(read(i,1024),StandardCharsets.UTF_8).trim();return validRepo(r)?r:"";}catch(Exception e){return "";}}
    static String repo(Context c){return prefs(c).getString("repo",defaultRepo(c));}
    static boolean validRepo(String r){return r!=null&&r.matches(REPO_PATTERN)&&!r.endsWith("/.")&&!r.endsWith("/..");}
    static void setRepo(Context c,String r){if(!validRepo(r))throw new IllegalArgumentException("GitHub kullanıcı/depo biçimini kullanın.");prefs(c).edit().putString("repo",r).remove("later").remove("notified").apply();}
    static long version(Context c)throws Exception{return code(c.getPackageManager().getPackageInfo(c.getPackageName(),0));}
    static String versionName(Context c){try{return c.getPackageManager().getPackageInfo(c.getPackageName(),0).versionName;}catch(Exception e){return "—";}}
    static long code(PackageInfo p){return Build.VERSION.SDK_INT>=28?p.getLongVersionCode():p.versionCode;}
    static int flags(){return Build.VERSION.SDK_INT>=28?PackageManager.GET_SIGNING_CERTIFICATES:PackageManager.GET_SIGNATURES;}
    static byte[] signer(PackageInfo p)throws Exception{
        android.content.pm.Signature[] signatures=Build.VERSION.SDK_INT>=28?(p.signingInfo==null?null:p.signingInfo.getApkContentsSigners()):p.signatures;
        if(signatures==null||signatures.length!=1)throw new SecurityException("Tek imzalayan sertifika gerekli.");return signatures[0].toByteArray();
    }
    static byte[] currentSigner(Context c)throws Exception{return signer(c.getPackageManager().getPackageInfo(c.getPackageName(),flags()));}
    static String hex(byte[] a){StringBuilder b=new StringBuilder();for(byte x:a)b.append(String.format(Locale.ROOT,"%02x",x&255));return b.toString();}
    static byte[] read(InputStream i,int max)throws IOException{ByteArrayOutputStream b=new ByteArrayOutputStream();byte[] a=new byte[8192];int n;while((n=i.read(a))!=-1){if(b.size()+n>max)throw new IOException("Dosya sınırı aşıldı.");b.write(a,0,n);}return b.toByteArray();}
    static boolean trusted(URL u){String h=u.getHost().toLowerCase(Locale.ROOT);return "https".equals(u.getProtocol())&&u.getUserInfo()==null&&(u.getPort()==-1||u.getPort()==443)&&(h.equals("github.com")||h.equals("release-assets.githubusercontent.com")||h.equals("objects.githubusercontent.com")||h.equals("github-releases.githubusercontent.com"));}
    static HttpURLConnection connect(String url)throws Exception{
        URL u=new URL(url);
        for(int j=0;j<6;j++){
            if(!trusted(u))throw new SecurityException("Güvenilmeyen indirme adresi.");
            HttpURLConnection c=(HttpURLConnection)u.openConnection();c.setInstanceFollowRedirects(false);c.setConnectTimeout(12000);c.setReadTimeout(20000);c.setRequestProperty("User-Agent","DOGEN-AYET-Updater/1");c.setRequestProperty("Accept-Encoding","identity");
            int status=c.getResponseCode();if(status==200)return c;String loc=c.getHeaderField("Location");c.disconnect();
            if(status>=300&&status<400&&loc!=null){u=new URL(u,loc);continue;}throw new IOException("GitHub yanıtı: "+status);
        }throw new IOException("Çok fazla yönlendirme.");
    }
    static Release check(Context c)throws Exception{
        String r=repo(c);if(!validRepo(r))throw new IOException("Önce GitHub yayın deposu tanımlanmalı.");
        HttpURLConnection con=connect("https://github.com/"+r+"/releases/latest/download/update.json");
        byte[] raw;try(InputStream i=con.getInputStream()){raw=read(i,MAX_META);}finally{con.disconnect();}
        Release x=parse(c,r,raw);return x.code>version(c)?x:null;
    }
    static Release parse(Context c,String repo,byte[] raw)throws Exception{
        JSONObject outer=new JSONObject(new String(raw,StandardCharsets.UTF_8));byte[] data=Base64.decode(outer.getString("payload"),Base64.DEFAULT),sig=Base64.decode(outer.getString("signature"),Base64.DEFAULT);
        java.security.cert.Certificate cert=CertificateFactory.getInstance("X.509").generateCertificate(new ByteArrayInputStream(currentSigner(c)));
        java.security.Signature v=java.security.Signature.getInstance("SHA256withRSA");v.initVerify(cert.getPublicKey());v.update(data);if(!v.verify(sig))throw new SecurityException("Yayın bilgisi imzası geçersiz.");
        JSONObject j=new JSONObject(new String(data,StandardCharsets.UTF_8));Release x=new Release();x.repo=j.getString("repository");x.tag=j.getString("tag");x.name=j.getString("versionName");x.notes=j.getString("notesTr");x.sha=j.getString("sha256");x.code=j.getLong("versionCode");x.min=j.getLong("minSupportedVersionCode");x.size=j.getLong("size");
        if(j.getInt("schema")!=1||!PACKAGE.equals(c.getPackageName())||!PACKAGE.equals(j.getString("packageName"))||!repo.equals(x.repo)||!validRepo(x.repo)||!x.tag.matches(TAG_PATTERN)||!ASSET.equals(j.getString("asset"))||!x.sha.matches("[0-9a-f]{64}")||x.code<1||x.code>2100000000L||x.min<1||x.min>x.code||x.size<1||x.size>MAX_APK||x.notes.length()>12000||x.name.length()>100)throw new SecurityException("Yayın bilgisi geçersiz.");
        return x;
    }
    static File apk(Context c){return new File(c.getNoBackupFilesDir(),"dogen-update.apk");}
    static File download(Context c,Release x,Progress progress)throws Exception{
        if(!x.repo.equals(repo(c))||x.code<=version(c))throw new SecurityException("Sürüm veya depo değişti.");
        File dest=apk(c),tmp=new File(c.getNoBackupFilesDir(),"dogen-update-part.apk");tmp.delete();dest.delete();
        HttpURLConnection con=connect(x.url());
        try{
            long length=con.getContentLengthLong();if(length>=0&&length!=x.size)throw new SecurityException("Dosya boyutu eşleşmiyor.");
            MessageDigest hash=MessageDigest.getInstance("SHA-256");long total=0;int last=-1;
            try(InputStream in=con.getInputStream();FileOutputStream out=new FileOutputStream(tmp)){
                byte[] a=new byte[65536];int n;while((n=in.read(a))!=-1){total+=n;if(total>x.size)throw new SecurityException("Dosya sınırı aşıldı.");hash.update(a,0,n);out.write(a,0,n);int pc=(int)(total*100/x.size);if(pc!=last){last=pc;progress.set(pc);}}out.getFD().sync();
            }
            if(total!=x.size||!x.sha.equals(hex(hash.digest())))throw new SecurityException("SHA-256 doğrulaması başarısız.");
            verifyArchive(c,tmp,x);if(!tmp.renameTo(dest))throw new IOException("Dosya kaydedilemedi.");return dest;
        }finally{con.disconnect();tmp.delete();}
    }
    static void verifyArchive(Context c,File f,Release x)throws Exception{
        PackageInfo p=c.getPackageManager().getPackageArchiveInfo(f.getAbsolutePath(),flags());
        if(p==null||!PACKAGE.equals(p.packageName)||code(p)!=x.code||x.code<=version(c)||!MessageDigest.isEqual(signer(p),currentSigner(c)))throw new SecurityException("APK paket adı, sürümü veya imzası uyuşmuyor.");
    }
    static void verifyReady(Context c,Release x)throws Exception{
        File f=apk(c);if(f.length()!=x.size)throw new SecurityException("İndirme eksik.");MessageDigest m=MessageDigest.getInstance("SHA-256");try(InputStream i=new FileInputStream(f)){byte[] b=new byte[65536];int n;while((n=i.read(b))!=-1)m.update(b,0,n);}if(!x.sha.equals(hex(m.digest())))throw new SecurityException("APK bütünlüğü bozuldu.");verifyArchive(c,f,x);
    }
    static void schedule(Context c){try{JobScheduler j=(JobScheduler)c.getSystemService(Context.JOB_SCHEDULER_SERVICE);if(j.getPendingJob(JOB)==null){JobInfo info=new JobInfo.Builder(JOB,new ComponentName(c,CheckJob.class)).setRequiredNetworkType(JobInfo.NETWORK_TYPE_ANY).setPeriodic(6*60*60*1000L,60*60*1000L).setPersisted(true).build();j.schedule(info);}}catch(Exception ignored){}}
    static void notifyRelease(Context c,Release r)throws Exception{
        NotificationManager n=(NotificationManager)c.getSystemService(Context.NOTIFICATION_SERVICE);if(Build.VERSION.SDK_INT>=33&&c.checkSelfPermission(android.Manifest.permission.POST_NOTIFICATIONS)!=PackageManager.PERMISSION_GRANTED)return;
        if(!n.areNotificationsEnabled()||prefs(c).getLong("notified",0)==r.code)return;
        if(Build.VERSION.SDK_INT>=26){n.createNotificationChannel(new NotificationChannel(CHANNEL,"Uygulama güncellemeleri",NotificationManager.IMPORTANCE_DEFAULT));if(n.getNotificationChannel(CHANNEL).getImportance()==NotificationManager.IMPORTANCE_NONE)return;}
        PendingIntent pi=PendingIntent.getActivity(c,NOTICE,new Intent(c,UpdateActivity.class),PendingIntent.FLAG_UPDATE_CURRENT|PendingIntent.FLAG_IMMUTABLE);
        Notification.Builder b=Build.VERSION.SDK_INT>=26?new Notification.Builder(c,CHANNEL):new Notification.Builder(c);
        b.setSmallIcon(android.R.drawable.stat_sys_download_done).setContentTitle("DOGEN AYET güncellemesi").setContentText("Yeni sürüm: "+r.name).setContentIntent(pi).setAutoCancel(true);n.notify(NOTICE,b.build());prefs(c).edit().putLong("notified",r.code).apply();
    }
}
