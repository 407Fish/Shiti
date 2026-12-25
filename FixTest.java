package cn.potatofish.shiti;
import java.nio.file.*;
class FixTest {
 static void check(boolean ok){if(!ok)throw new AssertionError();}
 static String read(String file)throws Exception{return new String(Files.readAllBytes(Paths.get(file)),"UTF-8");}
 public static void main(String[] args)throws Exception{
  String old=read(args[0]),correct=read(args[1]).replace("\r","").trim();
  check(correct.equals(Seed.data));
  String custom="我的自定义问题\n答案：测试";
  String upgraded=Bank.patch46(old);
  check(Bank.rows(upgraded).length==205&&!upgraded.contains(Seed.old46)&&upgraded.contains(Seed.fixed46));
  check(Bank.patch46(upgraded).equals(upgraded));
  check(Bank.patch46(custom).equals(custom));
  check(Bank.patch46(Seed.old46+"\n---\n"+custom).contains(custom));
  check(Bank.merge(old).equals(upgraded));
  String r=Bank.rows(Seed.data)[192];
  check(Bank.answer(r).startsWith("D\nD  通常由项目经理主持或召集"));
  for(int size:new int[]{640,720,800}){
   String t=read("new"+size+".txt");check(!t.contains("正确答案"));
   check(Auto.scan(t,upgraded).startsWith("当前选项   C\nC  注重想出的主意数量，而不是质量"));
   String[] lines=t.split("\n");int offset=lines.length-4;
   int count=0;
   for(int v=0;v<256;v++){
    int bits=0;char letter='?';String page=t.substring(0,t.lastIndexOf(lines[offset]));
    for(int j=0;j<4;j++){
     int ix=(v>>(2*j))&3;bits|=1<<ix;
     if(ix==2)letter=(char)(65+j);
     page+=(char)(65+j)+" "+lines[offset+ix].replaceFirst("^[ABCD][） .、]*","")+"\n";
    }
    if(bits!=15)continue;
    String got=Auto.scan(page,upgraded);
    check(got.startsWith("当前选项   "+letter+"\n"+letter+"  注重想出的主意数量，而不是质量"));
    count++;
   }
   check(count==24);
   System.out.println("OCR "+size+"px: C + 24 orders OK");
  }
 }
}
