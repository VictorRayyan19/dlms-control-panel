package jo.edu.zuj.dlms.api;

/** Thrown when the DLMS server cannot be reached or refuses a request. */
public class ApiException extends Exception {

    private final int status;

    public ApiException(String message) {
        this(message, 0);
    }

    public ApiException(String message, int status) {
        super(message);
        this.status = status;
    }

    public ApiException(String message, Throwable cause) {
        super(message, cause);
        this.status = 0;
    }

    /** HTTP status code, or 0 when the server was not reached. */
    public int getStatus() {
        return status;
    }
}
