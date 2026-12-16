package com.example.bbsapi.comment;

import java.time.Instant;
import java.time.InstantSource;
import java.time.temporal.ChronoUnit;
import java.util.List;
import java.util.UUID;

import org.springframework.stereotype.Service;

/**
 * Application service for managing comments.
 */
@Service
public class CommentService {

	private final CommentRepository commentRepository;

	private final InstantSource instantSource;

	public CommentService(CommentRepository commentRepository, InstantSource instantSource) {
		this.commentRepository = commentRepository;
		this.instantSource = instantSource;
	}

	/**
	 * Creates and stores a new comment.
	 * @param draft validated comment input
	 * @return the created comment
	 */
	public Comment create(CommentDraft draft) {
		Comment comment = Comment.builder()
			.id(UUID.randomUUID().toString())
			.author(draft.author())
			.content(draft.content())
			.createdAt(this.instantSource.instant().truncatedTo(ChronoUnit.MILLIS))
			.build();
		this.commentRepository.save(comment);
		return comment;
	}

	/**
	 * Returns a page of comments.
	 * @param request validated page request
	 * @return comments in the page with pagination totals
	 */
	public CommentPage getComments(CommentPageRequest request) {
		List<Comment> comments = this.commentRepository.findPage(request);
		long totalComments = this.commentRepository.count();
		return CommentPage.builder()
			.comments(comments)
			.totalComments(totalComments)
			.page(request.page())
			.limit(request.limit())
			.build();
	}

	/**
	 * Deletes a comment by ID.
	 * @param commentId comment ID
	 * @throws CommentNotFoundException if no comment exists with the given ID
	 */
	public void delete(String commentId) {
		if (!this.commentRepository.deleteById(commentId)) {
			throw new CommentNotFoundException("Comment not found: %s".formatted(commentId));
		}
	}

}
