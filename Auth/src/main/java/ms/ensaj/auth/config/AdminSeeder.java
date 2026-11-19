package ms.ensaj.auth.config;

import ms.ensaj.auth.model.AppUser;
import ms.ensaj.auth.repository.AppUserRepository;
import org.slf4j.Logger;
import org.slf4j.LoggerFactory;
import org.springframework.beans.factory.annotation.Value;
import org.springframework.boot.ApplicationArguments;
import org.springframework.boot.ApplicationRunner;
import org.springframework.security.crypto.password.PasswordEncoder;
import org.springframework.stereotype.Component;

/**
 * Creates the default ADMIN account when the service starts.
 * The login comes from ADMIN_EMAIL / ADMIN_PASSWORD (root .env file or environment variables),
 * so no password is ever written in the code.
 * Runs on every start but only creates the admin if that email does not exist yet.
 */
@Component
public class AdminSeeder implements ApplicationRunner {

    private static final Logger log = LoggerFactory.getLogger(AdminSeeder.class);

    private final AppUserRepository users;
    private final PasswordEncoder passwordEncoder;
    private final String email;
    private final String password;
    private final String name;

    public AdminSeeder(AppUserRepository users,
                       PasswordEncoder passwordEncoder,
                       @Value("${admin.email:}") String email,
                       @Value("${admin.password:}") String password,
                       @Value("${admin.name:Admin}") String name) {
        this.users = users;
        this.passwordEncoder = passwordEncoder;
        this.email = email.trim().toLowerCase();
        this.password = password;
        this.name = name;
    }

    @Override
    public void run(ApplicationArguments args) {
        if (email.isBlank() || password.isBlank()) {
            log.warn("ADMIN_EMAIL / ADMIN_PASSWORD not set: no default admin account was created");
            return;
        }
        if (password.length() < 8) {
            log.warn("ADMIN_PASSWORD is shorter than 8 characters: default admin NOT created");
            return;
        }
        if (users.existsByEmailIgnoreCase(email)) {
            log.info("Default admin {} already exists", email);
            return;
        }
        AppUser admin = new AppUser(name, email, passwordEncoder.encode(password));
        admin.setRole("ADMIN");
        users.save(admin);
        log.info("Default admin account created: {}", email);
    }
}
