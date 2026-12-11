package com.celestirift.element;

import com.celestirift.CelestiRift;
import com.celestirift.api.skill.SkillMetadata;
import com.celestirift.item.ItemBuilder;
import com.celestirift.skill.CombatRules;
import com.celestirift.skill.load.ContentFiles;
import com.celestirift.validate.Diagnostics;
import com.celestirift.validate.Suggest;
import net.kyori.adventure.text.Component;
import org.bukkit.Bukkit;
import org.bukkit.Tag;
import org.bukkit.configuration.ConfigurationSection;
import org.bukkit.entity.AbstractArrow;
import org.bukkit.entity.Entity;
import org.bukkit.entity.LivingEntity;
import org.bukkit.entity.Player;
import org.bukkit.entity.Trident;
import org.bukkit.event.EventHandler;
import org.bukkit.event.EventPriority;
import org.bukkit.event.Listener;
import org.bukkit.event.entity.EntityDamageByEntityEvent;
import org.bukkit.event.entity.EntityDamageEvent;
import org.bukkit.inventory.ItemStack;
import org.jetbrains.annotations.Nullable;

import java.util.ArrayList;
import java.util.HashMap;
import java.util.LinkedHashMap;
import java.util.List;
import java.util.Locale;
import java.util.Map;
import java.util.Optional;
import java.util.Set;
import java.util.TreeSet;
import java.util.concurrent.ThreadLocalRandom;

/**
 * Warframe-style elements (elements.yml).
 *
 * <p>Element runes are passive gems with {@code element: FIRE}. On a weapon, runes are read
 * in socket order: repeats of a base element merge into its first position, then neighbouring
 * base elements pair into their combined element (Fire, Frost, Storm = Steam + Storm, but
 * Fire, Storm, Frost = Blast + Frost).
 *
 * <p>Each weapon hit (melee, arrows and tridents, and - if enabled - the held weapon's skill
 * damage) gets bonus damage per element and rolls each element's status chance. A proc casts
 * the element's {@code proc} skill one tick later from the attacker, with {@code @trigger} =
 * the victim and {@code <power>} = the hit's damage, so status skills scale with the hit.
 * Damage dealt by status skills and aura ticks never procs again.
 */
public final class ElementManager implements Listener, com.celestirift.util.Restorable {

    /** An element on a weapon after combining, with the summed numbers of its runes. */
    public record Resolved(ElementDef def, double damage, double status) {}

    private static final Set<String> RESERVED = Set.of("settings", "modifiers");
    private static final List<String> KEYS = List.of("name", "icon", "combine", "damage", "status", "proc", "aura",
            "description");

    private final CelestiRift plugin;
    private Map<String, ElementDef> elements = new LinkedHashMap<>();
    private Map<String, ElementDef> combos = new HashMap<>();             // "FIRE+FROST" (sorted) -> STEAM
    private Map<String, Map<String, Double>> modifiers = new HashMap<>();  // ZOMBIE / UNDEAD -> element -> mult
    private boolean skillHits = true;
    private double skillStatusScale = 0.5;
    private boolean showStatus = true;
    private int procDepth;

    public ElementManager(CelestiRift plugin) {
        this.plugin = plugin;
    }

    // ------------------------------------------------------------------ registry

    public Optional<ElementDef> get(@Nullable String id) {
        return id == null ? Optional.empty() : Optional.ofNullable(elements.get(id.trim().toUpperCase(Locale.ROOT)));
    }

    public Set<String> ids() {
        return new TreeSet<>(elements.keySet());
    }

    public List<ElementDef> all() {
        return List.copyOf(elements.values());
    }

    /** The combined element two base elements make, in either order. */
    public Optional<ElementDef> combo(String a, String b) {
        return Optional.ofNullable(combos.get(pairKey(a, b)));
    }

    private static String pairKey(String a, String b) {
        a = a.toUpperCase(Locale.ROOT);
        b = b.toUpperCase(Locale.ROOT);
        return a.compareTo(b) <= 0 ? a + "+" + b : b + "+" + a;
    }

    @Override
    public Runnable snapshot() {
        var e = elements;
        var c = combos;
        var m = modifiers;
        boolean sh = skillHits;
        double ss = skillStatusScale;
        boolean st = showStatus;
        return () -> {
            elements = e;
            combos = c;
            modifiers = m;
            skillHits = sh;
            skillStatusScale = ss;
            showStatus = st;
        };
    }

