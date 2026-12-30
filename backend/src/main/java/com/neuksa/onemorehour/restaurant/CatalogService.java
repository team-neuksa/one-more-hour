package com.neuksa.onemorehour.restaurant;

import java.util.concurrent.TimeUnit;

import com.neuksa.onemorehour.genrank.GenRankClient;
import org.slf4j.Logger;
import org.slf4j.LoggerFactory;
import org.springframework.scheduling.annotation.Scheduled;
import org.springframework.stereotype.Service;

/** 지금 비교할 식당 목록. 키가 있으면 GenRank에서 받고, 그 전이나 실패했을 때는 예시를 준다. */
@Service
public class CatalogService {

	private static final Logger log = LoggerFactory.getLogger(CatalogService.class);

	/** EXAMPLE 키 없음, LOADING 받는 중, READY 실제 식당, FAILED 받지 못함. */
	public enum State {

		EXAMPLE, LOADING, READY, FAILED

	}

	public record Snapshot(State state, String error, Catalog catalog) {
	}

	private final GenRankClient client;

	private final GenRankCatalog source;

	private volatile Snapshot current;

	CatalogService(GenRankClient client, GenRankCatalog source) {
		this.client = client;
		this.source = source;
		this.current = new Snapshot(client.hasKey() ? State.LOADING : State.EXAMPLE, null, ExampleCatalog.create());
	}

	public Snapshot current() {
		return current;
	}

	/** 켜질 때 한 번, 그 뒤 6시간마다. 저장한 응답이 새것이면 GenRank를 부르지 않는다. */
	@Scheduled(initialDelay = 0, fixedDelay = 6, timeUnit = TimeUnit.HOURS)
	void refresh() {
		if (!client.hasKey()) {
			log.info("GENRANK_API_KEY가 없어 예시 식당을 씁니다.");
			return;
		}
		try {
			Catalog catalog = source.load();
			current = new Snapshot(State.READY, null, catalog);
			log.info("GenRank 식당 {}곳을 씁니다. 측정 주 {}", catalog.restaurants().size(), catalog.finding().week());
		}
		catch (RuntimeException ex) {
			log.error("GenRank 식당을 준비하지 못했습니다. {}", ex.getMessage());
			if (current.state() != State.READY) {
				current = new Snapshot(State.FAILED, ex.getMessage(), current.catalog());
			}
		}
	}

}
