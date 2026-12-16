package daedalus.daedalusbet.service;

public class BettingException extends RuntimeException {

    private final transient Object[] args;

    public BettingException(String messageKey, Object... args) {
        super(messageKey);
        this.args = args;
    }

    public Object[] getArgs() {
        return args;
    }
}
