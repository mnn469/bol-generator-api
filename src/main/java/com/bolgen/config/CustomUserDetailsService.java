package com.bolgen.config;

import com.bolgen.repository.CompanyUserRepository;
import com.bolgen.repository.UserRepository;
import lombok.RequiredArgsConstructor;
import org.springframework.security.core.authority.SimpleGrantedAuthority;
import org.springframework.security.core.userdetails.User;
import org.springframework.security.core.userdetails.UserDetails;
import org.springframework.security.core.userdetails.UserDetailsService;
import org.springframework.security.core.userdetails.UsernameNotFoundException;
import org.springframework.stereotype.Service;

import java.util.List;

@Service
@RequiredArgsConstructor
public class CustomUserDetailsService implements UserDetailsService {

    private final UserRepository userRepository;
    private final CompanyUserRepository companyUserRepository;

    @Override
    public UserDetails loadUserByUsername(String email) throws UsernameNotFoundException {
        com.bolgen.entity.User user = userRepository.findByEmail(email)
                .orElseThrow(() -> new UsernameNotFoundException("User not found: " + email));

        // Load all roles this user has across all companies
        // A user with ADMIN role in any company gets ROLE_ADMIN authority
        List<SimpleGrantedAuthority> authorities = companyUserRepository
                .findByUserId(user.getId())
                .stream()
                .map(cu -> new SimpleGrantedAuthority("ROLE_" + cu.getRole().name()))
                .distinct()
                .toList();

        // Fallback: if user has no company assignments yet, give basic USER role
        if (authorities.isEmpty()) {
            authorities = List.of(new SimpleGrantedAuthority("ROLE_USER"));
        }

        return User.builder()
                .username(user.getEmail())
                .password(user.getPasswordHash())
                .authorities(authorities)
                .build();
    }
}
