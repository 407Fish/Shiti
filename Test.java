package cn.potatofish.shiti;
class Test {
 public static void main(String[] args)throws Exception{
 String raw=new String(java.nio.file.Files.readAllBytes(java.nio.file.Paths.get("recognized.txt")),"UTF-8");
 String row=Bank.draft(raw);
 System.out.println(row);
 check(Bank.answer(row).contains("项目生命周期的最初阶段"));
 check(Bank.search("识别需求在项目生命周期中处于",row).contains("原题答案   A"));
 check(Bank.search("按教材表述，识别需球在项目生命周期中处于",row).contains("相似题"));
 check(Bank.search("不相关的问题",row).contains("没有找到"));
 check(Bank.rows(row+"\n---\n"+Bank.sample).length==2);
 check(Bank.answer(Bank.draft("测试题目\n选择答案：A  正确答案：B")).equals("B"));
 check(Bank.answer(Bank.draft("测试题目\n选择答案：A")).equals(""));
 check(Bank.answer(Bank.draft("测试题目\n正确答案：A、C")).equals("AC"));
 System.out.println("OK");
 }
 static void check(boolean b){if(!b)throw new AssertionError();}
}
