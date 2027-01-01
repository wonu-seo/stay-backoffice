package com.staybackoffice.mockpayment;

import java.io.IOException;

import jakarta.servlet.ServletException;

import org.apache.catalina.connector.Request;
import org.apache.catalina.connector.Response;
import org.apache.catalina.valves.ValveBase;
import org.apache.coyote.ActionCode;

class ConnectionCloseValve extends ValveBase {

	static final String ATTRIBUTE = "closeConnection";

	ConnectionCloseValve() {
		super(true);
	}

	@Override
	public void invoke(Request request, Response response) throws IOException, ServletException {
		Runnable closeConnection = () -> response.getCoyoteResponse().action(ActionCode.CLOSE_NOW, null);
		request.setAttribute(ATTRIBUTE, closeConnection);
		getNext().invoke(request, response);
	}

}
