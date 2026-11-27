package learning.boot.day52;

public final class ScopeIdentity {
    public static final String ATTRIBUTE = "learning.boot.day52.identity";
    private final long teacherId;
    private final boolean administrator;
    public ScopeIdentity(long teacherId, boolean administrator) {
        this.teacherId = teacherId; this.administrator = administrator;
    }
    public long getTeacherId() { return teacherId; }
    public boolean isAdministrator() { return administrator; }
}
