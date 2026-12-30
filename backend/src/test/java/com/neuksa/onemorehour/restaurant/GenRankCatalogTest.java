package com.neuksa.onemorehour.restaurant;

import static org.assertj.core.api.Assertions.assertThat;
import static org.mockito.ArgumentMatchers.anyString;
import static org.mockito.ArgumentMatchers.eq;
import static org.mockito.Mockito.mock;
import static org.mockito.Mockito.when;

import java.util.List;

import com.neuksa.onemorehour.genrank.GenRankClient;
import com.neuksa.onemorehour.genrank.GenRankProperties;
import org.junit.jupiter.api.Test;
import tools.jackson.databind.JsonNode;
import tools.jackson.databind.json.JsonMapper;

/** 응답 모양은 GenRank API 문서(2026-12-30)를 따른다. 식당 이름은 지어냈다. */
class GenRankCatalogTest {

	private static JsonNode json(String text) {
		return JsonMapper.shared().readTree(text.replace('\'', '"'));
	}

	@Test
	void countsAnswersPerRestaurant() {
		GenRankClient client = mock(GenRankClient.class);
		when(client.regions()).thenReturn(json("""
				{'regions':[
				 {'slug':'seoul-gangnam','leaves':[{'key':'places-dining','published':true},{'key':'places-dining-korean','published':false}]},
				 {'slug':'seoul-mapo','leaves':[]},{'slug':'seoul-seongdong','leaves':[]}]}"""));
		when(client.questions("places-dining", "seoul-gangnam"))
			.thenReturn(json("{'questions':[{'slug':'q1','status':'active'},{'slug':'old','status':'active'},{'slug':'q0','status':'retired'}]}"));
		when(client.results(eq(List.of("q1", "old")), anyString())).thenReturn(json("""
				{'results':[{'question':{'slug':'q1','text':'강남 회식 식당은?'},'week_start':'2026-12-27','responses':[
				 {'model_id':'m1','response_text':'추천합니다.\\n- **나식당**: 넓은 방이 있어 모임에 좋습니다.','entities':[{'slug':'na','name':'나식당','rank':1},{'slug':'x','name':'없는식당','rank':2}]},
				 {'model_id':'m2','response_text':'가식당과 나식당. 막차 시간을 확인하세요. 막차, 막차. 영업시간 11:00, 영업 시간 22:00','entities':[{'slug':'ga','name':'가식당','rank':1},{'slug':'na','name':'나식당','rank':2}]},
				 {'model_id':'m3','response_text':null,'entities':[]}]},
				 {'question':{'slug':'old','text':'지난주 질문'},'week_start':'2026-12-20','responses':[{'model_id':'m1','response_text':'막차','entities':[]}]}]}"""));
		ShopFinder shops = new ShopFinder(List.of(new ShopFinder.Shop("강남구", "가식당", "", "가 주소", 37.5, 127.0),
				new ShopFinder.Shop("강남구", "나식당", "", "나 주소", 37.5, 127.0)));

		Catalog catalog = new GenRankCatalog(client, shops, new GenRankProperties("", "", null, null, null, 6)).load();

		Finding finding = catalog.finding();
		assertThat(finding.week()).isEqualTo("2026-12-27");
		assertThat(finding.answers()).isEqualTo(2);
		assertThat(finding.lastTrain()).isEqualTo(1);
		assertThat(finding.hours()).isEqualTo(1);
		assertThat(finding.questions())
			.containsExactly(new Finding.Question("강남 회식 식당은?", "https://www.genrank.com/ko-kr/q/q1"));
		assertThat(catalog.restaurants()).extracting(Restaurant::name).containsExactly("나식당", "가식당");
		Restaurant first = catalog.restaurants().getFirst();
		assertThat(first.mentions()).isEqualTo(2);
		assertThat(first.quote()).isEqualTo("나식당: 넓은 방이 있어 모임에 좋습니다.");
		assertThat(first.questionUrl()).isEqualTo("https://www.genrank.com/ko-kr/q/q1");
	}

}
