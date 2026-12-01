package learning.concurrency;
import java.util.*;
public class Day97WriteDelivery { public static void main(String[] a){Set<String> done=new HashSet<>();for(String id:new String[]{"audit-1","audit-1"})System.out.println(done.add(id)?"写入成功："+id:"重复提交已忽略："+id);System.out.println("异常时事务回滚");} }
