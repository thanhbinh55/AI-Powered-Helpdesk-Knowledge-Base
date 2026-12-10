package vn.edu.hcmus.helpdesk.identity.infrastructure;

import lombok.RequiredArgsConstructor;
import lombok.extern.slf4j.Slf4j;
import org.springframework.beans.factory.annotation.Value;
import org.springframework.boot.ApplicationArguments;
import org.springframework.boot.ApplicationRunner;
import org.springframework.boot.autoconfigure.condition.ConditionalOnBean;
import org.springframework.security.crypto.password.PasswordEncoder;
import org.springframework.stereotype.Component;
import org.springframework.transaction.annotation.Transactional;
import vn.edu.hcmus.helpdesk.common.security.UserRole;
import vn.edu.hcmus.helpdesk.identity.domain.User;
import vn.edu.hcmus.helpdesk.identity.port.UserPrincipalPort;

import java.time.Instant;

/**
 * Seeds the initial ADMIN account from server environment configuration if no ADMIN exists yet
 * (Template 2 Section 4.1 — V1 Flyway notes).
 */
@Slf4j
@Component
@ConditionalOnBean(UserPrincipalPort.class)
@RequiredArgsConstructor
public class AdminBootstrapRunner implements ApplicationRunner {

    private final UserRepository userRepository;
    private final PasswordEncoder passwordEncoder;

    @Value("${app.bootstrap.admin.email:admin@clarune.vn}")
    private String adminEmail;

    @Value("${app.bootstrap.admin.password:}")
    private String adminPassword;

    @Value("${app.bootstrap.admin.full-name:Quản trị viên Clarune}")
    private String adminFullName;

    @Override
    @Transactional
    public void run(ApplicationArguments args) {
        if (userRepository.existsByRole(UserRole.ADMIN)) {
            return;
        }
        String normalizedEmail = User.normalizeEmail(adminEmail);
        if (normalizedEmail.isBlank() || adminPassword == null || adminPassword.length() < 8) {
            log.warn("Skipping initial ADMIN bootstrap: set BOOTSTRAP_ADMIN_PASSWORD (>= 8 chars) to seed the initial admin.");
            return;
        }
        if (userRepository.existsByEmailIgnoreCase(normalizedEmail)) {
            log.warn("Cannot bootstrap initial ADMIN because email {} is already used.", normalizedEmail);
            return;
        }
        User admin = User.createAdmin(
                normalizedEmail,
                passwordEncoder.encode(adminPassword),
                adminFullName,
                Instant.now()
        );
        userRepository.save(admin);
        log.info("Bootstrapped initial ADMIN account: {}", normalizedEmail);
    }
}
