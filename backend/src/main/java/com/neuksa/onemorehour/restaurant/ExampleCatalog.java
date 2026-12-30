package com.neuksa.onemorehour.restaurant;

import java.util.ArrayList;
import java.util.List;

/** 키가 없거나 GenRank에 연결하지 못할 때 쓰는 식당. 실제 가게가 아니다. */
final class ExampleCatalog {

	private ExampleCatalog() {
	}

	static Catalog create() {
		List<Restaurant> list = new ArrayList<>();
		add(list, Area.GANGNAM, 37.5012, 127.0312, 37.4990, 127.0290, 37.5041, 127.0252, 37.4962, 127.0301, 37.4983,
				127.0262);
		add(list, Area.HONGDAE, 37.5520, 126.9218, 37.5561, 126.9262, 37.5489, 126.9201, 37.5575, 126.9245, 37.5532,
				126.9190);
		add(list, Area.SEONGSU, 37.5405, 127.0561, 37.5437, 127.0581, 37.5421, 127.0520, 37.5461, 127.0542, 37.5448,
				127.0572);
		return new Catalog(true, null, 0, 0, List.copyOf(list));
	}

	private static void add(List<Restaurant> list, Area area, double... points) {
		String[] kinds = { "고깃집", "국밥집", "횟집", "이자카야", "치킨집" };
		for (int i = 0; i < kinds.length; i++) {
			list.add(new Restaurant("example-" + area.name().toLowerCase() + "-" + (i + 1), area,
					"예시 " + kinds[i], i + 1, 0, 0, null, null, null, null, null, points[2 * i],
					points[2 * i + 1]));
		}
	}

}
