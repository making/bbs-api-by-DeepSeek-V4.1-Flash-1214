package com.example.bbsapi.comment;

import java.util.List;

import org.springframework.jdbc.core.simple.JdbcClient;
import org.springframework.stereotype.Repository;

/**
 * Persists and retrieves comments using SQLite via {@link JdbcClient}.
 */
@Repository
public class CommentRepository {

	private final JdbcClient jdbcClient;

	public CommentRepository(JdbcClient jdbcClient) {
		this.jdbcClient = jdbcClient;
	}

	/**
	 * Inserts a new comment.
	 * @param comment comment to store
	 */
	public void save(Comment comment) {
		this.jdbcClient.sql("""
				INSERT INTO comments (id, author, content, created_at)
				VALUES (:id, :author, :content, :createdAt)
				""").params(Comment.SCHEMA.toMap(comment)).update();
	}

	/**
	 * Returns the comments for the requested page, ordered by creation time.
	 * @param request validated page request
	 * @return comments in the page; empty if the page is beyond the last one
	 */
	public List<Comment> findPage(CommentPageRequest request) {
		String direction = request.sort().direction();
		String sql = """
				SELECT id, author, content, created_at AS "createdAt"
				FROM comments
				ORDER BY created_at %s, rowid %s
				LIMIT :limit OFFSET :offset
				""".formatted(direction, direction);
		return this.jdbcClient.sql(sql)
			.param("limit", request.limit())
			.param("offset", request.offset())
			.query()
			.listOfRows()
			.stream()
			.map(Comment.SCHEMA::validated)
			.toList();
	}

	/**
	 * Returns the total number of stored comments.
	 * @return total comment count
	 */
	public long count() {
		Long count = this.jdbcClient.sql("SELECT COUNT(*) FROM comments").query(Long.class).single();
		return (count != null) ? count : 0L;
	}

	/**
	 * Deletes the comment with the given ID.
	 * @param id comment ID
	 * @return {@code true} if a comment was deleted
	 */
	public boolean deleteById(String id) {
		return this.jdbcClient.sql("DELETE FROM comments WHERE id = :id").param("id", id).update() > 0;
	}

}
