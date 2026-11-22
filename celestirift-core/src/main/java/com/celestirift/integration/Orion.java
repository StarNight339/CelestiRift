package com.celestirift.integration;

import com.celestirift.CelestiRift;
import net.kyori.adventure.text.Component;
import net.kyori.adventure.text.minimessage.tag.resolver.TagResolver;
import org.bukkit.entity.Player;
import org.bukkit.inventory.ItemStack;
import org.jetbrains.annotations.Nullable;

/**
 * Everything CelestiRift uses from OrionRP (glyphs, custom items, GUI backgrounds, HUD). Safe to
 * call without OrionRP: every method has a plain fallback. This class never references the OrionRP
 * API itself; {@link OrionBridge} does, and is only loaded when OrionRP is enabled.
 */
public final class Orion {

    /** What CelestiRift needs from OrionRP. */
    interface Bridge {
        TagResolver tags();

        @Nullable Component glyph(String nameOrId);

        @Nullable ItemStack item(String id, int amount);

        @Nullable String itemId(@Nullable ItemStack item);

        @Nullable Component guiTitle(String background, Component title);

        void hud(Player player, String layer, @Nullable Component content, int x, int ticks);

        int width(Component text);

        /** Ids of OrionRP animated models (contents/ns/models/animated/name.bbmodel). */
        java.util.Set<String> modelIds();

        java.util.List<String> modelAnimations(String id);

        @Nullable org.bukkit.entity.Entity attachModel(String id, org.bukkit.entity.Entity target);

        @Nullable String modelId(@Nullable org.bukkit.entity.Entity entity);

        boolean playAnimation(org.bukkit.entity.Entity model, String animation, float speed);

        boolean removeModel(org.bukkit.entity.Entity model);
    }

    private static volatile boolean modelsBroken; // an older OrionRP without the model API

    /** Run a model call; an OrionRP too old for models turns them off with one warning. */
    private static <T> T models(java.util.function.Function<Bridge, T> call, T fallback) {
        Bridge b = bridge;
        if (b == null || modelsBroken) {
            return fallback;
        }
        try {
            return call.apply(b);
        } catch (LinkageError e) {
            modelsBroken = true;
            CelestiRift p = plugin;
            if (p != null) {
                p.getLogger().warning("This OrionRP has no animated-model API (" + e
                        + ") - update OrionRP to use boss models. Bosses keep their normal look.");
            }
            return fallback;
        }
    }

    /** True if OrionRP has built the animated model {@code id} (e.g. celestirift:ignareth). */
    public static boolean hasModel(String id) {
        return models(b -> b.modelIds().contains(id), false);
    }

    /** Whether models can be checked at all (OrionRP with the model API). */
    public static boolean modelsAvailable() {
        return models(b -> true, false);
    }

    /** The OrionRP model riding {@code holder}, or null. */
    public static org.bukkit.entity.@Nullable Entity modelOf(org.bukkit.entity.Entity holder) {
        return models(b -> {
            for (var passenger : holder.getPassengers()) {
                if (b.modelId(passenger) != null) {
                    return passenger;
                }
            }
            return null;
        }, null);
    }

    /** Put model {@code id} on {@code holder} (or return the one it already wears). */
    public static org.bukkit.entity.@Nullable Entity wearModel(String id, org.bukkit.entity.Entity holder) {
        var existing = modelOf(holder);
        if (existing != null) {
            return existing;
        }
        return models(b -> b.attachModel(id, holder), null);
    }

    /**
     * Play an animation on a model (or on the model {@code entity} wears). False when there is no
     * model or it has no animation of that name, so skills can ask for animations a model lacks.
     */
    public static boolean animate(org.bukkit.entity.Entity entity, String animation, float speed) {
        return models(b -> {
            var model = b.modelId(entity) != null ? entity : modelOf(entity);
            if (model == null) {
                return false;
            }
            String id = b.modelId(model);
            if (id == null || !b.modelAnimations(id).contains(animation)) {
                return false;
            }
            return b.playAnimation(model, animation, speed);
        }, false);
    }

    public static boolean removeModel(org.bukkit.entity.Entity model) {
        return models(b -> b.removeModel(model), false);
    }

    private static volatile @Nullable Bridge bridge;
    private static volatile @Nullable CelestiRift plugin;

    private Orion() {
    }

    /** Connect to OrionRP if it is enabled (call in onEnable; OrionRP is a softdepend, so it enabled first). */
    public static void install(CelestiRift p) {
        plugin = p;
        if (!p.getServer().getPluginManager().isPluginEnabled("OrionRP")) {
            bridge = null;
            return;
        }
        try {
            bridge = new OrionBridge(p);
            p.getLogger().info("OrionRP found: glyphs, OrionRP items, the 'skill' action, GUI backgrounds and the HUD are available.");
        } catch (LinkageError | RuntimeException e) {
            bridge = null;
            p.getLogger().warning("OrionRP is installed but its API could not be used (" + e
                    + ") - update OrionRP. Running without it.");
        }
    }

    public static boolean available() {
        return bridge != null;
    }

    /** MiniMessage resolver for {@code <glyph:name>}; empty without OrionRP. */
    public static TagResolver tags() {
        Bridge b = bridge;
        return b == null ? TagResolver.empty() : b.tags();
    }

    public static @Nullable Component glyph(String nameOrId) {
        Bridge b = bridge;
        return b == null ? null : b.glyph(nameOrId);
    }

    /** An OrionRP custom item ({@code ns:item}), or null if OrionRP or the item is missing. */
    public static @Nullable ItemStack item(String id, int amount) {
        Bridge b = bridge;
        return b == null ? null : b.item(id, amount);
    }

    public static @Nullable String itemId(@Nullable ItemStack item) {
        Bridge b = bridge;
        return b == null ? null : b.itemId(item);
    }

    /**
     * A GUI title with the background set at {@code orionrp.gui-backgrounds.<key>} in config.yml,
     * or {@code title} unchanged when none is set or OrionRP / the image is missing.
     */
    public static Component guiTitle(String key, Component title) {
        Bridge b = bridge;
        CelestiRift p = plugin;
        if (b == null || p == null) {
            return title;
        }
        String background = p.getConfig().getString("orionrp.gui-backgrounds." + key, "").trim();
        if (background.isEmpty()) {
            return title;
        }
        Component withBackground = b.guiTitle(background, title);
        return withBackground == null ? title : withBackground;
    }

    /** Whether action bar text goes through OrionRP's HUD ({@code orionrp.hud.enabled}). */
    public static boolean hud() {
        CelestiRift p = plugin;
        return bridge != null && p != null && p.getConfig().getBoolean("orionrp.hud.enabled", true);
    }

    public static void hud(Player player, String layer, @Nullable Component content, int x, int ticks) {
        Bridge b = bridge;
        if (b != null) {
            b.hud(player, layer, content, x, ticks);
        }
    }

    public static int width(Component text) {
        Bridge b = bridge;
        return b == null ? 0 : b.width(text);
    }
}
