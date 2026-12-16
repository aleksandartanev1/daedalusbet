package daedalus.daedalusbet.model;

import java.util.List;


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

    public static List<MarketType> forEvent(Event event) {
        boolean match = event instanceof Match;
        return java.util.Arrays.stream(values()).filter(t -> t.forMatch == match).toList();
    }
}