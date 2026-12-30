package com.neuksa.onemorehour.plan;

import java.util.List;
import java.util.Map;
import java.util.SortedSet;

import com.neuksa.onemorehour.restaurant.Area;
import com.neuksa.onemorehour.restaurant.CatalogService;
import com.neuksa.onemorehour.timetable.Day;
import com.neuksa.onemorehour.timetable.Timetable;
import org.springframework.http.HttpStatus;
import org.springframework.web.bind.annotation.ExceptionHandler;
import org.springframework.web.bind.annotation.GetMapping;
import org.springframework.web.bind.annotation.RequestParam;
import org.springframework.web.bind.annotation.ResponseStatus;
import org.springframework.web.bind.annotation.RestController;

@RestController
class PlanController {

	static class BadInput extends RuntimeException {

		BadInput(String message) {
			super(message);
		}

	}

	private final Timetable timetable;

	private final CatalogService catalogs;

	private final Planner planner;

	PlanController(Timetable timetable, CatalogService catalogs, Planner planner) {
		this.timetable = timetable;
		this.catalogs = catalogs;
		this.planner = planner;
	}

	@GetMapping("/api/stations")
	SortedSet<String> stations() {
		return timetable.stations();
	}

	/** GenRank 연결 상태. 받지 못했으면 까닭을 보여 준다. 키는 들어 있지 않다. */
	@GetMapping("/api/status")
	Map<String, Object> status() {
		CatalogService.Snapshot now = catalogs.current();
		return Map.of("state", now.state(), "error", now.error() == null ? "" : now.error(), "restaurants",
				now.catalog().restaurants().stream().map(r -> r.area().label() + " " + r.name()).toList());
	}

	/** 이름은 받지 않는다. 내릴 역만 순서대로 받는다. */
	@GetMapping("/api/plan")
	Plan plan(@RequestParam List<String> dest, @RequestParam(defaultValue = "DAY") Day day,
			@RequestParam(defaultValue = "10") int buffer, @RequestParam(defaultValue = "GANGNAM") Area area) {
		if (dest.size() < 2 || dest.size() > 6) {
			throw new BadInput("2명부터 6명까지 넣을 수 있습니다.");
		}
		if (buffer < 0 || buffer > 60) {
			throw new BadInput("여유 시간은 0분부터 60분까지 넣을 수 있습니다.");
		}
		List<String> stations = dest.stream()
			.map(d -> timetable.find(d)
				.orElseThrow(() -> new BadInput("'" + d + "' 역은 찾지 못했습니다. 지금은 1~9호선 역만 됩니다.")))
			.toList();
		return planner.plan(catalogs.current(), day, buffer, area, stations);
	}

	@ExceptionHandler
	@ResponseStatus(HttpStatus.BAD_REQUEST)
	Map<String, String> badInput(BadInput ex) {
		return Map.of("message", ex.getMessage());
	}

}
