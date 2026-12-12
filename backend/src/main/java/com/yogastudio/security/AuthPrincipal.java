package com.yogastudio.security;

import org.springframework.security.core.GrantedAuthority;
import org.springframework.security.core.authority.SimpleGrantedAuthority;
import org.springframework.security.core.userdetails.UserDetails;

import java.util.ArrayList;
import java.util.Collection;
import java.util.List;

public class AuthPrincipal implements UserDetails {

    private final Long id;
    private final String email;
    private final String role;
    private final String status;
    private final Collection<? extends GrantedAuthority> authorities;

    public AuthPrincipal(Long id, String email, String role) {
        this(id, email, role, "ACTIVE", List.of(new SimpleGrantedAuthority("ROLE_" + role)));
    }

    public AuthPrincipal(Long id, String email, String role, String status, Collection<? extends GrantedAuthority> authorities) {
        this.id = id;
        this.email = email;
        this.role = role;
        this.status = status;
        this.authorities = new ArrayList<>(authorities);
    }

    public Long getId() { return id; }
    public String getEmail() { return email; }
    public String getRole() { return role; }

    @Override public Collection<? extends GrantedAuthority> getAuthorities() { return authorities; }
    @Override public String getPassword() { return ""; }
    @Override public String getUsername() { return email; }
    @Override public boolean isAccountNonExpired() { return true; }
    @Override public boolean isAccountNonLocked() { return !"LOCKED".equalsIgnoreCase(status); }
    @Override public boolean isCredentialsNonExpired() { return true; }
    @Override public boolean isEnabled() { return !"LOCKED".equalsIgnoreCase(status); }
}
