package com.neuksa.onemorehour.restaurant;

/** 비교하는 동네. GenRank 지역은 구 단위다. */
public enum Area {

	GANGNAM("강남", "강남구", "seoul-gangnam"), HONGDAE("홍대", "마포구", "seoul-mapo"),
	SEONGSU("성수", "성동구", "seoul-seongdong");

	private final String label;

	private final String gu;

	private final String regionSlug;

	Area(String label, String gu, String regionSlug) {
		this.label = label;
		this.gu = gu;
		this.regionSlug = regionSlug;
	}

	public String label() {
		return label;
	}

	public String gu() {
		return gu;
	}

	public String regionSlug() {
		return regionSlug;
	}

}
