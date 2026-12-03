package vn.edu.ptit.quizpulse.security.model;

/** Internal identity obtained from an authenticated session or a server-issued guest cookie. */
public record ClientIdentity(Kind kind, String key) {
    public enum Kind { USER, GUEST }
    public static ClientIdentity user(long id) { return new ClientIdentity(Kind.USER, Long.toString(id)); }
    public static ClientIdentity guest(String id) { return new ClientIdentity(Kind.GUEST, id); }
    public Long accountId() { return kind == Kind.USER ? Long.parseLong(key) : null; }
}
