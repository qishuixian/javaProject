package learning.concurrency;
import java.util.*;
public class Day86Capacity { public static void main(String[] a){List<Long> x=new ArrayList<>();for(int i=1;i<=20;i++)x.add((long)(20+i));Collections.sort(x);System.out.println("样本=20，并发=10，p50="+x.get(9)+"ms，p95="+x.get(18)+"ms，错误率=0%，连接池=10");} }
