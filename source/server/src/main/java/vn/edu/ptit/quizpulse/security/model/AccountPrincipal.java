package vn.edu.ptit.quizpulse.security.model;

import java.util.Collection;
import java.util.List;
import org.springframework.security.core.GrantedAuthority;
import org.springframework.security.core.authority.SimpleGrantedAuthority;
import org.springframework.security.core.userdetails.UserDetails;
import vn.edu.ptit.quizpulse.user.model.Account;

public record AccountPrincipal(long id, String username, String password, Account.Role role) implements UserDetails {
    public static AccountPrincipal from(Account account) {
        return new AccountPrincipal(account.id(), account.username(), account.passwordHash(), account.role());
    }
    @Override public Collection<? extends GrantedAuthority> getAuthorities() {
        return List.of(new SimpleGrantedAuthority("ROLE_" + role.name()));
    }
    @Override public String getUsername() { return username; }
    @Override public String getPassword() { return password; }
}
