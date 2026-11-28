package vn.edu.ptit.quizpulse.user.repository;

import java.sql.PreparedStatement;
import java.sql.Statement;
import java.util.Optional;
import org.springframework.dao.DuplicateKeyException;
import org.springframework.jdbc.core.JdbcTemplate;
import org.springframework.jdbc.core.RowMapper;
import org.springframework.jdbc.support.GeneratedKeyHolder;
import org.springframework.stereotype.Repository;
import vn.edu.ptit.quizpulse.user.model.Account;

@Repository
public class AccountRepository {
    private static final RowMapper<Account> MAPPER = (rs, n) -> new Account(
        rs.getLong("id"), rs.getString("username"), rs.getString("password_hash"),
        Account.Role.valueOf(rs.getString("role")));
    private final JdbcTemplate jdbc;

    public AccountRepository(JdbcTemplate jdbc) { this.jdbc = jdbc; }

    public Optional<Account> findByUsername(String username) {
        return jdbc.query("SELECT id,username,password_hash,role FROM users WHERE username=?", MAPPER, username)
            .stream().findFirst();
    }

    public Optional<Account> findById(long id) {
        return jdbc.query("SELECT id,username,password_hash,role FROM users WHERE id=?", MAPPER, id)
            .stream().findFirst();
    }

    public Account insert(String username, String passwordHash, Account.Role role) {
        GeneratedKeyHolder key = new GeneratedKeyHolder();
        jdbc.update(connection -> {
            PreparedStatement ps = connection.prepareStatement(
                "INSERT INTO users(username,password_hash,role) VALUES(?,?,?)", Statement.RETURN_GENERATED_KEYS);
            ps.setString(1, username);
            ps.setString(2, passwordHash);
            ps.setString(3, role.name());
            return ps;
        }, key);
        return findById(java.util.Objects.requireNonNull(key.getKey()).longValue()).orElseThrow();
    }
}
