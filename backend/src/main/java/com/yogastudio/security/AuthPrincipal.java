package com.yogastudio.security;

import com.yogastudio.modules.auth.Permission;
import com.yogastudio.modules.auth.User;
import org.springframework.security.core.GrantedAuthority;
import org.springframework.security.core.authority.SimpleGrantedAuthority;
import org.springframework.security.core.userdetails.UserDetails;

import java.util.*;

public class AuthPrincipal implements UserDetails {
    private final Long id;
    private final String email;
    private final String fullName;
    private final String role;
    private final String status;
    private final String passwordHash;
    private final List<GrantedAuthority> authorities;

    public AuthPrincipal(Long id, String email, String role) {
        this.id = id;
        this.email = email;
        this.fullName = email;
        this.role = role;
        this.status = "ACTIVE";
        this.passwordHash = "";
        this.authorities = List.of(new SimpleGrantedAuthority("ROLE_" + role));
    }

    public AuthPrincipal(User user) {
        this.id = user.getId();
        this.email = user.getEmail();
        this.fullName = user.getFullName();
        this.role = user.getRoleCode();
        this.status = user.getStatus();
        this.passwordHash = user.getPasswordHash();

        List<GrantedAuthority> list = new ArrayList<>();
        list.add(new SimpleGrantedAuthority("ROLE_" + this.role));
        if (user.getRole() != null && user.getRole().getPermissions() != null) {
            for (Permission p : user.getRole().getPermissions()) {
                list.add(new SimpleGrantedAuthority("PERM_" + p.getCode()));
            }
        }
        this.authorities = Collections.unmodifiableList(list);
    }

    public Long getId() { return id; }
    public String getEmail() { return email; }
    public String getFullName() { return fullName; }
    public String getRole() { return role; }

    @Override
    public Collection<? extends GrantedAuthority> getAuthorities() { return authorities; }

    @Override
    public String getPassword() { return passwordHash; }

    @Override
    public String getUsername() { return email; }

    @Override
    public boolean isAccountNonLocked() { return !"LOCKED".equalsIgnoreCase(status); }

    @Override
    public boolean isEnabled() { return "ACTIVE".equalsIgnoreCase(status); }
}
