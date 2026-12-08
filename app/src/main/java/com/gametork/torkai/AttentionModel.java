package com.gametork.torkai;
import java.io.*;
import java.util.*;
/** Original single-head causal attention language model. All weights initialized randomly.
 * Trains the token/position embeddings, attention projections, feed-forward and output weights. */
public final class AttentionModel {
 public static final String VOCAB="\n abcçdefgğhıijklmnoöprsştuüvyzqwx0123456789.,!?;:-_()/'\"+=*<>[]{}%&@#\\";
 static final int V=VOCAB.length(), D=48, C=96, F=96, MAGIC=0x54414c37;
 final float[][] e=new float[V][D], pos=new float[C][D], q=new float[D][D], k=new float[D][D], v=new float[D][D], o=new float[D][D], f=new float[F][D], g=new float[D][F], out=new float[V][D];
 final float[] bias=new float[V];
 public AttentionModel(long seed){Random r=new Random(seed);for(float[][] m:matrices())for(float[] row:m)for(int j=0;j<row.length;j++)row[j]=(float)(r.nextGaussian()*.07);}
 float[][][] matrices(){return new float[][][]{e,pos,q,k,v,o,f,g,out};}
 public static int parameters(){return V*D+C*D+4*D*D+2*F*D+V*D+V;}
 static int id(char c){int i=VOCAB.indexOf(c);return i<0?1:i;}
 static String clean(String s){s=s.toLowerCase(new Locale("tr","TR"));StringBuilder b=new StringBuilder();for(int i=0;i<s.length();i++)b.append(VOCAB.charAt(id(s.charAt(i))));return b.toString();}
 static float[] mat(float[][] m,float[] x){float[] a=new float[m.length];for(int i=0;i<a.length;i++)for(int j=0;j<x.length;j++)a[i]+=m[i][j]*x[j];return a;}
 static float dot(float[] a,float[] b){float s=0;for(int j=0;j<a.length;j++)s+=a[j]*b[j];return s;}
 static float[] soft(float[] logits){float max=-Float.MAX_VALUE;for(float x:logits)max=Math.max(x,max);double sum=0;for(int i=0;i<logits.length;i++){logits[i]=(float)Math.exp(logits[i]-max);sum+=logits[i];}for(int i=0;i<logits.length;i++)logits[i]/=(float)sum;return logits;}
 static void add(float[] a,float[] b){for(int i=0;i<a.length;i++)a[i]+=b[i];}
 static void scaled(float[] a,float[] b,float s){for(int i=0;i<a.length;i++)a[i]+=s*b[i];}
 static float[] back(float[][] m,float[] x,float[] dy,float rate){float[] dx=new float[x.length];for(int i=0;i<dy.length;i++)for(int j=0;j<x.length;j++){dx[j]+=m[i][j]*dy[i];m[i][j]-=rate*dy[i]*x[j];}return dx;}
 static float[] backShared(float[][] m,float[][] x,float[][] dy,int target,float rate){float[] result=new float[D];for(int t=0;t<x.length;t++)for(int i=0;i<D;i++)for(int j=0;j<D;j++){if(t==target)result[j]+=m[i][j]*dy[t][i];}return result;}
 static final class State{int[] ids;float[][] x,keys,values;float[] query,attention,pool,h,hidden,z,p;}
 State forward(String context){
  int n=Math.max(1,Math.min(C,context.length()));State s=new State();s.ids=new int[n];s.x=new float[n][D];s.keys=new float[n][];s.values=new float[n][];
  for(int t=0;t<n;t++){int token=context.isEmpty()?1:id(context.charAt(context.length()-n+t));s.ids[t]=token;for(int j=0;j<D;j++)s.x[t][j]=e[token][j]+pos[C-n+t][j];s.keys[t]=mat(k,s.x[t]);s.values[t]=mat(v,s.x[t]);}
  s.query=mat(q,s.x[n-1]);s.attention=new float[n];float scale=(float)(1/Math.sqrt(D));for(int t=0;t<n;t++)s.attention[t]=dot(s.query,s.keys[t])*scale;soft(s.attention);
  s.pool=new float[D];for(int t=0;t<n;t++)scaled(s.pool,s.values[t],s.attention[t]);
  s.h=mat(o,s.pool);add(s.h,s.x[n-1]);s.hidden=mat(f,s.h);for(int j=0;j<F;j++)s.hidden[j]=(float)Math.tanh(s.hidden[j]);
  s.z=mat(g,s.hidden);add(s.z,s.h);s.p=mat(out,s.z);add(s.p,bias);soft(s.p);return s;
 }
 double step(String context,int target,float rate){
  State s=forward(context);int n=s.ids.length;double loss=-Math.log(Math.max(1e-9,s.p[target]));s.p[target]-=1;
  float[] dz=back(out,s.z,s.p,rate);for(int i=0;i<V;i++)bias[i]-=rate*s.p[i];
  float[] df=back(g,s.hidden,dz,rate);for(int i=0;i<F;i++)df[i]*=1-s.hidden[i]*s.hidden[i];
  float[] dh=back(f,s.h,df,rate);add(dh,dz);
  float[] dp=back(o,s.pool,dh,rate);
  float[] dq=new float[D];float[][] dk=new float[n][D],dv=new float[n][D],dx=new float[n][D];add(dx[n-1],dh);
  float scale=(float)(1/Math.sqrt(D));float avg=dot(dp,s.pool);
  for(int t=0;t<n;t++){float ds=s.attention[t]*(dot(dp,s.values[t])-avg)*scale;scaled(dq,s.keys[t],ds);scaled(dk[t],s.query,ds);scaled(dv[t],dp,s.attention[t]);}
  add(dx[n-1],back(q,s.x[n-1],dq,rate));
  // Accumulate input gradients before updating shared K,V matrices.
  for(int t=0;t<n;t++)for(int i=0;i<D;i++)for(int j=0;j<D;j++)dx[t][j]+=k[i][j]*dk[t][i]+v[i][j]*dv[t][i];
  for(int t=0;t<n;t++)for(int i=0;i<D;i++)for(int j=0;j<D;j++){k[i][j]-=rate*dk[t][i]*s.x[t][j];v[i][j]-=rate*dv[t][i]*s.x[t][j];}
  for(int t=0;t<n;t++)for(int j=0;j<D;j++){e[s.ids[t]][j]-=rate*dx[t][j];pos[C-n+t][j]-=rate*dx[t][j];}
  return loss;
 }
 public double train(String data,int steps,long seed,float lr){return train(data,steps,seed,lr,()->false);}
 public double train(String data,int steps,long seed,float lr,java.util.function.BooleanSupplier stop){String text=clean(data);if(text.length()<C+2)throw new IllegalArgumentException("Yetersiz veri");Random r=new Random(seed);double loss=0;for(int i=0;i<steps;i++){if(stop.getAsBoolean())throw new java.util.concurrent.CancellationException();int at=1+r.nextInt(text.length()-1);loss+=step(text.substring(Math.max(0,at-C),at),id(text.charAt(at)),lr);}return loss/steps;}
 public double loss(String data){String s=clean(data);if(s.length()<2)throw new IllegalArgumentException();double total=0;int count=0;int stride=Math.max(1,s.length()/160);for(int t=1;t<s.length();t+=stride){total-=Math.log(Math.max(1e-9,forward(s.substring(Math.max(0,t-C),t)).p[id(s.charAt(t))]));count++;}return total/count;}
 public String generate(String prompt,int length,long seed){Random r=new Random(seed);StringBuilder context=new StringBuilder(clean(prompt)),ans=new StringBuilder();for(int i=0;i<length;i++){float[] p=forward(context.substring(Math.max(0,context.length()-C))).p;double total=0;for(int j=0;j<V;j++){p[j]=(float)Math.pow(p[j],1.35);total+=p[j];}double x=r.nextDouble()*total;int j=0;while(j<V-1&&(x-=p[j])>0)j++;char ch=VOCAB.charAt(j);if(ch=='\n'&&ans.length()>0)break;ans.append(ch);context.append(ch);}return ans.toString().trim();}
 public double completionLoss(String prompt,String answer){String p=clean(prompt),a=clean(answer);StringBuilder c=new StringBuilder(p);double sum=0;int count=0;for(int i=0;i<Math.min(a.length(),140);i++){char ch=a.charAt(i);sum-=Math.log(Math.max(1e-9,forward(c.substring(Math.max(0,c.length()-C))).p[id(ch)]));c.append(ch);count++;}return count==0?Double.POSITIVE_INFINITY:sum/count;}
 public double trainDialogue(List<String[]> pairs,int steps,long seed,float lr,java.util.function.BooleanSupplier stop){if(pairs.isEmpty())throw new IllegalArgumentException("No dialogue pairs");Random r=new Random(seed);double loss=0;for(int i=0;i<steps;i++){if(stop.getAsBoolean())throw new java.util.concurrent.CancellationException();String[] pair=pairs.get(r.nextInt(pairs.size()));String prefix=clean("soru: "+pair[0]+"\ncevap: "),a=clean(pair[1]+"\n");int at=r.nextInt(a.length());String c=prefix+a.substring(0,at);loss+=step(c.substring(Math.max(0,c.length()-C)),id(a.charAt(at)),lr);}return loss/steps;}
 public void save(OutputStream stream)throws IOException{DataOutputStream d=new DataOutputStream(new BufferedOutputStream(stream));d.writeInt(MAGIC);d.writeUTF(VOCAB);d.writeInt(D);d.writeInt(C);d.writeInt(F);for(float[][] m:matrices())for(float[] row:m)for(float x:row)d.writeFloat(x);for(float x:bias)d.writeFloat(x);d.flush();}
 public static AttentionModel load(InputStream stream)throws IOException{DataInputStream d=new DataInputStream(new BufferedInputStream(stream));if(d.readInt()!=MAGIC||!d.readUTF().equals(VOCAB)||d.readInt()!=D||d.readInt()!=C||d.readInt()!=F)throw new IOException("Uyumsuz model");AttentionModel a=new AttentionModel(0);for(float[][] m:a.matrices())for(float[] row:m)for(int i=0;i<row.length;i++)row[i]=read(d);for(int i=0;i<a.bias.length;i++)a.bias[i]=read(d);return a;}
 static float read(DataInputStream d)throws IOException{float x=d.readFloat();if(!Float.isFinite(x))throw new IOException("Geçersiz ağırlık");return x;}
}
