package ua.shelter.web.error;

public class MethodNotAllowedException extends ApiException {

    public MethodNotAllowedException(String message) {
        super(405, "Method Not Allowed", message);
    }
}