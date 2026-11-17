package com.fairapp.admin;

import static org.assertj.core.api.Assertions.assertThat;

import org.junit.jupiter.api.Test;
import org.springframework.mock.web.MockHttpServletRequest;
import org.springframework.mock.web.MockHttpServletResponse;

class AdminKeyInterceptorTest {

	@Test
	void correctKeyIsAllowed() throws Exception {
		var request = new MockHttpServletRequest();
		request.addHeader("X-Admin-Key", "secret-123");
		assertThat(new AdminKeyInterceptor("secret-123").preHandle(request, new MockHttpServletResponse(), null))
				.isTrue();
	}

	@Test
	void missingOrWrongKeyIsUnauthorized() throws Exception {
		var interceptor = new AdminKeyInterceptor("secret-123");

		var noHeader = new MockHttpServletResponse();
		assertThat(interceptor.preHandle(new MockHttpServletRequest(), noHeader, null)).isFalse();
		assertThat(noHeader.getStatus()).isEqualTo(401);

		var wrong = new MockHttpServletRequest();
		wrong.addHeader("X-Admin-Key", "guess");
		var wrongResponse = new MockHttpServletResponse();
		assertThat(interceptor.preHandle(wrong, wrongResponse, null)).isFalse();
		assertThat(wrongResponse.getStatus()).isEqualTo(401);
	}

	@Test
	void noConfiguredKeyDisablesTheAdminApi() throws Exception {
		var request = new MockHttpServletRequest();
		request.addHeader("X-Admin-Key", "");
		var response = new MockHttpServletResponse();
		assertThat(new AdminKeyInterceptor("").preHandle(request, response, null)).isFalse();
		assertThat(response.getStatus()).isEqualTo(403);
	}
}
