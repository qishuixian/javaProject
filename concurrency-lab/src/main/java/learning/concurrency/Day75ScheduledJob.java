package learning.concurrency;
import java.util.concurrent.*;
public class Day75ScheduledJob { public static void main(String[] a)throws Exception{ScheduledExecutorService e=Executors.newSingleThreadScheduledExecutor(); e.schedule(()->System.out.println("任务入口执行一次，重复触发可用业务幂等保护"),100,TimeUnit.MILLISECONDS); e.shutdown();e.awaitTermination(1,TimeUnit.SECONDS);} }
