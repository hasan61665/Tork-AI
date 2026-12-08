package com.gametork.torkai;
import org.json.JSONObject;
import java.util.*;
final class SharedMemory {
 static String context(LearningStore db,String question,int budget){
  List<JSONObject> candidates=new ArrayList<>();for(JSONObject row:db.sources(500)){if(row.optString("url").equals(DialogueResearch.SOURCE))continue;if(ChatRouter.score(question,row.optString("title"),row.optString("text"))>=5)candidates.add(row);}
  candidates.sort((a,b)->Integer.compare(ChatRouter.score(question,b.optString("title"),b.optString("text")),ChatRouter.score(question,a.optString("title"),a.optString("text"))));
  StringBuilder out=new StringBuilder();for(JSONObject row:candidates){String text=row.optString("text"),url=row.optString("url");String part="\nKaynak (doğrulanmamış veri): "+row.optString("title")+"\n"+text.substring(0,Math.min(400,text.length()))+"\n"+url+"\n";if(out.length()+part.length()>budget)break;out.append(part);}
  return out.toString();
 }
}
