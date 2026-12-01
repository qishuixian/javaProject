package learning.concurrency;
public class Day81JvmMemory { static class User { byte[] data=new byte[1024]; } public static void main(String[] a){User u=new User(); System.out.println("对象已分配；堆最大="+Runtime.getRuntime().maxMemory()/1024/1024+"MB；类= "+u.getClass().getName());} }
