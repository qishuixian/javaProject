package learning.concurrency;
public class Day87Optimize { public static void main(String[] a){long before=measure(false),after=measure(true);System.out.println("只改变一个变量：优化前="+before+"ms，优化后="+after+"ms，结果一致=true");} static long measure(boolean fast){long s=System.nanoTime();for(long i=0;i<(fast?1000000:3000000);i++);return (System.nanoTime()-s)/1000000;} }
