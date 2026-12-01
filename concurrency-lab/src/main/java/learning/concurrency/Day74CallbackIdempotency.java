package learning.concurrency;
import java.util.*;
public class Day74CallbackIdempotency { public static void main(String[] a){Set<String> seen=new HashSet<>(); for(String id:new String[]{"job-1","job-1","job-2"})if(seen.add(id))System.out.println("处理回调="+id);else System.out.println("重复回调已忽略="+id);} }
