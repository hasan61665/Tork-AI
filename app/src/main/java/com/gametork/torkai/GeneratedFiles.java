package com.gametork.torkai;
import android.content.Context;
import java.io.*;
import java.nio.charset.StandardCharsets;
import java.util.*;
import java.util.regex.*;
final class GeneratedFiles {
 static String save(Context c,String answer)throws IOException{
  Matcher m=Pattern.compile("(?s)\u0060\u0060\u0060([a-zA-Z0-9_+-]*)\\s*\\n(.*?)\u0060\u0060\u0060").matcher(answer);StringBuilder out=new StringBuilder();int i=0;
  while(m.find()&&i<10){String type=m.group(1).toLowerCase(Locale.ROOT),ext;switch(type){case "html":ext="html";break;case "javascript":case "js":ext="js";break;case "python":case "py":ext="py";break;case "css":ext="css";break;case "java":ext="java";break;case "kotlin":case "kt":ext="kt";break;case "json":ext="json";break;case "svg":ext="svg";break;case "gdscript":case "gd":ext="gd";break;default:ext="txt";}
   String body=m.group(2);if(body.isEmpty()||body.length()>200000)continue;String name="model_"+System.currentTimeMillis()+"_"+(++i)+"."+ext;try(FileOutputStream stream=new FileOutputStream(CreativeTools.file(c,name))){stream.write(body.getBytes(StandardCharsets.UTF_8));}out.append(name).append('\n');
  }return i==0?"Yanıtta tamamlanmış kod bloğu yok.":out+"Modelin ürettiği kod kaydedildi. Güvenlik için otomatik çalıştırılmadı.";
 }
}
