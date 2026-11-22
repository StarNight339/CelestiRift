# 15. Elements

[← Index](index.md) · [ภาษาไทย](../th/15-elements.md)

Elements work like Warframe's. Socket **element runes** into a weapon and its hits deal
bonus element damage and can apply a **status**. Two different base elements next to each
other combine into a stronger element.

## In game

Give runes with `/cr gem FireRune` (also `FrostRune`, `StormRune`, `ShadowRune`, `HolyRune`)
and socket them in `/cr socket`. The weapon's tooltip and the socket menu's **Status** show
the elements you get, for example `Elements: ♨ Steam + ⚡ Storm`.

Elements apply to melee hits, arrows and tridents shot with the weapon and, by default,
to skill damage while it is held. A status proc puts its aura on the target and shows
the target's statuses in your action bar: `Zombie │ ✹2 ❄5`.

## Combining

Runes are read in socket order:

1. Repeats of a base element merge into its first spot (two Fire runes = one Fire with
   both runes' numbers).
2. Each base element pairs with the next one into their combined element.

| sockets | result |
|---|---|
| Fire, Frost, Storm | Steam + Storm |
| Fire, Storm, Frost | Blast + Frost |
| Fire, Fire, Frost | Steam (with double Fire) |

A combined element gets the summed bonus damage and status chance of its runes.

## Bundled elements

Each base rune gives +25% of the hit as bonus damage and a 20% status chance.

| element | from | status |
|---|---|---|
| ✹ Fire | rune | Burn: damage over time, stacks to 5 |
| ❄ Frost | rune | Chill: slow, stacking; at 5 stacks Frozen for 2 s |
| ⚡ Storm | rune | Shock: short stun, arcs to 2 nearby enemies |
| ☾ Shadow | rune | Decay: damage over time, -25% healing per stack |
| ☀ Holy | rune | Smite: burst of light, Glowing |
| ♨ Steam | Fire + Frost | scalding, blinding cloud around the target |
| ✸ Blast | Fire + Storm | 3 charges, then an explosion with knockback |
| ☄ Blackfire | Fire + Shadow | strong burn, -20% healing per stack |
| ☼ Solar | Fire + Holy | hits harder the lower the target's health |
| ❅ Blizzard | Frost + Storm | Chill around the target + an arc |
| ☣ Corrode | Frost + Shadow | -15% armour per stack (to -75%) |
| ❖ Crystal | Frost + Holy | 5 crystals shatter for 3x the hit |
| ◎ Gravity | Storm + Shadow | pulls nearby enemies into the target |
| ✧ Zeal | Storm + Holy | the target turns on the nearest other mob |
| ◐ Eclipse | Shadow + Holy | +5% damage taken from everything per stack (to +50%) |

## Files

```
elements.yml                   elements, combinations, settings, mob modifiers
skills/elements/statuses.yml   the status skills (Element_Burn, Element_Steam, ...)
gems/elements.yml              the five element runes
```

```yaml
# elements.yml
FIRE:
  name: "<gradient:#ff3d00:#ffb300>Fire</gradient>"
  icon: "<#ff6a00>✹"
  damage: 0.25          # +25% of the hit per rune
  status: 0.2           # 20% status chance per rune (over 1 = extra procs)
  proc: Element_Burn    # skill cast on a proc
  aura: Burn            # aura shown with its stacks
  description: "Burn: damage over time, stacks up to 5."

STEAM:
  combine: [FIRE, FROST]
  proc: Element_Steam
  aura: Scald
```

A status skill is cast by the attacker with `@trigger` = the victim, origin = the victim,
and `<power>` = the damage of the hit. So `damage: 0.3` in a status skill deals 30% of the hit.
Use `pierce: true` on status damage so it is not swallowed by the hurt cooldown, and
`ignorearmor: true` for damage over time. Damage from status skills never procs another status.

A rune is a passive gem with `element:`:

```yaml
FireRune:
  type: PASSIVE
  element: FIRE
  tier: 3
```

### Settings

```yaml
settings:
  skill-hits: true           # the held weapon's elements also apply to its skills
  skill-status-scale: 0.5    # status chance on skill hits (AoE hits many targets)
  show-status: true          # action bar after a proc
```

## Weaknesses and resistances

A multiplier on an element's bonus damage and status damage. `0` makes the target immune,
so no status either.

```yaml
# elements.yml - by mob type, or UNDEAD for all undead
modifiers:
  UNDEAD: { HOLY: 1.5, SOLAR: 1.5, SHADOW: 0.5 }
  BLAZE: { FIRE: 0, FROST: 1.5 }

# bosses/frost_lord.yml - a boss's own block wins
FrostLord:
  elements: { FIRE: 1.5, FROST: 0 }
```

A combined element without its own entry uses the average of its two parts. Frost Lord
takes Steam at (1.5 + 0) / 2 = 0.75.

## Skill tools added for elements

These work in any skill, not only status skills:

| | |
|---|---|
| `damage: { pierce: true }`, `chain: { pierce: true }` | ignore the target's hurt cooldown |
| `aura: { healing: -0.25 }` | 25% less healing received per stack |
| `aura: { armor: -0.15 }` | 15% less armour per stack |
| `push: { from: origin }` | push or pull (`mode: toward`) relative to the impact point |
| `confuse: { radius: 10 }` | a mob attacks the nearest other mob (bosses immune unless `bosses: true`) |
