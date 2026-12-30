package com.neuksa.onemorehour.restaurant;

import java.util.List;

/**
 * 비교할 식당 묶음.
 * @param example 지어낸 예시 식당이면 true
 * @param finding AI 답변을 센 결과. 예시면 null
 */
public record Catalog(boolean example, Finding finding, List<Restaurant> restaurants) {
}
