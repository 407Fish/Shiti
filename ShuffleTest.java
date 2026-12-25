package cn.potatofish.shiti;
import java.util.*;
class ShuffleTest {
 public static void main(String[] args){
  int total=0,failed=0;
  for(String r:Bank.rows(Seed.data)){
   String[] lines=r.split("\n");String a=lines[5].substring(3);
   for(int x=0;x<256;x++){
    String page="",ans="";int bits=0;
    for(int i=0;i<4;i++){
     int j=(x>>(2*i))&3;
     bits|=1<<j;
     page+=(char)(65+i)+" "+lines[j+1].substring(2)+"\n";
     if(a.contains(""+(char)(65+j)))ans+=(char)(65+i);
    }
    if(bits!=15)continue;
    total++;
    String got=Choices.display(r,Bank.norm("单选题 本题1分 "+page));
    if(!got.startsWith("当前选项   "+ans+"\n")){
     if(failed++<5)System.out.println(lines[0]+page+got);
    }
   }
  }
  System.out.println(total+" permutations, failures "+failed);
  if(failed!=0)throw new Error();
 }
}
