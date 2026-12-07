package com.example.memories_backend.common.exception;

import org.springframework.dao.DataAccessResourceFailureException;
import org.springframework.http.HttpStatus;
import org.springframework.transaction.CannotCreateTransactionException;

/** Recognises a database outage and holds its 503 body. */
public final class DatabaseUnavailable {

	public static final ApiError ERROR = ApiError.of(HttpStatus.SERVICE_UNAVAILABLE.value(),
			"Service Unavailable", "Service temporarily unavailable");

	private DatabaseUnavailable() {
	}

	/** Returns true if the exception means no database connection could be had. */
	public static boolean isCause(Throwable ex) {
		return ex instanceof CannotCreateTransactionException
				|| ex instanceof DataAccessResourceFailureException;
	}
}
