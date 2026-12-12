package com.myapp.myapp.repository;

import java.util.Optional;

import com.myapp.myapp.model.UserSession;
import org.springframework.data.jpa.repository.JpaRepository;
import org.springframework.stereotype.Repository;

@Repository
public interface UserSessionRepository extends JpaRepository<UserSession, Long> {
    Optional<UserSession> findByRefreshTokenHash(String refreshTokenHash);

    void deleteByUserId(Long userId);
}

