package vn.edu.ptit.quizpulse.user.repository.entity;

import jakarta.persistence.Column;
import jakarta.persistence.Entity;
import jakarta.persistence.EnumType;
import jakarta.persistence.Enumerated;
import jakarta.persistence.GeneratedValue;
import jakarta.persistence.GenerationType;
import jakarta.persistence.Id;
import jakarta.persistence.Table;
import vn.edu.ptit.quizpulse.user.model.Account;

@Entity
@Table(name = "users")
public class AccountEntity {
    @Id
    @GeneratedValue(strategy = GenerationType.IDENTITY)
    private Long id;

    @Column(nullable = false, length = 40)
    private String username;

    @Column(name = "password_hash", nullable = false, length = 100)
    private String passwordHash;

    @Enumerated(EnumType.STRING)
    @Column(nullable = false, length = 12)
    private Account.Role role;

    protected AccountEntity() { }

    public AccountEntity(String username, String passwordHash, Account.Role role) {
        this.username = username;
        this.passwordHash = passwordHash;
        this.role = role;
    }

    public Account toAccount() {
        return new Account(id, username, passwordHash, role);
    }
}
