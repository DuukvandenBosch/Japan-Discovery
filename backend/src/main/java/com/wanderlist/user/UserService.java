package com.wanderlist.user;

import com.wanderlist.common.ConflictException;
import com.wanderlist.common.NotFoundException;
import java.nio.charset.StandardCharsets;
import java.util.Locale;
import java.util.UUID;
import org.springframework.dao.DataIntegrityViolationException;
import org.springframework.security.crypto.password.PasswordEncoder;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;

@Service
public class UserService {

    /** BCrypt only uses the first 72 bytes of a password; longer ones are rejected. */
    static final int MAX_PASSWORD_BYTES = 72;

    private final UserRepository users;
    private final PasswordEncoder passwordEncoder;

    public UserService(UserRepository users, PasswordEncoder passwordEncoder) {
        this.users = users;
        this.passwordEncoder = passwordEncoder;
    }

    public static String normalizeEmail(String email) {
        return email.trim().toLowerCase(Locale.ROOT);
    }

    public static String normalizeHandle(String handle) {
        return handle.trim().toLowerCase(Locale.ROOT);
    }

    @Transactional
    public User register(String email, String handle, String displayName, String rawPassword) {
        String normalizedEmail = normalizeEmail(email);
        String normalizedHandle = normalizeHandle(handle);

        if (rawPassword.getBytes(StandardCharsets.UTF_8).length > MAX_PASSWORD_BYTES) {
            throw new IllegalArgumentException("Password is too long.");
        }
        if (users.existsByEmail(normalizedEmail)) {
            throw new ConflictException("An account with this email already exists.");
        }
        if (users.existsByHandle(normalizedHandle)) {
            throw new ConflictException("This handle is already taken.");
        }

        User user = new User(normalizedEmail, normalizedHandle, displayName.trim(), passwordEncoder.encode(rawPassword));
        try {
            return users.saveAndFlush(user);
        } catch (DataIntegrityViolationException e) {
            // Lost a race with a concurrent registration for the same email or handle.
            throw new ConflictException("An account with this email or handle already exists.");
        }
    }

    @Transactional(readOnly = true)
    public User get(UUID id) {
        return users.findById(id).orElseThrow(() -> new NotFoundException("User not found."));
    }
}
