package com.neuksa.onemorehour.genrank;

import org.springframework.boot.context.properties.ConfigurationProperties;

@ConfigurationProperties("genrank")
record GenRankProperties(String baseUrl, String apiKey) {
}
