package daedalus.daedalusbet.model;

import java.util.List;
import java.util.Optional;


public enum MarketType {
    FULL_TIME_RESULT("Конечен исход", true, List.of("1", "X", "2")),
    OVER_UNDER_2_5("Над/Под 2.5 гола", true, List.of("Над 2.5", "Под 2.5")),
    OVER_UNDER_3_5("Над/Под 3.5 гола", true, List.of("Над 3.5", "Под 3.5")),
    BOTH_TEAMS_TO_SCORE("Двата тима даваат гол", true, List.of("Да", "Не")),
    GG_AND_3("GG и 3+ гола", true, List.of("Да", "Не")),
    OUTCOME("Исход", false, List.of("Да", "Не"));

    private final String marketName;
    private final boolean forMatch;
    private final List<String> options;

    MarketType(String marketName, boolean forMatch, List<String> options) {
        this.marketName = marketName;
        this.forMatch = forMatch;
        this.options = options;
    }

    public String getMarketName() { return marketName; }

    public boolean isForMatch() { return forMatch; }

    public List<String> getOptions() { return options; }

    /** Точниот исход според конечниот резултат, или null за тип што не зависи од резултат. */
    public String winningOption(int home, int away) {
        int total = home + away;
        return switch (this) {
            case FULL_TIME_RESULT -> home > away ? "1" : home < away ? "2" : "X";
            case OVER_UNDER_2_5 -> total > 2 ? "Над 2.5" : "Под 2.5";
            case OVER_UNDER_3_5 -> total > 3 ? "Над 3.5" : "Под 3.5";
            case BOTH_TEAMS_TO_SCORE -> home > 0 && away > 0 ? "Да" : "Не";
            case GG_AND_3 -> home > 0 && away > 0 && total >= 3 ? "Да" : "Не";
            case OUTCOME -> null;
        };
    }

    public static Optional<MarketType> forMatchMarket(BettingMarket market) {
        return java.util.Arrays.stream(values())
                .filter(t -> t.forMatch && t.marketName.equals(market.getName()))
                .findFirst();
    }

    public static List<MarketType> forEvent(Event event) {
        boolean match = event instanceof Match;
        return java.util.Arrays.stream(values()).filter(t -> t.forMatch == match).toList();
    }
}