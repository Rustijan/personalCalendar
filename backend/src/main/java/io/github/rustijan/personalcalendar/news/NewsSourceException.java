package io.github.rustijan.personalcalendar.news;

/** A source could not be loaded. The message is Russian and shown to the user. */
public class NewsSourceException extends RuntimeException {

    public NewsSourceException(String message) {
        super(message);
    }

    public NewsSourceException(String message, Throwable cause) {
        super(message, cause);
    }
}
