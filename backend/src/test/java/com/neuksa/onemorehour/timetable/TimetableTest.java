package com.neuksa.onemorehour.timetable;

import static org.assertj.core.api.Assertions.assertThat;

import java.util.List;

import org.junit.jupiter.api.Test;
import org.junit.jupiter.params.ParameterizedTest;
import org.junit.jupiter.params.provider.CsvSource;

class TimetableTest {

	private static final Timetable REAL = new Timetable();

	private static Timetable of(String... trains) {
		return new Timetable(List.of(trains).stream().map(t -> t.split(" ")).toList());
	}

	private static Integer last(Timetable timetable, String from, String to) {
		LastTrain train = timetable.lastTrains(Day.DAY, to).get(from);
		return train == null ? null : train.minute();
	}

	@Test
	void ignoresLaterTrainThatStopsShort() {
		Timetable t = of("DAY 2 가,100,100 나,110,110 다,120,120", "DAY 2 가,130,130 나,140,140");
		assertThat(last(t, "가", "다")).isEqualTo(100);
		assertThat(last(t, "가", "나")).isEqualTo(130);
	}

	@Test
	void needsTimeToTransfer() {
		String first = "DAY 1 가,100,100 나,110,110";
		assertThat(last(of(first, "DAY 2 나,113,113 다,120,120"), "가", "다")).isNull();
		assertThat(last(of(first, "DAY 2 나,114,114 다,120,120"), "가", "다")).isEqualTo(100);
	}

	@Test
	void keepsDaysApart() {
		assertThat(last(of("SAT 2 가,100,100 나,110,110"), "가", "나")).isNull();
	}

	/** 원본 시각표를 다른 프로그램(Python)으로 계산한 값과 맞춘다. */
	@ParameterizedTest
	@CsvSource({ "인천,강남,23:16", "수원,홍대입구,23:20", "의정부,성수,23:31", "잠실,강남,24:38", "사당,홍대입구,24:25" })
	void matchesReference(String to, String from, String expected) {
		String[] time = expected.split(":");
		assertThat(last(REAL, from, to)).isEqualTo(Integer.parseInt(time[0]) * 60 + Integer.parseInt(time[1]));
	}

	@Test
	void findsStationByCommonNames() {
		assertThat(REAL.find("수원역")).contains("수원");
		assertThat(REAL.find(" 서울 ")).contains("서울역");
		assertThat(REAL.find("총신대입구(이수)")).contains("이수");
		assertThat(REAL.find("정자")).isEmpty();
	}

}
