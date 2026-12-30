package com.neuksa.onemorehour.restaurant;

import java.util.List;
import java.util.Locale;
import java.util.Optional;

import com.neuksa.onemorehour.DataFiles;
import com.neuksa.onemorehour.Distance;
import org.springframework.stereotype.Component;

/** AI 답변에 나온 식당 이름을 상가 정보와 맞춰 위치를 찾는다. 지점이 여럿이라 어디인지 모르면 찾지 못한 것으로 본다. */
@Component
class ShopFinder {

	/** 이름이 같은 가게가 이 거리(m) 안에 모여 있으면 같은 곳으로 본다. */
	private static final double SAME_PLACE = 150;

	record Shop(String gu, String name, String branch, String address, double lat, double lon) {
	}

	private record Entry(Shop shop, String name, String full) {
	}

	private final List<Entry> entries;

	ShopFinder() {
		this(DataFiles.rows("shops.tsv.gz")
			.stream()
			.map(r -> new Shop(r[0], r[1], r[2], r[3], Double.parseDouble(r[4]), Double.parseDouble(r[5])))
			.toList());
	}

	ShopFinder(List<Shop> shops) {
		this.entries = shops.stream()
			.map(s -> new Entry(s, normalize(s.name()), normalize(s.name() + s.branch())))
			.toList();
	}

	Optional<Shop> find(Area area, String name) {
		// "우래옥 (Woo Lae Oak)"처럼 괄호로 덧붙인 말은 뺀다.
		String entity = name.replaceAll("\\(.*?\\)", " ").strip();
		String full = normalize(entity);
		if (full.length() < 2) {
			return Optional.empty();
		}
		List<Entry> local = entries.stream().filter(e -> e.shop().gu().equals(area.gu())).toList();
		Optional<Shop> exact = only(local.stream().filter(e -> e.full().equals(full)).toList());
		if (exact.isPresent()) {
			return exact;
		}
		String base = withoutBranch(entity);
		if (base.length() < 2) {
			return Optional.empty();
		}
		String branch = normalize(entity).substring(base.length());
		return only(local.stream()
			.filter(e -> e.name().equals(base) || withoutBranch(e.shop().name()).equals(base))
			.filter(e -> branch.isEmpty() || branch.equals("본점") || branchOf(e).isEmpty() || branchOf(e).equals(branch))
			.toList());
	}

	/** 상가 정보에는 지점이 따로 적힌 가게도, 상호 뒤에 붙은 가게도 있다. */
	private static String branchOf(Entry entry) {
		return entry.full().substring(withoutBranch(entry.shop().name()).length());
	}

	private static Optional<Shop> only(List<Entry> found) {
		if (found.isEmpty()) {
			return Optional.empty();
		}
		Shop first = found.getFirst().shop();
		boolean together = found.stream()
			.allMatch(e -> Distance.meters(first.lat(), first.lon(), e.shop().lat(), e.shop().lon()) <= SAME_PLACE);
		return together ? Optional.of(first) : Optional.empty();
	}

	/** "땀땀 강남점"에서 "땀땀"만 남긴다. 띄어 쓴 마지막 낱말이 "점"으로 끝날 때만 지점으로 본다. */
	private static String withoutBranch(String name) {
		return normalize(name.strip().replaceAll("\\s+\\S+점$", ""));
	}

	private static String normalize(String name) {
		return name.toLowerCase(Locale.ROOT).replaceAll("[^\\p{L}\\p{N}]", "");
	}

}
