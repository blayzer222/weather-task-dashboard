package com.example.weathertaskbackend.repository;

import com.example.weathertaskbackend.model.VerificationToken;
import com.example.weathertaskbackend.model.VerificationToken.Purpose;
import jakarta.persistence.LockModeType;
import org.springframework.data.jpa.repository.JpaRepository;
import org.springframework.data.jpa.repository.Lock;

import java.util.Optional;

public interface VerificationTokenRepository extends JpaRepository<VerificationToken, Long> {

    @Lock(LockModeType.PESSIMISTIC_WRITE)
    Optional<VerificationToken> findByTokenAndPurpose(String token, Purpose purpose);
}