    /** (Re)load elements.yml and elements/**.yml. Run after skills (procs are checked). */
    public int reload(Diagnostics diag) {
        Map<String, ElementDef> loaded = new LinkedHashMap<>();
        Map<String, Map<String, Double>> mods = new HashMap<>();
        skillHits = true; // defaults when a reload drops the settings block
        skillStatusScale = 0.5;
        showStatus = true;
        List<ContentFiles.File> files = ContentFiles.load(plugin, "elements.yml", "elements", diag);
        record Pending(ContentFiles.File file, String id, List<String> combine) {}
        List<Pending> pending = new ArrayList<>();
        for (ContentFiles.File file : files) {
            var yaml = file.yaml();
            ConfigurationSection settings = yaml.getConfigurationSection("settings");
            if (settings != null) {
                skillHits = settings.getBoolean("skill-hits", true);
                skillStatusScale = Math.max(0, settings.getDouble("skill-status-scale", 0.5));
                showStatus = settings.getBoolean("show-status", true);
            }
            ConfigurationSection mod = yaml.getConfigurationSection("modifiers");
            if (mod != null) {
                for (String group : mod.getKeys(false)) {
                    ConfigurationSection g = mod.getConfigurationSection(group);
                    if (g == null) continue;
                    Map<String, Double> m = mods.computeIfAbsent(group.toUpperCase(Locale.ROOT), k -> new HashMap<>());
                    for (String el : g.getKeys(false)) {
                        m.put(el.toUpperCase(Locale.ROOT), Math.max(0, g.getDouble(el)));
                    }
                }
            }
            for (String key : yaml.getKeys(false)) {
                if (RESERVED.contains(key.toLowerCase(Locale.ROOT))) continue;
                ConfigurationSection s = yaml.getConfigurationSection(key);
                int line = file.lines().key(key);
                if (s == null) {
                    diag.warn(file.path(), line, key, "is not an element (expected a block)");
                    continue;
                }
                for (String k : s.getKeys(false)) {
                    if (!KEYS.contains(k.toLowerCase(Locale.ROOT))) {
                        diag.warn(file.path(), file.lines().find(key, k + ":"), key,
                                "unknown key '" + k + "' (ignored)", Suggest.closest(k, KEYS));
                    }
                }
                String id = key.toUpperCase(Locale.ROOT);
                List<String> combine = s.getStringList("combine").stream()
                        .map(c -> c.trim().toUpperCase(Locale.ROOT)).toList();
                if (!combine.isEmpty() && combine.size() != 2) {
                    diag.error(file.path(), file.lines().find(key, "combine"), key,
                            "'combine' needs exactly two base elements - skipped");
                    continue;
                }
                String proc = blank(s.getString("proc"));
                if (proc != null && plugin.skills().getSkill(proc).isEmpty()) {
                    diag.warn(file.path(), file.lines().find(key, "proc"), key, "proc skill '" + proc
                            + "' does not exist", Suggest.closest(proc, plugin.skills().skillNames()));
                }
                String aura = blank(s.getString("aura"));
                loaded.put(id, new ElementDef(id, s.getString("name", id), s.getString("icon", ""), combine,
                        Math.max(0, s.getDouble("damage", 0)), Math.max(0, s.getDouble("status", 0)),
                        proc, aura == null ? null : aura.toLowerCase(Locale.ROOT),
                        s.getString("description", "")));
                if (!combine.isEmpty()) {
                    pending.add(new Pending(file, key, combine));
                }
            }
        }
        Map<String, ElementDef> pairs = new HashMap<>();
        for (Pending p : pending) {
            String a = p.combine().get(0), b = p.combine().get(1);
            int line = p.file().lines().find(p.id(), "combine");
            ElementDef ea = loaded.get(a), eb = loaded.get(b);
            if (ea == null || eb == null) {
                String bad = ea == null ? a : b;
                String hint = Suggest.closest(bad, loaded.keySet());
                diag.error(p.file().path(), line, p.id(), "combines unknown element '" + bad + "'"
                        + (hint == null ? "" : " - did you mean " + hint + "?"));
                continue;
            }
            if (ea.isCombined() || eb.isCombined() || a.equals(b)) {
                diag.error(p.file().path(), line, p.id(), "must combine two different base elements");
                continue;
            }
            ElementDef old = pairs.put(pairKey(a, b), loaded.get(p.id().toUpperCase(Locale.ROOT)));
            if (old != null) {
                diag.warn(p.file().path(), line, p.id(), a + " + " + b + " already makes " + old.id()
                        + " - this one replaces it");
            }
        }
        for (var group : mods.entrySet()) {
            for (String el : group.getValue().keySet()) {
                if (!loaded.containsKey(el)) {
                    diag.warn("elements.yml", 0, "modifiers." + group.getKey(), "unknown element '" + el + "'",
                            Suggest.closest(el, loaded.keySet()));
                }
            }
        }
        this.elements = loaded;
        this.combos = pairs;
        this.modifiers = mods;
        plugin.getLogger().info("Loaded " + loaded.size() + " element(s), " + pairs.size() + " combination(s).");
        return loaded.size();
    }

