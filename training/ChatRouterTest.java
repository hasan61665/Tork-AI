package com.gametork.torkai;
public class ChatRouterTest {
 public static void main(String[] a){
  if(ChatRouter.casual("naber","")==null||ChatRouter.casual("nee","")==null)throw new AssertionError("casual routing");
  if(ChatRouter.score("naber","Umut Sarıkaya","naber")!=0)throw new AssertionError("irrelevant article");
  if(ChatRouter.score("HTML nedir","HTML","markup")==0)throw new AssertionError("relevant article");
  if(ChatRouter.factual("nee"))throw new AssertionError("short conversation");
  System.out.println("Chat routing smoke tests passed");
 }
}
