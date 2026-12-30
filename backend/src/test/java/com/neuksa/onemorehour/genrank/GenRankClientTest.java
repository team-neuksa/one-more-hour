package com.neuksa.onemorehour.genrank;

import static org.assertj.core.api.Assertions.assertThat;
import static org.assertj.core.api.Assertions.assertThatThrownBy;
import static org.springframework.test.web.client.match.MockRestRequestMatchers.header;
import static org.springframework.test.web.client.match.MockRestRequestMatchers.requestTo;
import static org.springframework.test.web.client.response.MockRestResponseCreators.withStatus;
import static org.springframework.test.web.client.response.MockRestResponseCreators.withSuccess;

import org.junit.jupiter.api.Test;
import org.junit.jupiter.params.ParameterizedTest;
import org.junit.jupiter.params.provider.ValueSource;
import org.springframework.http.HttpStatusCode;
import org.springframework.http.MediaType;
import org.springframework.test.web.client.MockRestServiceServer;
import org.springframework.web.client.RestClient;

class GenRankClientTest {

	private static final String URL = "https://genrank.test/api/v2";

	private final RestClient.Builder builder = RestClient.builder();

	private final MockRestServiceServer server = MockRestServiceServer.bindTo(builder).build();

	private GenRankClient client(String key) {
		return new GenRankClient(builder, new GenRankProperties(URL, key));
	}

	@Test
	void sendsKeyInHeaderNotUrl() {
		server.expect(requestTo(URL + "/regions?language=ko"))
			.andExpect(header("Authorization", "Bearer grk_test"))
			.andRespond(withSuccess("{}", MediaType.APPLICATION_JSON));

		assertThat(client("grk_test").regions()).isEqualTo("{}");
		server.verify();
	}

	@ParameterizedTest
	@ValueSource(ints = { 401, 429, 500 })
	void errorHasStatusButNotKey(int status) {
		server.expect(requestTo(URL + "/regions?language=ko")).andRespond(withStatus(HttpStatusCode.valueOf(status)));

		assertThatThrownBy(() -> client("grk_test").regions()).isInstanceOf(GenRankException.class)
			.hasMessageContaining(String.valueOf(status))
			.hasMessageNotContaining("grk_test");
	}

	@Test
	void doesNotCallWithoutKey() {
		assertThatThrownBy(() -> client("").regions()).isInstanceOf(GenRankException.class)
			.hasMessageContaining("GENRANK_API_KEY");
		server.verify();
	}

}
