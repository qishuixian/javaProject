package learning.concurrency;
public class Day90ReleaseRollback { public static void main(String[] a){String v="v1";System.out.println("当前版本="+v+"；兼容旧接口=true");System.out.println("发布 v2，发现异常，执行回滚");v="v1";System.out.println("回滚完成，当前版本="+v+"；数据变更采用向后兼容策略");} }
