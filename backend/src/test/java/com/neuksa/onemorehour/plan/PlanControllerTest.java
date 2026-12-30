package com.neuksa.onemorehour.plan;

import static org.assertj.core.api.Assertions.assertThat;
import static org.springframework.test.web.servlet.request.MockMvcRequestBuilders.get;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.jsonPath;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.status;

import org.junit.jupiter.api.Test;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.boot.test.context.SpringBootTest;
import org.springframework.boot.webmvc.test.autoconfigure.AutoConfigureMockMvc;
import org.springframework.test.web.servlet.MockMvc;
import tools.jackson.databind.JsonNode;
import tools.jackson.databind.json.JsonMapper;

@SpringBootTest(properties = "genrank.api-key=")
@AutoConfigureMockMvc
class PlanControllerTest {

	@Autowired
	MockMvc mvc;

	private JsonNode plan(String query) throws Exception {
		return JsonMapper.shared()
			.readTree(mvc.perform(get("/api/plan?" + query))
				.andExpect(status().isOk())
				.andReturn()
				.getResponse()
				.getContentAsByteArray());
	}

	@Test
	void togetherIsEarliestLeaveAndSorted() throws Exception {
		JsonNode plan = plan("dest=인천&dest=수원&dest=의정부&dest=잠실");
		assertThat(plan.path("source").path("example").asBoolean()).isTrue();
		assertThat(plan.path("choices").size()).isEqualTo(15);
		int previous = Integer.MAX_VALUE;
		for (JsonNode choice : plan.path("choices")) {
			int earliest = Integer.MAX_VALUE;
			for (JsonNode m : choice.path("members")) {
				assertThat(m.path("leave").asInt())
					.isEqualTo(m.path("train").asInt() - m.path("walk").asInt() - 10);
				earliest = Math.min(earliest, m.path("leave").asInt());
			}
			assertThat(choice.path("together").asInt()).isEqualTo(earliest).isLessThanOrEqualTo(previous);
			previous = earliest;
		}
	}

	@Test
	void bestAreaDependsOnMembers() throws Exception {
		assertThat(plan("dest=의정부&dest=잠실").at("/choices/0/areaLabel").asString()).isEqualTo("성수");
		assertThat(plan("dest=잠실&dest=사당").at("/choices/0/areaLabel").asString()).isEqualTo("강남");
		assertThat(plan("dest=인천&dest=수원").at("/choices/0/areaLabel").asString()).isEqualTo("홍대");
	}

	@Test
	void memberLivingNearbyWalksHome() throws Exception {
		JsonNode choice = plan("dest=강남&dest=강남&area=GANGNAM").at("/choices/0");
		assertThat(choice.path("areaLabel").asString()).isEqualTo("강남");
		assertThat(choice.at("/members/0/way").asString()).isEqualTo("WALK");
		assertThat(choice.path("together").isNull()).isTrue();
	}

	@Test
	void explainsBadInput() throws Exception {
		mvc.perform(get("/api/plan?dest=인천&dest=정자"))
			.andExpect(status().isBadRequest())
			.andExpect(jsonPath("$.message").value(org.hamcrest.Matchers.containsString("정자")));
		mvc.perform(get("/api/plan?dest=인천")).andExpect(status().isBadRequest());
	}

}
