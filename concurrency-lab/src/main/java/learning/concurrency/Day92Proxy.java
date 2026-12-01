package learning.concurrency;
import java.lang.reflect.*;
public class Day92Proxy { interface Service{String hello(String n);} public static void main(String[] a){Service s=(Service)Proxy.newProxyInstance(Day92Proxy.class.getClassLoader(),new Class[]{Service.class},(o,m,x)->{System.out.println("进入拦截器：记录日志/事务");return "你好，"+x[0];});System.out.println(s.hello("Java"));} }
