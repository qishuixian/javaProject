package learning.concurrency;
import java.util.concurrent.atomic.AtomicReference;
public class Day76BatchSnapshot { public static void main(String[] a){AtomicReference<String> visible=new AtomicReference<>("batch-1"); String writing="batch-2"; System.out.println("写入中查询="+visible.get()); visible.set(writing); System.out.println("提交后查询="+visible.get());} }
