package gt.edu.cunoc.clockdemo.electoral.exception;

public class BusinessRuleException extends RuntimeException {
    public enum Kind { BAD_REQUEST, CONFLICT }

    private final Kind kind;

    private BusinessRuleException(Kind kind, String message) {
        super(message);
        this.kind = kind;
    }

    public static BusinessRuleException badRequest(String message) {
        return new BusinessRuleException(Kind.BAD_REQUEST, message);
    }

    public static BusinessRuleException conflict(String message) {
        return new BusinessRuleException(Kind.CONFLICT, message);
    }

    public Kind kind() {
        return kind;
    }
}
