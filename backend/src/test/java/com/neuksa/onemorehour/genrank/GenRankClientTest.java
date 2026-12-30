package com.neuksa.onemorehour.genrank;

import static org.assertj.core.api.Assertions.assertThat;
import static org.assertj.core.api.Assertions.assertThatThrownBy;
import static org.springframework.test.web.client.match.MockRestRequestMatchers.anything;
import static org.springframework.test.web.client.match.MockRestRequestMatchers.header;
import static org.springframework.test.web.client.match.MockRestRequestMatchers.requestTo;
import static org.springframework.test.web.client.response.MockRestResponseCreators.withStatus;
import static org.springframework.test.web.client.response.MockRestResponseCreators.withSuccess;

import java.nio.file.Path;
import java.time.Duration;
import java.util.Collections;
import java.util.List;

import org.junit.jupiter.api.Test;
import org.junit.jupiter.api.io.TempDir;
import org.junit.jupiter.params.ParameterizedTest;
import org.junit.jupiter.params.provider.ValueSource;
import org.springframework.http.HttpStatusCode;
import org.springframework.http.MediaType;
import org.springframework.test.web.client.MockRestServiceServer;
import org.springframework.web.client.RestClient;
import tools.jackson.databind.json.JsonMapper;

class GenRankClientTest {

	private static final String URL = "https://genrank.test/api/v2";

	private static final String REGIONS = URL + "/regions?language=ko";

	@TempDir
	Path cache;

	private final RestClient.Builder builder = RestClient.builder();

	private final MockRestServiceServer server = MockRestServiceServer.bindTo(builder).build();

	private GenRankClient client(String key, Duration cacheFor) {
		return new GenRankClient(builder, new GenRankProperties(URL, key, Duration.ZERO, cache, cacheFor, 6),
				JsonMapper.shared());
	}

	@Test
	void sendsCleanKeyInHeaderNotUrl() {
		server.expect(requestTo(REGIONS))
			.andExpect(header("Authorization", "Bearer grk_test"))
			.andRespond(withSuccess("{\"regions\":[]}", MediaType.APPLICATION_JSON));

		assertThat(client(" \"grk_test\"\r\n", Duration.ofDays(1)).regions().has("regions")).isTrue();
		server.verify();
	}

	@Test
	void reusesSavedResponse() {
		server.expect(requestTo(REGIONS)).andRespond(withSuccess("{\"a\":1}", MediaType.APPLICATION_JSON));

		client("grk_test", Duration.ofDays(1)).regions();
		assertThat(client("grk_test", Duration.ofDays(1)).regions().path("a").asInt()).isEqualTo(1);
		server.verify();
	}

	@Test
	void savesResponseOfLongRequest() {
		List<String> slugs = Collections.nCopies(6, "places-dining-korean-best-company-dinner--seoul-seongdong");
		server.expect(anything()).andRespond(withSuccess("{\"a\":1}", MediaType.APPLICATION_JSON));

		client("grk_test", Duration.ofDays(1)).results(slugs, "seoul-seongdong");
		client("grk_test", Duration.ofDays(1)).results(slugs, "seoul-seongdong");
		server.verify();
	}

	@Test
	void fallsBackToOldResponseWhenCallFails() {
		server.expect(requestTo(REGIONS)).andRespond(withSuccess("{\"a\":1}", MediaType.APPLICATION_JSON));
		server.expect(requestTo(REGIONS)).andRespond(withStatus(HttpStatusCode.valueOf(500)));

		GenRankClient client = client("grk_test", Duration.ofDays(-1));
		client.regions();
		assertThat(client.regions().path("a").asInt()).isEqualTo(1);
		server.verify();
	}

	@ParameterizedTest
	@ValueSource(ints = { 400, 401, 429, 500 })
	void errorShowsReasonButNotKey(int status) {
		server.expect(requestTo(REGIONS))
			.andRespond(withStatus(HttpStatusCode.valueOf(status)).body("{\"error\":\"bad grk_test\"}"));

		assertThatThrownBy(() -> client("grk_test", Duration.ofDays(1)).regions()).isInstanceOf(GenRankException.class)
			.hasMessageContaining(String.valueOf(status))
			.hasMessageContaining("bad")
			.hasMessageNotContaining("grk_test");
	}

	@Test
	void doesNotCallWithoutKey() {
		assertThatThrownBy(() -> client("", Duration.ofDays(1)).regions()).isInstanceOf(GenRankException.class)
			.hasMessageContaining("GENRANK_API_KEY");
		server.verify();
	}

}
