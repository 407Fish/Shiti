package cn.potatofish.shiti;
import java.util.*;
final class Auto {
 static class Hit {
  int start,end,errors;
  String row,key;
  int strength;
  boolean conflict;
  String seen;
  void weigh(String page){
   seen=page.substring(start,end);
   String opts=page.substring(end,Math.min(page.length(),end+900));
   String matched=Choices.display(row,opts);
   strength=matched.startsWith("当前选项")?2:matched.startsWith("选项近似")?1:0;
   for(String flag:new String[]{"不","非","最早","最迟","优点","缺点","错误","正确","除了","除外","不能","不得","否"})
    if(key.contains(flag)!=seen.contains(flag)){conflict=true;break;}
  }
  Hit(int s,int e,int d,String r,String k){start=s;end=e;errors=d;row=r;key=k;}
  double ratio(){return (double)errors/key.length();}
 }
 // Match each stem against a substring of the OCR text. Newlines can split a stem.
 static String cached;
 static String[] entries,names;
 static String[][] options;
 static boolean supported(int ix,String page){
  String[] opts=options[ix];
  if(opts==null)return false;
  int count=0;
  for(String o:opts)if(page.contains(o)&&++count>=3)return true;
  return false;
 }
 static synchronized String scan(String text,String bank){
  if(!bank.equals(cached)){
   entries=Bank.rows(bank);names=new String[entries.length];
   options=new String[entries.length][];
   for(int i=0;i<entries.length;i++){
    names[i]=Bank.norm(Bank.stem(entries[i]));
    java.util.regex.Matcher m=Choices.OPT.matcher(entries[i]);
    String[] keys=new String[4];int j=0;
    while(m.find()&&j<4){String o=Bank.norm(m.group(2));if(!o.isEmpty())keys[j++]=o;}
    if(j==4)options[i]=keys;
   }
   cached=bank;
  }
  String page=Bank.norm(text);
  ArrayList<Hit> all=new ArrayList<>();
  int n=page.length();
  int[] dist=new int[n+1],pos=new int[n+1];
  for(int ix=0;ix<entries.length;ix++){
   String row=entries[ix],key=names[ix];int m=key.length();
   if(m<2||m>n+8)continue;
   int at=page.indexOf(key);
   if(at>=0){all.add(new Hit(at,at+m,0,row,key));continue;}
   int limit=Math.min(8,m/6);
   boolean backed=supported(ix,page);
   if((limit==0&&!backed)||m>300)continue;
   Arrays.fill(dist,0);
   for(int j=0;j<=n;j++)pos[j]=j;
   for(int i=1;i<=m;i++){
    int diag=dist[0],from=0;dist[0]=i;
    for(int j=1;j<=n;j++){
     int old=dist[j],start=pos[j];
     int cost=diag+(key.charAt(i-1)==page.charAt(j-1)?0:1),s=from;
     if(old+1<cost){cost=old+1;s=start;}
     if(dist[j-1]+1<cost){cost=dist[j-1]+1;s=pos[j-1];}
     dist[j]=cost;pos[j]=s;diag=old;from=start;
    }
   }
   int best=0;
   for(int j=1;j<=n;j++)if(dist[j]<dist[best])best=j;
   if(dist[best]<=limit||(backed&&dist[best]<=Math.min(12,Math.max(1,m*2/5)))){
    Hit candidate=new Hit(pos[best],best,dist[best],row,key);
    candidate.weigh(page);
    if(dist[best]<=limit||candidate.strength>0)all.add(candidate);
   }
  }
  for(Hit item:all)if(item.seen==null)item.weigh(page);
  all.sort(Comparator.comparingInt((Hit item)->-item.strength).thenComparingDouble(Hit::ratio).thenComparingInt(a->-a.key.length()));
  ArrayList<Hit> hits=new ArrayList<>();
  outer: for(Hit h:all){
   for(Hit seen:hits)if(h.start<seen.end&&seen.start<h.end)continue outer;
   hits.add(h);
  }
  hits.sort(Comparator.comparingInt(a->a.start));
  if(hits.isEmpty())return "未匹配到题目\n\n请让完整题干出现在屏幕上，再点小圆点。也可以手动框选题干。";
  StringBuilder out=new StringBuilder();
  for(int index=0;index<hits.size();index++){
   Hit h=hits.get(index);
   int end=index+1==hits.size()?n:hits.get(index+1).start;
   String options=page.substring(h.end,Math.max(h.end,end));
   if(out.length()>0)out.append("\n\n────────────\n\n");
   String mapped=Choices.display(h.row,options);
   if(h.errors!=0){
    if(h.conflict)out.append("题干关键词不同 · 请核对原题\n");
    else if(mapped.startsWith("当前选项"))out.append("四项内容匹配 · ");
    else if(mapped.startsWith("选项近似"))out.append("题干有差异 · ");
    else out.append("相似题 · 选项不足以确认\n");
   }
   out.append(mapped).append("\n\n").append(Bank.stem(h.row));
   if(h.errors!=0&&(h.conflict||mapped.startsWith("选项未确认")))out.append("\n\n屏幕读到的题干\n").append(h.seen);
  }
  return out.toString();
 }
}
