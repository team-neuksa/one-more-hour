package com.neuksa.onemorehour.genrank;

import java.nio.file.Path;
import java.time.Duration;

import org.springframework.boot.context.properties.ConfigurationProperties;

/**
 * @param gap 요청 사이 간격. 신청 전 키는 분당 10회까지다
 * @param cacheDir 응답을 저장하는 폴더. 커밋하지 않는다
 * @param cacheFor 저장한 응답을 다시 쓰는 기간
 * @param questionsPerArea 동네마다 읽는 질문 수. 하나가 하루 한도 1회다
 */
@ConfigurationProperties("genrank")
public record GenRankProperties(String baseUrl, String apiKey, Duration gap, Path cacheDir, Duration cacheFor,
		int questionsPerArea) {

	/** 붙여 넣을 때 섞이는 공백과 따옴표를 뺀 키. */
	public String cleanKey() {
		return apiKey == null ? "" : apiKey.replaceAll("[^\\x21-\\x7e]|[\"']", "");
	}

}
