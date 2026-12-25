package cn.potatofish.shiti;
import java.nio.file.*;
class AutoTest{
 public static void main(String[] args)throws Exception{
  String[] rows=Bank.rows(Seed.data);
  for(int i=0;i<rows.length;i++){
   String q=Bank.stem(rows[i]);int mid=q.length()/2;
   if(!Auto.scan(q,Seed.data).startsWith("选项未确认"))throw new Error("incomplete "+i); String got=Auto.scan("15:23\n"+(i+1)+". "+q.substring(0,mid)+"\n"+q.substring(mid)+" 单选题 本题1分\n"+rows[i].split("\n",2)[1],Seed.data);
   if(!got.contains(q)||!got.startsWith("当前选项   "+rows[i].split("答案：")[1]+"\n")||got.contains("──"))throw new Error(i+" "+got);
  }
  System.out.println(rows.length+" wrapped stems OK");
  if(!Auto.scan("15:23 屏幕共享中 搜索",Seed.data).startsWith("未匹配"))throw new Error();
  if(!Auto.scan("按教材表述，识别需球在项目生命周期中处于",Seed.data).startsWith("相似题"))throw new Error();
  int[] first={85,0,25,145};int j=0;
  for(String file:args){
   String text=new String(Files.readAllBytes(Paths.get(file)),"UTF-8");
   int count=0,index=first[j++];
   String[] blocks=text.split("选择答案");
   for(int i=0;i<blocks.length-1;i+=3){
    StringBuilder page=new StringBuilder();
    for(int z=i;z<Math.min(i+3,blocks.length-1);z++)page.append(blocks[z]);
    String got=Auto.scan(page.toString(),Seed.data);
    count+=got.startsWith("未匹配")?0:got.split("────────────").length;
    if(i==0&&!got.contains(Bank.stem(rows[index])))throw new Error(got);
   }
   System.out.println(file+" "+count+" hits");
  }
 }
}

