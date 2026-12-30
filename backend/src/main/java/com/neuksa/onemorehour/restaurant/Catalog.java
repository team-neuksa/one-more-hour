package com.neuksa.onemorehour.restaurant;

import java.util.List;

/**
 * 비교할 식당 묶음.
 * @param example 지어낸 예시 식당이면 true
 * @param week GenRank 측정 주(일요일). 예시면 null
 * @param answers 살펴본 AI 답변 수
 * @param lastTrainAnswers 그중 막차나 귀가를 말한 답변 수
 */
public record Catalog(boolean example, String week, int answers, int lastTrainAnswers, List<Restaurant> restaurants) {
}
