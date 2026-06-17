package com.hospinfo.config;

import com.hospinfo.model.Role;
import com.hospinfo.model.UserAccount;
import com.hospinfo.repository.UserAccountRepository;
import org.slf4j.Logger;
import org.slf4j.LoggerFactory;
import org.springframework.beans.factory.annotation.Value;
import org.springframework.boot.CommandLineRunner;
import org.springframework.context.annotation.Bean;
import org.springframework.context.annotation.Configuration;
import org.springframework.security.crypto.bcrypt.BCryptPasswordEncoder;

@Configuration
public class SeedData {
    private static final Logger log = LoggerFactory.getLogger(SeedData.class);

    @Bean
    CommandLineRunner seedUsers(UserAccountRepository users,
                                @Value("${app.seed.admin-contact}") String adminContact,
                                @Value("${app.seed.admin-password}") String adminPassword,
                                @Value("${app.seed.demo-doctor-contact}") String demoDoctorContact,
                                @Value("${app.seed.demo-doctor-password}") String demoDoctorPassword) {
        return args -> {
            BCryptPasswordEncoder encoder = new BCryptPasswordEncoder();
            createIfMissing(users, encoder, "Администратор HospInfo", adminContact, adminPassword, Role.ADMIN);
            createIfMissing(users, encoder, "Демо Врач", demoDoctorContact, demoDoctorPassword, Role.DOCTOR);
            log.info("seed data checked: admin={} demoDoctor={}", adminContact, demoDoctorContact);
        };
    }

    private void createIfMissing(UserAccountRepository users, BCryptPasswordEncoder encoder,
                                 String name, String contact, String password, Role role) {
        String normalized = contact.trim().toLowerCase();
        if (users.existsByContactIgnoreCase(normalized)) return;
        UserAccount user = new UserAccount();
        user.setFullName(name);
        user.setContact(normalized);
        user.setPasswordHash(encoder.encode(password));
        user.setRole(role);
        user.setEnabled(true);
        users.save(user);
    }
}