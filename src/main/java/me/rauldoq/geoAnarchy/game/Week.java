package me.rauldoq.geoAnarchy.game;

import java.time.DayOfWeek;
import java.time.Instant;
import java.time.ZoneId;
import java.time.temporal.TemporalAdjusters;
import java.util.ArrayList;
import java.util.Collection;
import java.util.Comparator;
import java.util.HashMap;
import java.util.LinkedHashSet;
import java.util.List;
import java.util.Map;
import java.util.Set;

/**
 * The rules of the weekly rankings, without the server: when a week ends, what someone gained in it, and who is on
 * the podium. {@link Weekly} does the rest.
 */
public final class Week {

    /** The week ends on Monday at 00:00 here. */
    public static final ZoneId ZONE = ZoneId.of("America/Sao_Paulo");
    /** The places on the podium. Everyone in them gets the week's tag. */
    static final int PLACES = 3;

    /** One player or country in a ranking. {@code shown} is its number as people read it ("12.300 XP"). */
    public record Score(String id, String name, long value, String shown) {
    }

    /** A place on the podium. Everyone with the same number shares it. */
    public record Place(int rank, long value, String shown, List<Score> who) {
    }

    private static final Comparator<Score> ORDER = Comparator.comparingLong(Score::value).reversed()
            .thenComparing(Score::name, String.CASE_INSENSITIVE_ORDER)
            .thenComparing(Score::name);

    private Week() {
    }

    /** The first Monday 00:00 in São Paulo after this moment: when a week that began then ends. */
    public static long end(long millis) {
        return Instant.ofEpochMilli(millis).atZone(ZONE).toLocalDate()
                .with(TemporalAdjusters.next(DayOfWeek.MONDAY))
                .atStartOfDay(ZONE).toInstant().toEpochMilli();
    }

    /** t180: the Monday that began the week this moment is in (the week runs from its 00:00 in São Paulo). */
    public static java.time.LocalDate monday(long millis) {
        return Instant.ofEpochMilli(millis).atZone(ZONE).toLocalDate()
                .with(TemporalAdjusters.previousOrSame(DayOfWeek.MONDAY));
    }

    /**
     * Places 1 to 3, best first, only numbers above zero. A tie shares the place and the next place is skipped, as
     * in sport: two players tied first are both 1st, and the next one is 3rd. Within a place, names in order.
     */
    public static List<Place> podium(Collection<Score> scores) {
        List<Score> sorted = scores.stream().filter(score -> score.value() > 0).sorted(ORDER).toList();
        List<Place> places = new ArrayList<>();
        int at = 0;
        while (at < sorted.size() && at < PLACES) {
            Score first = sorted.get(at);
            int end = at;
            while (end < sorted.size() && sorted.get(end).value() == first.value()) {
                end++;
            }
            places.add(new Place(at + 1, first.value(), first.shown(), List.copyOf(sorted.subList(at, end))));
            at = end;
        }
        return places;
    }

    /** Everyone on the podium. */
    public static Set<String> winners(List<Place> places) {
        Set<String> ids = new LinkedHashSet<>();
        for (Place place : places) {
            place.who().forEach(score -> ids.add(score.id()));
        }
        return ids;
    }

    /**
     * What each one gained this week: their number now minus their number when the week began. Someone with no
     * number from the start is new since then (a new player, a new country): they started from zero. A number that
     * went down counts as nothing gained.
     */
    public static Map<String, Long> gains(Map<String, Long> now, Map<String, Long> atStart) {
        Map<String, Long> gains = new HashMap<>();
        now.forEach((id, value) -> gains.put(id, Math.max(0, value - atStart.getOrDefault(id, 0L))));
        return gains;
    }
}
