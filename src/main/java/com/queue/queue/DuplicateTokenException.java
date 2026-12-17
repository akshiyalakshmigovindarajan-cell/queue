package com.queue.queue;

public class DuplicateTokenException extends RuntimeException {
	public final Token token;
	 public DuplicateTokenException(String msg,Token token){ super(msg); this.token=token; }
}
