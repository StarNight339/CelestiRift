package com.celestirift.element;

import org.jetbrains.annotations.Nullable;

import java.util.List;

/**
 * One element from elements.yml. A base element comes from a rune; a combined element
 * ({@code combine: [FIRE, FROST]}) is made when its two base elements sit next to each
 * other on a weapon.
 *
 * @param id          upper-case id (FIRE, STEAM, ...)
 * @param name        MiniMessage display name
 * @param icon        short symbol for lore and the action bar
 * @param combine     the two base elements that make this one (empty for a base element)
 * @param damage      bonus damage per rune, as a fraction of the hit (base elements)
 * @param status      status chance per rune per hit (base elements)
 * @param proc        skill cast when the status procs (caster = attacker, @trigger = victim)
 * @param aura        aura id the proc puts on the victim, shown with its stacks
 * @param description one plain line for tooltips and /cr elements
 */
public record ElementDef(String id, String name, String icon, List<String> combine, double damage, double status,
                         @Nullable String proc, @Nullable String aura, String description) {

    public boolean isCombined() {
        return !combine.isEmpty();
    }

    /** Icon + name, e.g. "❄ <gradient..>Frost</gradient>". */
    public String label() {
        return icon.isEmpty() ? name : icon + " " + name;
    }
}
