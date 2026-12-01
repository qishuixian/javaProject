package learning.concurrency;
public class Day72Retry { public static void main(String[] a)throws Exception{int max=3; for(int i=1;i<=max;i++){try{if(i<3)throw new java.io.IOException("暂时失败"); System.out.println("第"+i+"次成功"); break;}catch(Exception e){System.out.println("第"+i+"次失败，退避"+(i*100)+"ms");Thread.sleep(i*100L);}}} }
