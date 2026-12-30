package com.neuksa.onemorehour.restaurant;

import java.util.ArrayList;
import java.util.Comparator;
import java.util.HashSet;
import java.util.LinkedHashMap;
import java.util.LinkedHashSet;
import java.util.List;
import java.util.Map;
import java.util.Optional;
import java.util.Set;
import java.util.regex.Pattern;
import java.util.stream.Stream;
import java.util.stream.StreamSupport;

import com.neuksa.onemorehour.genrank.GenRankClient;
import com.neuksa.onemorehour.genrank.GenRankProperties;
import org.slf4j.Logger;
import org.slf4j.LoggerFactory;
import org.springframework.stereotype.Component;
import tools.jackson.databind.JsonNode;

/** GenRank의 AI 답변에서 동네별로 많이 추천한 식당을 고른다. */
@Component
class GenRankCatalog {

	private static final Logger log = LoggerFactory.getLogger(GenRankCatalog.class);

	private static final int PER_AREA = 5;

	private static final int CATEGORIES_PER_AREA = 2;

	private static final Pattern DINING = Pattern.compile("dining|restaurant|food");

	private static final Pattern LAST_TRAIN = Pattern.compile("막차|귀가|지하철이? ?끊|대중교통이? ?끊");

	private static final Pattern HOURS = Pattern.compile("영업 ?시간");

	private static final int QUOTE_LENGTH = 110;

	/** 식당 하나가 답변들에 나온 기록. */
	private static final class Tally {

		String name;

		int answers;

		double rankSum;

		String quote;

		String model;

		JsonNode question;

	}

	private final GenRankClient client;

	private final ShopFinder shops;

	private final int questionsPerArea;

	GenRankCatalog(GenRankClient client, ShopFinder shops, GenRankProperties properties) {
		this.client = client;
		this.shops = shops;
		this.questionsPerArea = properties.questionsPerArea();
	}

	Catalog load() {
		JsonNode regions = client.regions().path("regions");
		List<Restaurant> found = new ArrayList<>();
		List<JsonNode> all = new ArrayList<>();
		for (Area area : Area.values()) {
			List<JsonNode> results = results(area, regions);
			int answers = answers(results).size();
			List<Restaurant> restaurants = pick(area, results, answers);
			log.info("{}: 질문 {}개, 답변 {}개, 위치를 찾은 식당 {}곳", area.label(), results.size(), answers,
					restaurants.size());
			found.addAll(restaurants);
			all.addAll(results);
		}
		if (found.isEmpty()) {
			throw new IllegalStateException("GenRank 응답은 받았지만 위치까지 찾은 식당이 없습니다.");
		}
		return new Catalog(false, finding(all), List.copyOf(found));
	}

	/** 가장 최근 주의 답변만 센다. 질문마다 측정 주가 다를 수 있다. */
	private static Finding finding(List<JsonNode> results) {
		String week = results.stream().map(GenRankCatalog::week).max(Comparator.naturalOrder()).orElse("");
		List<JsonNode> latest = results.stream().filter(r -> week(r).equals(week)).toList();
		List<String> answers = answers(latest);
		List<Finding.Question> questions = latest.stream()
			.map(r -> r.path("question"))
			.map(q -> new Finding.Question(q.path("text").asString(""), questionUrl(q)))
			.toList();
		return new Finding(week, answers.size(), count(answers, LAST_TRAIN), count(answers, HOURS), questions);
	}

	private static String week(JsonNode result) {
		return result.path("week_start").asString("");
	}

	private static List<String> answers(List<JsonNode> results) {
		return results.stream()
			.flatMap(r -> stream(r.path("responses")))
			.map(r -> r.path("response_text").asString(""))
			.filter(text -> !text.isBlank())
			.toList();
	}

	private static int count(List<String> answers, Pattern pattern) {
		return (int) answers.stream().filter(text -> pattern.matcher(text).find()).count();
	}

	private static String questionUrl(JsonNode question) {
		return "https://www.genrank.com/ko-kr/q/" + question.path("slug").asString("");
	}

