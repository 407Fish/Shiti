package cn.potatofish.shiti;
import java.nio.file.*;
class Replay {
 public static void main(String[] args)throws Exception{
  String[] rows=Bank.rows(Seed.data);
  int count=0;
  for(int f:new int[]{1,5,6,7}){
   String[] blocks=new String(Files.readAllBytes(Paths.get(f+".txt")),"UTF-8").split("选择答案");
   for(int i=0;i<blocks.length-1;i+=3){
    StringBuilder page=new StringBuilder();StringBuilder expected=new StringBuilder();
    for(int z=i;z<Math.min(i+3,blocks.length-1);z++){
     int idx=f==1?85+z:f==5?z:f==6?25+z+(z>=29?2:0):145+z+(z>=36?3:0)+(z>=43?2:0)+(z>=50?2:0);
     page.append(blocks[z]);
     expected.append(Bank.stem(rows[idx])).append("\n");
    }
    String result=Auto.scan(page.toString(),Seed.data);
    int prev=-1;
    for(String stem:expected.toString().split("\n")){
     int at=result.indexOf(stem);
     if(at<=prev)throw new Error(f+" "+i+" "+stem);
     prev=at;count++;
    }
   }
  }
  System.out.println(count+" ordered OCR matches");
 }
}
