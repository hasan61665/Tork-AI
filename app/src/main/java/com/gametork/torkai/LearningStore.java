package com.gametork.torkai;
import android.content.*;
import android.database.Cursor;
import android.database.sqlite.*;
import org.json.*;
import java.util.*;

final class LearningStore extends SQLiteOpenHelper {
    LearningStore(Context c){super(c.getApplicationContext(),"learning.db",null,2);}
    @Override public void onCreate(SQLiteDatabase d){
        d.execSQL("CREATE TABLE sources(id INTEGER PRIMARY KEY, topic TEXT NOT NULL, title TEXT NOT NULL, body TEXT NOT NULL, url TEXT NOT NULL, stamp INTEGER NOT NULL, UNIQUE(topic,url))");
        d.execSQL("CREATE TABLE jobs(id INTEGER PRIMARY KEY, topic TEXT NOT NULL, state TEXT NOT NULL DEFAULT 'pending', tries INTEGER NOT NULL DEFAULT 0, detail TEXT DEFAULT '', stamp INTEGER NOT NULL)");
        d.execSQL("CREATE TABLE dialogue(question TEXT PRIMARY KEY, answer TEXT NOT NULL, stamp INTEGER NOT NULL)");
        createReview(d);
        d.execSQL("CREATE TABLE practice(topic TEXT PRIMARY KEY, code TEXT NOT NULL, result TEXT NOT NULL, stamp INTEGER NOT NULL)");
    }
    private void createReview(SQLiteDatabase d){d.execSQL("CREATE TABLE IF NOT EXISTS review(topic TEXT PRIMARY KEY, reason TEXT NOT NULL, stamp INTEGER NOT NULL)");d.execSQL("CREATE TABLE IF NOT EXISTS video_topics(topic TEXT PRIMARY KEY, stamp INTEGER NOT NULL)");}
    @Override public void onUpgrade(SQLiteDatabase d,int old,int next){if(old<2)createReview(d);}
    void review(String topic,String reason){ContentValues v=new ContentValues();v.put("topic",topic);v.put("reason",reason);v.put("stamp",System.currentTimeMillis());getWritableDatabase().insertWithOnConflict("review",null,v,SQLiteDatabase.CONFLICT_REPLACE);}
    void videoTopic(String topic){ContentValues v=new ContentValues();v.put("topic",topic);v.put("stamp",System.currentTimeMillis());getWritableDatabase().insertWithOnConflict("video_topics",null,v,SQLiteDatabase.CONFLICT_REPLACE);}
    List<String> reviewTopics(){return topics("review");}
    List<String> videoTopics(){return topics("video_topics");}
    private List<String> topics(String table){ArrayList<String> out=new ArrayList<>();try(Cursor c=getReadableDatabase().rawQuery("SELECT topic FROM "+table+" ORDER BY stamp DESC LIMIT 100",null)){while(c.moveToNext())out.add(c.getString(0));}return out;}
    String reason(String topic){try(Cursor c=getReadableDatabase().rawQuery("SELECT reason FROM review WHERE topic=?",new String[]{topic})){return c.moveToFirst()?c.getString(0):"";}}
    void clearReview(String topic){getWritableDatabase().delete("review","topic=?",new String[]{topic});}
    void enqueue(String topic){ContentValues v=new ContentValues();v.put("topic",topic);v.put("stamp",System.currentTimeMillis());getWritableDatabase().insertOrThrow("jobs",null,v);}
    long pending(){try(Cursor c=getReadableDatabase().rawQuery("SELECT id FROM jobs WHERE state='pending' ORDER BY id LIMIT 1",null)){return c.moveToFirst()?c.getLong(0):-1;}}
    String topic(long id){try(Cursor c=getReadableDatabase().rawQuery("SELECT topic FROM jobs WHERE id=?",new String[]{""+id})){return c.moveToFirst()?c.getString(0):"";}}
    void finish(long id,boolean success,String detail){if(id<0)return;getWritableDatabase().execSQL("UPDATE jobs SET tries=tries+1,state=CASE WHEN ?=1 THEN 'done' WHEN tries>=2 THEN 'failed' ELSE 'pending' END,detail=?,stamp=? WHERE id=?",new Object[]{success?1:0,detail,System.currentTimeMillis(),id});}
    void save(String topic,JSONObject f){ContentValues v=new ContentValues();v.put("topic",topic);v.put("title",f.optString("title"));v.put("body",f.optString("text"));v.put("url",f.optString("url"));v.put("stamp",System.currentTimeMillis());getWritableDatabase().insertWithOnConflict("sources",null,v,SQLiteDatabase.CONFLICT_REPLACE);}
    void seedDialogue(){SQLiteDatabase d=getWritableDatabase();d.beginTransaction();try{for(String[] pair:Curriculum.PAIRS){ContentValues v=new ContentValues();v.put("question",normalize(pair[0]));v.put("answer",pair[1]);v.put("stamp",0);d.insertWithOnConflict("dialogue",null,v,SQLiteDatabase.CONFLICT_IGNORE);}d.setTransactionSuccessful();}finally{d.endTransaction();}}
    void teach(String q,String a){ContentValues v=new ContentValues();v.put("question",normalize(q));v.put("answer",a);v.put("stamp",System.currentTimeMillis());getWritableDatabase().insertWithOnConflict("dialogue",null,v,SQLiteDatabase.CONFLICT_REPLACE);}
    static String normalize(String q){return q.toLowerCase(new Locale("tr","TR")).trim().replaceAll("[\\p{Punct}]+$","");}
    String taught(String q){try(Cursor c=getReadableDatabase().rawQuery("SELECT answer FROM dialogue WHERE question=?",new String[]{normalize(q)})){return c.moveToFirst()?c.getString(0):null;}}
    String similarDialogue(String q){String normalized=normalize(q);Set<String> input=new HashSet<>(Arrays.asList(normalized.split("\\s+")));if(input.size()<2)return null;String best=null;double score=0;try(Cursor c=getReadableDatabase().rawQuery("SELECT question,answer FROM dialogue LIMIT 500",null)){while(c.moveToNext()){Set<String> a=new HashSet<>(Arrays.asList(c.getString(0).split("\\s+")));int n=0;for(String w:a)if(input.contains(w))n++;double v=2.0*n/(a.size()+input.size());if(n>=2&&v>score){score=v;best=c.getString(1);}}}return score>=0.8?best:null;}
    void practice(String topic,String code,String result){ContentValues v=new ContentValues();v.put("topic",topic);v.put("code",code);v.put("result",result);v.put("stamp",System.currentTimeMillis());getWritableDatabase().insertWithOnConflict("practice",null,v,SQLiteDatabase.CONFLICT_REPLACE);}
    List<JSONObject> sources(int limit){ArrayList<JSONObject> result=new ArrayList<>();try(Cursor c=getReadableDatabase().rawQuery("SELECT topic,title,body,url,stamp FROM sources ORDER BY stamp DESC LIMIT ?",new String[]{""+limit})){while(c.moveToNext())try{result.add(new JSONObject().put("topic",c.getString(0)).put("title",c.getString(1)).put("text",c.getString(2)).put("url",c.getString(3)).put("retrieved",c.getLong(4)));}catch(JSONException ignored){}}return result;}
    int count(String table){if(!Arrays.asList("sources","jobs","dialogue","practice","review","video_topics").contains(table))throw new IllegalArgumentException();try(Cursor c=getReadableDatabase().rawQuery("SELECT count(*) FROM "+table,null)){c.moveToFirst();return c.getInt(0);}}
    String history(){StringBuilder b=new StringBuilder();try(Cursor c=getReadableDatabase().rawQuery("SELECT topic,state,detail FROM jobs ORDER BY id DESC LIMIT 30",null)){while(c.moveToNext())b.append(c.getString(0)).append(" • ").append(c.getString(1)).append("\n").append(c.getString(2)).append("\n\n");}return b.toString();}
    String exercises(){StringBuilder b=new StringBuilder();try(Cursor c=getReadableDatabase().rawQuery("SELECT topic,code,result FROM practice ORDER BY stamp DESC LIMIT 10",null)){while(c.moveToNext())b.append(c.getString(0)).append("\n").append(c.getString(2)).append("\n").append(c.getString(1)).append("\n\n");}return b.toString();}
    String learnedDialogue(String q){String n=normalize(q);if(n.length()<5)return null;for(JSONObject source:sources(100)){if(!source.optString("url").equals(DialogueResearch.SOURCE))continue;String[] lines=source.optString("text").split("\\n");for(int i=0;i+1<lines.length;i++){if(!lines[i].startsWith("soru: ")||!lines[i+1].startsWith("cevap: "))continue;String question=normalize(lines[i].substring(6));if(!question.equals(n))continue;String answer=lines[i+1].substring(7).trim();if(answer.length()>2&&answer.length()<500)return answer+"\n\n(Öğrenilen sohbet örneği; doğrulanmamış.)";}}return null;}
    String corpus(){StringBuilder b=new StringBuilder(Curriculum.examples());try(Cursor c=getReadableDatabase().rawQuery("SELECT question,answer FROM dialogue WHERE stamp>0 ORDER BY stamp DESC LIMIT 100",null)){while(c.moveToNext()&&b.length()<6000)b.append("soru: ").append(c.getString(0)).append("\ncevap: ").append(c.getString(1)).append('\n');}for(JSONObject f:sources(100)){if(b.length()>60000)break;if(!f.optString("url").matches("https://(tr|en)\\.wikipedia\\.org/.*")&&!f.optString("url").equals(DialogueResearch.SOURCE))continue;b.append(f.optString("text")).append('\n');}return b.toString();}
}
