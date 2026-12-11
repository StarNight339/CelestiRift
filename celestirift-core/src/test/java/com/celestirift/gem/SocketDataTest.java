package com.celestirift.gem;

import com.celestirift.trigger.TriggerType;
import org.junit.jupiter.api.Test;

import static org.junit.jupiter.api.Assertions.*;

class SocketDataTest {

    private static final String US = "\u001F";

    @Test
    void activeSocketKeepsGemOriginThroughARoundTrip() {
        var s = SocketData.Socket.active(TriggerType.SNEAK, "Fireball", "EmberGem", 1);
        var back = SocketData.parse(SocketData.encode(s));
        assertEquals(s, back);
    }

    @Test
    void activeSocketWithoutOriginUsesTheOldFormat() {
        var s = SocketData.Socket.active(TriggerType.RIGHT_CLICK, "Heal");
        assertEquals(String.join(US, "A", "RIGHT_CLICK", "Heal"), SocketData.encode(s));
        assertEquals(s, SocketData.parse(SocketData.encode(s)));
    }

    @Test
    void readsSocketsWrittenByOlderVersions() {
        var old = SocketData.parse(String.join(US, "A", "SNEAK", "Fireball"));
        assertNotNull(old);
        assertEquals("Fireball", old.skill());
        assertEquals("", old.gemId());
        assertEquals(0, old.tier());

        var legacy = SocketData.parse("LEFT_CLICK:Smite");
        assertNotNull(legacy);
        assertEquals(TriggerType.LEFT_CLICK, legacy.trigger());
        assertEquals("Smite", legacy.skill());
    }

    @Test
    void badTierIsIgnoredAndOutOfRangeTierIsClamped() {
        assertEquals(0, SocketData.parse(String.join(US, "A", "SNEAK", "Fireball", "EmberGem", "x")).tier());
        assertEquals(5, SocketData.parse(String.join(US, "A", "SNEAK", "Fireball", "EmberGem", "99")).tier());
    }

    @Test
    void passiveSocketRoundTrip() {
        var s = SocketData.Socket.passive(new Augment(1.5, 1, 0.85, "SPEED", 100, 1, "heat"));
        assertEquals(s, SocketData.parse(SocketData.encode(s)));
    }

    @Test
    void unknownDataIsSkipped() {
        assertNull(SocketData.parse(String.join(US, "A", "NOT_A_TRIGGER", "Fireball")));
        assertNull(SocketData.parse("garbage"));
    }
}
