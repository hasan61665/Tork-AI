package com.gametork.torkai;
import java.io.*;
import java.util.*;

/** Original character-level neural language model, trained using SGD. No pretrained weights. */
public final class TinyModel {
    public static final String VOCAB = "\n abcçdefgğhıijklmnoöprsştuüvyzqwx0123456789.,!?;:-_()/'\"+=*<>[]{}%&@#\\";
    static final int V=VOCAB.length(), C=12, H=48, E=16;
    static final int MAGIC=0x544f524b;
    final float[][] emb=new float[V][E], w1=new float[H][C*E], w2=new float[V][H];
    final float[] b1=new float[H], b2=new float[V];
    public TinyModel(long seed){ Random r=new Random(seed); init(emb,r,0.15); init(w1,r,0.09); init(w2,r,0.09); }
    static void init(float[][] a,Random r,double scale){ for(float[] row:a) for(int i=0;i<row.length;i++) row[i]=(float)(r.nextGaussian()*scale); }
    public static int id(char c){int i=VOCAB.indexOf(c);return i<0?1:i;}
    public static String clean(String s){s=s.toLowerCase(new Locale("tr","TR")); StringBuilder b=new StringBuilder();for(int i=0;i<s.length();i++)b.append(VOCAB.charAt(id(s.charAt(i))));return b.toString();}
    int[] context(String s){int[] a=new int[C];Arrays.fill(a,1);for(int i=0;i<Math.min(C,s.length());i++)a[C-1-i]=id(s.charAt(s.length()-1-i));return a;}
    void forward(int[] ctx,float[] h,float[] p,double temp){
        for(int j=0;j<H;j++){float z=b1[j];for(int k=0;k<C;k++)for(int e=0;e<E;e++)z+=w1[j][k*E+e]*emb[ctx[k]][e];h[j]=(float)Math.tanh(z);}
        float max=-Float.MAX_VALUE;for(int i=0;i<V;i++){float z=b2[i];for(int j=0;j<H;j++)z+=w2[i][j]*h[j];p[i]=(float)(z/temp);max=Math.max(max,p[i]);}
        double sum=0;for(int i=0;i<V;i++){p[i]=(float)Math.exp(p[i]-max);sum+=p[i];}for(int i=0;i<V;i++)p[i]/=(float)sum;
    }
    public double train(String text,int steps,long seed,float lr){
        String s=clean(text);if(s.length()<=C)throw new IllegalArgumentException("Metin çok kısa");Random r=new Random(seed);float[] h=new float[H],p=new float[V],dh=new float[H],de=new float[C*E];double loss=0;
        for(int step=0;step<steps;step++){int at=C+r.nextInt(s.length()-C);int[] ctx=context(s.substring(at-C,at));int target=id(s.charAt(at));forward(ctx,h,p,1);loss-=Math.log(Math.max(p[target],1e-8));p[target]-=1;Arrays.fill(dh,0);Arrays.fill(de,0);
            for(int i=0;i<V;i++){float g=p[i];for(int j=0;j<H;j++){dh[j]+=g*w2[i][j];w2[i][j]-=lr*g*h[j];}b2[i]-=lr*g;}
            for(int j=0;j<H;j++){float g=dh[j]*(1-h[j]*h[j]);for(int k=0;k<C;k++)for(int e=0;e<E;e++){int q=k*E+e;de[q]+=g*w1[j][q];w1[j][q]-=lr*g*emb[ctx[k]][e];}b1[j]-=lr*g;}
            for(int k=0;k<C;k++)for(int e=0;e<E;e++)emb[ctx[k]][e]-=lr*de[k*E+e];
        }return loss/steps;
    }
    public double loss(String text){String s=clean(text);if(s.length()<=C)throw new IllegalArgumentException();float[] h=new float[H],p=new float[V];double loss=0;for(int i=C;i<s.length();i++){forward(context(s.substring(i-C,i)),h,p,1);loss-=Math.log(Math.max(p[id(s.charAt(i))],1e-8));}return loss/(s.length()-C);}
    public String generate(String prompt,int n,long seed){StringBuilder ctx=new StringBuilder(clean(prompt)),out=new StringBuilder();Random r=new Random(seed);float[] h=new float[H],p=new float[V];for(int step=0;step<n;step++){forward(context(ctx.toString()),h,p,0.75);double u=r.nextDouble();int i=0;while(i<V-1&&(u-=p[i])>0)i++;char c=VOCAB.charAt(i);out.append(c);ctx.append(c);}return out.toString();}
    public void save(OutputStream out)throws IOException{DataOutputStream d=new DataOutputStream(new BufferedOutputStream(out));d.writeInt(MAGIC);d.writeUTF(VOCAB);d.writeInt(C);d.writeInt(H);d.writeInt(E);for(float[][] m:new float[][][]{emb,w1,w2})for(float[] row:m)for(float v:row)d.writeFloat(v);for(float[] row:new float[][]{b1,b2})for(float v:row)d.writeFloat(v);d.flush();}
    public static TinyModel load(InputStream in)throws IOException{DataInputStream d=new DataInputStream(new BufferedInputStream(in));if(d.readInt()!=MAGIC||!d.readUTF().equals(VOCAB)||d.readInt()!=C||d.readInt()!=H||d.readInt()!=E)throw new IOException("Uyumsuz model");TinyModel m=new TinyModel(0);for(float[][] a:new float[][][]{m.emb,m.w1,m.w2})for(float[] row:a)for(int i=0;i<row.length;i++)row[i]=read(d);for(float[] row:new float[][]{m.b1,m.b2})for(int i=0;i<row.length;i++)row[i]=read(d);return m;}
    static float read(DataInputStream d)throws IOException{float f=d.readFloat();if(!Float.isFinite(f))throw new IOException("Geçersiz ağırlık");return f;}
    public static int parameters(){return V*E+H*C*E+V*H+H+V;}
}
