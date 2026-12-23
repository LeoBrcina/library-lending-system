package hr.algebra.librarylendingsystem.service.ai.gemini;

import java.util.Objects;

public class GeminiProviderException extends RuntimeException {

    public enum Reason {

        MISSING_API_KEY(
                "Gemini API configuration is incomplete."
        ),

        INVALID_RESPONSE(
                "Gemini returned an invalid response."
        ),

        INCOMPLETE_INTERACTION(
                "Gemini did not complete the interaction."
        ),

        MISSING_OUTPUT(
                "Gemini returned no analysis output."
        ),

        INVALID_OUTPUT(
                "Gemini returned invalid analysis output."
        ),

        AUTHENTICATION_FAILED(
                "Gemini authentication failed."
        ),

        REQUEST_REJECTED(
                "Gemini rejected the request."
        ),

        RATE_LIMITED(
                "The Gemini request limit was reached."
        ),

        SERVICE_UNAVAILABLE(
                "The Gemini service is unavailable."
        ),

        TRANSPORT_FAILURE(
                "Communication with Gemini failed."
        );

        private final String message;

        Reason(String message) {

            this.message = message;
        }
    }

    private final Reason reason;

    public GeminiProviderException(Reason reason) {

        super(Objects.requireNonNull(reason).message);

        this.reason = reason;
    }

    public Reason getReason() {

        return reason;
    }
}