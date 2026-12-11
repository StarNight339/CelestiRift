package com.celestirift.gem;

import org.bukkit.entity.LivingEntity;
import org.bukkit.potion.PotionEffect;
import com.celestirift.util.Registries;

/**
 * The effect of a passive gem. Numeric fields are multipliers combined
 * multiplicatively across all passive gems on a weapon; the optional buff is a
 * potion effect applied to the caster whenever an active skill fires.
 *
 * @param power        damage/heal multiplier (mechanics that scale by power)
 * @param range        range/radius multiplier for targeters
 * @param cooldown     cooldown multiplier (e.g. 0.8 = 20% faster)
 * @param buffType     potion effect name applied on cast (empty = none)
 * @param buffDuration ticks
 * @param buffLevel    amplifier level (1-based)
 * @param element      elements.yml id this rune adds to weapon hits (empty = none)
 */
public record Augment(double power, double range, double cooldown,
                      String buffType, int buffDuration, int buffLevel, String element) {

    public static final Augment NONE = new Augment(1, 1, 1, "", 0, 0, "");

    /** An augment without an element. */
    public Augment(double power, double range, double cooldown, String buffType, int buffDuration, int buffLevel) {
        this(power, range, cooldown, buffType, buffDuration, buffLevel, "");
    }

    public boolean hasElement() {
        return element != null && !element.isBlank();
    }

    public boolean hasBuff() {
        return hasBuffType() && buffDuration > 0;
    }

    /** True if a buff type is configured, even with no duration (worn-armor passives supply their own). */
    public boolean hasBuffType() {
        return buffType != null && !buffType.isBlank();
    }

    public boolean isIdentity() {
        return power == 1 && range == 1 && cooldown == 1 && !hasBuff() && !hasElement();
    }

    /** Combine multipliers only (buffs are applied per-passive, not merged). */
    public Augment timesMultipliers(Augment o) {
        return new Augment(power * o.power, range * o.range, cooldown * o.cooldown,
                buffType, buffDuration, buffLevel);
    }

    public void applyBuff(LivingEntity target) {
        if (!hasBuff()) {
            return;
        }
        Registries.potion(buffType).ifPresent(type ->
                target.addPotionEffect(new PotionEffect(type, buffDuration, Math.max(0, buffLevel - 1))));
    }

    /**
     * Apply the buff with an overridden duration — used to keep worn-armor buffs
     * alive between refresh ticks. Ambient and particle-free so a permanent
     * equipment buff doesn't swirl forever.
     */
    public void applyBuff(LivingEntity target, int durationTicks) {
        if (!hasBuffType()) {
            return;
        }
        Registries.potion(buffType).ifPresent(type -> target.addPotionEffect(new PotionEffect(
                type, durationTicks, Math.max(0, buffLevel - 1), true, false)));
    }

    // --- Field-level (de)serialization; the socket layer joins/splits --------

    /**
     * The augment fields as strings, in the order {@link #deserialize} expects. The element
     * is a 7th field written only when set, so older items and sockets still read the same.
     */
    public String[] toFields() {
        String[] base = {
                String.valueOf(power), String.valueOf(range), String.valueOf(cooldown),
                buffType == null ? "" : buffType, String.valueOf(buffDuration), String.valueOf(buffLevel)};
        if (!hasElement()) {
            return base;
        }
        String[] out = java.util.Arrays.copyOf(base, 7);
        out[6] = element;
        return out;
    }

    /** Largest multiplier read back from an item; stops edited items from doing unlimited damage. */
    static final double MAX_MULTIPLIER = 10;
    /** Longest buff read back from an item (one hour). */
    static final int MAX_BUFF_TICKS = 72_000;
    /** Highest buff level read back from an item. */
    static final int MAX_BUFF_LEVEL = 10;

    /**
     * Read the fields written by {@link #toFields()}. Item data can be edited (creative mode,
     * other plugins), so values are bounded: non-numbers fall back to {@link #NONE}, and
     * NaN/Infinity or out-of-range numbers are clamped.
     */
    public static Augment deserialize(String[] parts, int offset) {
        try {
            return new Augment(
                    multiplier(Double.parseDouble(parts[offset])),
                    multiplier(Double.parseDouble(parts[offset + 1])),
                    multiplier(Double.parseDouble(parts[offset + 2])),
                    parts[offset + 3],
                    Math.max(0, Math.min(MAX_BUFF_TICKS, Integer.parseInt(parts[offset + 4]))),
                    Math.max(0, Math.min(MAX_BUFF_LEVEL, Integer.parseInt(parts[offset + 5]))),
                    parts.length > offset + 6 ? parts[offset + 6] : "");
        } catch (RuntimeException e) {
            return NONE;
        }
    }

    private static double multiplier(double v) {
        return Double.isFinite(v) ? Math.max(0, Math.min(MAX_MULTIPLIER, v)) : 1;
    }
}
