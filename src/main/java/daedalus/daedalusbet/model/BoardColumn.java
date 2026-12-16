package daedalus.daedalusbet.model;

public enum BoardColumn {
    HOME("1", "Конечен исход", "1"),
    DRAW("X", "Конечен исход", "X"),
    AWAY("2", "Конечен исход", "2"),
    UNDER_2_5("0-2", "Над/Под 2.5 гола", "Под 2.5"),
    NO_GOAL("NG", "Двата тима даваат гол", "Не"),
    GOAL_GOAL("GG", "Двата тима даваат гол", "Да"),
    GG_AND_3("GG&3+", "GG и 3+ гола", "Да");

    private final String label;
    private final String marketName;
    private final String optionName;

    BoardColumn(String label, String marketName, String optionName) {
        this.label = label;
        this.marketName = marketName;
        this.optionName = optionName;
    }

    public String getLabel() { return label; }

    public String getMarketName() { return marketName; }

    public String getOptionName() { return optionName; }
}
