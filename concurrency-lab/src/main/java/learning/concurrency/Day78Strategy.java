package learning.concurrency;
import java.util.*;
public class Day78Strategy { interface Sync{String run();} public static void main(String[] a){Map<String,Sync> m=new HashMap<>();m.put("student",()->"同步学生数据");m.put("course",()->"同步课程数据");for(String k:new String[]{"student","course"})System.out.println(m.get(k).run());} }