    private static @Nullable String blank(@Nullable String s) {
        return s == null || s.isBlank() ? null : s.trim();
    }

    // ------------------------------------------------------------------ combining

    /** Element ids of a weapon's runes, in socket order. */
    public List<String> runeElements(@Nullable ItemStack weapon) {
        List<String> out = new ArrayList<>();
        for (var a : plugin.sockets().passives(weapon)) {
            if (a.hasElement()) {
                out.add(a.element().toUpperCase(Locale.ROOT));
            }
        }
        return out;
    }

    public List<Resolved> resolve(@Nullable ItemStack weapon) {
        return resolve(runeElements(weapon));
    }

    /**
     * Combine rune elements in order: repeats of a base element merge into its first spot,
     * then each base element pairs with the next one if they make a combined element.
     * Runes that carry a combined element directly are added at the end.
     */
    public List<Resolved> resolve(List<String> runeElements) {
        Map<String, double[]> bases = new LinkedHashMap<>();
        Map<String, double[]> direct = new LinkedHashMap<>();
        for (String id : runeElements) {
            ElementDef def = elements.get(id.toUpperCase(Locale.ROOT));
            if (def == null) continue;
            if (def.isCombined()) {
                double[] v = sumOf(def);
                add(direct, def.id(), v[0], v[1]);
            } else {
                add(bases, def.id(), def.damage(), def.status());
            }
        }
        Map<String, double[]> out = new LinkedHashMap<>();
        String pending = null;
        for (String b : bases.keySet()) {
            if (pending == null) {
                pending = b;
                continue;
            }
            ElementDef combo = combos.get(pairKey(pending, b));
            if (combo != null) {
                double[] x = bases.get(pending), y = bases.get(b);
                add(out, combo.id(), x[0] + y[0], x[1] + y[1]);
                pending = null;
            } else {
                double[] x = bases.get(pending);
                add(out, pending, x[0], x[1]);
                pending = b;
            }
        }
        if (pending != null) {
            double[] x = bases.get(pending);
            add(out, pending, x[0], x[1]);
        }
        direct.forEach((id, v) -> add(out, id, v[0], v[1]));
        List<Resolved> list = new ArrayList<>();
        out.forEach((id, v) -> list.add(new Resolved(elements.get(id), v[0], v[1])));
        return list;
    }

    /** Numbers of a combined element on its own rune: its own, or its two parts summed. */
    private double[] sumOf(ElementDef def) {
        if (def.damage() > 0 || def.status() > 0) {
            return new double[]{def.damage(), def.status()};
        }
        double d = 0, s = 0;
        for (String c : def.combine()) {
            ElementDef part = elements.get(c);
            if (part != null) {
                d += part.damage();
                s += part.status();
            }
        }
        return new double[]{d, s};
    }

    private static void add(Map<String, double[]> map, String id, double dmg, double status) {
        double[] v = map.computeIfAbsent(id, k -> new double[2]);
        v[0] += dmg;
        v[1] += status;
    }

    /** "✹ Fire + ❄ Frost" style summary in MiniMessage, or "" for none. */
    public String summary(List<Resolved> resolved) {
        List<String> parts = new ArrayList<>();
        for (Resolved r : resolved) {
            parts.add(r.def().label() + "<reset>");
        }
        return String.join("<dark_gray> + ", parts);
    }

    // ------------------------------------------------------------------ resistances

    /**
     * Element multiplier on {@code victim}: the boss's {@code elements:} block, then
     * elements.yml {@code modifiers} for its mob type, then the UNDEAD group. A combined
     * element without an entry uses the average of its two parts. 0 = immune (no procs).
     */
    public double modifier(Entity victim, ElementDef def) {
        Double explicit = explicitModifier(victim, def.id());
        if (explicit != null) {
            return explicit;
        }
        if (def.isCombined()) {
            double sum = 0;
            for (String part : def.combine()) {
                Double m = explicitModifier(victim, part);
                sum += m == null ? 1 : m;
            }
            return sum / def.combine().size();
        }
        return 1;
    }

    private @Nullable Double explicitModifier(Entity victim, String element) {
        String bossId = plugin.bosses().bossId(victim);
        if (bossId != null) {
            var boss = plugin.bosses().get(bossId);
            if (boss.isPresent() && boss.get().elements().containsKey(element)) {
                return boss.get().elements().get(element);
            }
        }
        Map<String, Double> byType = modifiers.get(victim.getType().name());
        if (byType != null && byType.containsKey(element)) {
            return byType.get(element);
        }
        Map<String, Double> undead = modifiers.get("UNDEAD");
        if (undead != null && undead.containsKey(element) && Tag.ENTITY_TYPES_UNDEAD.isTagged(victim.getType())) {
            return undead.get(element);
        }
        return null;
    }

    // ------------------------------------------------------------------ hits

