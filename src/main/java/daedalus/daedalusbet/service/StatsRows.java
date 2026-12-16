package daedalus.daedalusbet.service;

import daedalus.daedalusbet.model.Club;
import daedalus.daedalusbet.model.Player;

public final class StatsRows {

    private StatsRows() { }

    public record PlayerSeason(Player player, Club club, long appearances, long minutes, long goals,
                               long assists, long yellowCards, long redCards) { }

    public record ClubSeason(Club club, long matches, long goals, long assists, long yellowCards, long redCards) { }
}
