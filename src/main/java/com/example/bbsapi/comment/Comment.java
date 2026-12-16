package com.example.bbsapi.comment;

import java.time.Instant;

import am.ik.yavi.arguments.Arguments4Validator;
import am.ik.yavi.arguments.InstantValidator;
import am.ik.yavi.core.ReversibleValueValidator;
import am.ik.yavi.input.ObjectInputValidator;
import am.ik.yavi.validator.Yavi;
import org.jspecify.annotations.Nullable;

/**
 * A comment posted to the bulletin board.
 *
 * @param id unique identifier
 * @param author name of the comment author
 * @param content body of the comment
 * @param createdAt creation timestamp
 */
public record Comment(String id, String author, String content, Instant createdAt) {

	/** Single-value validator for comment author names. */
	public static final ReversibleValueValidator<String, String> AUTHOR = Yavi._string("author", (c) -> c.notBlank());

	/** Single-value validator for comment content. */
	public static final ReversibleValueValidator<String, String> CONTENT = Yavi._string("content", (c) -> c.notBlank());

	/** Single-value validator for comment identifiers. */
	public static final ReversibleValueValidator<String, String> ID = Yavi._string("id", (c) -> c.notBlank().uuid());

	/** Reversible validator for the epoch-millisecond form of a creation timestamp. */
	public static final ReversibleValueValidator<Long, Instant> CREATED_AT_EPOCH_MILLIS = Yavi._long("createdAt")
		.map(Instant::ofEpochMilli, Instant::toEpochMilli);

	/** Single-value validator for comment creation timestamps in Java form. */
	public static final InstantValidator<Instant> CREATED_AT = Yavi._instant("createdAt");

	/**
	 * Schema reading and writing a comment as a map, such as SQL statement parameters and
	 * rows.
	 */
	public static final ObjectInputValidator.Reversible<Comment> SCHEMA = Yavi.reversibleSchema()
		._string(ID)
		._string(AUTHOR)
		._string(CONTENT)
		._long(CREATED_AT_EPOCH_MILLIS)
		.fromMapReversible(Comment::new, Comment::id, Comment::author, Comment::content, Comment::createdAt)
		.rejectingUnknownProperties();

	/** Schema validating typed values into a {@link Comment}. */
	public static final Arguments4Validator<String, String, String, Instant, Comment> TYPED_SCHEMA = Yavi.schema()
		._string(ID)
		._string(AUTHOR)
		._string(CONTENT)
		._instant(CREATED_AT)
		.apply(Comment::new);

	public static IdStage builder() {
		return new Builder();
	}

	/** First stage of the {@link Comment} builder; requires the comment ID. */
	public interface IdStage {

		AuthorStage id(String id);

	}

	/** Second stage of the {@link Comment} builder; requires the author. */
	public interface AuthorStage {

		ContentStage author(String author);

	}

	/** Third stage of the {@link Comment} builder; requires the content. */
	public interface ContentStage {

		CreatedAtStage content(String content);

	}

	/** Fourth stage of the {@link Comment} builder; requires the creation timestamp. */
	public interface CreatedAtStage {

		BuildStage createdAt(Instant createdAt);

	}

	/** Final stage of the {@link Comment} builder. */
	public interface BuildStage {

		Comment build();

	}

	/** Staged builder for {@link Comment}. */
	private static final class Builder implements IdStage, AuthorStage, ContentStage, CreatedAtStage, BuildStage {

		@Nullable private String id;

		@Nullable private String author;

		@Nullable private String content;

		@Nullable private Instant createdAt;

		private Builder() {
		}

		@Override
		public AuthorStage id(String id) {
			this.id = id;
			return this;
		}

		@Override
		public ContentStage author(String author) {
			this.author = author;
			return this;
		}

		@Override
		public CreatedAtStage content(String content) {
			this.content = content;
			return this;
		}

		@Override
		public BuildStage createdAt(Instant createdAt) {
			this.createdAt = createdAt;
			return this;
		}

		@Override
		public Comment build() {
			return TYPED_SCHEMA.validated(this.id, this.author, this.content, this.createdAt);
		}

	}

}
