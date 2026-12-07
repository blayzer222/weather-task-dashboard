package com.example.weathertaskbackend.controller;

import io.swagger.v3.oas.annotations.tags.Tag;
import io.swagger.v3.oas.annotations.Operation;
import com.example.weathertaskbackend.dto.UpdateProfileRequest;
import com.example.weathertaskbackend.model.Account;
import com.example.weathertaskbackend.repository.AccountRepository;
import org.springframework.dao.DataIntegrityViolationException;
import org.springframework.http.HttpStatus;
import org.springframework.web.server.ResponseStatusException;

import java.util.Locale;
import org.springframework.web.bind.annotation.*;

@Tag(name = "Account", description = "Endpoints for user profile management")
@RestController
@RequestMapping("/api/account")
public class AccountController {

    private final AccountRepository accountRepository;
    public AccountController(AccountRepository accountRepository) {
        this.accountRepository = accountRepository;
    }

    @Operation(summary = "Get current user", description = "Returns the currently authenticated user profile")
    @GetMapping("/me")
    public Account getCurrentUser(@RequestAttribute Integer accountId) {
        return accountRepository.findById(accountId)
                .orElseThrow(() -> new ResponseStatusException(HttpStatus.UNAUTHORIZED, "Account not found"));
    }

     @Operation(summary = "Update current user", description = "Updates email, phone and avatar of the current user")
    @PutMapping("/me")
    public Account updateCurrentUser(
            @RequestAttribute Integer accountId,
            @RequestBody UpdateProfileRequest request
    ) {
        Account account = getCurrentUser(accountId);
        if (request.getEmail() == null || request.getEmail().isBlank()) {
            throw new ResponseStatusException(HttpStatus.BAD_REQUEST, "Email required");
        }

        account.setEmail(request.getEmail().trim().toLowerCase(Locale.ROOT));
        account.setPhone(request.getPhone());
        account.setAvatarUrl(request.getAvatarUrl());

        try {
            return accountRepository.save(account);
        } catch (DataIntegrityViolationException ex) {
            throw new ResponseStatusException(HttpStatus.CONFLICT, "Profile conflicts with stored data", ex);
        }
    }
}