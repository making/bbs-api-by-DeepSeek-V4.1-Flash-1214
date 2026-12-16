package com.example.bbsapi.comment;

import java.util.List;
import java.util.Objects;

import org.jspecify.annotations.Nullable;

/**
 * A page of comments together with the total comment count.
 *
 * @param comments comments in the requested page
 * @param totalComments total number of comments across all pages
 * @param page 1-based page number
 * @param limit requested page size
 */
public record CommentPage(List<Comment> comments, long totalComments, int page, int limit) {

	public static Builder builder() {
		return new Builder();
	}

	/** Builder for {@link CommentPage}. */
	public static final class Builder {

		@Nullable private List<Comment> comments;

		private long totalComments;

		private int page;

		private int limit;

		private Builder() {
		}

		public Builder comments(List<Comment> comments) {
			this.comments = comments;
			return this;
		}

		public Builder totalComments(long totalComments) {
			this.totalComments = totalComments;
			return this;
		}

		public Builder page(int page) {
			this.page = page;
			return this;
		}

		public Builder limit(int limit) {
			this.limit = limit;
			return this;
		}

		public CommentPage build() {
			return new CommentPage(Objects.requireNonNull(this.comments, "comments is required"), this.totalComments,
					this.page, this.limit);
		}

	}

}
