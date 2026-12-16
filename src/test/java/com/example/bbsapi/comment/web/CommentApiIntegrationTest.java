package com.example.bbsapi.comment.web;

import java.nio.file.Path;
import java.time.Instant;
import java.util.Map;
import java.util.UUID;

import am.ik.yavi.core.ConstraintViolation;
import am.ik.yavi.core.ConstraintViolationsException;

import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.Test;
import org.junit.jupiter.api.io.TempDir;

import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.boot.resttestclient.autoconfigure.AutoConfigureRestTestClient;
import org.springframework.boot.test.context.SpringBootTest;
import org.springframework.http.MediaType;
import org.springframework.jdbc.core.simple.JdbcClient;
import org.springframework.test.context.DynamicPropertyRegistry;
import org.springframework.test.context.DynamicPropertySource;
import org.springframework.test.web.servlet.client.RestTestClient;

import com.example.bbsapi.comment.Comment;
import com.example.bbsapi.comment.CommentPageRequest;
import com.example.bbsapi.comment.web.CommentController.CommentListResponse;
import com.example.bbsapi.comment.web.CommentController.CommentResponse;
import com.example.bbsapi.comment.web.CommentController.PaginationResponse;
import com.example.bbsapi.comment.web.GlobalExceptionHandler.ErrorResponse;

import static org.assertj.core.api.Assertions.assertThat;
import static org.assertj.core.api.Assertions.assertThatThrownBy;

@SpringBootTest(webEnvironment = SpringBootTest.WebEnvironment.RANDOM_PORT)
@AutoConfigureRestTestClient
class CommentApiIntegrationTest {

	@TempDir
	static Path tempDir;

	@DynamicPropertySource
	static void registerProperties(DynamicPropertyRegistry registry) {
		registry.add("spring.datasource.url",
				() -> "jdbc:sqlite:%s".formatted(tempDir.resolve("test.db").toAbsolutePath()));
	}

	@Autowired
	private RestTestClient client;

	@Autowired
	private JdbcClient jdbcClient;

	@BeforeEach
	void clearComments() {
		this.jdbcClient.sql("DELETE FROM comments").update();
	}

	@Test
	void createsAndListsCommentsNewestFirst() {
		CommentResponse first = createComment("alice", "hello");
		assertThat(first.id()).isNotBlank();
		assertThat(first.author()).isEqualTo("alice");
		assertThat(first.content()).isEqualTo("hello");
		assertThat(first.createdAt()).isNotNull();

		createComment("bob", "world");

		CommentListResponse list = getComments("/api/v1/comments");
		assertThat(list.data()).extracting(CommentResponse::author).containsExactly("bob", "alice");
		assertThat(list.pagination()).isEqualTo(PaginationResponse.builder()
			.totalComments(2)
			.totalPages(1)
			.currentPage(1)
			.limit(20)
			.hasNextPage(false)
			.hasPrevPage(false)
			.build());
	}

	@Test
	void paginatesAndSortsComments() {
		for (int i = 1; i <= 5; i++) {
			createComment("author%d".formatted(i), "content%d".formatted(i));
		}

		CommentListResponse secondPage = getComments("/api/v1/comments?page=2&limit=2&sort=oldest");
		assertThat(secondPage.data()).extracting(CommentResponse::content).containsExactly("content3", "content4");
		assertThat(secondPage.pagination()).isEqualTo(PaginationResponse.builder()
			.totalComments(5)
			.totalPages(3)
			.currentPage(2)
			.limit(2)
			.hasNextPage(true)
			.hasPrevPage(true)
			.build());

		CommentListResponse newestPage = getComments("/api/v1/comments?page=1&limit=2&sort=newest");
		assertThat(newestPage.data()).extracting(CommentResponse::content).containsExactly("content5", "content4");

		CommentListResponse beyondLast = getComments("/api/v1/comments?page=4&limit=2");
		assertThat(beyondLast.data()).isEmpty();
		assertThat(beyondLast.pagination().hasNextPage()).isFalse();
		assertThat(beyondLast.pagination().hasPrevPage()).isTrue();
	}

