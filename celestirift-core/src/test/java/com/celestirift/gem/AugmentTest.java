package com.celestirift.gem;

import org.junit.jupiter.api.Test;

import static org.junit.jupiter.api.Assertions.*;

class AugmentTest {

    @Test
    void roundTrip() {
        var a = new Augment(1.5, 1.4, 0.85, "SPEED", 100, 2, "heat");
        assertEquals(a, Augment.deserialize(a.toFields(), 0));
    }

    @Test
    void nonFiniteMultipliersFallBackToOne() {
        var a = Augment.deserialize(new String[]{"Infinity", "NaN", "-Infinity", "", "0", "0"}, 0);
        assertEquals(1, a.power());
        assertEquals(1, a.range());
        assertEquals(1, a.cooldown());
    }

    @Test
    void edgedValuesAreClamped() {
        var a = Augment.deserialize(new String[]{"1e9", "-5", "0.5", "SPEED", "999999999", "255"}, 0);
        assertEquals(Augment.MAX_MULTIPLIER, a.power());
        assertEquals(0, a.range());
        assertEquals(0.5, a.cooldown());
        assertEquals(Augment.MAX_BUFF_TICKS, a.buffDuration());
        assertEquals(Augment.MAX_BUFF_LEVEL, a.buffLevel());
    }

    @Test
    void unreadableDataIsNone() {
        assertSame(Augment.NONE, Augment.deserialize(new String[]{"x", "1", "1", "", "0", "0"}, 0));
        assertSame(Augment.NONE, Augment.deserialize(new String[]{"1"}, 0));
    }
}
