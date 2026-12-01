package learning.concurrency;
public class Day77PublishRecovery { public static void main(String[] a){String visible="v1"; try{System.out.println("写入"+visible+"数据..."); throw new RuntimeException("模拟中途失败");}catch(Exception e){System.out.println("失败批次记录，继续可见版本="+visible);} visible="v2"; System.out.println("完整写入后原子切换到="+visible);} }
