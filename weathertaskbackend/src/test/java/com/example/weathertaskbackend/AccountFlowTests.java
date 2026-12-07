package com.example.weathertaskbackend;

import com.example.weathertaskbackend.controller.AccountController;
import com.example.weathertaskbackend.controller.AuthController;
import com.example.weathertaskbackend.model.Account;
import com.example.weathertaskbackend.model.VerificationToken;
import com.example.weathertaskbackend.model.VerificationToken.Purpose;
import com.example.weathertaskbackend.repository.AccountRepository;
import com.example.weathertaskbackend.repository.VerificationTokenRepository;
import com.example.weathertaskbackend.security.JwtService;
import com.example.weathertaskbackend.service.MailService;
import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.Test;
import org.springframework.http.MediaType;
import org.springframework.security.crypto.password.PasswordEncoder;
import org.springframework.test.web.servlet.MockMvc;
import org.springframework.test.web.servlet.setup.MockMvcBuilders;

import java.time.LocalDateTime;
import java.util.Optional;

import static org.mockito.Mockito.*;
import static org.springframework.test.web.servlet.request.MockMvcRequestBuilders.*;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.*;

class AccountFlowTests {

    private final AccountRepository accounts = mock(AccountRepository.class);
    private final VerificationTokenRepository tokens = mock(VerificationTokenRepository.class);
    private final PasswordEncoder encoder = mock(PasswordEncoder.class);
    private MockMvc mvc;

    @BeforeEach
    void setUp() {
        mvc = MockMvcBuilders.standaloneSetup(
                new AccountController(accounts),
                new AuthController(accounts, encoder, mock(JwtService.class), tokens, mock(MailService.class))
        ).build();
    }

    @Test
    void profileRemainsAccessibleWithTheSameAccountIdAfterEmailChange() throws Exception {
        Account account = new Account();
        account.setEmail("old@example.com");
        when(accounts.findById(7)).thenReturn(Optional.of(account));
        when(accounts.save(account)).thenReturn(account);

        mvc.perform(put("/api/account/me").requestAttr("accountId", 7)
                        .contentType(MediaType.APPLICATION_JSON)
                        .content("{\"email\":\" New@example.com \"}"))
                .andExpect(status().isOk())
                .andExpect(jsonPath("$.email").value("new@example.com"));

        mvc.perform(get("/api/account/me").requestAttr("accountId", 7))
                .andExpect(status().isOk())
                .andExpect(jsonPath("$.email").value("new@example.com"))
                .andExpect(jsonPath("$.password").doesNotExist());
    }

    @Test
    void resetAcceptsFormBodyAndOnlyConsumesPasswordResetTokens() throws Exception {
        Account account = new Account();
        VerificationToken reset = new VerificationToken();
        reset.setAccount(account);
        reset.setExpiresAt(LocalDateTime.now().plusMinutes(5));
        when(tokens.findByTokenAndPurpose("reset", Purpose.PASSWORD_RESET)).thenReturn(Optional.of(reset));
        when(encoder.encode("a+b&c")).thenReturn("hash");

        mvc.perform(get("/verify-email").param("token", "reset"))
                .andExpect(status().isBadRequest());
        mvc.perform(post("/reset-password")
                        .contentType(MediaType.APPLICATION_FORM_URLENCODED)
                        .content("token=verify&newPassword=a%2Bb%26c"))
                .andExpect(status().isBadRequest());
        verifyNoInteractions(accounts, encoder);

        mvc.perform(post("/reset-password")
                        .contentType(MediaType.APPLICATION_FORM_URLENCODED)
                        .content("token=reset&newPassword=a%2Bb%26c"))
                .andExpect(status().isOk());
        verify(accounts).save(account);
        verify(tokens).save(reset);
        org.junit.jupiter.api.Assertions.assertTrue(reset.isUsed());
        org.junit.jupiter.api.Assertions.assertEquals("hash", account.getPassword());
    }
}
