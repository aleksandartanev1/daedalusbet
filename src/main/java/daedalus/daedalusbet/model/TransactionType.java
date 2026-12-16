package daedalus.daedalusbet.model;

public enum TransactionType {
    DEPOSIT,
    WITHDRAWAL,
    BET_STAKE,
    BET_PAYOUT,
    REFUND;

    public boolean isDebit() {
        return this == WITHDRAWAL || this == BET_STAKE;
    }
}
