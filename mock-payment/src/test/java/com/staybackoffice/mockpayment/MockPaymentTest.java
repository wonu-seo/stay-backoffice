package com.staybackoffice.mockpayment;

import static org.assertj.core.api.Assertions.assertThat;
import static org.assertj.core.api.Assertions.assertThatThrownBy;

import java.time.Duration;
import java.time.Instant;
import java.util.List;
import java.util.Map;
import java.util.UUID;
import java.util.concurrent.Callable;
import java.util.concurrent.ExecutorService;
import java.util.concurrent.Executors;
import java.util.concurrent.Future;
import java.util.stream.IntStream;

import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.Test;
import org.junit.jupiter.params.ParameterizedTest;
import org.junit.jupiter.params.provider.ValueSource;
import org.springframework.boot.test.context.SpringBootTest;
import org.springframework.boot.test.web.server.LocalServerPort;
import org.springframework.http.HttpStatusCode;
import org.springframework.http.MediaType;
import org.springframework.http.ResponseEntity;
import org.springframework.web.client.ResourceAccessException;
import org.springframework.web.client.RestClient;

@SpringBootTest(webEnvironment = SpringBootTest.WebEnvironment.RANDOM_PORT)
class MockPaymentTest {

	private static final long AMOUNT = 120_000;

	@LocalServerPort
	private int port;

	private RestClient client;

	private String bookingNumber;

	@BeforeEach
	void setUp() {
		client = RestClient.builder()
			.baseUrl("http://127.0.0.1:" + port)
			.defaultStatusHandler(status -> true, (request, response) -> {
			})
			.build();
		bookingNumber = UUID.randomUUID().toString();
		change(FailureSettings.NONE);
	}

	@Test
	void approvesAndRefunds() {
		ResponseEntity<Payment> approved = approve(null);

		assertThat(approved.getStatusCode().value()).isEqualTo(201);
		assertThat(approved.getBody().status()).isEqualTo(PaymentStatus.APPROVED);
		assertThat(approved.getBody().amount()).isEqualTo(AMOUNT);

		String transactionId = approved.getBody().transactionId();
		assertThat(refund(transactionId).value()).isEqualTo(200);
		assertThat(refund(transactionId).value()).isEqualTo(409);
		assertThat(payments()).extracting(Payment::status).containsExactly(PaymentStatus.REFUNDED);
	}

	@Test
	void returnsNotFoundWhenRefundingUnknownTransaction() {
		assertThat(refund("unknown").value()).isEqualTo(404);
	}

	@Test
	void approvesTwiceWithoutIdempotencyKey() {
		approve(null);
		approve(null);

		assertThat(payments()).hasSize(2);
	}

	@Test
	void approvesOnceWithSameIdempotencyKey() {
		String key = UUID.randomUUID().toString();

		Payment first = approve(key).getBody();
		refund(first.transactionId());

		assertThat(approve(key).getBody()).isEqualTo(first);
		assertThat(payments()).hasSize(1);
	}

	@Test
	void approvesOnceWhenSameIdempotencyKeyArrivesConcurrently() throws Exception {
		String key = UUID.randomUUID().toString();
		List<Callable<Integer>> requests = IntStream.range(0, 20)
			.<Callable<Integer>>mapToObj(i -> () -> approve(key).getStatusCode().value())
			.toList();

		try (ExecutorService executor = Executors.newFixedThreadPool(20)) {
			for (Future<Integer> status : executor.invokeAll(requests)) {
				assertThat(status.get()).isEqualTo(201);
			}
		}

		assertThat(payments()).hasSize(1);
	}

	@Test
	void rejectsSameIdempotencyKeyWithDifferentAmount() {
		String key = UUID.randomUUID().toString();
		approve(key);

		assertThat(approvalStatus(key, AMOUNT + 1)).isEqualTo(409);
		assertThat(payments()).hasSize(1);
	}

	@Test
	void delaysResponse() {
		change(new FailureSettings(1, 300, 0, 0, 0, false));
		Instant start = Instant.now();

		assertThat(approvalStatus(null, AMOUNT)).isEqualTo(201);

		assertThat(Duration.between(start, Instant.now())).isGreaterThanOrEqualTo(Duration.ofMillis(300));
	}

