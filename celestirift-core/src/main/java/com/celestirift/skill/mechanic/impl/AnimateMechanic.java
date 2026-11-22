package com.celestirift.skill.mechanic.impl;

import com.celestirift.CelestiRift;
import com.celestirift.api.skill.ConfigMap;
import com.celestirift.api.skill.SkillMetadata;
import com.celestirift.api.skill.mechanic.TargetedEntityMechanic;
import com.celestirift.integration.Orion;
import org.bukkit.entity.Entity;

/**
 * {@code animate{name=supernova;speed=1;lock=60}} — play an animation on the OrionRP animated
 * model the target wears (a boss with {@code model:}), default target: the caster. For a boss,
 * {@code lock} ticks hold off its automatic idle/walk animation so this one can finish.
 * Does nothing without OrionRP, without a model, or when the model has no such animation,
 * so skills can ask for animations a model doesn't have (yet).
 */
public final class AnimateMechanic implements TargetedEntityMechanic {

    private final CelestiRift plugin;
    private final String name;
    private final float speed;
    private final int lock;

    public AnimateMechanic(CelestiRift plugin, ConfigMap cfg) {
        this.plugin = plugin;
        this.name = cfg.getString("", "name", "animation", "anim", "n");
        this.speed = Math.max(0.05f, cfg.getFloat(1f, "speed", "s"));
        this.lock = Math.max(0, cfg.getInt(20, "lock", "ticks", "duration"));
    }

    @Override
    public void cast(SkillMetadata meta, Entity target) {
        if (name.isBlank()) {
            return;
        }
        if (Orion.animate(target, name, speed) && plugin.bosses() != null) {
            plugin.bosses().lockAnimation(target, lock);
        }
    }
}
