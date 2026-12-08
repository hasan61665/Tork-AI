package com.gametork.torkai;
import android.content.Context;
import java.util.*;
final class NeuralChat {
 static String reply(Context c,String prompt,String corpus,String context,boolean experimental){
  try{AttentionModel model=TransformerTraining.load(c);List<String[]> candidates=DialoguePairs.candidates(prompt,DialoguePairs.parse(corpus));String best=null;double score=Double.POSITIVE_INFINITY;for(String[] p:candidates){double loss=model.completionLoss("soru: "+prompt+"\ncevap: ",p[1]);if(loss<score){score=loss;best=p[1];}}if(best!=null)return best+"\n\n(Öğrenilen sohbet örneği; model tarafından seçildi.)";
  if(experimental){String generated=model.generate(context+"\ncevap: ",160,System.nanoTime());if(generated.trim().length()>=4)return "Deneysel model yanıtı (doğrulanmamış):\n"+generated;}
  }catch(Exception ignored){}return null;
 }
}
