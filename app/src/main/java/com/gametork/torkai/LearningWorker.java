package com.gametork.torkai;
import android.content.*;
import androidx.annotation.NonNull;
import androidx.work.*;
import java.util.concurrent.TimeUnit;
import org.json.JSONObject;

public final class LearningWorker extends Worker {
    static final String PREF="learning_settings", PERIODIC="tork_auto_v4", MANUAL="tork_manual", RESUME="tork_resume";
    private static final Object LOCK=new Object();
    public LearningWorker(@NonNull Context c,@NonNull WorkerParameters p){super(c,p);}
    static SharedPreferences prefs(Context c){return c.getSharedPreferences(PREF,Context.MODE_PRIVATE);}
    static void schedule(Context c){if(!prefs(c).getBoolean("auto",true))return;WorkManager wm=WorkManager.getInstance(c);wm.cancelUniqueWork("tork_auto");Constraints con=new Constraints.Builder().setRequiredNetworkType(prefs(c).getBoolean("mobile",false)?NetworkType.CONNECTED:NetworkType.UNMETERED).setRequiresBatteryNotLow(true).build();wm.enqueueUniquePeriodicWork(PERIODIC,ExistingPeriodicWorkPolicy.UPDATE,new PeriodicWorkRequest.Builder(LearningWorker.class,15,TimeUnit.MINUTES).setConstraints(con).build());}
    static void kick(Context c){Constraints con=new Constraints.Builder().setRequiredNetworkType(NetworkType.CONNECTED).setRequiresBatteryNotLow(true).build();WorkManager.getInstance(c).enqueueUniqueWork(MANUAL,ExistingWorkPolicy.APPEND_OR_REPLACE,new OneTimeWorkRequest.Builder(LearningWorker.class).setConstraints(con).setInputData(new Data.Builder().putBoolean("manual",true).build()).build());}
    static void resume(Context c){if(!prefs(c).getBoolean("auto",true))return;Constraints con=new Constraints.Builder().setRequiredNetworkType(prefs(c).getBoolean("mobile",false)?NetworkType.CONNECTED:NetworkType.UNMETERED).setRequiresBatteryNotLow(true).build();WorkManager.getInstance(c).enqueueUniqueWork(RESUME,ExistingWorkPolicy.KEEP,new OneTimeWorkRequest.Builder(LearningWorker.class).setConstraints(con).setInputData(new Data.Builder().putBoolean("resume",true).build()).build());}
    private void display(Context c,String detail)throws Exception{setForegroundAsync(LearningNotification.info(c,detail,1+(getId().hashCode()&0x3fffffff))).get(10,TimeUnit.SECONDS);}
    static void toggle(Context c,boolean on){prefs(c).edit().putBoolean("auto",on).apply();if(on){schedule(c);resume(c);}else {WorkManager.getInstance(c).cancelUniqueWork(PERIODIC);WorkManager.getInstance(c).cancelUniqueWork(RESUME);}}
    @NonNull @Override public Result doWork(){synchronized(LOCK){Context c=getApplicationContext();SharedPreferences p=prefs(c);boolean manual=getInputData().getBoolean("manual",false);if(isStopped()||(!manual&&!p.getBoolean("auto",true)))return Result.success();try(LearningStore db=new LearningStore(c)){
        db.seedDialogue();
        if(getInputData().getBoolean("resume",false)&&db.pending()<0&&System.currentTimeMillis()-p.getLong("last_completed",0)<900000L)return Result.success();
        long id=db.pending();if(id>=0){display(c,"Araştırılıyor: "+db.topic(id));learn(db,db.topic(id),id,"tr");}
        if(!manual&&!isStopped()&&p.getBoolean("auto",true)){
            int i=p.getInt("curriculum_v4",0);String topic=Curriculum.topic(i);display(c,"Araştırılıyor: "+topic);boolean ok=learn(db,topic,-1,Curriculum.language(i));
            if(isStopped())return Result.retry();
            p.edit().putString("last",topic+(ok?" • kaynak kaydedildi":" • kaynak alınamadı")).apply();
            if(!isStopped()&&(i<Curriculum.DIALOGUE_TOPICS||(i+1)%4==0)){display(c,"Deneysel sinir ağı eğitiliyor");p.edit().putString("training",ModelTraining.train(c,db.corpus())).apply();}
            if(isStopped())return Result.retry();
            p.edit().putInt("curriculum_v4",i==Integer.MAX_VALUE?0:i+1).putLong("last_completed",System.currentTimeMillis()).commit();
        }
        if(manual&&db.pending()>=0&&!isStopped())return Result.retry();return Result.success();
    }catch(Exception e){return Result.retry();}finally{ /* WorkManager removes its foreground notification when work ends. */ }}}
    private boolean learn(LearningStore db,String topic,long id,String lang){
        if(isStopped())return false;db.videoTopic(topic);int count=0;StringBuilder notes=new StringBuilder();
        try{JSONObject f=Research.official(topic);if(f!=null&&!isStopped()){db.save(topic,f);count++;notes.append("Teknik belge: ").append(f.optString("title")).append(". ");}}catch(Exception e){notes.append("Teknik belge alınamadı. ");}
        if(!isStopped())try{JSONObject f=Research.fetch(topic,lang);db.save(topic,f);count++;notes.append("Ansiklopedi: ").append(f.optString("title")).append(". ");}catch(Exception e){if(!isStopped())try{JSONObject f=Research.fetch(topic,lang.equals("tr")?"en":"tr");db.save(topic,f);count++;notes.append("Alternatif dil kaynağı: ").append(f.optString("title")).append(". ");}catch(Exception ignored){notes.append("Ansiklopedi kaynağı alınamadı. ");}}
        if(isStopped())return false;
        String[] exercise=HtmlPractice.run(topic);if(exercise!=null)db.practice(topic,exercise[0],exercise[1]);
        if(count<2){db.review(topic,count==0?"Kaynak bulunamadı":"Yalnızca bir kaynak bulundu; bağımsız doğrulama gerekli");notes.append("Danışma kuyruğuna eklendi. ");}else{db.review(topic,"Birden fazla kaynak var; iddiaların doğruluğu henüz karşılaştırılmadı");}
        notes.append("Kaynak sayısı: ").append(count).append(". İçerikler bağımsız olarak doğrulanmadı.");db.finish(id,count>0,notes.toString());return count>0;
    }
}
