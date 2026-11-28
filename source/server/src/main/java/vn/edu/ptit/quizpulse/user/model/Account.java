package vn.edu.ptit.quizpulse.user.model;

public record Account(long id, String username, String passwordHash, Role role) {
    public enum Role { USER, ADMIN }
}
