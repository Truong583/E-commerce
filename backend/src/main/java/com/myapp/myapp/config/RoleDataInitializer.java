package com.myapp.myapp.config;

import com.myapp.myapp.model.Role;
import com.myapp.myapp.model.UserRole;
import com.myapp.myapp.repository.RoleRepository;
import lombok.RequiredArgsConstructor;
import org.springframework.boot.ApplicationArguments;
import org.springframework.boot.ApplicationRunner;
import org.springframework.stereotype.Component;
import org.springframework.transaction.annotation.Transactional;

@Component
@RequiredArgsConstructor
public class RoleDataInitializer implements ApplicationRunner {

    private final RoleRepository roleRepository;

    @Override
    @Transactional
    public void run(ApplicationArguments args) {
        ensureRole(UserRole.ADMIN, "System administrator and storefront owner");
        ensureRole(UserRole.CUSTOMER, "Authenticated customer able to manage cart and orders");
    }

    private void ensureRole(UserRole code, String description) {
        if (roleRepository.findByCode(code).isEmpty()) {
            Role role = new Role();
            role.setCode(code);
            role.setDescription(description);
            roleRepository.save(role);
        }
    }
}

