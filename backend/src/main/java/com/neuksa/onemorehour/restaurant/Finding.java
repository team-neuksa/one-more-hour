package com.neuksa.onemorehour.restaurant;

import java.util.List;

/**
 * 식당을 추천한 AI 답변이 막차를 말하는지 센 결과. 말이 나온 횟수가 아니라 답변 수다.
 * @param week GenRank 측정 주(일요일). 이 주의 답변만 센다
 * @param answers 살펴본 답변 수
 * @param lastTrain 그중 막차나 귀가를 말한 답변 수
 * @param hours 그중 영업시간을 말한 답변 수
 * @param questions AI에게 던진 질문과 GenRank 원본 주소
 */
public record Finding(String week, int answers, int lastTrain, int hours, List<Question> questions) {

	public record Question(String text, String url) {
	}

}
