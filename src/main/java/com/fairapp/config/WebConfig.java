package com.fairapp.config;

import org.springframework.beans.factory.annotation.Value;
import org.springframework.context.annotation.Configuration;
import org.springframework.web.servlet.config.annotation.CorsRegistry;
import org.springframework.web.servlet.config.annotation.InterceptorRegistry;
import org.springframework.web.servlet.config.annotation.WebMvcConfigurer;

import com.fairapp.admin.AdminKeyInterceptor;

@Configuration
public class WebConfig implements WebMvcConfigurer {

	private final String[] allowedOrigins;
	private final AdminKeyInterceptor adminKeyInterceptor;

	public WebConfig(@Value("${app.cors.allowed-origins}") String[] allowedOrigins,
			AdminKeyInterceptor adminKeyInterceptor) {
		this.allowedOrigins = allowedOrigins;
		this.adminKeyInterceptor = adminKeyInterceptor;
	}

	/** Lets the frontend (a different origin during development) call the public API from the browser. */
	@Override
	public void addCorsMappings(CorsRegistry registry) {
		registry.addMapping("/api/**")
				.allowedOrigins(allowedOrigins)
				.allowedMethods("GET");
	}

	/** Admin endpoints require the X-Admin-Key header. */
	@Override
	public void addInterceptors(InterceptorRegistry registry) {
		registry.addInterceptor(adminKeyInterceptor).addPathPatterns("/api/admin/**");
	}
}