	@Test
	void deletesCommentAndReturnsNotFoundAfterwards() {
		CommentResponse created = createComment("alice", "to delete");

		this.client.delete()
			.uri("/api/v1/comments/{id}", created.id())
			.exchange()
			.expectStatus()
			.isNoContent()
			.expectBody()
			.isEmpty();

		assertThat(getComments("/api/v1/comments").pagination().totalComments()).isZero();

		ErrorResponse error = this.client.delete()
			.uri("/api/v1/comments/{id}", created.id())
			.exchange()
			.expectStatus()
			.isNotFound()
			.expectBody(ErrorResponse.class)
			.returnResult()
			.getResponseBody();
		assertThat(error).isNotNull();
		assertThat(error.status()).isEqualTo(404);
		assertThat(error.error()).isEqualTo("Not Found");
		assertThat(error.message()).isEqualTo("Comment not found: %s".formatted(created.id()));
		assertThat(error.path()).isEqualTo("/api/v1/comments/%s".formatted(created.id()));
		assertThat(error.timestamp()).isNotNull();

		ErrorResponse invalidId = this.client.delete()
			.uri("/api/v1/comments/{id}", "not-a-uuid")
			.exchange()
			.expectStatus()
			.isBadRequest()
			.expectBody(ErrorResponse.class)
			.returnResult()
			.getResponseBody();
		assertThat(invalidId).isNotNull();
		assertThat(invalidId.status()).isEqualTo(400);
		assertThat(invalidId.message()).isEqualTo("\"commentId\" must be a valid UUID");
		assertThat(invalidId.path()).isEqualTo("/api/v1/comments/not-a-uuid");
	}

	@Test
	void rejectsInvalidPostBodies() {
		ErrorResponse blankAuthor = postExpectingError("{\"author\":\" \",\"content\":\"hello\"}");
		assertThat(blankAuthor.status()).isEqualTo(400);
		assertThat(blankAuthor.message()).isEqualTo("\"author\" must not be blank");
		assertThat(blankAuthor.path()).isEqualTo("/api/v1/comments");

		ErrorResponse missingAuthor = postExpectingError("{\"content\":\"hello\"}");
		assertThat(missingAuthor.status()).isEqualTo(400);
		assertThat(missingAuthor.error()).isEqualTo("Bad Request");
		assertThat(missingAuthor.message()).isEqualTo("\"author\" is required");

		ErrorResponse unknownProperty = postExpectingError("{\"author\":\"a\",\"content\":\"b\",\"extra\":\"x\"}");
		assertThat(unknownProperty.status()).isEqualTo(400);
		assertThat(unknownProperty.message()).isEqualTo("\"extra\" is not a known property");

		ErrorResponse malformed = postExpectingError("{invalid json");
		assertThat(malformed.status()).isEqualTo(400);
		assertThat(malformed.message()).isEqualTo("Malformed request body");
	}

	@Test
	void rejectsInvalidListParameters() {
		ErrorResponse limitTooLarge = getExpectingError("/api/v1/comments?limit=101");
		assertThat(limitTooLarge.status()).isEqualTo(400);
		assertThat(limitTooLarge.message()).isEqualTo("\"limit\" must be less than or equal to 100");
		assertThat(limitTooLarge.path()).isEqualTo("/api/v1/comments");

		ErrorResponse invalidSort = getExpectingError("/api/v1/comments?sort=random");
		assertThat(invalidSort.status()).isEqualTo(400);
		assertThat(invalidSort.message()).isEqualTo("\"sort\" must be one of the following values: [NEWEST, OLDEST]");

		ErrorResponse invalidPage = getExpectingError("/api/v1/comments?page=abc");
		assertThat(invalidPage.status()).isEqualTo(400);
		assertThat(invalidPage.message()).isEqualTo("\"page\" must be of type integer");

		ErrorResponse unknownParameter = getExpectingError("/api/v1/comments?foo=1");
		assertThat(unknownParameter.status()).isEqualTo(400);
		assertThat(unknownParameter.message()).isEqualTo("\"foo\" is not a known property");
	}