	@Test
	void returnsErrorWithoutApproving() {
		change(new FailureSettings(0, 0, 1, 0, 0, false));

		assertThat(approvalStatus(null, AMOUNT)).isEqualTo(500);
		assertThat(payments()).isEmpty();
	}

	@Test
	void keepsApprovalWhenResponseIsLost() {
		change(new FailureSettings(0, 0, 0, 1, 0, false));

		assertThatThrownBy(() -> approve(null)).isInstanceOf(ResourceAccessException.class);

		assertThat(payments()).extracting(Payment::status).containsExactly(PaymentStatus.APPROVED);
	}

	@Test
	void keepsRefundWhenResponseIsLost() {
		String transactionId = approve(null).getBody().transactionId();
		change(new FailureSettings(0, 0, 0, 1, 0, false));

		assertThatThrownBy(() -> refund(transactionId)).isInstanceOf(ResourceAccessException.class);

		assertThat(payments()).extracting(Payment::status).containsExactly(PaymentStatus.REFUNDED);
	}

	@Test
	void approvesTwiceWhenRequestIsDuplicated() {
		change(new FailureSettings(0, 0, 0, 0, 1, false));

		approve(null);

		assertThat(payments()).hasSize(2);
	}

	@Test
	void approvesOnceWhenDuplicatedRequestHasIdempotencyKey() {
		change(new FailureSettings(0, 0, 0, 0, 1, false));

		approve(UUID.randomUUID().toString());

		assertThat(payments()).hasSize(1);
	}

	@Test
	void rejectsPaymentsButKeepsInquiryWhenDown() {
		String transactionId = approve(null).getBody().transactionId();
		change(new FailureSettings(0, 0, 0, 0, 0, true));

		assertThat(approvalStatus(null, AMOUNT)).isEqualTo(503);
		assertThat(refund(transactionId).value()).isEqualTo(503);
		assertThat(payments()).extracting(Payment::status).containsExactly(PaymentStatus.APPROVED);
	}

	@ParameterizedTest
	@ValueSource(strings = {
			"{\"down\": true}",
			"{\"delayRate\":0,\"delayMillis\":0,\"errorRate\":1.1,\"responseLossRate\":0,\"duplicateRate\":0,\"down\":false}",
			"{\"delayRate\":0,\"delayMillis\":60001,\"errorRate\":0,\"responseLossRate\":0,\"duplicateRate\":0,\"down\":false}"
	})
	void rejectsInvalidSettings(String body) {
		HttpStatusCode status = client.put()
			.uri("/settings")
			.contentType(MediaType.APPLICATION_JSON)
			.body(body)
			.retrieve()
			.toBodilessEntity()
			.getStatusCode();

		assertThat(status.value()).isEqualTo(400);
		assertThat(client.get().uri("/settings").retrieve().body(FailureSettings.class))
			.isEqualTo(FailureSettings.NONE);
	}

	@Test
	void rejectsInvalidAmount() {
		assertThat(approvalStatus(null, 0)).isEqualTo(400);
		assertThat(payments()).isEmpty();
	}

	private ResponseEntity<Payment> approve(String idempotencyKey) {
		return requestApproval(idempotencyKey, AMOUNT).toEntity(Payment.class);
	}

	private int approvalStatus(String idempotencyKey, long amount) {
		return requestApproval(idempotencyKey, amount).toBodilessEntity().getStatusCode().value();
	}

	private RestClient.ResponseSpec requestApproval(String idempotencyKey, long amount) {
		return client.post()
			.uri("/payments")
			.headers(headers -> {
				if (idempotencyKey != null) {
					headers.set("Idempotency-Key", idempotencyKey);
				}
			})
			.body(Map.of("bookingNumber", bookingNumber, "amount", amount))
			.retrieve();
	}

	private HttpStatusCode refund(String transactionId) {
		return client.post()
			.uri("/payments/{transactionId}/refund", transactionId)
			.retrieve()
			.toBodilessEntity()
			.getStatusCode();
	}

	private List<Payment> payments() {
		Payment[] all = client.get().uri("/payments").retrieve().body(Payment[].class);
		return List.of(all).stream().filter(payment -> payment.bookingNumber().equals(bookingNumber)).toList();
	}

	private void change(FailureSettings settings) {
		HttpStatusCode status = client.put()
			.uri("/settings")
			.body(settings)
			.retrieve()
			.toBodilessEntity()
			.getStatusCode();
		assertThat(status.value()).isEqualTo(200);
	}

}
