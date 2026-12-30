package com.neuksa.onemorehour.restaurant;

/**
 * AI가 추천한 식당.
 * @param aiRank 같은 동네 안에서 추천한 답변이 많은 순서
 * @param mentions 이 식당을 추천한 답변 수
 * @param answers 이 동네에서 살펴본 답변 수
 */
public record Restaurant(String id, Area area, String name, int aiRank, int mentions, int answers, String quote,
		String model, String question, String questionUrl, String address, double lat, double lon) {
}
