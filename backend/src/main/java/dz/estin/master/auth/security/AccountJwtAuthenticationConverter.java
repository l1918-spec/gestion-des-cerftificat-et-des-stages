package dz.estin.master.auth.security;

import dz.estin.master.auth.AccountStatus;
import dz.estin.master.auth.AuthenticatedUser;
import dz.estin.master.auth.UserAccount;
import dz.estin.master.auth.UserAccountRepository;
import java.util.List;
import java.util.UUID;
import org.springframework.core.convert.converter.Converter;
import org.springframework.security.authentication.AbstractAuthenticationToken;
import org.springframework.security.authentication.BadCredentialsException;
import org.springframework.security.authentication.UsernamePasswordAuthenticationToken;
import org.springframework.security.core.authority.SimpleGrantedAuthority;
import org.springframework.security.oauth2.jwt.Jwt;
import org.springframework.stereotype.Component;

@Component
public class AccountJwtAuthenticationConverter implements Converter<Jwt, AbstractAuthenticationToken> {

    private final UserAccountRepository userAccounts;

    public AccountJwtAuthenticationConverter(UserAccountRepository userAccounts) {
        this.userAccounts = userAccounts;
    }

    @Override
    public AbstractAuthenticationToken convert(Jwt jwt) {
        UUID accountId;
        try {
            accountId = UUID.fromString(jwt.getSubject());
        } catch (IllegalArgumentException | NullPointerException ex) {
            throw new BadCredentialsException("Invalid token subject");
        }
        UserAccount account = userAccounts.findByIdWithStudent(accountId)
                .filter(candidate -> candidate.getStatus() == AccountStatus.ACTIVE)
                .orElseThrow(() -> new BadCredentialsException("Account unavailable"));
        AuthenticatedUser principal = new AuthenticatedUser(
                account.getId(),
                account.getEmail(),
                account.getRole(),
                account.getStudent() == null ? null : account.getStudent().getId());
        return UsernamePasswordAuthenticationToken.authenticated(principal, jwt,
                List.of(new SimpleGrantedAuthority("ROLE_" + account.getRole().name())));
    }
}
