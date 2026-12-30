package com.neuksa.onemorehour.timetable;

import java.util.ArrayList;
import java.util.Comparator;
import java.util.EnumMap;
import java.util.HashMap;
import java.util.HashSet;
import java.util.List;
import java.util.Map;
import java.util.Optional;
import java.util.Set;
import java.util.SortedSet;
import java.util.TreeSet;
import java.util.concurrent.ConcurrentHashMap;

import com.neuksa.onemorehour.DataFiles;
import org.springframework.stereotype.Component;

/** 1~9호선 공식 시각표로 환승까지 포함한 막차를 구한다. */
@Component
public class Timetable {

	/** 환승에 걸린다고 보는 시간(분). 역마다 다르지만 지금은 모두 같게 둔다. */
	public static final int TRANSFER_MINUTES = 4;

	private static final Map<String, String> ALIASES = Map.of("총신대입구", "이수", "서울", "서울역", "당고개", "불암산",
			"뚝섬유원지", "자양");

	/** 열차 한 대가 이웃한 두 역 사이를 가는 구간. */
	private record Hop(int depart, int arrive, String from, String to, int train, String line) {
	}

	private record Key(Day day, String destination) {
	}

	private final Map<Day, List<Hop>> hops = new EnumMap<>(Day.class);

	private final SortedSet<String> stations = new TreeSet<>();

	private final Map<Key, Map<String, LastTrain>> cache = new ConcurrentHashMap<>();

	Timetable() {
		this(DataFiles.rows("trains.tsv.gz"));
	}

	Timetable(List<String[]> trains) {
		for (Day day : Day.values()) {
			hops.put(day, new ArrayList<>());
		}
		int number = 0;
		for (String[] train : trains) {
			number++;
			List<Hop> list = hops.get(Day.valueOf(train[0]));
			for (int i = 2; i < train.length; i++) {
				String[] stop = train[i].split(",");
				stations.add(stop[0]);
				if (i + 1 < train.length) {
					String[] next = train[i + 1].split(",");
					list.add(new Hop(Integer.parseInt(stop[2]), Integer.parseInt(next[1]), stop[0], next[0], number,
							train[1]));
				}
			}
		}
		// 같은 분에 출발하는 구간은 열차가 나중에 지나는 쪽부터 봐야 하므로 도착이 늦은 순으로 놓는다.
		hops.values().forEach(list -> list
			.sort(Comparator.comparingInt(Hop::depart).thenComparingInt(Hop::arrive).reversed()));
	}

	public SortedSet<String> stations() {
		return stations;
	}

	/** "수원역", "총신대입구"처럼 적어도 시각표의 역 이름으로 바꾼다. */
	public Optional<String> find(String input) {
		String name = input.replaceAll("\\s|\\(.*", "");
		for (String candidate : List.of(name, name.replaceAll("역$", ""), name + "역")) {
			String station = ALIASES.getOrDefault(candidate, candidate);
			if (stations.contains(station)) {
				return Optional.of(station);
			}
		}
		return Optional.empty();
	}

	/** 출발역마다 목적지까지 갈 수 있는 마지막 열차. 갈 수 없는 역은 들어 있지 않다. */
	public Map<String, LastTrain> lastTrains(Day day, String destination) {
		return cache.computeIfAbsent(new Key(day, destination), this::compute);
	}

	/** 시각표를 늦은 열차부터 거꾸로 훑는다. 타고 있던 열차가 목적지에 닿거나, 내려서 갈아탈 수 있으면 쓸 수 있는 구간이다. */
	private Map<String, LastTrain> compute(Key key) {
		Map<String, LastTrain> latest = new HashMap<>();
		Set<Integer> useful = new HashSet<>();
		for (Hop hop : hops.get(key.day())) {
			LastTrain onward = latest.get(hop.to());
			boolean ok = useful.contains(hop.train()) || hop.to().equals(key.destination())
					|| onward != null && onward.minute() >= hop.arrive() + TRANSFER_MINUTES;
			if (!ok) {
				continue;
			}
			useful.add(hop.train());
			LastTrain current = latest.get(hop.from());
			if (current == null || hop.depart() > current.minute()) {
				latest.put(hop.from(), new LastTrain(hop.depart(), hop.line()));
			}
		}
		latest.remove(key.destination());
		return latest;
	}

}