    /** Who hit and with which item, or null if this hit can't carry elements. */
    private record Source(Player player, ItemStack weapon, boolean skill) {}

    private @Nullable Source source(EntityDamageByEntityEvent event) {
        Entity damager = event.getDamager();
        if (damager instanceof Player p) {
            if (CombatRules.inSkillDamage()) {
                return skillHits ? new Source(p, p.getInventory().getItemInMainHand(), true) : null;
            }
            var cause = event.getCause();
            if (cause == EntityDamageEvent.DamageCause.ENTITY_ATTACK
                    || cause == EntityDamageEvent.DamageCause.ENTITY_SWEEP_ATTACK) {
                return new Source(p, p.getInventory().getItemInMainHand(), false);
            }
            return null;
        }
        if (damager instanceof AbstractArrow arrow && arrow.getShooter() instanceof Player p) {
            ItemStack weapon = arrow.getWeapon();
            if ((weapon == null || weapon.isEmpty()) && arrow instanceof Trident t) {
                weapon = t.getItemStack();
            }
            return weapon == null || weapon.isEmpty() ? null : new Source(p, weapon, false);
        }
        return null;
    }

    /** Bonus element damage and status rolls (after aura multipliers at NORMAL). */
    @EventHandler(priority = EventPriority.HIGH, ignoreCancelled = true)
    public void onHit(EntityDamageByEntityEvent event) {
        if (procDepth > 0 || plugin.auras().ticking() || elements.isEmpty()
                || !(event.getEntity() instanceof LivingEntity victim)) {
            return;
        }
        Source src = source(event);
        if (src == null || victim.equals(src.player()) || !CombatRules.canHarm(src.player(), victim)) {
            return;
        }
        List<Resolved> resolved = resolve(src.weapon());
        if (resolved.isEmpty()) {
            return;
        }
        double hit = event.getDamage();
        double bonus = 0;
        List<ElementDef> procs = new ArrayList<>();
        List<Float> powers = new ArrayList<>();
        double statusScale = src.skill() ? skillStatusScale : 1;
        ThreadLocalRandom rnd = ThreadLocalRandom.current();
        for (Resolved r : resolved) {
            double mod = modifier(victim, r.def());
            bonus += hit * r.damage() * mod;
            if (mod <= 0 || r.def().proc() == null) {
                continue;
            }
            double chance = r.status() * statusScale;
            int n = (int) chance;              // above 100%: guaranteed procs + a chance for one more
            if (rnd.nextDouble() < chance - n) {
                n++;
            }
            for (int i = 0; i < n; i++) {
                procs.add(r.def());
                powers.add((float) (hit * mod));
            }
        }
        if (bonus > 0) {
            event.setDamage(hit + bonus);
        }
        if (procs.isEmpty()) {
            return;
        }
        Player player = src.player();
        // Next tick: the hit has landed, so statuses never stack on a cancelled or dead target.
        Bukkit.getScheduler().runTask(plugin, () -> {
            if (!victim.isValid() || victim.isDead() || !player.isValid()) {
                return;
            }
            for (int i = 0; i < procs.size(); i++) {
                proc(player, victim, procs.get(i), powers.get(i));
            }
            if (showStatus) {
                showStatus(player, victim);
            }
        });
    }

    /** Cast an element's status skill on {@code victim} as if {@code attacker} procced it. */
    public void proc(Entity attacker, LivingEntity victim, ElementDef def, float power) {
        if (def.proc() == null || !victim.isValid()) {
            return;
        }
        procDepth++;
        try {
            plugin.skills().cast(def.proc(), new SkillMetadata(attacker, victim, victim.getLocation(), power));
        } finally {
            procDepth--;
        }
    }

    /** True while a status skill is being cast (its damage must not proc again). */
    public boolean inProc() {
        return procDepth > 0;
    }

    /** Action bar: the victim's element statuses, e.g. "Zombie  ✹2  ❄5". */
    public void showStatus(Player player, LivingEntity victim) {
        List<String> parts = new ArrayList<>();
        Set<String> seen = new java.util.HashSet<>(); // Blizzard shares Frost's Chill
        for (ElementDef def : elements.values()) {
            if (def.aura() == null || !seen.add(def.aura())) continue;
            int stacks = plugin.auras().stacks(victim, def.aura());
            if (stacks > 0) {
                parts.add(def.icon().isEmpty() ? def.name() + " " + stacks : def.icon() + stacks);
            }
        }
        if (parts.isEmpty()) {
            return;
        }
        Component name = victim.customName() != null ? victim.customName() : Component.translatable(victim.getType());
        Component line = Component.empty().append(name)
                .append(ItemBuilder.mm("<dark_gray>  │  <white>" + String.join("  ", parts)));
        plugin.messages().actionBar(player, line);
    }
}
