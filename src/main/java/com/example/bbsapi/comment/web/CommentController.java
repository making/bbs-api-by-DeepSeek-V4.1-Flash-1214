package com.example.bbsapi.comment.web;

import java.time.Instant;
import java.util.List;
import java.util.Map;
import java.util.Objects;

import org.jspecify.annotations.Nullable;

import org.springframework.http.HttpStatus;
import org.springframework.http.ResponseEntity;
import org.springframework.util.MultiValueMap;
import org.springframework.web.bind.annotation.DeleteMapping;
import org.springframework.web.bind.annotation.GetMapping;
import org.springframework.web.bind.annotation.PathVariable;
import org.springframework.web.bind.annotation.PostMapping;
import org.springframework.web.bind.annotation.RequestBody;
import org.springframework.web.bind.annotation.RequestMapping;
import org.springframework.web.bind.annotation.RequestParam;
import org.springframework.web.bind.annotation.ResponseStatus;
import org.springframework.web.bind.annotation.RestController;

import com.example.bbsapi.comment.Comment;
import com.example.bbsapi.comment.CommentDraft;
import com.example.bbsapi.comment.CommentPage;
import com.example.bbsapi.comment.CommentPageRequest;
import com.example.bbsapi.comment.CommentService;

/**
 * REST endpoints for posting, listing, and deleting comments.
 */
@RestController
@RequestMapping("/api/v1/comments")
public class CommentController {

	private final CommentService commentService;

	public CommentController(CommentService commentService) {
		this.commentService = commentService;
	}

	/**
	 * Creates a new comment.
	 * @param request comment payload
	 * @return the created comment with status 201
	 */
	@PostMapping
	public ResponseEntity<CommentResponse> create(@RequestBody Map<String, Object> request) {
		CommentDraft draft = CommentDraft.SCHEMA.validated(request);
		Comment comment = this.commentService.create(draft);
		return ResponseEntity.status(HttpStatus.CREATED)
			.body(CommentResponse.builder()
				.id(comment.id())
				.author(comment.author())
				.content(comment.content())
				.createdAt(comment.createdAt())
				.build());
	}

	/**
	 * Lists comments with pagination and sorting.
	 * @param params query parameters ({@code page}, {@code limit}, {@code sort})
	 * @return page of comments with pagination metadata
	 */
	@GetMapping
	public CommentListResponse list(@RequestParam MultiValueMap<String, String> params) {
		CommentPageRequest pageRequest = CommentPageRequest.PARAMETER_SCHEMA.validated(params);
		CommentPage commentPage = this.commentService.getComments(pageRequest);
		long totalPages = (commentPage.totalComments() + commentPage.limit() - 1) / commentPage.limit();
		List<CommentResponse> data = commentPage.comments()
			.stream()
			.map((comment) -> CommentResponse.builder()
				.id(comment.id())
				.author(comment.author())
				.content(comment.content())
				.createdAt(comment.createdAt())
				.build())
			.toList();
		PaginationResponse pagination = PaginationResponse.builder()
			.totalComments(commentPage.totalComments())
			.totalPages(totalPages)
			.currentPage(commentPage.page())
			.limit(commentPage.limit())
			.hasNextPage(commentPage.page() < totalPages)
			.hasPrevPage(commentPage.page() > 1)
			.build();
		return new CommentListResponse(data, pagination);
	}

	/**
	 * Deletes a comment by ID.
	 * @param commentId unique ID of the comment to delete
	 */
	@DeleteMapping("/{commentId}")
	@ResponseStatus(HttpStatus.NO_CONTENT)
	public void delete(@PathVariable("commentId") String commentId) {
		this.commentService.delete(Comment.ID.named("commentId").validated(commentId));
	}

	/** Response body representing a single comment. */
	public record CommentResponse(String id, String author, String content, Instant createdAt) {

		public static IdStage builder() {
			return new Builder();
		}

		/** First stage of the {@link CommentResponse} builder; requires the ID. */
		public interface IdStage {

