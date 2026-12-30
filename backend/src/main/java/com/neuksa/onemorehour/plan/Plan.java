package com.neuksa.onemorehour.plan;

import java.util.List;

import com.neuksa.onemorehour.restaurant.Finding;
import com.neuksa.onemorehour.restaurant.Restaurant;

/**
 * 식당마다 언제까지 함께 있을 수 있는지 비교한 결과. 시각은 모두 모임 날 0시부터 센 분이다.
 * @param choices 오래 있을 수 있는 순서
 * @param baseline 처음 생각한 동네에서 AI가 가장 많이 추천한 식당 id. 그 동네에 식당이 없으면 null
 */
public record Plan(String day, String dayLabel, int buffer, List<String> destinations, Source source, String baseline,
		List<Choice> choices) {

	public record Source(String state, boolean example, Finding finding) {
	}

	/**
	 * @param together 모두 함께 있을 수 있는 마지막 시각. 모두 걸어갈 수 있거나 막차를 못 찾은 사람이 있으면 null
	 * @param extra 기준 식당보다 더 있을 수 있는 분
	 */
	public record Choice(Restaurant restaurant, String areaLabel, Integer together, Integer extra,
			List<Member> members) {

		boolean reachable() {
			return members.stream().noneMatch(m -> m.way() == Way.NONE);
		}

	}

	public enum Way {

		TRAIN, WALK, NONE

	}

	/** 내릴 역 순서대로 한 사람씩. WALK와 NONE이면 시각이 없다. */
	public record Member(Way way, Integer leave, Integer train, String station, String line, Integer walk) {
	}

}
