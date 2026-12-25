package cn.potatofish.shiti;
import android.graphics.*;
import android.content.*;
import java.io.*;
import java.nio.*;
import java.util.*;
import ai.onnxruntime.*;
class Reader {
 static int[] pixels=new int[0],linePixels=new int[0];
 static FloatBuffer input;
 static Bitmap strip;
 static Canvas surface;
 static final Paint filter=new Paint(Paint.FILTER_BITMAP_FLAG);
 static synchronized void releaseBuffers(){pixels=new int[0];linePixels=new int[0];input=null;strip=null;surface=null;}
 static final ColorMatrixColorFilter inverter=new ColorMatrixColorFilter(new float[]{-1,0,0,0,255,0,-1,0,0,255,0,0,-1,0,255,0,0,0,1,0});
 static OrtEnvironment env;
 static OrtSession session;
 static List<String> keys;
 static synchronized String read(Context ctx,Bitmap im)throws Exception{
  return read(ctx,im,false);
 }
 static synchronized String read(Context ctx,Bitmap im,boolean retry)throws Exception{
  if(session==null){
   env=OrtEnvironment.getEnvironment();
   keys=new ArrayList<>();keys.add("");
   try(BufferedReader br=new BufferedReader(new InputStreamReader(ctx.getAssets().open("keys.txt"),"UTF-8"))){
    String l;while((l=br.readLine())!=null)keys.add(l);
   }
   keys.add(" ");
   try(InputStream in=ctx.getAssets().open("rec.onnx");ByteArrayOutputStream out=new ByteArrayOutputStream();OrtSession.SessionOptions opts=new OrtSession.SessionOptions()){
    byte[] buf=new byte[65536];int n;while((n=in.read(buf))!=-1)out.write(buf,0,n);
    opts.setIntraOpNumThreads(1);
    opts.setInterOpNumThreads(1);
    opts.addConfigEntry("session.intra_op.allow_spinning","0");
    session=env.createSession(out.toByteArray(),opts);
   }
  }
  int w=im.getWidth(),h=im.getHeight();
  if(pixels.length<w*h)pixels=new int[w*h];int[] px=pixels;im.getPixels(px,0,w,0,0,w,h);
  int light=0;
  for(int i=0;i<(w*h);i++){
   int p=px[i];int v=(Color.red(p)*30+Color.green(p)*59+Color.blue(p)*11)/100;
   if(v>128)light++;px[i]=v;
  }
  boolean dark=light<(w*h)/2;
  boolean[] rows=Lines.project(px,w,h,dark,retry);
  StringBuilder result=new StringBuilder();int calls=0;
  for(int[] y:runs(rows,retry?2:3)){
   if(Thread.currentThread().isInterrupted())throw new InterruptedException();
   int height=y[1]-y[0];if(height<(retry?6:8)||height>220)continue;
   boolean[] cols=new boolean[w];
   for(int i=y[0]*w;i<y[1]*w;i++)if(px[i]!=0)cols[i%w]=true;
   for(int[] x:runs(cols,(int)(height*(retry?2.2:1.45)))){
    if(x[1]-x[0]<3||++calls>160)continue;
    int pad=height/6;
    int width=Math.round((x[1]-x[0]+2*pad)*48f/(height+2*pad));
    if(width<2||width>4096)continue;
    if(strip==null||strip.getWidth()<width){
     strip=Bitmap.createBitmap(Math.max(width,1536),48,Bitmap.Config.ARGB_8888);
     surface=new Canvas(strip);
    }
    Canvas c=surface;c.save();c.clipRect(0,0,width,48);c.drawColor(Color.WHITE);
    c.scale((float)width/(x[1]-x[0]+2*pad),48f/(height+2*pad));
    filter.setColorFilter(dark?inverter:null);
    c.drawBitmap(im,pad-x[0],pad-y[0],filter);c.restore();
    result.append(decode(strip,width,retry)).append(" ");
   }
   result.append("\n");
  }
  return result.toString().replaceAll(" +\\n","\n").trim();
 }
 static List<int[]> runs(boolean[] a,int gap){
  List<int[]> r=new ArrayList<>();int start=-1,last=-1;
  for(int i=0;i<a.length;i++)if(a[i]){
   if(start<0||i-last>gap){if(start>=0)r.add(new int[]{start,last+1});start=i;}last=i;
  }
  if(start>=0)r.add(new int[]{start,last+1});return r;
 }
 static String decode(Bitmap im,int w,boolean retry)throws Exception{
  int n=Math.max(retry?320:128,((w+31)/32)*32);
  if(input==null||input.capacity()<144*n)input=ByteBuffer.allocateDirect(144*Math.max(1280,n)*4).order(ByteOrder.nativeOrder()).asFloatBuffer();
  FloatBuffer f=input;f.clear();f.limit(144*n);
  for(int j=0;j<144;j++)for(int i=w;i<n;i++)f.put(j*n+i,1f);
  if(linePixels.length<w*48)linePixels=new int[Math.max(w,1280)*48];int[] pix=linePixels;im.getPixels(pix,0,w,0,0,w,48);
  for(int i=0;i<w*48;i++)for(int j=0;j<3;j++)
   f.put((j*48+i/w)*n+i%w,((pix[i]>>(16-j*8))&255)/127.5f-1);
  try(OnnxTensor t=OnnxTensor.createTensor(env,f,new long[]{1,3,48,n});
      OrtSession.Result res=session.run(Collections.singletonMap(session.getInputNames().iterator().next(),t))){
   LongBuffer data=((OnnxTensor)res.get(0)).getLongBuffer();
   StringBuilder s=new StringBuilder();int prev=-1;
   while(data.hasRemaining()){
    int best=(int)data.get();
    if(best!=prev&&best!=0)s.append(keys.get(best));prev=best;
   }
   return s.toString();
  }
 }
}
