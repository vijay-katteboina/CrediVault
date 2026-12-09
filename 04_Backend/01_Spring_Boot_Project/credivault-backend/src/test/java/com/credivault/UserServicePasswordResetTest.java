package com.credivault;

import com.credivault.entity.User;
import com.credivault.event.PasswordResetEmailEvent;
import com.credivault.repository.PasswordResetTokenRepository;
import com.credivault.repository.UserRepository;
import com.credivault.service.UserService;
import org.junit.jupiter.api.Test;
import org.springframework.context.ApplicationEventPublisher;
import org.springframework.security.crypto.password.PasswordEncoder;

import java.util.List;
import java.util.Optional;

import static org.junit.jupiter.api.Assertions.assertDoesNotThrow;
import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertNotNull;
import static org.mockito.ArgumentMatchers.any;
import static org.mockito.Mockito.mock;
import static org.mockito.Mockito.verify;
import static org.mockito.Mockito.when;

class UserServicePasswordResetTest {

    @Test
    void publishesResetEmailOnlyAfterCreatingTheToken() {
        UserRepository userRepository = mock(UserRepository.class);
        PasswordResetTokenRepository tokenRepository =
                mock(PasswordResetTokenRepository.class);
        PasswordEncoder passwordEncoder = mock(PasswordEncoder.class);
        ApplicationEventPublisher eventPublisher =
                mock(ApplicationEventPublisher.class);

        User user = new User();
        user.setUserId(1L);
        user.setEmail("user@example.test");

        when(userRepository.findByEmail(user.getEmail()))
                .thenReturn(Optional.of(user));
        when(tokenRepository
                .findAllByUser_UserIdAndUsedAtIsNull(1L))
                .thenReturn(List.of());

        UserService userService = new UserService(
                userRepository,
                tokenRepository,
                passwordEncoder,
                eventPublisher
        );

        assertDoesNotThrow(
                () -> userService.requestPasswordReset(user.getEmail())
        );

        verify(tokenRepository).save(any());
        var eventCaptor =
                org.mockito.ArgumentCaptor.forClass(
                        PasswordResetEmailEvent.class
                );
        verify(eventPublisher).publishEvent(eventCaptor.capture());
        assertEquals(user.getEmail(), eventCaptor.getValue().recipientEmail());
        assertNotNull(eventCaptor.getValue().rawToken());
    }

    @Test
    void doesNotPublishResetEmailWhenAccountDoesNotExist() {
        UserRepository userRepository = mock(UserRepository.class);
        PasswordResetTokenRepository tokenRepository =
                mock(PasswordResetTokenRepository.class);
        PasswordEncoder passwordEncoder = mock(PasswordEncoder.class);
        ApplicationEventPublisher eventPublisher =
                mock(ApplicationEventPublisher.class);

        when(userRepository.findByEmail("missing@example.test"))
                .thenReturn(Optional.empty());

        UserService userService = new UserService(
                userRepository,
                tokenRepository,
                passwordEncoder,
                eventPublisher
        );

        userService.requestPasswordReset("missing@example.test");

        org.mockito.Mockito.verifyNoInteractions(eventPublisher);
    }
}
