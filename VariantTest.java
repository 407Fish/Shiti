package cn.potatofish.shiti;
import java.util.*;
class VariantTest {
 static void check(boolean b,String detail){if(!b)throw new Error(detail);}
 public static void main(String[] args){
  String bank=Seed.data;String[] rows=Bank.rows(bank);
  int good=0,weak=0,fail=0;
  for(String row:rows){
   String key=Bank.norm(Bank.stem(row));int mid=key.length()/2;
   String[] parts=row.split("\n");String ans=parts[5].substring(3);
   String choices="",expected="";
   for(int j=0;j<4;j++){
    int at=3-j;
    choices+="\n"+(char)(65+j)+"）"+parts[1+at].substring(2);
    if(ans.contains(""+(char)(65+at)))expected+=(char)(65+j);
   }
   String query=key.substring(0,mid)+"误"+key.substring(mid+1);
   String got=Auto.scan(query+choices,bank);
   if(got.contains("当前选项   "+expected+"\n")&&got.contains(Bank.stem(row))&&!got.contains("────")){
    good++;if(got.startsWith("题干关键词"))weak++;
   }else {fail++;if(fail<4)System.out.println(query+" -> "+got);}
  }
  System.out.println("single substitutions with reversed choices "+good+" warnings "+weak+" failed "+fail);
  String original=rows[145+58],confused=original.replace("缺点","优点");
  String result=Auto.scan(confused,bank);
  check(result.contains("题干关键词不同")&&result.contains("缺点")&&result.contains("当前选项   CD"),result);
  int w=800,h=1200;int[] a=new int[w*h];Arrays.fill(a,245);
  for(int r=0;r<h;r++)a[r*w]=0;
  for(int r=100;r<130;r++)Arrays.fill(a,r*w+50,r*w+250,30);
  boolean[] line=Lines.project(a,w,h,false,false);
  for(int i=0;i<h;i++)check(line[i]==(i>=100&&i<130),"border");
  check(fail==0,"miss");
 }
}
