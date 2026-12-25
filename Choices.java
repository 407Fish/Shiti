package cn.potatofish.shiti;
import java.util.*;
import java.util.regex.*;
final class Choices {
 static final Pattern OPT=Pattern.compile("(?m)^([A-D])[.．、）):： \\t]+(.+)$");
 static String display(String row,String page){
  String ans=row.substring(row.lastIndexOf("答案：")+3).trim();
  if(!ans.matches("[A-D]+"))return "题库记录   "+Bank.answer(row);
  String[] text=new String[4],key=new String[4];
  Matcher m=OPT.matcher(row);
  while(m.find()){
   int i=m.group(1).charAt(0)-65;text[i]=m.group(2).trim();key[i]=Bank.norm(text[i]);
  }
  StringBuilder fallback=new StringBuilder("选项未确认 · 请按内容选择");
  for(char c:ans.toCharArray()){
   String t=text[c-65];if(t==null)return "题库原序   "+ans+"（缺少选项文字，无法换算）";
   fallback.append("\n• ").append(t);
  }
  for(String k:key)if(k==null||k.isEmpty())return fallback.toString();
  Integer[] order={0,1,2,3};
  Arrays.sort(order,(a,b)->key[b].length()-key[a].length());
  int[] starts=new int[4],ends=new int[4];
  String rest=page.split("选择答案|正确答案|题目解析",2)[0];
  boolean fuzzy=false;
  for(int i:order){
   String k=key[i];int l=rest.indexOf(k),r=l+k.length();
   if(l<0){
    if(k.length()<8||k.length()>160)return fallback.toString();
    int[] hit=near(rest,k);
    if(hit==null)return fallback.toString();
    l=hit[0];r=hit[1];fuzzy=true;
   }
   starts[i]=l;ends[i]=r;
   char[] mask=rest.toCharArray();Arrays.fill(mask,l,r,'#');rest=new String(mask);
  }
  Arrays.sort(order,Comparator.comparingInt(i->starts[i]));
  StringBuilder letters=new StringBuilder(),lines=new StringBuilder();
  for(int j=0;j<4;j++){
   int i=order[j];
   int gap=starts[i]-(j==0?0:ends[order[j-1]]);
   if(gap<0||gap>(j==0?45:9))return fallback.toString();
   char label=(char)('A'+j);
   if(ans.indexOf((char)('A'+i))>=0){
    letters.append(label);lines.append("\n").append(label).append("  ").append(text[i]);
   }
  }
  return (fuzzy?"选项近似 · 请核对   ":"当前选项   ")+letters+lines.toString();
 }
 static int[] near(String s,String k){
  int[] d=new int[k.length()+1],start=new int[d.length];
  for(int i=0;i<d.length;i++)d[i]=i;
  int best=Math.min(3,k.length()/8)+1,l=-1,r=0;
  for(int j=1;j<=s.length();j++){
   int prev=d[0],at=start[0];start[0]=j;
   for(int i=1;i<d.length;i++){
    int old=d[i],from=start[i];
    if(s.charAt(j-1)=='#'){d[i]=i;start[i]=j;}
    else{
     d[i]=prev+(s.charAt(j-1)==k.charAt(i-1)?0:1);start[i]=at;
     if(old+1<d[i]){d[i]=old+1;start[i]=from;}
     if(d[i-1]+1<d[i]){d[i]=d[i-1]+1;start[i]=start[i-1];}
    }
    prev=old;at=from;
   }
   if(d[k.length()]<best){best=d[k.length()];l=start[k.length()];r=j;}
  }
  return l<0?null:new int[]{l,r};
 }
}
