package com.wanderlist.auth;

import com.wanderlist.auth.AuthDtos.LoginRequest;
import com.wanderlist.auth.AuthDtos.RegisterRequest;
import com.wanderlist.auth.AuthDtos.SessionResponse;
import com.wanderlist.user.User;
import com.wanderlist.user.UserService;
import jakarta.servlet.http.HttpServletRequest;
import jakarta.servlet.http.HttpServletResponse;
import jakarta.validation.Valid;
import org.springframework.http.HttpStatus;
import org.springframework.security.authentication.AuthenticationManager;
import org.springframework.security.authentication.UsernamePasswordAuthenticationToken;
import org.springframework.security.core.Authentication;
import org.springframework.security.core.annotation.AuthenticationPrincipal;
import org.springframework.web.bind.annotation.GetMapping;
import org.springframework.web.bind.annotation.PostMapping;
import org.springframework.web.bind.annotation.RequestBody;
import org.springframework.web.bind.annotation.RequestMapping;
import org.springframework.web.bind.annotation.ResponseStatus;
import org.springframework.web.bind.annotation.RestController;

/**
 * Registration, login and session lookup. Logout is handled by Spring Security
 * at {@code POST /api/v1/auth/logout} (see SecurityConfig).
 */
@RestController
@RequestMapping("/api/v1/auth")
public class AuthController {

    private final UserService userService;
    private final AuthenticationManager authenticationManager;
    private final SessionLogin sessionLogin;

    public AuthController(UserService userService, AuthenticationManager authenticationManager, SessionLogin sessionLogin) {
        this.userService = userService;
        this.authenticationManager = authenticationManager;
        this.sessionLogin = sessionLogin;
    }

    /** Public. Also the place where the SPA first receives its CSRF cookie. */
    @GetMapping("/session")
    public SessionResponse session(@AuthenticationPrincipal AuthenticatedUser principal) {
        if (principal == null) {
            return SessionResponse.anonymous();
        }
        return SessionResponse.of(userService.get(principal.id()));
    }

    @PostMapping("/register")
    @ResponseStatus(HttpStatus.CREATED)
    public SessionResponse register(@Valid @RequestBody RegisterRequest body,
                                    HttpServletRequest request, HttpServletResponse response) {
        User user = userService.register(body.email(), body.handle(), body.displayName(), body.password());
        AuthenticatedUser principal = new AuthenticatedUser(user.getId(), null);
        sessionLogin.start(UsernamePasswordAuthenticationToken.authenticated(principal, null, principal.getAuthorities()),
                request, response);
        return SessionResponse.of(user);
    }

    @PostMapping("/login")
    public SessionResponse login(@Valid @RequestBody LoginRequest body,
                                 HttpServletRequest request, HttpServletResponse response) {
        Authentication authentication = authenticationManager.authenticate(
                UsernamePasswordAuthenticationToken.unauthenticated(body.email(), body.password()));
        sessionLogin.start(authentication, request, response);
        AuthenticatedUser principal = (AuthenticatedUser) authentication.getPrincipal();
        return SessionResponse.of(userService.get(principal.id()));
    }
}
