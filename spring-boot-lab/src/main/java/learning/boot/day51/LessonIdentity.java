package learning.boot.day51;

// 身份由服务端凭据映射产生，不从查询参数或 JSON 反序列化。
public final class LessonIdentity {
    public static final String ATTRIBUTE = "learning.boot.day51.identity";
    private final long teacherId;
    public LessonIdentity(long teacherId) { this.teacherId = teacherId; }
    public long getTeacherId() { return teacherId; }
}
