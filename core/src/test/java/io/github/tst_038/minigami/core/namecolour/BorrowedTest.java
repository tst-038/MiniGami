package io.github.tst_038.minigami.core.namecolour;

import static org.junit.jupiter.api.Assertions.assertEquals;

import java.util.Optional;
import org.junit.jupiter.api.Test;

class BorrowedTest {

    private final Borrowed<String> name = new Borrowed<>(String::toLowerCase);

    @Test
    void whatThePlayerHadComesBack() {
        name.lend("Steve", "red Steve");

        assertEquals(Optional.of("Steve"), name.takeBack("red Steve"));
    }

    @Test
    void replacingAgainKeepsTheFirstOriginal() {
        name.lend("Steve", "red Steve");
        name.lend("red Steve", "blue Steve");

        assertEquals("Steve", name.original("blue Steve"));
        assertEquals(Optional.of("Steve"), name.takeBack("blue Steve"));
    }

    @Test
    void aValueSomeoneElseSetWhileLentStaysAndIsTheNewOriginal() {
        name.lend("Steve", "red Steve");

        assertEquals("Nick", name.original("Nick"));
        name.lend("Nick", "red Nick");
        assertEquals(Optional.of("Nick"), name.takeBack("red Nick"));

        name.lend("Steve", "red Steve");
        assertEquals(Optional.empty(), name.takeBack("Nick"));
    }

    @Test
    void nothingLentGivesNothingBackAndGivingBackTwiceDoesNothing() {
        assertEquals(Optional.empty(), name.takeBack("Steve"));
        assertEquals("Steve", name.original("Steve"));

        name.lend("Steve", "red");
        name.takeBack("red");
        assertEquals(Optional.empty(), name.takeBack("red"));
    }

    @Test
    void valuesThatComeBackInAnotherShapeAreTheSame() {
        name.lend("Steve", "RED");

        assertEquals(Optional.of("Steve"), name.takeBack("red"));
    }
}
