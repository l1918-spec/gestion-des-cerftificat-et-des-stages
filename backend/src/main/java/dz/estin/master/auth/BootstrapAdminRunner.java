package dz.estin.master.auth;

import dz.estin.master.common.util.Text;
import dz.estin.master.config.AppProperties;
import java.time.Clock;
import org.slf4j.Logger;
import org.slf4j.LoggerFactory;
import org.springframework.boot.ApplicationArguments;
import org.springframework.boot.ApplicationRunner;
import org.springframework.core.annotation.Order;
import org.springframework.security.crypto.password.PasswordEncoder;
import org.springframework.stereotype.Component;
import org.springframework.transaction.annotation.Transactional;

@Component
@Order(0)
public class BootstrapAdminRunner implements ApplicationRunner {

    private static final Logger log = LoggerFactory.getLogger(BootstrapAdminRunner.class);

    private final UserAccountRepository users;
    private final PasswordEncoder passwordEncoder;
    private final AppProperties properties;
    private final Clock clock;

    public BootstrapAdminRunner(UserAccountRepository users, PasswordEncoder passwordEncoder,
                                AppProperties properties, Clock clock) {
        this.users = users;
        this.passwordEncoder = passwordEncoder;
        this.properties = properties;
        this.clock = clock;
    }

    @Override
    @Transactional
    public void run(ApplicationArguments args) {
        String email = Text.normalizeEmail(Text.clean(properties.bootstrap().adminEmail()));
        String password = properties.bootstrap().adminPassword();
        if (email == null || Text.isBlank(password) || users.existsByEmailIgnoreCase(email)) {
            return;
        }
        UserAccount admin = new UserAccount(email, passwordEncoder.encode(password), Role.SUPER_ADMIN,
                AccountStatus.ACTIVE, null);
        admin.activate(clock.instant());
        users.save(admin);
        log.info("Bootstrap super administrator account created");
    }
}
