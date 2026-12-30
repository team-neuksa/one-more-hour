package com.neuksa.onemorehour.timetable;

/** 시각표의 요일 구분. 자정을 넘긴 열차도 모임을 시작한 날의 시각표를 따른다. */
public enum Day {

	DAY("평일"), SAT("토요일"), END("일요일과 공휴일");

	private final String label;

	Day(String label) {
		this.label = label;
	}

	public String label() {
		return label;
	}

}
