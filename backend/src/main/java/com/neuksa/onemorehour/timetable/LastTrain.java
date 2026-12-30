package com.neuksa.onemorehour.timetable;

/** 어떤 역에서 목적지까지 갈 수 있는 마지막 열차. minute은 모임 날 0시부터 센 분이라 1440을 넘을 수 있다. */
public record LastTrain(int minute, String line) {
}
