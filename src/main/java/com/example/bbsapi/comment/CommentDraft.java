package com.example.bbsapi.comment;

import am.ik.yavi.input.ObjectInputValidator;
import am.ik.yavi.validator.Yavi;

/**
 * Input for posting a new comment.
 *
 * @param author name of the comment author
 * @param content body of the comment
 */
public record CommentDraft(String author, String content) {

	/** Schema for reading a comment draft from a JSON body, rejecting unknown keys. */
	public static final ObjectInputValidator<CommentDraft> SCHEMA = Yavi.schema()
		._string(Comment.AUTHOR)
		._string(Comment.CONTENT)
		.fromMap(CommentDraft::new)
		.rejectingUnknownProperties();

}
