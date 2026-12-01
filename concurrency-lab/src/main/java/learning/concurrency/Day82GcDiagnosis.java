package learning.concurrency;
import java.util.*;
public class Day82GcDiagnosis { public static void main(String[] a){List<byte[]> keep=new ArrayList<>(); for(int i=0;i<20;i++)keep.add(new byte[1024*1024]); System.out.println("持续引用对象="+keep.size()+"MB；可用内存="+Runtime.getRuntime().freeMemory()/1024/1024+"MB");} }
