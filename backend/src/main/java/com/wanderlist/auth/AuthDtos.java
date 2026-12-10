package com.wanderlist.auth;

import com.wanderlist.user.User;
import jakarta.validation.constraints.Email;
import jakarta.validation.constraints.NotBlank;
import jakarta.validation.constraints.Pattern;
import jakarta.validation.constraints.Size;
import java.util.UUID;

/** Request and response bodies of the auth API. */
public final class AuthDtos {

    private AuthDtos() {}

    public record RegisterRequest(
            @NotBlank(message = "Email is required.")
            @Email(message = "Enter a valid email address.")
            @Size(max = 254, message = "Email is too long.")
            String email,

            @NotBlank(message = "Handle is required.")
            @Pattern(regexp = "^[A-Za-z0-9_]{3,30}$",
                    message = "Use 3 to 30 letters, numbers or underscores.")
            String handle,

            @NotBlank(message = "Name is required.")
            @Size(max = 80, message = "Name is too long.")
            String displayName,

            @NotBlank(message = "Password is required.")
            @Size(min = 8, max = 72, message = "Use 8 to 72 characters.")
            String password) {
    }

    public record LoginRequest(
            @NotBlank(message = "Email is required.") String email,
            @NotBlank(message = "Password is required.") String password) {
    }

    /** The signed-in user's own account. Contains private fields (email): never use for public views. */
    public record CurrentUserResponse(
            UUID id, String email, String handle, String displayName, String bio, boolean profilePublic) {
        public static CurrentUserResponse from(User user) {
            return new CurrentUserResponse(user.getId(), user.getEmail(), user.getHandle(), user.getDisplayName(),
                    user.getBio(), user.isProfilePublic());
        }
    }

    /** Answer to "who am I?"; {@code user} is null when signed out. */
    public record SessionResponse(boolean authenticated, CurrentUserResponse user) {
        public static SessionResponse anonymous() {
            return new SessionResponse(false, null);
        }

        public static SessionResponse of(User user) {
            return new SessionResponse(true, CurrentUserResponse.from(user));
        }
    }
}
