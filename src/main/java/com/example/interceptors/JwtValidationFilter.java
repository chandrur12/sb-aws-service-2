package com.example.interceptors;

import java.io.IOException;
import java.security.Principal;

import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.http.HttpEntity;
import org.springframework.http.HttpHeaders;
import org.springframework.http.HttpMethod;
import org.springframework.http.HttpStatus;
import org.springframework.http.ResponseEntity;
import org.springframework.stereotype.Component;
import org.springframework.web.client.RestTemplate;
import org.springframework.web.filter.OncePerRequestFilter;

import com.example.dto.TokenValidationResponse;
import com.example.security.UserPrincipal;

import jakarta.servlet.FilterChain;
import jakarta.servlet.ServletException;
import jakarta.servlet.http.HttpServletRequest;
import jakarta.servlet.http.HttpServletRequestWrapper;
import jakarta.servlet.http.HttpServletResponse;

@Component
public class JwtValidationFilter extends OncePerRequestFilter {

	@Autowired
	private RestTemplate restTemplate;

	@Override
	protected void doFilterInternal(HttpServletRequest request, HttpServletResponse response, FilterChain filterChain)
			throws ServletException, IOException {

		String authHeader = request.getHeader(HttpHeaders.AUTHORIZATION);

		if (authHeader == null || !authHeader.startsWith("Bearer ")) {
			response.setStatus(HttpStatus.UNAUTHORIZED.value());
			response.getWriter().write("Missing or invalid Authorization header");
			return;
		}

		try {
			HttpHeaders headers = new HttpHeaders();
			headers.set(HttpHeaders.AUTHORIZATION, authHeader);
			HttpEntity<Void> entity = new HttpEntity<>(headers);

			ResponseEntity<TokenValidationResponse> authResponse = restTemplate.exchange(
					"http://sb-auth-service/auth/validate", HttpMethod.GET, entity, TokenValidationResponse.class);
			System.out.println("authResponse: " + authResponse);

			TokenValidationResponse body = authResponse.getBody();
			if (authResponse.getStatusCode() == HttpStatus.OK && body != null && body.isValid()) {
				UserPrincipal userPrincipal = new UserPrincipal(body.getUsername(), body.getRole());

				// Wrap request so Spring MVC natively injects UserPrincipal into your
				// Controller
				HttpServletRequest wrappedRequest = new HttpServletRequestWrapper(request) {
					@Override
					public Principal getUserPrincipal() {
						return userPrincipal;
					}
				};

				filterChain.doFilter(wrappedRequest, response);
				return;
			}

			response.setStatus(HttpStatus.UNAUTHORIZED.value());
		} catch (Exception e) {
			e.printStackTrace();
			System.err.println("Token validation failed: " + e.getMessage());
			response.setStatus(HttpStatus.UNAUTHORIZED.value());
			response.getWriter().write("Token validation failed: " + e.getMessage());
		}
	}
}