			AuthorStage id(String id);

		}

		/** Second stage of the {@link CommentResponse} builder; requires the author. */
		public interface AuthorStage {

			ContentStage author(String author);

		}

		/** Third stage of the {@link CommentResponse} builder; requires the content. */
		public interface ContentStage {

			CreatedAtStage content(String content);

		}

		/**
		 * Fourth stage of the {@link CommentResponse} builder; requires the timestamp.
		 */
		public interface CreatedAtStage {

			BuildStage createdAt(Instant createdAt);

		}

		/** Final stage of the {@link CommentResponse} builder. */
		public interface BuildStage {

			CommentResponse build();

		}

		/** Staged builder for {@link CommentResponse}. */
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
			public CommentResponse build() {
				return new CommentResponse(Objects.requireNonNull(this.id, "id is required"),
						Objects.requireNonNull(this.author, "author is required"),
						Objects.requireNonNull(this.content, "content is required"),
						Objects.requireNonNull(this.createdAt, "createdAt is required"));
			}

		}

	}

	/** Pagination metadata for comment listings. */
	public record PaginationResponse(long totalComments, long totalPages, int currentPage, int limit,
			boolean hasNextPage, boolean hasPrevPage) {

		public static TotalCommentsStage builder() {
			return new Builder();
		}

		/** First stage of the {@link PaginationResponse} builder. */
		public interface TotalCommentsStage {

			TotalPagesStage totalComments(long totalComments);

		}

		/** Second stage of the {@link PaginationResponse} builder. */
		public interface TotalPagesStage {

			CurrentPageStage totalPages(long totalPages);

		}

		/** Third stage of the {@link PaginationResponse} builder. */
		public interface CurrentPageStage {

			LimitStage currentPage(int currentPage);

		}

		/** Fourth stage of the {@link PaginationResponse} builder. */
		public interface LimitStage {

			HasNextPageStage limit(int limit);

		}

		/** Fifth stage of the {@link PaginationResponse} builder. */
		public interface HasNextPageStage {

			HasPrevPageStage hasNextPage(boolean hasNextPage);

		}

		/** Sixth stage of the {@link PaginationResponse} builder. */
		public interface HasPrevPageStage {

			BuildStage hasPrevPage(boolean hasPrevPage);

		}

		/** Final stage of the {@link PaginationResponse} builder. */
		public interface BuildStage {

			PaginationResponse build();

		}

		/** Staged builder for {@link PaginationResponse}. */
		private static final class Builder implements TotalCommentsStage, TotalPagesStage, CurrentPageStage, LimitStage,
				HasNextPageStage, HasPrevPageStage, BuildStage {

			private long totalComments;

			private long totalPages;

			private int currentPage;

			private int limit;

			private boolean hasNextPage;

			private boolean hasPrevPage;

			private Builder() {
			}

			@Override
			public TotalPagesStage totalComments(long totalComments) {
				this.totalComments = totalComments;
				return this;
			}

			@Override
			public CurrentPageStage totalPages(long totalPages) {
				this.totalPages = totalPages;
				return this;
			}

			@Override
			public LimitStage currentPage(int currentPage) {
				this.currentPage = currentPage;
				return this;
			}

			@Override
			public HasNextPageStage limit(int limit) {
				this.limit = limit;
				return this;
			}

			@Override
			public HasPrevPageStage hasNextPage(boolean hasNextPage) {
				this.hasNextPage = hasNextPage;
				return this;
			}

			@Override
			public BuildStage hasPrevPage(boolean hasPrevPage) {
				this.hasPrevPage = hasPrevPage;
				return this;
			}

			@Override
			public PaginationResponse build() {
				return new PaginationResponse(this.totalComments, this.totalPages, this.currentPage, this.limit,
						this.hasNextPage, this.hasPrevPage);
			}

		}

	}

	/** Response body for paginated comment listings. */
	public record CommentListResponse(List<CommentResponse> data, PaginationResponse pagination) {
	}

}
