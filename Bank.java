package cn.potatofish.shiti;
import java.util.*;
import java.util.regex.*;
class Bank {
 static final String sample="按教材表述，识别需求在项目生命周期中处于（ ）。\nA 项目生命周期的最初阶段\nB 项目生命周期的收尾阶段\nC 项目计划批准之后的执行阶段\nD 项目验收完成之后的评价阶段\n答案：A";
 static String[] rows(String raw){return raw.trim().isEmpty()?new String[0]:raw.trim().split("\\s*\\n---\\s*\\n?");}
 static String stem(String s){
  return s.split("(?m)^\\s*[AＡ][.．、）):：\\s]|单选题|多选题|本题|得分|选择答案|正确答案|答案[:：]",2)[0].replaceFirst("^\\s*\\d+[.．、]\\s*","").trim();
 }
 static String norm(String s){return java.text.Normalizer.normalize(s,java.text.Normalizer.Form.NFKC).toLowerCase(Locale.ROOT).replaceAll("[^\\p{L}\\p{N}+*/=<>−-]","");}
 static String draft(String raw){
  StringBuilder b=new StringBuilder();
  for(String part:raw.split("(?m)(?<=\\n)(?=\\d+[．.、])")){
   if(part.trim().isEmpty())continue;
   Matcher m=Pattern.compile("正确答案\\s*[:：]?\\s*([A-Ha-h](?:[ 、,，]*[A-Ha-h])*|正确|错误|√|×)").matcher(part);
   String ans=m.find()?m.group(1).toUpperCase(Locale.ROOT).replaceAll("[ 、,，]",""):"";
   String q=part.split("选择答案|正确答案",2)[0].replaceAll("(?m)[（(]?(单选题|多选题|判断题|得分).*","").replaceFirst("^\\s*\\d+[.．、]\\s*","").trim();
   if(b.length()>0)b.append("\n---\n");
   b.append(q).append("\n答案：").append(ans);
  }
  return b.toString();
 }
 static String answer(String row){
  int i=row.lastIndexOf("答案："); if(i<0)return "";
  String a=row.substring(i+3).trim();
  if(!a.matches("[A-H]+"))return a;
  StringBuilder out=new StringBuilder();
  for(char c:a.toCharArray()){
   Matcher m=Pattern.compile("(?m)^\\s*"+c+"[.．、）):： \\t]*(.+)$").matcher(row.substring(0,i));
   if(m.find())out.append("\n").append(c).append("  ").append(m.group(1));
  }
  return a+out;
 }
 static double score(String a,String b){
  if(a.length()<2||b.length()<2)return 0;
  if(a.equals(b))return 1;
  String s=a.length()<b.length()?a:b,t=s==a?b:a;
  if(s.length()>=2&&t.contains(s))return .45+.54*s.length()/t.length();
  int n=0;for(int i=1;i<s.length();i++)if(t.contains(s.substring(i-1,i+1)))n++;
  return Math.min(.98,2.0*n/(a.length()+b.length()-2));
 }
 static String patch46(String old){
  Set<String> total=new LinkedHashSet<>(Arrays.asList(rows(old.replace("\r",""))));
  if(!total.remove(Seed.old46))return old;
  total.add(Seed.fixed46);
  return String.join("\n---\n",total);
 }
 static String merge(String old){
  Set<String> total=new LinkedHashSet<>(Arrays.asList(rows(old.replace("\r",""))));
  total.remove(sample);total.removeAll(Arrays.asList(Seed.replaced));
  Collections.addAll(total,rows(Seed.data));
  return String.join("\n---\n",total);
 }
 static String search(String query,String raw){
  String key=norm(stem(query));
  if(key.length()<2)return "识别内容太少，请重新框选题干。";
  TreeMap<Double,List<String>> hits=new TreeMap<>(Collections.reverseOrder());
  for(String row:rows(raw)){
   double d=score(key,norm(stem(row)));
   if(d>=.42)hits.computeIfAbsent(d,k->new ArrayList<>()).add(row);
  }
  double best=hits.isEmpty()?0:hits.firstKey();
  String uncertain=null;
  for(String line:Seed.pending){
   double sim=score(key,norm(line.split("\n")[0]));
   if(sim>=.55&&sim>best){best=sim;uncertain=line;}
  }
  if(uncertain!=null)return "待核对 · 原图内容不完整或错位\n"+uncertain;
  if(hits.isEmpty())return "没有找到相关题目，请重选或补充题库。";
  StringBuilder out=new StringBuilder(); int count=0;
  for(double d:hits.keySet())for(String r:hits.get(d)){
   if(count++==3)return out.toString();
   out.append(count==1?"":"\n\n").append(d==1?"题干匹配":"相似题 · 请核对").append("    ").append(Math.min(d==1?100:99,Math.round(d*100))).append("%\n原题答案   ").append(answer(r)).append("\n").append(r.substring(0,r.lastIndexOf("答案：")).trim());
  }
  return out.toString();
 }
}

