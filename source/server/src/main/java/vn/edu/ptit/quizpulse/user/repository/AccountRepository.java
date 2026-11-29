package vn.edu.ptit.quizpulse.user.repository;

import java.sql.SQLException;
import java.util.Optional;
import org.springframework.dao.DataIntegrityViolationException;
import org.springframework.dao.DuplicateKeyException;
import org.springframework.stereotype.Repository;
import vn.edu.ptit.quizpulse.user.model.Account;
import vn.edu.ptit.quizpulse.user.repository.entity.AccountEntity;

@Repository
public class AccountRepository {
    private static final int MYSQL_DUPLICATE_ENTRY = 1062;

    private final AccountJpaRepository accounts;

    public AccountRepository(AccountJpaRepository accounts) {
        this.accounts = accounts;
    }

    public Optional<Account> findByUsername(String username) {
        return accounts.findByUsername(username).map(AccountEntity::toAccount);
    }

    public Optional<Account> findById(long id) {
        return accounts.findById(id).map(AccountEntity::toAccount);
    }

    public Account insert(String username, String passwordHash, Account.Role role) {
        try {
            return accounts.saveAndFlush(new AccountEntity(username, passwordHash, role)).toAccount();
        } catch (DataIntegrityViolationException ex) {
            // Keep the duplicate-key signal used by AccountService for HTTP 409.
            if (ex.getMostSpecificCause() instanceof SQLException sql
                    && sql.getErrorCode() == MYSQL_DUPLICATE_ENTRY) {
                throw new DuplicateKeyException(ex.getMessage(), ex);
            }
            throw ex;
        }
    }
}
