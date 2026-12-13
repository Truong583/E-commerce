package com.myapp.myapp.repository;

import java.util.Optional;

import com.myapp.myapp.model.Role;
import com.myapp.myapp.model.UserRole;
import org.springframework.data.jpa.repository.JpaRepository;
import org.springframework.stereotype.Repository;

@Repository
public interface RoleRepository extends JpaRepository<Role, Long> {
    Optional<Role> findByCode(UserRole code);
}

