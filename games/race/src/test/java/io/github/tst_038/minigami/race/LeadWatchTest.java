package io.github.tst_038.minigami.race;

import static org.junit.jupiter.api.Assertions.assertEquals;

import java.util.Optional;
import java.util.UUID;
import org.junit.jupiter.api.Test;

class LeadWatchTest {

    private final LeadWatch watch = new LeadWatch();
    private final Optional<UUID> a = Optional.of(UUID.randomUUID());
    private final Optional<UUID> b = Optional.of(UUID.randomUUID());

    /** Keeps the same leader from tick {@code from} up to {@code to}, and tells whom that announced, if anyone. */
    private Optional<UUID> leads(Optional<UUID> leader, long from, long to) {
        var announced = Optional.<UUID>empty();
        for (long tick = from; tick <= to; tick += 5) {
            var now = watch.update(leader, tick);
            if (now.isPresent()) {
                announced = now;
            }
        }
        return announced;
    }

    @Test
    void theFirstLeaderOfTheRaceIsntAnnounced() {
        assertEquals(Optional.empty(), leads(a, 0, 200));
    }

    @Test
    void aNewLeaderIsAnnouncedOnceTheyKeptTheLeadLongEnough() {
        leads(a, 0, 100);

        assertEquals(Optional.empty(), leads(b, 105, 105 + LeadWatch.HOLD_TICKS - 5), "not yet");
        assertEquals(b, watch.update(b, 105 + LeadWatch.HOLD_TICKS));
        assertEquals(Optional.empty(), leads(b, 200, 400), "only once");
    }

    @Test
    void swappingTheLeadBackAndForthAnnouncesNothing() {
        leads(a, 0, 100);

        for (long tick = 105; tick < 600; tick += 40) {
            assertEquals(Optional.empty(), leads(b, tick, tick + 15));
            assertEquals(Optional.empty(), leads(a, tick + 20, tick + 35));
        }
        assertEquals(Optional.empty(), leads(a, 600, 800), "the leader who held the lead got it back");
    }

    @Test
    void racersLevelForTheLeadStartTheHoldAgain() {
        leads(a, 0, 100);
        leads(b, 105, 105 + LeadWatch.HOLD_TICKS - 10);

        assertEquals(Optional.empty(), leads(Optional.empty(), 200, 210));
        assertEquals(Optional.empty(), watch.update(b, 215), "the hold starts over");
        assertEquals(b, leads(b, 220, 215 + LeadWatch.HOLD_TICKS));
    }
}