	@Test
	void validatesDomainObjectsAtBuildTimeWithSchema() {
		assertThatThrownBy(() -> Comment.builder()
			.id("not-a-uuid")
			.author(" ")
			.content("hello")
			.createdAt(Instant.parse("2026-01-01T00:00:00Z"))
			.build()).isInstanceOfSatisfying(ConstraintViolationsException.class,
					(ex) -> assertThat(ex.violations()).extracting(ConstraintViolation::message)
						.containsExactly("\"id\" must be a valid UUID", "\"author\" must not be blank"));

		assertThatThrownBy(() -> Comment.builder()
			.author("alice")
			.content("hello")
			.createdAt(Instant.parse("2026-01-01T00:00:00Z"))
			.build()).isInstanceOfSatisfying(ConstraintViolationsException.class,
					(ex) -> assertThat(ex.violations()).extracting(ConstraintViolation::message)
						.containsExactly("\"id\" must not be blank"));

		assertThatThrownBy(() -> CommentPageRequest.builder().page(0).limit(101).build()).isInstanceOfSatisfying(
				ConstraintViolationsException.class,
				(ex) -> assertThat(ex.violations()).extracting(ConstraintViolation::message)
					.containsExactly("\"page\" must be greater than or equal to 1",
							"\"limit\" must be less than or equal to 100", "\"sort\" must not be null"));

		Map<String, Object> invalidRow = Map.of("id", UUID.randomUUID().toString(), "author", "alice", "content",
				"hello", "createdAt", "not-a-timestamp");
		assertThatThrownBy(() -> Comment.SCHEMA.validated(invalidRow)).isInstanceOfSatisfying(
				ConstraintViolationsException.class,
				(ex) -> assertThat(ex.violations()).extracting(ConstraintViolation::message)
					.containsExactly("\"createdAt\" must be of type integer"));

		Comment valid = Comment.builder()
			.id(UUID.randomUUID().toString())
			.author("alice")
			.content("hello")
			.createdAt(Instant.parse("2026-01-01T00:00:00Z"))
			.build();
		assertThat(valid.author()).isEqualTo("alice");
	}

	@Test
	void returnsNotFoundForUnknownPath() {
		ErrorResponse error = getExpectingError("/api/v1/unknown");
		assertThat(error.status()).isEqualTo(404);
		assertThat(error.error()).isEqualTo("Not Found");
		assertThat(error.message()).isEqualTo("Resource not found");
		assertThat(error.path()).isEqualTo("/api/v1/unknown");
	}

	private CommentResponse createComment(String author, String content) {
		CommentResponse body = createCommentRaw(author, content).expectStatus()
			.isCreated()
			.expectBody(CommentResponse.class)
			.returnResult()
			.getResponseBody();
		assertThat(body).isNotNull();
		return body;
	}

	private RestTestClient.ResponseSpec createCommentRaw(String author, String content) {
		return this.client.post()
			.uri("/api/v1/comments")
			.contentType(MediaType.APPLICATION_JSON)
			.body(Map.of("author", author, "content", content))
			.exchange();
	}

	private RestTestClient.ResponseSpec createCommentRaw(String rawBody) {
		return this.client.post()
			.uri("/api/v1/comments")
			.contentType(MediaType.APPLICATION_JSON)
			.body(rawBody)
			.exchange();
	}

	private ErrorResponse postExpectingError(String rawBody) {
		ErrorResponse body = createCommentRaw(rawBody).expectStatus()
			.isBadRequest()
			.expectBody(ErrorResponse.class)
			.returnResult()
			.getResponseBody();
		assertThat(body).isNotNull();
		return body;
	}

	private CommentListResponse getComments(String uri) {
		CommentListResponse body = this.client.get()
			.uri(uri)
			.exchange()
			.expectStatus()
			.isOk()
			.expectBody(CommentListResponse.class)
			.returnResult()
			.getResponseBody();
		assertThat(body).isNotNull();
		return body;
	}

	private ErrorResponse getExpectingError(String uri) {
		ErrorResponse body = this.client.get()
			.uri(uri)
			.exchange()
			.expectStatus()
			.is4xxClientError()
			.expectBody(ErrorResponse.class)
			.returnResult()
			.getResponseBody();
		assertThat(body).isNotNull();
		return body;
	}

}
