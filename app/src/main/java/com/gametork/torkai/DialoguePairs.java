package com.gametork.torkai;
import java.util.*;
final class DialoguePairs {
 static List<String[]> parse(String text){ArrayList<String[]> a=new ArrayList<>();HashSet<String> seen=new HashSet<>();String[] lines=text.split("\\r?\\n");for(int i=0;i+1<lines.length;i++){if(!lines[i].startsWith("soru: ")||!lines[i+1].startsWith("cevap: "))continue;String q=lines[i].substring(6).trim(),v=lines[i+1].substring(7).trim();if(q.length()<2||v.length()<3||q.length()>500||v.length()>1400||!seen.add(ChatRouter.normal(q)))continue;a.add(new String[]{q,v});}return a;}
 static List<String[]> candidates(String q,List<String[]> pairs){ArrayList<String[]> list=new ArrayList<>();Set<String> input=ChatRouter.terms(q);String n=ChatRouter.normal(q);if(n.length()<2)return list;for(String[] p:pairs){String text=ChatRouter.normal(p[0]);Set<String> words=ChatRouter.terms(text);int hits=0;for(String w:input)if(words.contains(w))hits++;double sim=2.0*hits/Math.max(1,input.size()+words.size());if(n.equals(text)||(input.size()>=2&&hits>=2&&sim>=.85)){if(p[1].length()<=400)list.add(p);if(list.size()>=8)break;}}return list;}
 static double average(AttentionModel model,List<String[]> pairs){double n=0;for(String[] p:pairs)n+=model.completionLoss("soru: "+p[0]+"\ncevap: ",p[1]);return pairs.isEmpty()?Double.POSITIVE_INFINITY:n/pairs.size();}
}
