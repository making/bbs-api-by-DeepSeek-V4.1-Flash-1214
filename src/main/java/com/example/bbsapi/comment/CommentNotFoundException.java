package com.example.bbsapi.comment;

/**
 * Thrown when a requested comment does not exist.
 */
public class CommentNotFoundException extends RuntimeException {

	public CommentNotFoundException(String message) {
		super(message);
	}

}
