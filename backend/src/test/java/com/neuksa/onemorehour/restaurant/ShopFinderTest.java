package com.neuksa.onemorehour.restaurant;

import static org.assertj.core.api.Assertions.assertThat;

import java.util.List;

import org.junit.jupiter.api.Test;

class ShopFinderTest {

	private final ShopFinder finder = new ShopFinder(List.of(shop("강남구", "땀땀", "강남점", 37.50), shop("강남구", "땀땀", "역삼점", 37.52),
			shop("강남구", "우래옥", "", 37.50), shop("마포구", "우래옥", "", 37.55), shop("강남구", "진미 평양냉면", "", 37.51)));

	private static ShopFinder.Shop shop(String gu, String name, String branch, double lat) {
		return new ShopFinder.Shop(gu, name, branch, name + branch, lat, 127.0);
	}

	@Test
	void ignoresSpacingAndParentheses() {
		assertThat(finder.find(Area.GANGNAM, "진미평양냉면 (Jinmi)")).get().extracting("name").isEqualTo("진미 평양냉면");
	}

	@Test
	void picksNamedBranch() {
		assertThat(finder.find(Area.GANGNAM, "땀땀 역삼점")).get().extracting("branch").isEqualTo("역삼점");
	}

	@Test
	void givesUpWhenBranchIsUnclear() {
		assertThat(finder.find(Area.GANGNAM, "땀땀")).isEmpty();
		assertThat(finder.find(Area.GANGNAM, "땀땀 대치점")).isEmpty();
	}

	@Test
	void looksOnlyInsideArea() {
		assertThat(finder.find(Area.HONGDAE, "우래옥 본점")).get().extracting("lat").isEqualTo(37.55);
		assertThat(finder.find(Area.SEONGSU, "우래옥")).isEmpty();
	}

}
