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

		public static Builder builder() {
			return new Builder();
		}

		/** Builder for {@link CommentResponse}. */
		public static final class Builder {

			@Nullable private String id;

			@Nullable private String author;

			@Nullable private String content;

			@Nullable private Instant createdAt;

			private Builder() {
			}

			public Builder id(String id) {
				this.id = id;
				return this;
			}

			public Builder author(String author) {
				this.author = author;
				return this;
			}

			public Builder content(String content) {
				this.content = content;
				return this;
			}

			public Builder createdAt(Instant createdAt) {
				this.createdAt = createdAt;
				return this;
			}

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

		public static Builder builder() {
			return new Builder();
		}

		/** Builder for {@link PaginationResponse}. */
		public static final class Builder {

			private long totalComments;

			private long totalPages;

			private int currentPage;

			private int limit;

			private boolean hasNextPage;

			private boolean hasPrevPage;

			private Builder() {
			}

			public Builder totalComments(long totalComments) {
				this.totalComments = totalComments;
				return this;
			}

			public Builder totalPages(long totalPages) {
				this.totalPages = totalPages;
				return this;
			}

			public Builder currentPage(int currentPage) {
				this.currentPage = currentPage;
				return this;
			}

			public Builder limit(int limit) {
				this.limit = limit;
				return this;
			}

			public Builder hasNextPage(boolean hasNextPage) {
				this.hasNextPage = hasNextPage;
				return this;
			}

			public Builder hasPrevPage(boolean hasPrevPage) {
				this.hasPrevPage = hasPrevPage;
				return this;
			}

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
