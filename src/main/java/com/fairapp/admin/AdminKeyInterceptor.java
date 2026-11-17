package com.fairapp.admin;

import java.io.IOException;
import java.nio.charset.StandardCharsets;
import java.security.MessageDigest;

import org.springframework.beans.factory.annotation.Value;
import org.springframework.http.MediaType;
import org.springframework.stereotype.Component;
import org.springframework.web.servlet.HandlerInterceptor;

import jakarta.servlet.http.HttpServletRequest;
import jakarta.servlet.http.HttpServletResponse;

/**
 * Protects /api/admin/** with a shared secret sent as the X-Admin-Key header.
 * The key comes from app.admin.api-key (env ADMIN_API_KEY). If no key is configured, the admin API is disabled.
 * This is a simple stop-gap until organiser login exists.
 */
@Component
public class AdminKeyInterceptor implements HandlerInterceptor {

	static final String HEADER = "X-Admin-Key";

	private final byte[] expectedKey;

	public AdminKeyInterceptor(@Value("${app.admin.api-key:}") String apiKey) {
		this.expectedKey = apiKey == null ? new byte[0] : apiKey.trim().getBytes(StandardCharsets.UTF_8);
	}

	@Override
	public boolean preHandle(HttpServletRequest request, HttpServletResponse response, Object handler)
			throws IOException {
		if (expectedKey.length == 0) {
			return reject(response, HttpServletResponse.SC_FORBIDDEN, "Admin API is disabled: set ADMIN_API_KEY");
		}
		String given = request.getHeader(HEADER);
		// Constant-time comparison, so the key can't be guessed from response timing.
		if (given == null || !MessageDigest.isEqual(expectedKey, given.getBytes(StandardCharsets.UTF_8))) {
			return reject(response, HttpServletResponse.SC_UNAUTHORIZED, "Missing or wrong " + HEADER + " header");
		}
		return true;
	}

	private static boolean reject(HttpServletResponse response, int status, String message) throws IOException {
		response.setStatus(status);
		response.setContentType(MediaType.APPLICATION_JSON_VALUE);
		response.getWriter().write("{\"status\":" + status + ",\"error\":\"" + message + "\"}");
		return false;
	}
}