	private List<JsonNode> results(Area area, JsonNode regions) {
		JsonNode region = stream(regions).filter(r -> area.regionSlug().equals(r.path("slug").asString("")))
			.findFirst()
			.orElseThrow(() -> new IllegalStateException("GenRank 지역 목록에 " + area.regionSlug() + "가 없습니다."));
		List<String> keys = stream(region.path("leaves")).filter(l -> l.path("published").asBoolean(false))
			.map(l -> l.path("key").asString(""))
			.toList();
		// 이름이 짧은 분야가 "식당" 전체에 가깝다.
		List<String> dining = keys.stream()
			.filter(k -> DINING.matcher(k).find())
			.sorted(Comparator.comparingInt(String::length))
			.limit(CATEGORIES_PER_AREA)
			.toList();
		if (dining.isEmpty()) {
			log.warn("{}: 식당 분야가 없습니다. 공개 분야: {}", area.label(), keys);
			return List.of();
		}
		List<List<String>> slugs = dining.stream()
			.map(key -> stream(client.questions(key, area.regionSlug()).path("questions"))
				.filter(q -> !"retired".equals(q.path("status").asString("")))
				.map(q -> q.path("slug").asString(""))
				.toList())
			.toList();
		// 분야마다 고르게 뽑는다.
		Set<String> picked = new LinkedHashSet<>();
		int longest = slugs.stream().mapToInt(List::size).max().orElse(0);
		for (int i = 0; i < longest; i++) {
			for (List<String> group : slugs) {
				if (i < group.size() && picked.size() < questionsPerArea) {
					picked.add(group.get(i));
				}
			}
		}
		if (picked.isEmpty()) {
			log.warn("{}: {} 분야에 질문이 없습니다.", area.label(), dining);
			return List.of();
		}
		return stream(client.results(List.copyOf(picked), area.regionSlug()).path("results")).toList();
	}

	private List<Restaurant> pick(Area area, List<JsonNode> results, int answers) {
		Map<String, Tally> tallies = new LinkedHashMap<>();
		for (JsonNode result : results) {
			for (JsonNode response : result.path("responses")) {
				count(tallies, result.path("question"), response);
			}
		}
		List<Map.Entry<String, Tally>> ordered = tallies.entrySet()
			.stream()
			.sorted(Comparator.comparingInt((Map.Entry<String, Tally> e) -> -e.getValue().answers)
				.thenComparingDouble(e -> e.getValue().rankSum / e.getValue().answers))
			.toList();
		List<Restaurant> restaurants = new ArrayList<>();
		List<String> missing = new ArrayList<>();
		Set<String> places = new HashSet<>();
		for (Map.Entry<String, Tally> entry : ordered) {
			if (restaurants.size() == PER_AREA) {
				break;
			}
			Tally tally = entry.getValue();
			Optional<ShopFinder.Shop> shop = shops.find(area, tally.name);
			if (shop.isEmpty()) {
				missing.add(tally.name);
				continue;
			}
			// 표기만 다른 같은 가게가 두 번 들어가지 않게 한다.
			if (!places.add(shop.get().name() + shop.get().address())) {
				continue;
			}
			restaurants.add(new Restaurant(entry.getKey(), area, tally.name, restaurants.size() + 1, tally.answers,
					answers, tally.quote, tally.model, tally.question.path("text").asString(null),
					questionUrl(tally.question), shop.get().address(), shop.get().lat(),
					shop.get().lon()));
		}
		if (!missing.isEmpty()) {
			log.info("{}: 위치를 찾지 못해 뺀 이름 {}", area.label(), missing);
		}
		return restaurants;
	}

	private static void count(Map<String, Tally> tallies, JsonNode question, JsonNode response) {
		String text = response.path("response_text").asString("");
		if (text.isBlank()) {
			return;
		}
		Set<String> seen = new HashSet<>();
		for (JsonNode entity : response.path("entities")) {
			String name = entity.path("name").asString("");
			String id = entity.path("slug").asString(entity.path("id").asString(name));
			if (name.isBlank() || !seen.add(id)) {
				continue;
			}
			Tally tally = tallies.computeIfAbsent(id, k -> new Tally());
			tally.name = name;
			tally.answers++;
			tally.rankSum += entity.path("rank").asDouble(20);
			if (tally.question == null) {
				tally.question = question;
			}
			if (tally.quote == null) {
				tally.quote = quote(text, name);
				if (tally.quote != null) {
					tally.model = response.path("model_id").asString(null);
					tally.question = question;
				}
			}
		}
	}

	/** 답변에서 식당 이름이 나온 줄. 마크다운 기호만 걷어 내고 말은 바꾸지 않는다. */
	static String quote(String text, String name) {
		for (String line : text.split("\\R")) {
			if (!line.contains(name) || line.contains("|")) {
				continue;
			}
			String plain = line.replaceAll("\\[([^]]*)]\\([^)]*\\)", "$1")
				.replaceAll("[*_`#>]", "")
				.replaceAll("^\\s*(?:[-•]|\\d+[.)])\\s*", "")
				.replaceAll("\\s+", " ")
				.strip();
			if (plain.length() > name.length() + 8) {
				return plain.length() > QUOTE_LENGTH ? plain.substring(0, QUOTE_LENGTH) + "…" : plain;
			}
		}
		return null;
	}

	private static Stream<JsonNode> stream(JsonNode array) {
		return StreamSupport.stream(array.spliterator(), false);
	}

}
