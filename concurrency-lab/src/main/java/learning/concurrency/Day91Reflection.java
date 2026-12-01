package learning.concurrency;
import java.lang.annotation.*; import java.lang.reflect.*;
public class Day91Reflection { @Retention(RetentionPolicy.RUNTIME) @interface Required{} static class User{@Required String name;} public static void main(String[] a)throws Exception{Field f=User.class.getDeclaredField("name");System.out.println("字段="+f.getName()+"，注解存在="+f.isAnnotationPresent(Required.class));} }
