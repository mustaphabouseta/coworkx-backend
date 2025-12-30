package ma.coworkx.config;

import ma.coworkx.user.Role;
import ma.coworkx.user.User;
import ma.coworkx.user.UserRepository;
import org.springframework.boot.CommandLineRunner;
import org.springframework.security.crypto.password.PasswordEncoder;
import org.springframework.stereotype.Component;

import lombok.RequiredArgsConstructor;

@Component
@RequiredArgsConstructor
public class DataInitializer implements CommandLineRunner {

    private final UserRepository userRepository;
    private final PasswordEncoder passwordEncoder;

    @Override
    public void run(String... args) {
        // Create admin user if not exists
        // Credentials: admin@coworkx.com / admin123
        if (!userRepository.existsByEmail("admin@coworkx.com")) {
            User admin = User.builder()
                    .name("Admin")
                    .email("admin@coworkx.com")
                    .password(passwordEncoder.encode("admin123"))
                    .role(Role.ROLE_ADMIN)
                    .build();
            userRepository.save(admin);
            System.out.println("✅ Default admin user created: admin@coworkx.com / admin123");
        }

        // Create test user if not exists
        // Credentials: user@coworkx.com / user123
        if (!userRepository.existsByEmail("user@coworkx.com")) {
            User user = User.builder()
                    .name("Test User")
                    .email("user@coworkx.com")
                    .password(passwordEncoder.encode("user123"))
                    .role(Role.ROLE_USER)
                    .build();
            userRepository.save(user);
            System.out.println("✅ Default test user created: user@coworkx.com / user123");
        }
    }
}
