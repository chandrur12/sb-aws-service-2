package com.example.security;

import java.security.Principal;

public class UserPrincipal implements Principal {

	private final String username;
	private final String role;

	public UserPrincipal(String username, String role) {
		this.username = username;
		this.role = role;
	}

	@Override
	public String getName() {
		return username;
	}

	public String getRole() {
		return role;
	}

}
