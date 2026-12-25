package cn.potatofish.shiti;
import android.app.*;
import android.content.*;
import android.graphics.*;
import android.graphics.drawable.*;
import android.media.projection.*;
import android.net.*;
import android.os.*;
import android.provider.*;
import android.view.*;
import android.widget.*;
import java.util.*;
public class Main extends Activity {
 SharedPreferences prefs;TextView count;EditText query;Button add;
 static int dp(Context c,int n){return Math.round(n*c.getResources().getDisplayMetrics().density);}
 static GradientDrawable bg(Context c,int color,int r){GradientDrawable g=new GradientDrawable();g.setColor(color);g.setCornerRadius(dp(c,r));return g;}
 static Button button(Context c,String label,boolean primary,View.OnClickListener click){
  Button v=new Button(c);v.setText(label);v.setTextSize(15);v.setAllCaps(false);v.setTextColor(primary?Color.WHITE:0xff105950);
  v.setBackground(bg(c,primary?0xff105950:0xffdef0e9,15));v.setOnClickListener(click);v.setMinHeight(dp(c,48));return v;
 }
 int d(int a){return dp(this,a);}
 LinearLayout page;
 void put(View v){LinearLayout.LayoutParams lp=new LinearLayout.LayoutParams(-1,-2);lp.topMargin=d(12);page.addView(v,lp);}
 TextView label(String s,int size){TextView t=new TextView(this);t.setText(s);t.setTextSize(size);t.setTextColor(0xff163c38);t.setLineSpacing(d(3),1);put(t);return t;}
 String bank(){return prefs.getString("bank",Seed.data);}
 void refresh(){count.setText("软件过程与项目管理   /   本地共 "+Bank.rows(bank()).length+" 题");}
 public void onCreate(Bundle b){
  super.onCreate(b);prefs=getSharedPreferences("local",0);
  if(!prefs.getBoolean("course17",false)){
   String old=prefs.getString("bank",Seed.data);
   String merged=prefs.getBoolean("course14",false)?Bank.patch46(old):Bank.merge(old);
   prefs.edit().putString("bank",merged).putBoolean("course14",true).putBoolean("course17",true).apply();
  }
  ScrollView sc=new ScrollView(this);sc.setBackgroundColor(0xfff4f8f5);page=new LinearLayout(this);page.setOrientation(1);sc.addView(page);
  sc.setOnApplyWindowInsetsListener((v,i)->{v.setPadding(d(22),i.getSystemWindowInsetTop()+d(16),d(22),i.getSystemWindowInsetBottom()+d(28));return i;});
  setContentView(sc);
  label("拾题",34).setTypeface(Typeface.DEFAULT_BOLD);
  count=label("",17);refresh();
  label("让题干和四个选项完整显示，轻点白色小圆点。按屏幕从上到下的顺序换算答案，长按停止共享。",15);
  CheckBox keep=new CheckBox(this);keep.setText("保持截图连接 · 点击卡顿时试用");keep.setTextColor(0xff105950);keep.setChecked(prefs.getBoolean("stable",false));put(keep);
  keep.setOnCheckedChangeListener((v,on)->prefs.edit().putBoolean("stable",on).apply());
  label("默认按需截图。勾选后，首次搜题起持续接收屏幕画面，空闲帧立即丢弃，仅点击时识别。可能增加耗电。切换后请重新开启悬浮搜题。",13);
  put(button(this,"开启悬浮搜题",true,v->start()));
  put(button(this,"停止悬浮与屏幕共享",false,v->stopService(new Intent(this,FloatService.class))));
  put(button(this,"查看最近 10 次识别耗时",false,v->new AlertDialog.Builder(this).setTitle("搜题耗时 · 毫秒").setMessage("仅记录耗时，不保存画面和题目。取图包括等待系统返图，识别包括首次加载模型。最新记录在上方。\n\n"+getSharedPreferences("perf",0).getString("timings","暂无记录")).setPositiveButton("关闭",null).show()));
  label("管理题库",21).setTypeface(Typeface.DEFAULT_BOLD);
  add=button(this,"从相册批量导入题图",true,v->startActivityForResult(new Intent(Intent.ACTION_OPEN_DOCUMENT).setType("image/*").addCategory(Intent.CATEGORY_OPENABLE).putExtra(Intent.EXTRA_ALLOW_MULTIPLE,true),8));put(add);
  put(button(this,"查看、编辑或粘贴题库",false,v->edit(bank(),false)));
  label("建议每张一题，保留“正确答案”一栏。导入后请校对题干、选项和答案。",14);
  query=new EditText(this);query.setHint("输入题干或关键词");put(query);
  put(button(this,"在题库中搜索",false,v->new AlertDialog.Builder(this).setTitle("检索结果").setMessage(Bank.search(query.getText().toString(),bank())).setPositiveButton("关闭",null).show()));
  label("识别在本机完成。截图短边最多 800 像素，题干不清时会结合选项重试。请选择共享整个屏幕，结束后及时停止共享。",14);
 }
 void start(){
  if(!Settings.canDrawOverlays(this)){
   new AlertDialog.Builder(this).setMessage("请允许拾题显示悬浮窗，返回后再点开启。").setPositiveButton("去设置",(a,b)->{
    try{startActivity(new Intent(Settings.ACTION_MANAGE_OVERLAY_PERMISSION,Uri.parse("package:"+getPackageName())));}catch(Exception e){startActivity(new Intent(Settings.ACTION_SETTINGS));}
   }).show();return;
  }
  stopService(new Intent(this,FloatService.class));
  MediaProjectionManager m=getSystemService(MediaProjectionManager.class);
  startActivityForResult(Build.VERSION.SDK_INT>=34?m.createScreenCaptureIntent(MediaProjectionConfig.createConfigForDefaultDisplay()):m.createScreenCaptureIntent(),9);
 }
 void toast(String s){Toast.makeText(this,s,Toast.LENGTH_LONG).show();}
 void edit(String text,boolean append){
  EditText e=new EditText(this);e.setText(text);e.setGravity(Gravity.TOP);e.setTextSize(16);e.setMaxLines(15);e.setMinLines(5);e.setPadding(d(20),d(8),d(20),d(8));
  AlertDialog a=new AlertDialog.Builder(this).setTitle(append?"校对后追加":"编辑全部题目").setMessage("每题末行写“答案：A”，两题之间单独写一行 ---").setView(e).setNegativeButton("取消",null).setPositiveButton("保存",null).show();
  a.getButton(-1).setOnClickListener(v->{
   Set<String> all=new LinkedHashSet<>();if(append)Collections.addAll(all,Bank.rows(bank()));
   int i=0;for(String row:Bank.rows(e.getText().toString().replace("答案:","答案："))){
    i++;if(!row.contains("\n答案：")||Bank.norm(Bank.stem(row)).length()<2||Bank.answer(row).isEmpty()||row.indexOf("答案：")!=row.lastIndexOf("答案：")){
     e.setError("请检查第 "+i+" 题的题干、答案和分隔行");return;
    }all.add(row.trim());
   }
   Runnable save=()->{prefs.edit().putString("bank",String.join("\n---\n",all)).apply();refresh();a.dismiss();toast("题库已保存");};
   if(all.isEmpty())new AlertDialog.Builder(this).setMessage("确认清空全部题目？").setPositiveButton("清空",(x,y)->save.run()).setNegativeButton("取消",null).show();else save.run();
  });
 }
 protected void onActivityResult(int code,int result,Intent data){
  super.onActivityResult(code,result,data);if(result!=RESULT_OK||data==null)return;
  if(code==9){startForegroundService(new Intent(this,FloatService.class).putExtra("projection",data));return;}
  ArrayList<Uri> files=new ArrayList<>();
  if(data.getClipData()!=null){ClipData clip=data.getClipData();for(int i=0;i<clip.getItemCount();i++)files.add(clip.getItemAt(i).getUri());}else files.add(data.getData());
  add.setEnabled(false);
  new Thread(()->{
   ArrayList<String> blocks=new ArrayList<>();int fail=0;
   for(Uri u:files){
    int index=blocks.size()+fail+1;runOnUiThread(()->add.setText("识别中   "+index+" / "+files.size()));
    try{
     Bitmap im=ImageDecoder.decodeBitmap(ImageDecoder.createSource(getContentResolver(),u),(dec,info,source)->{
      dec.setAllocator(ImageDecoder.ALLOCATOR_SOFTWARE);int size=Math.max(info.getSize().getWidth(),info.getSize().getHeight());if(size>3000)dec.setTargetSampleSize((size+2999)/3000);
     });
     String draft=Bank.draft(Reader.read(this,im));im.recycle();if(draft.isEmpty())fail++;else blocks.add(draft);
    }catch(Exception|LinkageError ex){fail++;}
   }
   int missed=fail;runOnUiThread(()->{if(isDestroyed())return;add.setEnabled(true);add.setText("从相册批量导入题图");if(missed>0)toast(missed+" 张未能读取，请换用清晰截图或手动录入");if(!blocks.isEmpty())edit(String.join("\n---\n",blocks),true);});
  }).start();
 }
}

