package com.neuksa.onemorehour.genrank;

import java.io.IOException;
import java.nio.charset.StandardCharsets;
import java.nio.file.Files;
import java.nio.file.Path;
import java.nio.file.StandardCopyOption;
import java.time.Duration;
import java.time.Instant;
import java.util.List;
import java.util.Map;
import java.util.TreeMap;
import java.util.UUID;

import org.slf4j.Logger;
import org.slf4j.LoggerFactory;
import org.springframework.http.HttpHeaders;
import org.springframework.stereotype.Component;
import org.springframework.web.client.RestClient;
import org.springframework.web.client.RestClientException;
import org.springframework.web.client.RestClientResponseException;
import tools.jackson.core.JacksonException;
import tools.jackson.databind.JsonNode;
import tools.jackson.databind.json.JsonMapper;

/** GenRank API 호출. 받은 응답은 파일로 저장해 다시 쓴다. 키는 서버 안에서만 쓰고 오류 문구에 넣지 않는다. */
@Component
public class GenRankClient {

	private static final Logger log = LoggerFactory.getLogger(GenRankClient.class);

	private final RestClient http;

	private final GenRankProperties properties;

	private final JsonMapper json;

	private final String key;

	private Instant nextCall = Instant.EPOCH;

	GenRankClient(RestClient.Builder builder, GenRankProperties properties, JsonMapper json) {
		this.http = builder.baseUrl(properties.baseUrl()).build();
		this.properties = properties;
		this.json = json;
		this.key = properties.cleanKey();
	}

	public boolean hasKey() {
		return !key.isEmpty();
	}

	/** 지역 목록과 지역마다 측정하는 분야. */
	public JsonNode regions() {
		return get("/regions", Map.of());
	}

	/** 분야에 속한 질문 목록. */
	public JsonNode questions(String category, String region) {
		return get("/categories/" + category + "/questions", Map.of("region_id", region, "limit", "20"));
	}

	/** 질문들의 AI 답변. 질문 하나가 하루 한도 1회로 계산된다. */
	public JsonNode results(List<String> slugs, String region) {
		return get("/questions/results", Map.of("region_id", region, "slugs", String.join(",", slugs)));
	}

	private synchronized JsonNode get(String path, Map<String, String> params) {
		Map<String, String> query = new TreeMap<>(params);
		query.put("language", "ko");
		Path file = properties.cacheDir().resolve(fileName(path, query));
		JsonNode saved = read(file);
		if (saved != null && isFresh(file)) {
			return saved;
		}
		try {
			JsonNode body = request(path, query, true);
			save(file, body);
			return body;
		}
		catch (GenRankException ex) {
			if (saved == null) {
				throw ex;
			}
			log.warn("새로 받지 못해 저장한 응답을 씁니다. {}", ex.getMessage());
			return saved;
		}
	}

	/** 질문이 여러 개면 주소가 파일 이름 길이 한도를 넘으므로 뒤쪽은 해시로 줄인다. */
	private static String fileName(String path, Map<String, String> query) {
		String readable = path.substring(1).replaceAll("[^A-Za-z0-9-]+", "_");
		byte[] text = (path + query).getBytes(StandardCharsets.UTF_8);
		return readable + "_" + UUID.nameUUIDFromBytes(text) + ".json";
	}

	private JsonNode request(String path, Map<String, String> query, boolean retry) {
		if (!hasKey()) {
			throw new GenRankException("GENRANK_API_KEY가 없습니다.", null);
		}
		pause();
		log.info("GenRank 호출 {} {}", path, query);
		try {
			String body = http.get().uri(uri -> {
				uri.path(path);
				query.forEach((name, value) -> uri.queryParam(name, "{" + name + "}"));
				return uri.build(query);
			}).headers(headers -> headers.setBearerAuth(key)).retrieve().body(String.class);
			return json.readTree(body);
		}
		catch (RestClientResponseException ex) {
			String body = clean(ex.getResponseBodyAsString());
			if (retry && ex.getStatusCode().value() == 429 && body.contains("RATE_LIMITED")) {
				nextCall = Instant.now().plusSeconds(retryAfter(ex.getResponseHeaders()));
				return request(path, query, false);
			}
			throw new GenRankException("GenRank 응답 " + ex.getStatusCode().value() + " (" + path + "): " + body, ex);
		}
		catch (RestClientException ex) {
			throw new GenRankException("GenRank에 연결하지 못했습니다 (" + path + "): " + clean(String.valueOf(ex.getMessage())),
					ex);
		}
		catch (JacksonException ex) {
			throw new GenRankException("GenRank 응답이 JSON이 아닙니다 (" + path + ").", ex);
		}
	}

	private void pause() {
		long wait = Duration.between(Instant.now(), nextCall).toMillis();
		if (wait > 0) {
			try {
				Thread.sleep(wait);
			}
			catch (InterruptedException ex) {
				Thread.currentThread().interrupt();
				throw new GenRankException("서버가 멈추는 중입니다.", ex);
			}
		}
		nextCall = Instant.now().plus(properties.gap());
	}

	private static long retryAfter(HttpHeaders headers) {
		String value = headers == null ? null : headers.getFirst(HttpHeaders.RETRY_AFTER);
		return value != null && value.matches("\\d{1,2}") ? Long.parseLong(value) + 1 : 61;
	}

	private String clean(String body) {
		String text = body.replace(key, "(키)").replaceAll("<[^>]*>", " ").replaceAll("\\s+", " ").strip();
		return text.length() > 300 ? text.substring(0, 300) + "…" : text;
	}

	private boolean isFresh(Path file) {
		try {
			return Files.getLastModifiedTime(file).toInstant().isAfter(Instant.now().minus(properties.cacheFor()));
		}
		catch (IOException ex) {
			return false;
		}
	}

	private JsonNode read(Path file) {
		try {
			return Files.exists(file) ? json.readTree(Files.readString(file)) : null;
		}
		catch (IOException | JacksonException ex) {
			return null;
		}
	}

	private void save(Path file, JsonNode body) {
		try {
			Files.createDirectories(file.getParent());
			Path temporary = file.resolveSibling(file.getFileName() + ".tmp");
			Files.writeString(temporary, body.toString());
			Files.move(temporary, file, StandardCopyOption.REPLACE_EXISTING);
		}
		catch (IOException ex) {
			log.warn("응답을 저장하지 못했습니다. 다시 켜면 한도를 또 씁니다. {}", ex.toString());
		}
	}

}
