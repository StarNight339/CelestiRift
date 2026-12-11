package com.celestirift.skill.mechanic.impl;

import com.celestirift.CelestiRift;
import com.celestirift.api.skill.ConfigMap;
import com.celestirift.api.skill.SkillMetadata;
import com.celestirift.api.skill.mechanic.TargetedEntityMechanic;
import com.celestirift.skill.CombatRules;
import org.bukkit.entity.Entity;
import org.bukkit.entity.Mob;
import org.bukkit.entity.Player;
import org.bukkit.potion.PotionEffect;
import org.bukkit.potion.PotionEffectType;

/**
 * {@code confuse{radius=10}} — a targeted mob turns on the nearest other mob within
 * {@code radius}, which fights back. Bosses shrug it off (unless {@code bosses: true});
 * a player gets Nausea for {@code duration} ticks instead.
 */
public final class ConfuseMechanic implements TargetedEntityMechanic {

    private final CelestiRift plugin;
    private final double radius;
    private final int duration;
    private final boolean bosses;

    public ConfuseMechanic(CelestiRift plugin, ConfigMap cfg) {
        this.plugin = plugin;
        this.radius = Math.max(1, cfg.getDouble(10, "radius", "r"));
        this.duration = Math.max(1, cfg.getInt(100, "duration", "d", "ticks"));
        this.bosses = cfg.getBoolean(false, "bosses");
    }

    @Override
    public void cast(SkillMetadata meta, Entity target) {
        if (!CombatRules.canHarm(meta.caster(), target)) {
            return;
        }
        if (target instanceof Player p) {
            p.addPotionEffect(new PotionEffect(PotionEffectType.NAUSEA, duration, 0));
            return;
        }
        if (!(target instanceof Mob mob) || (!bosses && plugin.bosses().bossId(mob) != null)) {
            return;
        }
        double r = radius * meta.rangeMultiplier();
        Mob best = null;
        double bestDist = Double.MAX_VALUE;
        for (Entity e : mob.getNearbyEntities(r, r, r)) {
            if (!(e instanceof Mob other) || CombatRules.isProtected(other) || CombatRules.owner(other) != null) {
                continue; // only wild mobs: never someone's pet or summon
            }
            double d = other.getLocation().distanceSquared(mob.getLocation());
            if (d < bestDist && d <= r * r) {
                bestDist = d;
                best = other;
            }
        }
        if (best == null) {
            return;
        }
        mob.setTarget(best);
        if (best.getTarget() == null || best.getTarget() instanceof Player) {
            best.setTarget(mob);
        }
    }
}
