package ua.shelter.web.error;

public class UnsupportedMediaTypeException extends ApiException {

    public UnsupportedMediaTypeException(String message) {
        super(415, "Unsupported Media Type", message);
    }
}