package learning.concurrency;
public class Day94Refactor { public static void main(String[] a){String input=" alice ";System.out.println("重构前后结果一致="+validate(input).equals(validate(input))+"；结果="+validate(input));} static String validate(String x){return x==null||x.trim().isEmpty()?"INVALID":"OK";} }
