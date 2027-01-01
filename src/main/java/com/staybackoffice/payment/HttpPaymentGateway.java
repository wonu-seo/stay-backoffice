package com.staybackoffice.payment;

import org.slf4j.Logger;
import org.slf4j.LoggerFactory;
import org.springframework.beans.factory.annotation.Value;
import org.springframework.http.MediaType;
import org.springframework.http.client.JdkClientHttpRequestFactory;
import org.springframework.stereotype.Component;
import org.springframework.web.client.HttpClientErrorException;
import org.springframework.web.client.RestClient;
import org.springframework.web.client.RestClientException;

@Component
public class HttpPaymentGateway implements PaymentGateway {

	private static final Logger log = LoggerFactory.getLogger(HttpPaymentGateway.class);

	private final RestClient restClient;

	public HttpPaymentGateway(@Value("${payment.base-url}") String baseUrl) {
		this.restClient = RestClient.builder()
			.baseUrl(baseUrl)
			.requestFactory(new JdkClientHttpRequestFactory())
			.build();
	}

	@Override
	public String approve(String bookingNumber, long amount) {
		ApprovalResponse response;
		try {
			response = restClient.post()
				.uri("/payments")
				.contentType(MediaType.APPLICATION_JSON)
				.body(new ApprovalRequest(bookingNumber, amount))
				.retrieve()
				.body(ApprovalResponse.class);
		}
		catch (RestClientException exception) {
			throw failure("payment approval failed: " + bookingNumber, exception);
		}
		if (response == null || response.transactionId() == null) {
			throw failure("payment approval has no transaction id: " + bookingNumber, null);
		}
		return response.transactionId();
	}

	@Override
	public void refund(String transactionId) {
		try {
			restClient.post().uri("/payments/{transactionId}/refund", transactionId).retrieve().toBodilessEntity();
		}
		catch (HttpClientErrorException.Conflict exception) {
			log.warn("payment already refunded: {}", transactionId);
		}
		catch (RestClientException exception) {
			throw failure("payment refund failed: " + transactionId, exception);
		}
	}

	private PaymentGatewayException failure(String message, RestClientException cause) {
		log.error(message, cause);
		return new PaymentGatewayException(message, cause);
	}

	private record ApprovalRequest(String bookingNumber, long amount) {
	}

	private record ApprovalResponse(String transactionId) {
	}

}
