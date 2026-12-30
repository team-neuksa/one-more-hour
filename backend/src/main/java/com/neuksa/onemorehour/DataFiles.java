package com.neuksa.onemorehour;

import java.io.BufferedReader;
import java.io.IOException;
import java.io.InputStreamReader;
import java.io.UncheckedIOException;
import java.nio.charset.StandardCharsets;
import java.util.List;
import java.util.zip.GZIPInputStream;

import org.springframework.core.io.ClassPathResource;

/** tools/prepare_data.py가 만든 data/*.tsv.gz를 읽는다. */
public final class DataFiles {

	private DataFiles() {
	}

	public static List<String[]> rows(String name) {
		try (BufferedReader reader = new BufferedReader(new InputStreamReader(
				new GZIPInputStream(new ClassPathResource("data/" + name).getInputStream()), StandardCharsets.UTF_8))) {
			return reader.lines().map(line -> line.split("\t", -1)).toList();
		}
		catch (IOException ex) {
			throw new UncheckedIOException(name + "을 읽지 못했습니다.", ex);
		}
	}

}
