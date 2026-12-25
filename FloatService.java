package cn.potatofish.shiti;
import android.app.*;
import android.content.*;
import android.graphics.*;
import android.hardware.display.*;
import android.media.*;
import android.media.projection.*;
import android.os.*;
import android.view.*;
import android.widget.*;
import java.nio.*;
import static cn.potatofish.shiti.Main.*;
public class FloatService extends Service {
 WindowManager wm;MediaProjection mp;VirtualDisplay display;ImageReader ir;
 Handler h=new Handler(Looper.getMainLooper());View shown;volatile boolean dead;boolean pending;int x=-1,y=-1;
 int d(int a){return dp(this,a);}
 final HandlerThread worker=new HandlerThread("ShitiOCR",android.os.Process.THREAD_PRIORITY_BACKGROUND);
 Handler bgHandler;
 Bitmap frame;
 ByteBuffer compact;
 int capWidth,capHeight,serial;
 boolean stable,attached,manualRequest;
 long started,grab;
 volatile boolean busy;
 final HandlerThread compute=new HandlerThread("ShitiText",android.os.Process.THREAD_PRIORITY_BACKGROUND);
 Handler computeHandler;
 static long now(){return SystemClock.elapsedRealtime();}
 public void onCreate(){super.onCreate();stable=getSharedPreferences("local",0).getBoolean("stable",false);compute.start();computeHandler=new Handler(compute.getLooper());worker.start();bgHandler=new Handler(worker.getLooper());}
 public IBinder onBind(Intent i){return null;}
 public int onStartCommand(Intent i,int flags,int id){
  if(i==null||"exit".equals(i.getAction())){stopSelf();return START_NOT_STICKY;}
  if(mp!=null)return START_NOT_STICKY;
  try{
   wm=getSystemService(WindowManager.class);
   getSystemService(NotificationManager.class).createNotificationChannel(new NotificationChannel("capture","悬浮搜题",2));
   PendingIntent end=PendingIntent.getService(this,1,new Intent(this,FloatService.class).setAction("exit"),PendingIntent.FLAG_IMMUTABLE);
   startForeground(1,new Notification.Builder(this,"capture").setSmallIcon(android.R.drawable.ic_menu_search).setContentTitle("拾题 · 屏幕共享中").setContentText("点此停止共享").setContentIntent(end).setOngoing(true).build());
   mp=getSystemService(MediaProjectionManager.class).getMediaProjection(-1,(Intent)i.getParcelableExtra("projection"));
   mp.registerCallback(new MediaProjection.Callback(){public void onStop(){stopSelf();}},h);
   bubble();
  }catch(Exception e){toast("无法启动，请检查悬浮窗和屏幕共享权限");stopSelf();}
  return START_NOT_STICKY;
 }
 void toast(String s){Toast.makeText(this,s,Toast.LENGTH_LONG).show();}
 void hide(){if(shown!=null){wm.removeViewImmediate(shown);shown=null;}}
 WindowManager.LayoutParams show(View v,int w,int height,int gravity){
  hide();WindowManager.LayoutParams p=new WindowManager.LayoutParams(w,height,2038,WindowManager.LayoutParams.FLAG_NOT_FOCUSABLE,PixelFormat.TRANSLUCENT);
  p.gravity=gravity;
  if(gravity==(Gravity.TOP|Gravity.LEFT)){p.x=x;p.y=y;}
  try{wm.addView(v,p);shown=v;}catch(Exception ex){stopSelf();}
  return p;
 }
 void bubble(){
  if(dead)return;
  android.util.DisplayMetrics metrics=getResources().getDisplayMetrics();
  int size=d(36),maxX=Math.max(0,metrics.widthPixels-size),maxY=Math.max(0,metrics.heightPixels-size-d(42));
  if(x<0){
   SharedPreferences prefs=getSharedPreferences("local",0);
   x=Math.round(maxX*prefs.getFloat("dotX",.97f));
   y=Math.round(maxY*prefs.getFloat("dotY",.72f));
  }
  x=Math.min(x,maxX);y=Math.min(y,maxY);
  View b=new View(this){
   final Paint paint=new Paint(Paint.ANTI_ALIAS_FLAG);
   {setLayerType(View.LAYER_TYPE_SOFTWARE,null);}
   protected void onDraw(Canvas canvas){
    float mid=getWidth()/2f,r=d(6);
    paint.setStyle(Paint.Style.FILL);
    paint.setShadowLayer(d(3),0,d(1),0x75000000);
    paint.setColor(isPressed()?0xffffffff:0xcaffffff);
    canvas.drawCircle(mid,mid,r,paint);
    paint.clearShadowLayer();paint.setStyle(Paint.Style.STROKE);
    paint.setStrokeWidth(Math.max(1f,d(1)*.6f));paint.setColor(0x2e37444c);
    canvas.drawCircle(mid,mid,r,paint);
   }
  };
  b.setContentDescription("自动搜题，长按停止共享");
  WindowManager.LayoutParams p=show(b,size,size,Gravity.TOP|Gravity.LEFT);
  b.setOnClickListener(v->request(false));
  b.setOnLongClickListener(v->{stopSelf();return true;});
  b.setOnTouchListener(new View.OnTouchListener(){
   float a,c;int left,top;boolean dragged;
   public boolean onTouch(View v,MotionEvent e){
    switch(e.getActionMasked()){
     case MotionEvent.ACTION_DOWN:
      a=e.getRawX();c=e.getRawY();left=x;top=y;dragged=false;break;
     case MotionEvent.ACTION_MOVE:
      int dx=(int)(e.getRawX()-a),dy=(int)(e.getRawY()-c);
      if(Math.abs(dx)+Math.abs(dy)>d(6))dragged=true;
      if(dragged){
       v.cancelLongPress();v.setPressed(false);
       p.x=x=Math.max(0,Math.min(maxX,left+dx));p.y=y=Math.max(0,Math.min(maxY,top+dy));
       wm.updateViewLayout(b,p);
      }
      break;
     case MotionEvent.ACTION_UP:
      if(dragged)getSharedPreferences("local",0).edit().putFloat("dotX",x/(float)Math.max(1,maxX)).putFloat("dotY",y/(float)Math.max(1,maxY)).apply();
      break;
    }
    return dragged;
   }
  });
 }
 void request(boolean manual){
  if(busy||dead)return;
  busy=true;started=now();
  if(stable){
   if(shown instanceof LinearLayout){
    // Allow the old result panel to leave before arming the next capture.
    bubble();
    bgHandler.postDelayed(()->capture(manual),140);
    return;
   }
   // Arm before removing the dot. Its removal produces a frame even on a static page.
   bgHandler.post(()->capture(manual));
  }else{
   hide();bgHandler.postDelayed(()->capture(manual),100);
  }
 }
 void detach(){
  if(attached&&display!=null)try{display.setSurface(null);}catch(Exception ignored){}
  attached=false;
 }
 void resetReader(){
  detach();
  if(ir!=null){ir.setOnImageAvailableListener(null,null);ir.close();ir=null;}
 }
 void retry(String message){
  pending=false;resetReader();
  h.post(()->{if(!dead){busy=false;toast(message);bubble();}});
 }
 void onFrame(ImageReader r){
  if(dead||r!=ir)return;
  Bitmap screen;
  try(Image im=r.acquireLatestImage()){
   if(im==null||!pending)return;
   int w=capWidth,height=capHeight;
   Image.Plane plane=im.getPlanes()[0];int stride=plane.getRowStride();
   ByteBuffer bytes=plane.getBuffer();
   if(frame==null)frame=Bitmap.createBitmap(w,height,Bitmap.Config.ARGB_8888);
   screen=frame;
   if(stride==w*4)screen.copyPixelsFromBuffer(bytes);
   else{
    if(compact==null)compact=ByteBuffer.allocateDirect(w*height*4);
    compact.clear();
    for(int j=0;j<height;j++){bytes.limit(j*stride+w*4);bytes.position(j*stride);compact.put(bytes);}
    compact.flip();screen.copyPixelsFromBuffer(compact);
   }
  }catch(Exception e){if(pending)retry("截屏失败，请重新点击");return;}
  pending=false;
  if(!stable)detach();
  grab=now()-started;
  boolean manual=manualRequest;
  if(manual)frame=null;
  h.post(()->{if(!dead){busy=false;if(manual)select(screen);else lookup(screen,true);}});
 }
 void capture(boolean manual){
  if(dead)return;
  try{
   android.util.DisplayMetrics m=new android.util.DisplayMetrics();wm.getDefaultDisplay().getRealMetrics(m);
   float scale=Math.min(1f,800f/Math.min(m.widthPixels,m.heightPixels));
   int w=Math.max(2,Math.round(m.widthPixels*scale/2)*2),height=Math.max(2,Math.round(m.heightPixels*scale/2)*2);
   int density=Math.max(1,Math.round(m.densityDpi*scale));
   boolean resize=capWidth!=w||capHeight!=height;
   if(resize){resetReader();frame=null;compact=null;}
   capWidth=w;capHeight=height;
   if(ir==null){
    ir=ImageReader.newInstance(w,height,PixelFormat.RGBA_8888,2);
    ir.setOnImageAvailableListener(this::onFrame,bgHandler);
   }else{try(Image unused=ir.acquireLatestImage()){}}
   int ticket=++serial;manualRequest=manual;pending=true;
   if(stable)h.post(()->{if(!dead)hide();});
   if(display==null){
    display=mp.createVirtualDisplay("拾题",w,height,density,DisplayManager.VIRTUAL_DISPLAY_FLAG_AUTO_MIRROR,ir.getSurface(),null,bgHandler);
    attached=true;
   }else if(!attached){
    if(resize)display.resize(w,height,density);
    display.setSurface(ir.getSurface());attached=true;
   }
   bgHandler.postDelayed(()->{if(!dead&&ticket==serial&&pending)retry("未收到新画面，已重置截图连接。请重试。");},2500);
  }catch(Exception e){retry("请重新开启屏幕共享");}
 }
 void select(Bitmap screen){
  View area=new View(this){
   float a,b,u,v;Paint p=new Paint(3);
   RectF box(){return new RectF(Math.min(a,u),Math.min(b,v),Math.max(a,u),Math.max(b,v));}
   protected void onDraw(Canvas c){
    Rect dest=new Rect(0,0,getWidth(),getHeight());p.setStyle(Paint.Style.FILL);
    c.drawBitmap(screen,null,dest,p);c.save();c.clipOutRect(box());c.drawColor(0x85001818);c.restore();
    p.setColor(0xffbaff87);p.setStrokeWidth(d(2));p.setStyle(Paint.Style.STROKE);c.drawRect(box(),p);
    p.setStyle(Paint.Style.FILL);p.setTextSize(d(16));p.setTextAlign(Paint.Align.CENTER);
    p.setColor(0xff105950);c.drawRoundRect(getWidth()/2f-d(132),d(15),getWidth()/2f+d(132),d(61),d(20),d(20),p);
    p.setColor(Color.WHITE);c.drawText("框选题目和选项   ·   轻点取消",getWidth()/2f,d(44),p);
   }
   public boolean onTouchEvent(MotionEvent e){
    u=Math.max(0,Math.min(getWidth(),e.getX()));v=Math.max(0,Math.min(getHeight(),e.getY()));
    if(e.getAction()==0){a=u;b=v;}invalidate();
    if(e.getAction()==3){bubble();return true;}
    if(e.getAction()==1){
     RectF r=box();if(r.width()<d(15)||r.height()<d(7)){bubble();return true;}
     float sx=(float)screen.getWidth()/getWidth(),sy=(float)screen.getHeight()/getHeight();
     int l=(int)(r.left*sx),t=(int)(r.top*sy);
     Bitmap crop=Bitmap.createBitmap(screen,l,t,Math.min(screen.getWidth()-l,(int)(r.width()*sx)),Math.min(screen.getHeight()-t,(int)(r.height()*sy)));
     lookup(crop,false);
    }
    return true;
   }
  };
  show(area,-1,-1,Gravity.CENTER);
 }
 static int rank(String s){
  if(s.startsWith("当前选项"))return 6;
  if(s.startsWith("四项内容匹配"))return 5;
  if(s.startsWith("选项近似"))return 4;
  if(s.startsWith("题干有差异"))return 3;
  if(s.startsWith("选项未确认"))return 2;
  if(s.startsWith("未匹配"))return 0;
  return 1;
 }
 void lookup(Bitmap crop,boolean auto){
  Runnable waiting=()->{if(dead)return;TextView wait=new TextView(this);wait.setText("正在识别题目…");wait.setPadding(d(20),d(18),d(20),d(18));wait.setBackground(bg(this,Color.WHITE,16));wait.setTextColor(0xff105950);show(wait,-2,-2,Gravity.CENTER);};
  hide();h.postDelayed(waiting,450);
  computeHandler.post(()->{
   long begin=now(),ocr=0;
   String result;
   try{
    String q=Reader.read(this,crop);ocr=now()-begin;
    String bank=getSharedPreferences("local",0).getString("bank",Seed.data);
    result=Auto.scan(q,bank);
    if(result.startsWith("未匹配")||result.startsWith("相似题")||result.startsWith("选项未确认")||result.startsWith("题干关键词")){
     long second=now();
     String alt="";
     try{alt=Reader.read(this,crop,true);}
     catch(InterruptedException ex){throw ex;}
     catch(Exception failedRetry){if(q.isEmpty())throw failedRetry;}
     ocr+=now()-second;
     String next=Auto.scan(alt,bank);
     if(rank(next)>rank(result)&&!result.contains("────")&&
        (!result.startsWith("题干关键词")||next.startsWith("当前选项"))){
      q=alt;result=next;
     }
     if(result.startsWith("未匹配")&&Bank.norm(q+alt).length()<2)
      result="画面中未读到文字。请确认共享了整个屏幕，或用手动框选重试。";
    }
     if(!auto&&result.startsWith("未匹配"))result="手动检索 · 字母为题库原序，请按内容核对\n"+Bank.search(q,bank);
   }
   catch(Exception|LinkageError e){result="识别失败，请用清晰题干重试。";}
   if(auto&&ocr>0){
    long match=now()-begin-ocr;
    SharedPreferences log=getSharedPreferences("perf",0);
    String line=(stable?"保持":"按需")+"  取图 "+grab+"   识别 "+ocr+"   匹配 "+match;
    String[] last=log.getString("timings","").split("\\n");
    for(int i=0;i<Math.min(9,last.length);i++)if(!last[i].isEmpty())line+="\n"+last[i];
    log.edit().putString("timings",line).apply();
   }
   if(!auto)crop.recycle();else crop.eraseColor(Color.TRANSPARENT);String msg=result;h.post(()->{h.removeCallbacks(waiting);if(!dead)panel(msg);});
  });
 }
 void panel(String result){
  LinearLayout root=new LinearLayout(this);root.setOrientation(1);root.setPadding(d(18),d(18),d(18),d(12));root.setBackground(bg(this,0xfff5faf6,22));
  ScrollView sc=new ScrollView(this);TextView t=new TextView(this);t.setTextColor(0xff105950);t.setTextSize(17);t.setLineSpacing(d(5),1);t.setText(result);sc.addView(t);root.addView(sc,new LinearLayout.LayoutParams(-1,0,1));
  LinearLayout bar=new LinearLayout(this);root.addView(bar);
  LinearLayout.LayoutParams lp=new LinearLayout.LayoutParams(0,-2,1);lp.setMargins(d(3),d(8),d(3),0);
  bar.addView(button(this,"重新识别",false,v->request(false)),lp);
  bar.addView(button(this,"手动框选",false,v->request(true)),lp);
  bar.addView(button(this,"收起",true,v->bubble()),lp);
  android.util.DisplayMetrics m=getResources().getDisplayMetrics();show(root,Math.min(m.widthPixels-d(20),d(460)),Math.min(d(338),m.heightPixels*2/3),Gravity.BOTTOM|Gravity.CENTER_HORIZONTAL);
 }
 public void onDestroy(){
  dead=true;h.removeCallbacksAndMessages(null);hide();
  computeHandler.removeCallbacksAndMessages(null);
  compute.interrupt();
  computeHandler.post(()->{Reader.releaseBuffers();compute.quit();});
  bgHandler.removeCallbacksAndMessages(null);
  bgHandler.post(()->{
   detach();resetReader();
   if(display!=null)display.release();
   if(mp!=null)mp.stop();
   frame=null;compact=null;worker.quit();
  });
  super.onDestroy();
 }
}

