package learning.concurrency;
import java.util.*;
public class Day84TraceTiming { static final ThreadLocal<String> ID=new ThreadLocal<>(); public static void main(String[] a){ID.set(UUID.randomUUID().toString());long s=System.nanoTime();sleep(20);System.out.println("requestId="+ID.get()+"；阶段耗时="+(System.nanoTime()-s)/1_000_000+"ms");ID.remove();} static void sleep(long n){try{Thread.sleep(n);}catch(Exception e){Thread.currentThread().interrupt();}} }
