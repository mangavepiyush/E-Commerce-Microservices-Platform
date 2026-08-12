package com.piyushmangave.userservice.configs;

import com.piyushmangave.userservice.models.Role;
import com.piyushmangave.userservice.repositories.RoleRepository;
import org.springframework.boot.CommandLineRunner;
import org.springframework.context.annotation.Bean;
import org.springframework.context.annotation.Configuration;
import org.springframework.kafka.core.KafkaTemplate;
import org.springframework.security.crypto.bcrypt.BCryptPasswordEncoder;

@Configuration
public class MyBeans {

    @Bean
    public BCryptPasswordEncoder getBCryptPasswordEncoder() {
        return new BCryptPasswordEncoder();
    }


    @Bean
    CommandLineRunner initializeRoles(RoleRepository roleRepository) {
        return args -> {

            if (roleRepository.findByRole("ROLE_USER").isEmpty()) {
                Role userRole = new Role();
                userRole.setRole("ROLE_USER");
                roleRepository.save(userRole);
            }

            if (roleRepository.findByRole("ROLE_ADMIN").isEmpty()) {
                Role adminRole = new Role();
                adminRole.setRole("ROLE_ADMIN");
                roleRepository.save(adminRole);
            }
        };
    }
}
