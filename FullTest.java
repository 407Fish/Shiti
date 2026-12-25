package cn.potatofish.shiti;
import java.nio.file.*;
class FullTest {
 public static void main(String[] args)throws Exception{
  String[] rows=Bank.rows(Seed.data);int ok=0,skip=0;
  for(int f:new int[]{1,5,6,7}){
   String[] blocks=new String(Files.readAllBytes(Paths.get(f+".txt")),"UTF-8").split("选择答案");
   for(int z=0;z<blocks.length-1;z++){
    int idx=f==1?85+z:f==5?z:f==6?25+z+(z>=29?2:0):145+z+(z>=36?3:0)+(z>=43?2:0)+(z>=50?2:0);
    String got=Auto.scan(blocks[z],Seed.data);
    String target=rows[idx].split("答案：")[1];
    if(got.contains("选项未确认")){skip++;System.out.println("skip "+f+" "+z);}
    else if(!got.contains("   "+target+"\n"))throw new Error(got);
    else ok++;
   }
  }
  System.out.println("OCR mapped="+ok+" text only="+skip);
  for(int i=0;i<rows.length;i+=5){
   StringBuilder page=new StringBuilder(); String[] expected=new String[5];
   for(int j=0;j<5;j++){
    String[] lines=rows[i+j].split("\n");
    page.append(lines[0]).append("\n");
    String a="";
    for(int x=0;x<4;x++){
     int orig=(x+j+1)%4;
     page.append((char)(65+x)).append(" ").append(lines[orig+1].substring(2)).append("\n");
     if(lines[5].contains(""+(char)(65+orig)))a+=(char)(65+x);
    }
    expected[j]=a;
   }
   String[] result=Auto.scan(page.toString(),Seed.data).split("\n\n────────────\n\n");
   if(result.length!=5)throw new Error("count "+i);
   for(int j=0;j<5;j++)if(!result[j].startsWith("当前选项   "+expected[j]+"\n"))throw new Error(i+" "+result[j]);
  }
  System.out.println("41 consecutive five-question groups passed");
 }
}
