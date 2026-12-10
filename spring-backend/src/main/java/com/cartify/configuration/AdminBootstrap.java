package com.cartify.configuration;

import com.cartify.services.AccountService;
import org.springframework.beans.factory.annotation.Value;
import org.springframework.boot.ApplicationRunner;
import org.springframework.context.annotation.*;

@Configuration
public class AdminBootstrap {
    @Bean
    ApplicationRunner adminAccount(AccountService accounts,
            @Value("${cartify.admin-email}") String email, @Value("${cartify.admin-password}") String password) {
        return args -> accounts.bootstrapAdmin(email, password);
    }
}
