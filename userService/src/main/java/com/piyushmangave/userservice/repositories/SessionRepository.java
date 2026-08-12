package com.piyushmangave.userservice.repositories;

import com.piyushmangave.userservice.models.Session;
import org.springframework.data.jpa.repository.JpaRepository;

import java.util.Optional;

public interface SessionRepository extends JpaRepository<Session, Long> {
    Session save(Session session);

    Optional<Session> findByToken(String token);

    void deleteByToken(String token);
}
