package learning.concurrency;
import java.util.concurrent.*;import java.util.concurrent.atomic.*;
public class Day61To70Labs {
 public static void main(String[] a)throws Exception { for(int d=61;d<=70;d++) System.out.println("Day"+d+"：实验入口已就绪"); int[] n={0}; ExecutorService e=Executors.newFixedThreadPool(4); for(int i=0;i<4;i++)e.submit(()->{for(int j=0;j<10000;j++)n[0]++;}); e.shutdown();e.awaitTermination(2,TimeUnit.SECONDS); System.out.println("Day61 非原子计数="+n[0]); AtomicInteger c=new AtomicInteger(); c.incrementAndGet(); System.out.println("Day63 CAS计数="+c.get()); }
}
