package com.neuksa.onemorehour;

/** 좌표 사이 거리와 걷는 시간. 길찾기가 아니라 추정이다. */
public final class Distance {

	/** 직선보다 돌아가는 만큼 곱하는 값. */
	private static final double DETOUR = 1.3;

	/** 1분에 걷는 거리(m). 시속 4km. */
	private static final double METERS_PER_MINUTE = 67;

	private Distance() {
	}

	public static double meters(double lat1, double lon1, double lat2, double lon2) {
		double y = Math.toRadians(lat2 - lat1);
		double x = Math.toRadians(lon2 - lon1) * Math.cos(Math.toRadians((lat1 + lat2) / 2));
		return Math.hypot(x, y) * 6_371_000;
	}

	public static int walkMinutes(double meters) {
		return Math.max(1, (int) Math.ceil(meters * DETOUR / METERS_PER_MINUTE));
	}

}
