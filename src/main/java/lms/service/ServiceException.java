package lms.service;

/** A rule was broken, or the data would be invalid. The message is written for the person at the desk. */
public class ServiceException extends Exception {

    public ServiceException(String message) {
        super(message);
    }

    public ServiceException(String message, Throwable cause) {
        super(message, cause);
    }
}
