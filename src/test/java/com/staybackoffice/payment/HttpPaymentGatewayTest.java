package com.staybackoffice.payment;

import static org.assertj.core.api.Assertions.assertThat;
import static org.assertj.core.api.Assertions.assertThatCode;
import static org.assertj.core.api.Assertions.assertThatThrownBy;

import java.io.IOException;
import java.net.InetAddress;
import java.net.InetSocketAddress;
import java.nio.charset.StandardCharsets;
import java.util.List;
import java.util.concurrent.CopyOnWriteArrayList;

import com.sun.net.httpserver.HttpExchange;
import com.sun.net.httpserver.HttpServer;

import org.junit.jupiter.api.AfterEach;
import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.Test;
import org.junit.jupiter.api.extension.ExtendWith;
import org.springframework.boot.test.system.CapturedOutput;
import org.springframework.boot.test.system.OutputCaptureExtension;

@ExtendWith(OutputCaptureExtension.class)
class HttpPaymentGatewayTest {

	private final List<String> requests = new CopyOnWriteArrayList<>();

	private HttpServer server;
	private PaymentGateway gateway;
	private volatile int status;
	private volatile String responseBody = "";
	private volatile boolean loseResponse;

	@BeforeEach
	void setUp() throws IOException {
		server = HttpServer.create(new InetSocketAddress(InetAddress.getLoopbackAddress(), 0), 0);
		server.createContext("/", this::handle);
		server.start();
		gateway = new HttpPaymentGateway("http://127.0.0.1:" + server.getAddress().getPort());
	}

	@AfterEach
	void tearDown() {
		server.stop(0);
	}

	@Test
	void approvesAndReturnsTransactionId() {
		respond(201, "{\"transactionId\":\"tx-1\",\"bookingNumber\":\"B-1\",\"amount\":1000,\"status\":\"APPROVED\"}");

		assertThat(gateway.approve("B-1", 1000)).isEqualTo("tx-1");

		assertThat(requests).containsExactly("POST /payments {\"bookingNumber\":\"B-1\",\"amount\":1000}");
	}

	@Test
	void failsWhenApprovalIsRejectedOrHasNoTransactionId() {
		respond(500, "");
		assertApprovalFails();
		respond(503, "");
		assertApprovalFails();
		respond(201, "{}");
		assertApprovalFails();
		respond(201, "");
		assertApprovalFails();
	}

	@Test
	void sendsApprovalOnlyOnceWhenResponseIsLost() {
		respond(201, "{\"transactionId\":\"tx-1\"}");
		gateway.approve("B-1", 1000);
		requests.clear();
		loseResponse = true;

		assertApprovalFails();

		assertThat(requests).hasSize(1);
	}

	@Test
	void failsAndLogsWhenServerIsUnreachable(CapturedOutput output) {
		server.stop(0);

		assertApprovalFails();
		assertThatThrownBy(() -> gateway.refund("tx-1")).isInstanceOf(PaymentGatewayException.class);
		assertThat(output).contains("payment approval failed: B-1", "payment refund failed: tx-1");
	}

	@Test
	void refundsAndTreatsAlreadyRefundedAsSuccess() {
		respond(200, "{}");
		assertThatCode(() -> gateway.refund("tx-1")).doesNotThrowAnyException();
		respond(409, "");
		assertThatCode(() -> gateway.refund("tx-1")).doesNotThrowAnyException();

		assertThat(requests).containsExactly("POST /payments/tx-1/refund ", "POST /payments/tx-1/refund ");
	}

	@Test
	void failsWhenRefundIsRejected() {
		respond(404, "");
		assertThatThrownBy(() -> gateway.refund("tx-1")).isInstanceOf(PaymentGatewayException.class);
		respond(500, "");
		assertThatThrownBy(() -> gateway.refund("tx-1")).isInstanceOf(PaymentGatewayException.class);
	}

	private void assertApprovalFails() {
		assertThatThrownBy(() -> gateway.approve("B-1", 1000)).isInstanceOf(PaymentGatewayException.class);
	}

	private void respond(int status, String responseBody) {
		this.status = status;
		this.responseBody = responseBody;
	}

	private void handle(HttpExchange exchange) throws IOException {
		try (exchange) {
			String body = new String(exchange.getRequestBody().readAllBytes(), StandardCharsets.UTF_8);
			requests.add(exchange.getRequestMethod() + " " + exchange.getRequestURI() + " " + body);
			if (loseResponse) {
				return;
			}
			byte[] bytes = responseBody.getBytes(StandardCharsets.UTF_8);
			exchange.getResponseHeaders().set("Content-Type", "application/json");
			exchange.sendResponseHeaders(status, bytes.length == 0 ? -1 : bytes.length);
			exchange.getResponseBody().write(bytes);
		}
	}

}
