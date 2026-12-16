package com.example.bbsapi.comment;

import java.util.Map;

import am.ik.yavi.arguments.Arguments3Validator;
import am.ik.yavi.arguments.IntegerValidator;
import am.ik.yavi.core.ValueValidator;
import am.ik.yavi.input.ObjectInputValidator;
import am.ik.yavi.validator.Yavi;
import org.jspecify.annotations.Nullable;

/**
 * Validated pagination and sort parameters for comment listings.
 *
 * @param page 1-based page number
 * @param limit number of comments per page (1 to 100)
 * @param sort sort order
 */
public record CommentPageRequest(int page, int limit, SortOrder sort) {

	public static final int DEFAULT_PAGE = 1;

	public static final int DEFAULT_LIMIT = 20;

	public static final int MAX_LIMIT = 100;

	/** Single-value validator for the page number. */
	public static final IntegerValidator<Integer> PAGE = Yavi._integer("page", (c) -> c.greaterThanOrEqual(1));

	/** Single-value validator for the page size. */
	public static final IntegerValidator<Integer> LIMIT = Yavi._integer("limit",
			(c) -> c.greaterThanOrEqual(1).lessThanOrEqual(MAX_LIMIT));

	/** Single-value validator for the sort order. */
	public static final ValueValidator<SortOrder, SortOrder> SORT = Yavi._enum("sort", SortOrder.class).ignoringCase();

	/** Schema for map input with defaults, rejecting unknown keys. */
	public static final ObjectInputValidator<CommentPageRequest> SCHEMA = Yavi.schema()
		._integer(PAGE)
		.defaultValue(DEFAULT_PAGE)
		._integer(LIMIT)
		.defaultValue(DEFAULT_LIMIT)
		._enum(SORT)
		.defaultValue(SortOrder.NEWEST)
		.fromMap(CommentPageRequest::new)
		.rejectingUnknownProperties();

	/** Schema for reading the request from query parameters. */
	public static final ValueValidator<Map<String, ?>, CommentPageRequest> PARAMETER_SCHEMA = SCHEMA
		.readingParameters();

	/** Schema validating typed values into a {@link CommentPageRequest}. */
	public static final Arguments3Validator<Integer, Integer, SortOrder, CommentPageRequest> TYPED_SCHEMA = Yavi
		.schema()
		._integer(PAGE)
		._integer(LIMIT)
		._enum(SORT)
		.apply(CommentPageRequest::new);

	/**
	 * Returns the zero-based row offset for this page.
	 * @return number of rows to skip before this page
	 */
	public long offset() {
		return (long) (this.page - 1) * this.limit;
	}

	public static PageStage builder() {
		return new Builder();
	}

	/**
	 * First stage of the {@link CommentPageRequest} builder; requires the page number.
	 */
	public interface PageStage {

		LimitStage page(int page);

	}

	/** Second stage of the {@link CommentPageRequest} builder; requires the page size. */
	public interface LimitStage {

		SortStage limit(int limit);

	}

	/** Third stage of the {@link CommentPageRequest} builder; requires the sort order. */
	public interface SortStage {

		BuildStage sort(SortOrder sort);

	}

	/** Final stage of the {@link CommentPageRequest} builder. */
	public interface BuildStage {

		CommentPageRequest build();

	}

	/** Staged builder for {@link CommentPageRequest}. */
	private static final class Builder implements PageStage, LimitStage, SortStage, BuildStage {

		private int page;

		private int limit;

		@Nullable private SortOrder sort;

		private Builder() {
		}

		@Override
		public LimitStage page(int page) {
			this.page = page;
			return this;
		}

		@Override
		public SortStage limit(int limit) {
			this.limit = limit;
			return this;
		}

		@Override
		public BuildStage sort(SortOrder sort) {
			this.sort = sort;
			return this;
		}

		@Override
		public CommentPageRequest build() {
			return TYPED_SCHEMA.validated(this.page, this.limit, this.sort);
		}

	}

}
