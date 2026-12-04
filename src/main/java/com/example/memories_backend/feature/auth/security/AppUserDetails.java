package com.example.memories_backend.feature.auth.security;

import java.time.OffsetDateTime;
import java.util.ArrayList;
import java.util.Collection;
import java.util.List;
import java.util.UUID;

import org.springframework.security.core.GrantedAuthority;
import org.springframework.security.core.authority.SimpleGrantedAuthority;
import org.springframework.security.core.userdetails.UserDetails;

import com.example.memories_backend.feature.auth.entity.Role;
import com.example.memories_backend.feature.auth.entity.User;

/**
 * Immutable snapshot of a User, used as the authenticated principal.
 * {@code getUsername()} is the login email; {@code username()} is the public handle, maybe null.
 */
public record AppUserDetails(UUID id, String email, String username, String displayName,
		String passwordHash, Role role, boolean enabled, OffsetDateTime localCreatedAt,
		OffsetDateTime localUpdatedAt) implements UserDetails {

	/** Granted only once a handle is claimed. Check with hasAuthority, not hasRole. */
	public static final String SOCIAL_AUTHORITY = "SOCIAL";

	public AppUserDetails(User user) {
		this(user.getId(), user.getEmail(), user.getUsername(), user.getDisplayName(),
				user.getPasswordHash(), user.getRole(), user.isEnabled(),
				user.getLocalCreatedAt(), user.getLocalUpdatedAt());
	}

	/** Returns the login identifier, i.e. the email. */
	@Override
	public String getUsername() {
		return this.email;
	}

	/** Returns the BCrypt digest, which DaoAuthenticationProvider compares on every request. */
	@Override
	public String getPassword() {
		return this.passwordHash;
	}

	/** Returns ROLE_&lt;role&gt;, plus SOCIAL when a handle is set. */
	@Override
	public Collection<? extends GrantedAuthority> getAuthorities() {
		List<GrantedAuthority> authorities = new ArrayList<>(2);
		// "ROLE_" is prepended here and only here.
		authorities.add(new SimpleGrantedAuthority("ROLE_" + this.role.name()));
		if (this.username != null) {
			authorities.add(new SimpleGrantedAuthority(SOCIAL_AUTHORITY));
		}
		return List.copyOf(authorities);
	}

	@Override
	public boolean isEnabled() {
		return this.enabled;
	}

	@Override
	public boolean isAccountNonExpired() {
		return true;
	}

	@Override
	public boolean isAccountNonLocked() {
		return true;
	}

	@Override
	public boolean isCredentialsNonExpired() {
		return true;
	}

	/** Masks the hash; the generated toString would print it. */
	@Override
	public String toString() {
		return "AppUserDetails[id=" + this.id + ", email=" + this.email + ", username="
				+ this.username + "]";
	}
}
