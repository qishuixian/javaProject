package learning.concurrency;
import java.util.*;
public class Day93Collections { public static void main(String[] a){Map<String,Integer> m=new HashMap<>();m.put("A",1);m.put("B",2);System.out.println("HashMap 查询="+m.get("A")+"，扩容会重新分配桶；并发场景使用 ConcurrentHashMap");} }
