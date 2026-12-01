package learning.concurrency;
import java.util.*;
public class Day79MessageRetry { public static void main(String[] a){Set<String> done=new HashSet<>(); for(String id:new String[]{"m1","m1","m2"}){if(done.add(id))System.out.println("消费成功="+id);else System.out.println("重复消费，按幂等规则跳过="+id);}} }
