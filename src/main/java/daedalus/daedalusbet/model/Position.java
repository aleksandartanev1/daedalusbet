package daedalus.daedalusbet.model;

public enum Position {
    GOALKEEPER("Goalkeeper"),
    DEFENDER("Defender"),
    MIDFIELDER("Midfielder"),
    ATTACKING_MIDFIELDER("Attacking Midfielder"),
    LEFT_WINGER("Left Winger"),
    RIGHT_WINGER("Right Winger"),
    FORWARD("Forward"),
    STRIKER("Striker"),
    GUARD("Guard"),
    CENTER("Center");

    private final String label;

    Position(String label) { this.label = label; }

    public String getLabel() { return label; }
}
