package com.wanderlist.auth;

import com.wanderlist.user.UserRepository;
import com.wanderlist.user.UserService;
import org.springframework.security.core.userdetails.UserDetails;
import org.springframework.security.core.userdetails.UserDetailsService;
import org.springframework.security.core.userdetails.UsernameNotFoundException;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;

/** Looks users up by email for password login. */
@Service
public class AppUserDetailsService implements UserDetailsService {

    private final UserRepository users;

    public AppUserDetailsService(UserRepository users) {
        this.users = users;
    }

    @Override
    @Transactional(readOnly = true)
    public UserDetails loadUserByUsername(String email) {
        return users.findByEmail(UserService.normalizeEmail(email))
                .map(user -> new AuthenticatedUser(user.getId(), user.getPasswordHash()))
                .orElseThrow(() -> new UsernameNotFoundException("Unknown email"));
    }
}
