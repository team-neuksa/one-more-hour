package com.neuksa.onemorehour.genrank;

/** 문구에는 키가 들어 있지 않다. */
public class GenRankException extends RuntimeException {

	GenRankException(String message, Throwable cause) {
		super(message, cause);
	}

}
