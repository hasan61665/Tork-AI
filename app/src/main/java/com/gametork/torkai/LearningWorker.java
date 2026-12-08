package com.gametork.torkai;
import android.content.*;
import androidx.annotation.NonNull;
import androidx.work.*;
import java.util.concurrent.TimeUnit;
import org.json.JSONObject;

public final class LearningWorker extends Worker {
    static final String PREF="learning_settings", PERIODIC="tork_auto_v6", MANUAL="tork_manual", RESUME="tork_resume";
    private static final Object LOCK=new Object();
    public LearningWorker(@NonNull Context c,@NonNull WorkerParameters p){super(c,p);}
    static SharedPreferences prefs(Context c){return c.getSharedPreferences(PREF,Context.MODE_PRIVATE);}
    static void schedule(Context c){if(!prefs(c).getBoolean("auto",true))return;WorkManager wm=WorkManager.getInstance(c);wm.cancelUniqueWork("tork_auto");wm.cancelUniqueWork("tork_auto_v4");Constraints con=new Constraints.Builder().setRequiredNetworkType(prefs(c).getBoolean("mobile",true)?NetworkType.CONNECTED:NetworkType.UNMETERED).setRequiresBatteryNotLow(true).build();wm.enqueueUniquePeriodicWork(PERIODIC,ExistingPeriodicWorkPolicy.UPDATE,new PeriodicWorkRequest.Builder(LearningWorker.class,15,TimeUnit.MINUTES).setConstraints(con).build());}
    static void kick(Context c){Constraints con=new Constraints.Builder().setRequiredNetworkType(NetworkType.CONNECTED).setRequiresBatteryNotLow(true).build();WorkManager.getInstance(c).enqueueUniqueWork(MANUAL,ExistingWorkPolicy.APPEND_OR_REPLACE,new OneTimeWorkRequest.Builder(LearningWorker.class).setConstraints(con).setInputData(new Data.Builder().putBoolean("manual",true).build()).build());}
    static String status(Context c,boolean enabled){SharedPreferences p=prefs(c);if(!enabled)return "Otomatik öğrenme kapalı";android.net.ConnectivityManager cm=(android.net.ConnectivityManager)c.getSystemService(Context.CONNECTIVITY_SERVICE);if(cm==null||cm.getActiveNetwork()==null)return "İnternet bekleniyor";if(!p.getBoolean("mobile",true)&&cm.isActiveNetworkMetered())return "Wi-Fi bekleniyor";long now=System.currentTimeMillis();if(now-p.getLong("active_at",0)<90000L)return p.getString("active_detail","Öğreniyor");String last=p.getString("last","");return last.isEmpty()?"Öğrenme sırası bekleniyor":"Bekliyor · "+last;}
    static void resume(Context c){if(!prefs(c).getBoolean("auto",true))return;Constraints con=new Constraints.Builder().setRequiredNetworkType(prefs(c).getBoolean("mobile",true)?NetworkType.CONNECTED:NetworkType.UNMETERED).setRequiresBatteryNotLow(true).build();WorkManager.getInstance(c).enqueueUniqueWork(RESUME,ExistingWorkPolicy.KEEP,new OneTimeWorkRequest.Builder(LearningWorker.class).setConstraints(con).setInputData(new Data.Builder().putBoolean("resume",true).build()).build());}
    private void display(Context c,String detail){prefs(c).edit().putLong("active_at",System.currentTimeMillis()).putString("active_detail",detail).apply();try{setForegroundAsync(LearningNotification.info(c,detail,1+(getId().hashCode()&0x3fffffff))).get(10,TimeUnit.SECONDS);}catch(Exception e){prefs(c).edit().putString("notification_error",e.getClass().getSimpleName()+": "+e.getMessage()).apply();}}
    static void toggle(Context c,boolean on){prefs(c).edit().putBoolean("auto",on).apply();if(on){schedule(c);resume(c);}else {WorkManager.getInstance(c).cancelUniqueWork(PERIODIC);WorkManager.getInstance(c).cancelUniqueWork(RESUME);}}
    @NonNull @Override public Result doWork(){synchronized(LOCK){Context c=getApplicationContext();SharedPreferences p=prefs(c);boolean manual=getInputData().getBoolean("manual",false);if(isStopped()||(!manual&&!p.getBoolean("auto",true)))return Result.success();if(p.getLong("chat_busy_until",0)>System.currentTimeMillis()||ModelCenter.lowMemory(c))return Result.retry();try(LearningStore db=new LearningStore(c)){
        db.seedDialogue();
        if(!manual&&db.pending()<0&&System.currentTimeMillis()-p.getLong("last_completed_v7",0)<900000L)return Result.success();
        long id=db.pending();if(id>=0){display(c,"Araştırılıyor: "+db.topic(id));learn(db,db.topic(id),id,"tr");}
        if(!manual&&!isStopped()&&p.getBoolean("auto",true)){
            int i=p.getInt("curriculum_v6",0);String topic=Curriculum.topic(i);display(c,"Araştırılıyor: "+topic);boolean ok; if(i<Curriculum.DIALOGUE_TOPICS && !p.getBoolean("dialogue_import_v6",false)){display(c,"Türkçe sohbet örnekleri öğreniliyor");try{int n=DialogueResearch.fetch(db);p.edit().putBoolean("dialogue_import_v6",n>0).putInt("dialogue_samples",n).apply();ok=n>0;}catch(Exception e){p.edit().putString("dialogue_error",String.valueOf(e.getMessage())).apply();ok=learn(db,topic,-1,Curriculum.language(i));}}else ok=learn(db,topic,-1,Curriculum.language(i));
            if(isStopped())return Result.retry();
            p.edit().putString("last",topic+(ok?" • kaynak kaydedildi":" • kaynak alınamadı")).apply();
            if(!isStopped()&&(i<Curriculum.DIALOGUE_TOPICS||(i+1)%4==0)){display(c,"Dikkat tabanlı dil modeli eğitiliyor");p.edit().putString("training",TransformerTraining.train(c,db.corpus(),this::isStopped)).apply();}
            if(isStopped())return Result.retry();
            p.edit().putInt("curriculum_v6",i==Integer.MAX_VALUE?0:i+1).putLong("last_completed_v7",System.currentTimeMillis()).commit();
        }
        if(manual&&!isStopped()){display(c,"Yeni bilgilerle dil modeli eğitiliyor");p.edit().putString("training",TransformerTraining.train(c,db.corpus(),this::isStopped)).apply();}if(manual&&db.pending()>=0&&!isStopped())return Result.retry();return Result.success();
    }catch(Exception e){p.edit().putString("last","Görev hatası: "+e.getClass().getSimpleName()+" "+String.valueOf(e.getMessage())).apply();return Result.retry();}finally{p.edit().remove("active_at").remove("active_detail").apply(); /* WorkManager removes its foreground notification when work ends. */ }}}
    private boolean learn(LearningStore db,String topic,long id,String lang){
        if(isStopped())return false;if(ChatRouter.normal(topic).contains("doğal sohbet")){try{int n=DialogueResearch.fetch(db);if(n>0){db.finish(id,true,n+" açık lisanslı sohbet örneği");return true;}}catch(Exception ignored){}}db.videoTopic(topic);int count=0;StringBuilder notes=new StringBuilder();
        try{JSONObject f=Research.official(topic);if(f!=null&&!isStopped()){db.save(topic,f);count++;notes.append("Teknik belge: ").append(f.optString("title")).append(". ");}}catch(Exception e){notes.append("Teknik belge alınamadı. ");}
        if(!isStopped())try{JSONObject f=Research.fetch(topic,lang);db.save(topic,f);count++;notes.append("Ansiklopedi: ").append(f.optString("title")).append(". ");}catch(Exception e){if(!isStopped())try{JSONObject f=Research.fetch(topic,lang.equals("tr")?"en":"tr");db.save(topic,f);count++;notes.append("Alternatif dil kaynağı: ").append(f.optString("title")).append(". ");}catch(Exception ignored){notes.append("Ansiklopedi kaynağı alınamadı. ");}}
        if(isStopped())return false;
        String[] exercise=HtmlPractice.run(topic);if(exercise!=null)db.practice(topic,exercise[0],exercise[1]);
        if(count<2){db.review(topic,count==0?"Kaynak bulunamadı":"Yalnızca bir kaynak bulundu; bağımsız doğrulama gerekli");notes.append("Danışma kuyruğuna eklendi. ");}else{db.review(topic,"Birden fazla kaynak var; iddiaların doğruluğu henüz karşılaştırılmadı");}
        notes.append("Kaynak sayısı: ").append(count).append(". İçerikler bağımsız olarak doğrulanmadı.");db.finish(id,count>0,notes.toString());return count>0;
    }
}
