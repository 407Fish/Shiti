package cn.potatofish.shiti;
class Check{
 public static void main(String[] args)throws Exception{ String old=new String(java.nio.file.Files.readAllBytes(java.nio.file.Paths.get(args[0])),"UTF-8"); if(Bank.rows(Bank.merge(old)).length!=205) throw new Error("upgrade");
  String data=Bank.merge(Bank.sample);
  if(Bank.rows(data).length!=205||Bank.rows(Bank.merge("自定义题目\n答案：C")).length!=206)throw new Error();
  for(String row:Bank.rows(data)){
   String result=Bank.search(row.split("\n")[0],data);
   if(!result.startsWith("题干匹配")||!result.contains("原题答案   "+Bank.answer(row))||Bank.answer(row).split("\n").length!=row.split("答案：")[1].length()+1)throw new Error(row);
  }
  for(String row:Seed.pending)if(!Bank.search(row.split("\n")[0],data).startsWith("待核对"))throw new Error(row);
  System.out.println("205 matches, 0 warnings, migration passed");
 }
}

