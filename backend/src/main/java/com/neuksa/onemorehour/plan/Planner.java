package com.neuksa.onemorehour.plan;

import java.util.Comparator;
import java.util.List;
import java.util.Map;
import java.util.Objects;

import com.neuksa.onemorehour.DataFiles;
import com.neuksa.onemorehour.Distance;
import com.neuksa.onemorehour.restaurant.Area;
import com.neuksa.onemorehour.restaurant.Catalog;
import com.neuksa.onemorehour.restaurant.CatalogService;
import com.neuksa.onemorehour.restaurant.Restaurant;
import com.neuksa.onemorehour.timetable.Day;
import com.neuksa.onemorehour.timetable.LastTrain;
import com.neuksa.onemorehour.timetable.Timetable;
import org.springframework.stereotype.Component;

/** 개인 출발 시각 = 막차 - 도보 - 여유. 함께 있는 시각 = 가장 이른 출발 시각. */
@Component
class Planner {

	/** 걸어갈 만한 역까지의 직선거리(m). */
	private static final double NEAR = 1000;

	private static final int UNLIMITED = Integer.MAX_VALUE;

	private record Station(String name, double lat, double lon) {
	}

	private record Walk(String station, int minutes) {
	}

	private final Timetable timetable;

	private final List<Station> stations;

	Planner(Timetable timetable) {
		this.timetable = timetable;
		this.stations = DataFiles.rows("stations.tsv.gz")
			.stream()
			.filter(r -> timetable.stations().contains(r[0]))
			.map(r -> new Station(r[0], Double.parseDouble(r[2]), Double.parseDouble(r[3])))
			.toList();
	}

	Plan plan(CatalogService.Snapshot snapshot, Day day, int buffer, Area start, List<String> destinations) {
		Catalog catalog = snapshot.catalog();
		List<Plan.Choice> choices = catalog.restaurants()
			.stream()
			.map(r -> choice(r, day, buffer, destinations))
			.toList();
		Plan.Choice baseline = choices.stream()
			.filter(c -> c.restaurant().area() == start)
			.min(Comparator.comparingInt(c -> c.restaurant().aiRank()))
			.orElse(null);
		Integer from = baseline == null ? null : baseline.together();
		List<Plan.Choice> sorted = choices.stream()
			.map(c -> new Plan.Choice(c.restaurant(), c.areaLabel(), c.together(),
					from == null || c.together() == null ? null : c.together() - from, c.members()))
			.sorted(Comparator.comparingInt((Plan.Choice c) -> -order(c))
				.thenComparingInt(c -> c.restaurant().aiRank()))
			.toList();
		return new Plan(day.name(), day.label(), buffer, destinations,
				new Plan.Source(snapshot.state().name(), catalog.example(), catalog.week(), catalog.answers(),
						catalog.lastTrainAnswers()),
				baseline == null ? null : baseline.restaurant().id(), sorted);
	}

	private static int order(Plan.Choice choice) {
		if (!choice.reachable()) {
			return -1;
		}
		return choice.together() == null ? UNLIMITED : choice.together();
	}

	private Plan.Choice choice(Restaurant restaurant, Day day, int buffer, List<String> destinations) {
		List<Walk> walks = walks(restaurant);
		List<Plan.Member> members = destinations.stream().map(d -> member(walks, day, buffer, d)).toList();
		boolean missing = members.stream().anyMatch(m -> m.way() == Plan.Way.NONE);
		Integer together = missing ? null
				: members.stream()
					.map(Plan.Member::leave)
					.filter(Objects::nonNull)
					.min(Comparator.naturalOrder())
					.orElse(null);
		return new Plan.Choice(restaurant, restaurant.area().label(), together, null, members);
	}

	/** 가까운 역이 여럿이면 가장 늦게까지 있을 수 있는 역을 고른다. */
	private Plan.Member member(List<Walk> walks, Day day, int buffer, String destination) {
		for (Walk walk : walks) {
			if (walk.station().equals(destination)) {
				return new Plan.Member(Plan.Way.WALK, null, null, destination, null, walk.minutes());
			}
		}
		Map<String, LastTrain> trains = timetable.lastTrains(day, destination);
		return walks.stream()
			.filter(w -> trains.containsKey(w.station()))
			.map(w -> {
				LastTrain train = trains.get(w.station());
				return new Plan.Member(Plan.Way.TRAIN, train.minute() - w.minutes() - buffer, train.minute(),
						w.station(), train.line(), w.minutes());
			})
			.max(Comparator.comparingInt(Plan.Member::leave))
			.orElse(new Plan.Member(Plan.Way.NONE, null, null, null, null, null));
	}

	private List<Walk> walks(Restaurant r) {
		Comparator<Station> byDistance = Comparator
			.comparingDouble(s -> Distance.meters(r.lat(), r.lon(), s.lat(), s.lon()));
		Station nearest = stations.stream().min(byDistance).orElseThrow();
		return stations.stream()
			.filter(s -> s == nearest || Distance.meters(r.lat(), r.lon(), s.lat(), s.lon()) <= NEAR)
			.sorted(byDistance)
			.map(s -> new Walk(s.name(),
					Distance.walkMinutes(Distance.meters(r.lat(), r.lon(), s.lat(), s.lon()))))
			.toList();
	}

}
