package com.neuksa.onemorehour.genrank;

import org.springframework.stereotype.Component;
import org.springframework.web.client.RestClient;
import org.springframework.web.client.RestClientException;
import org.springframework.web.client.RestClientResponseException;

/** GenRank API 호출. 키는 서버 안에서만 쓰고 응답이나 오류 문구에 넣지 않는다. */
@Component
public class GenRankClient {

	private final RestClient http;

	private final String apiKey;

	GenRankClient(RestClient.Builder builder, GenRankProperties properties) {
		this.http = builder.baseUrl(properties.baseUrl()).build();
		this.apiKey = properties.apiKey();
	}

	/** 지역 목록 원문(JSON). */
	public String regions() {
		return get("/regions");
	}

	private String get(String path) {
		if (apiKey == null || apiKey.isBlank()) {
			throw new GenRankException("GENRANK_API_KEY가 없습니다. backend/.env를 확인하세요.", null);
		}
		try {
			return http.get()
				.uri(uri -> uri.path(path).queryParam("language", "ko").build())
				.headers(headers -> headers.setBearerAuth(apiKey))
				.retrieve()
				.body(String.class);
		}
		catch (RestClientResponseException ex) {
			throw new GenRankException("GenRank 응답 " + ex.getStatusCode().value() + ": " + path, ex);
		}
		catch (RestClientException ex) {
			throw new GenRankException("GenRank에 연결하지 못했습니다: " + path, ex);
		}
	}

}
