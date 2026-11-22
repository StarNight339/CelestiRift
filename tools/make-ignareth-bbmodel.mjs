// Generates a starter Blockbench model for the Ignareth boss (OrionRP animated model).
// Usage: node tools/make-ignareth-bbmodel.mjs orionrp/contents/celestirift/models/animated/ignareth.bbmodel
// Overwrites the file: only for regenerating the starter model, not a model you have sculpted.
import { writeFileSync } from "node:fs";
import { deflateSync, crc32 } from "node:zlib";
import { randomUUID } from "node:crypto";

const out = process.argv[2];

// ---------------------------------------------------------------- texture (32x32, 4 swatches)
const SIZE = 32;
const swatches = {
  obsidian: { at: [0, 0], rgb: [42, 22, 26] },
  ember:    { at: [16, 0], rgb: [255, 106, 0] },
  gold:     { at: [0, 16], rgb: [251, 191, 36] },
  star:     { at: [16, 16], rgb: [255, 244, 176] },
};
function png() {
  const raw = Buffer.alloc((SIZE * 4 + 1) * SIZE);
  let seed = 7;
  const rnd = () => ((seed = (seed * 1103515245 + 12345) & 0x7fffffff) / 0x7fffffff);
  for (let y = 0; y < SIZE; y++) {
    raw[y * (SIZE * 4 + 1)] = 0;
    for (let x = 0; x < SIZE; x++) {
      const s = Object.values(swatches).find(s => x >= s.at[0] && x < s.at[0] + 16 && y >= s.at[1] && y < s.at[1] + 16);
      const shade = 0.85 + rnd() * 0.3 - (y % 16) * 0.008; // a little grain and a top-down gradient
      const i = y * (SIZE * 4 + 1) + 1 + x * 4;
      s.rgb.forEach((c, k) => (raw[i + k] = Math.max(0, Math.min(255, Math.round(c * shade)))));
      raw[i + 3] = 255;
    }
  }
  const chunk = (type, data) => {
    const len = Buffer.alloc(4); len.writeUInt32BE(data.length);
    const td = Buffer.concat([Buffer.from(type), data]);
    const crc = Buffer.alloc(4); crc.writeUInt32BE(crc32(td) >>> 0);
    return Buffer.concat([len, td, crc]);
  };
  const ihdr = Buffer.alloc(13);
  ihdr.writeUInt32BE(SIZE, 0); ihdr.writeUInt32BE(SIZE, 4);
  ihdr[8] = 8; ihdr[9] = 6; ihdr[10] = 0; ihdr[11] = 0; ihdr[12] = 0;
  return Buffer.concat([
    Buffer.from([137, 80, 78, 71, 13, 10, 26, 10]),
    chunk("IHDR", ihdr), chunk("IDAT", deflateSync(raw)), chunk("IEND", Buffer.alloc(0)),
  ]);
}

// ---------------------------------------------------------------- bones and cubes (pixels, 16 = 1 block)
// Feet at 0, front (face, star core) towards north = -Z. About 92 px (5.75 blocks) tall,
// matching the boss's scale-2.2 wither skeleton hitbox.
const elements = [];
function cube(name, from, to, pivot, swatch, glow = false) {
  const uuid = randomUUID();
  const [u, v] = swatches[swatch].at;
  const uv = [u, v, u + 16, v + 16];
  const faces = {};
  for (const f of ["north", "east", "south", "west", "up", "down"]) faces[f] = { uv, texture: 0 };
  elements.push({
    name, box_uv: false, rescale: false, locked: false, light_emission: glow ? 15 : 0,
    render_order: "default", allow_mirror_modeling: true, from, to, autouv: 0, color: 1,
    origin: pivot, uuid, faces, type: "cube",
  });
  return uuid;
}
const bones = {};
function bone(name, pivot, children) {
  const uuid = randomUUID();
  bones[name] = uuid;
  return { name, origin: pivot, rotation: [0, 0, 0], color: 0, uuid, export: true, mirror_uv: false,
    isOpen: true, locked: false, visibility: true, autouv: 0, children };
}

const outliner = [
  bone("root", [0, 0, 0], [
    bone("leg_l", [5, 36, 0], [cube("leg_l", [2, 0, -3], [8, 36, 3], [5, 36, 0], "obsidian")]),
    bone("leg_r", [-5, 36, 0], [cube("leg_r", [-8, 0, -3], [-2, 36, 3], [-5, 36, 0], "obsidian")]),
    bone("torso", [0, 36, 0], [
      cube("waist", [-8, 36, -4], [8, 48, 4], [0, 36, 0], "obsidian"),
      cube("chest", [-11, 48, -5], [11, 66, 5], [0, 36, 0], "ember"),
      bone("star_core", [0, 57, -7], [cube("star_core", [-3, 54, -9], [3, 60, -5], [0, 57, -7], "star", true)]),
      bone("head", [0, 66, 0], [
        cube("head", [-5, 66, -5], [5, 76, 5], [0, 66, 0], "ember", true),
        bone("crown", [0, 76, 0], [
          cube("crown_front", [-1, 76, -6], [1, 86, -4], [0, 76, 0], "gold", true),
          cube("crown_left", [4, 76, -1], [6, 84, 1], [0, 76, 0], "gold", true),
          cube("crown_right", [-6, 76, -1], [-4, 84, 1], [0, 76, 0], "gold", true),
          cube("crown_back", [-1, 76, 4], [1, 82, 6], [0, 76, 0], "gold", true),
        ]),
        bone("halo", [0, 83, 7], [
          cube("halo_bottom", [-9, 74, 6.5], [9, 76, 7.5], [0, 83, 7], "gold", true),
          cube("halo_top", [-9, 90, 6.5], [9, 92, 7.5], [0, 83, 7], "gold", true),
          cube("halo_left", [7, 76, 6.5], [9, 90, 7.5], [0, 83, 7], "gold", true),
          cube("halo_right", [-9, 76, 6.5], [-7, 90, 7.5], [0, 83, 7], "gold", true),
        ]),
      ]),
      bone("arm_l", [14, 64, 0], [
        cube("arm_l", [11, 34, -3], [17, 66, 3], [14, 64, 0], "obsidian"),
        cube("hand_flame_l", [12, 28, -2], [16, 34, 2], [14, 64, 0], "ember", true),
      ]),
      bone("arm_r", [-14, 64, 0], [
        cube("arm_r", [-17, 34, -3], [-11, 66, 3], [-14, 64, 0], "obsidian"),
        cube("hand_flame_r", [-16, 28, -2], [-12, 34, 2], [-14, 64, 0], "ember", true),
      ]),
    ]),
  ]),
];

// ---------------------------------------------------------------- animations
// Keyframes per bone: { rot: [[t, x, y, z], ...], pos: [...], scale: [...] }
function kf(channel, [time, x, y, z], interpolation) {
  return { channel, data_points: [{ x: String(x), y: String(y), z: String(z) }], uuid: randomUUID(),
    time, color: -1, interpolation };
}
function anim(name, loop, length, tracks, interpolation = "catmullrom") {
  const animators = {};
  for (const [b, t] of Object.entries(tracks)) {
    const keyframes = [];
    for (const [ch, key] of [["rotation", "rot"], ["position", "pos"], ["scale", "scale"]]) {
      for (const k of t[key] ?? []) keyframes.push(kf(ch, k, t.linear ? "linear" : interpolation));
    }
    animators[bones[b]] = { name: b, type: "bone", keyframes };
  }
  return { uuid: randomUUID(), name, loop, override: false, length, snapping: 20, selected: false,
    anim_time_update: "", blend_weight: "", start_delay: "", loop_delay: "", animators };
}
const spin = len => ({ rot: [[0, 0, 0, 0], [len, 0, 0, 360]], linear: true });

const animations = [
  anim("idle", "loop", 2, {
    torso: { rot: [[0, 0, 0, 0], [1, 3, 0, 0], [2, 0, 0, 0]] },
    arm_l: { rot: [[0, 0, 0, -4], [1, 0, 0, -8], [2, 0, 0, -4]] },
    arm_r: { rot: [[0, 0, 0, 4], [1, 0, 0, 8], [2, 0, 0, 4]] },
    star_core: { scale: [[0, 1, 1, 1], [1, 1.25, 1.25, 1.25], [2, 1, 1, 1]] },
    halo: spin(2),
  }),
  anim("walk", "loop", 1, {
    leg_l: { rot: [[0, 0, 0, 0], [0.25, 25, 0, 0], [0.5, 0, 0, 0], [0.75, -25, 0, 0], [1, 0, 0, 0]] },
    leg_r: { rot: [[0, 0, 0, 0], [0.25, -25, 0, 0], [0.5, 0, 0, 0], [0.75, 25, 0, 0], [1, 0, 0, 0]] },
    arm_l: { rot: [[0, 0, 0, 0], [0.25, -18, 0, 0], [0.5, 0, 0, 0], [0.75, 18, 0, 0], [1, 0, 0, 0]] },
    arm_r: { rot: [[0, 0, 0, 0], [0.25, 18, 0, 0], [0.5, 0, 0, 0], [0.75, -18, 0, 0], [1, 0, 0, 0]] },
    torso: { pos: [[0, 0, 0, 0], [0.25, 0, -1, 0], [0.5, 0, 0, 0], [0.75, 0, -1, 0], [1, 0, 0, 0]] },
    halo: spin(1),
  }),
  anim("attack", "once", 0.6, {
    arm_r: { rot: [[0, 0, 0, 0], [0.25, -150, 0, 0], [0.4, 40, 0, 0], [0.6, 0, 0, 0]] },
    torso: { rot: [[0, 0, 0, 0], [0.25, -10, 0, 0], [0.4, 15, 0, 0], [0.6, 0, 0, 0]] },
  }),
  anim("spawn", "once", 2.5, {
    root: { pos: [[0, 0, -40, 0], [1.5, 0, 0, 0], [2.5, 0, 0, 0]] },
    torso: { rot: [[0, 40, 0, 0], [1.5, 0, 0, 0], [2.5, 0, 0, 0]] },
    arm_l: { rot: [[0, 0, 0, 0], [1.5, 0, 0, 0], [2, 0, 0, -120], [2.5, 0, 0, 0]] },
    arm_r: { rot: [[0, 0, 0, 0], [1.5, 0, 0, 0], [2, 0, 0, 120], [2.5, 0, 0, 0]] },
    star_core: { scale: [[0, 0, 0, 0], [1.5, 1.6, 1.6, 1.6], [2.5, 1, 1, 1]] },
  }),
  anim("brand", "once", 0.75, {
    arm_r: { rot: [[0, 0, 0, 0], [0.3, -90, 0, 0], [0.55, -90, 0, 0], [0.75, 0, 0, 0]] },
  }),
  anim("starfall", "once", 1.25, {
    arm_l: { rot: [[0, 0, 0, 0], [0.4, -170, 0, 0], [0.9, -170, 0, 0], [1.25, 0, 0, 0]] },
    arm_r: { rot: [[0, 0, 0, 0], [0.4, -170, 0, 0], [0.9, -170, 0, 0], [1.25, 0, 0, 0]] },
    head: { rot: [[0, 0, 0, 0], [0.4, -25, 0, 0], [0.9, -25, 0, 0], [1.25, 0, 0, 0]] },
  }),
  anim("flare", "once", 1.5, {
    torso: { rot: [[0, 0, 0, 0], [0.5, 20, 0, 0], [0.8, -15, 0, 0], [1.5, 0, 0, 0]] },
    arm_l: { rot: [[0, 0, 0, 0], [0.8, 0, 0, -80], [1.5, 0, 0, 0]] },
    arm_r: { rot: [[0, 0, 0, 0], [0.8, 0, 0, 80], [1.5, 0, 0, 0]] },
    star_core: { scale: [[0, 1, 1, 1], [0.8, 1.8, 1.8, 1.8], [1.5, 1, 1, 1]] },
  }),
  anim("summon", "once", 2, {
    arm_l: { rot: [[0, 0, 0, 0], [0.6, 0, 0, -150], [1.4, 0, 0, -150], [2, 0, 0, 0]] },
    arm_r: { rot: [[0, 0, 0, 0], [0.6, 0, 0, 150], [1.4, 0, 0, 150], [2, 0, 0, 0]] },
    halo: { scale: [[0, 1, 1, 1], [1, 1.5, 1.5, 1.5], [2, 1, 1, 1]] },
    crown: { rot: [[0, 0, 0, 0], [2, 0, 180, 0]], linear: true },
  }),
  anim("supernova", "once", 3.5, {
    star_core: { scale: [[0, 1, 1, 1], [2.5, 2.5, 2.5, 2.5], [2.8, 0.2, 0.2, 0.2], [3.5, 1, 1, 1]] },
    torso: { rot: [[0, 0, 0, 0], [2.5, -20, 0, 0], [2.8, 15, 0, 0], [3.5, 0, 0, 0]] },
    arm_l: { rot: [[0, 0, 0, 0], [2.5, 0, 0, -100], [2.8, 0, 0, -60], [3.5, 0, 0, 0]] },
    arm_r: { rot: [[0, 0, 0, 0], [2.5, 0, 0, 100], [2.8, 0, 0, 60], [3.5, 0, 0, 0]] },
  }),
  anim("enrage", "once", 2, {
    head: { rot: [[0, 0, 0, 0], [0.5, -40, 0, 0], [1.5, -40, 0, 0], [2, 0, 0, 0]] },
    arm_l: { rot: [[0, 0, 0, 0], [0.5, 0, 0, -60], [1.5, 0, 0, -60], [2, 0, 0, 0]] },
    arm_r: { rot: [[0, 0, 0, 0], [0.5, 0, 0, 60], [1.5, 0, 0, 60], [2, 0, 0, 0]] },
    halo: { scale: [[0, 1, 1, 1], [0.5, 1.4, 1.4, 1.4], [1.5, 1.4, 1.4, 1.4], [2, 1, 1, 1]] },
  }),
  anim("death", "hold", 2.5, {
    torso: { rot: [[0, 0, 0, 0], [0.8, 25, 0, 0], [2, 80, 0, 0], [2.5, 80, 0, 0]] },
    root: { pos: [[0, 0, 0, 0], [2.5, 0, -6, 0]] },
    leg_l: { rot: [[0, 0, 0, 0], [2, -60, 0, 0]] },
    leg_r: { rot: [[0, 0, 0, 0], [2, -60, 0, 0]] },
    halo: { scale: [[0, 1, 1, 1], [2.5, 0, 0, 0]] },
    star_core: { scale: [[0, 1, 1, 1], [1.5, 0, 0, 0]] },
  }),
];

const model = {
  meta: { format_version: "4.5", model_format: "free", box_uv: false },
  name: "ignareth",
  model_identifier: "",
  visible_box: [3, 6, 0],
  variable_placeholders: "",
  variable_placeholder_buttons: [],
  timeline_setups: [],
  unhandled_root_fields: {},
  resolution: { width: SIZE, height: SIZE },
  elements,
  outliner,
  textures: [{
    path: "", name: "ignareth.png", folder: "", namespace: "", id: "0", width: SIZE, height: SIZE,
    uv_width: SIZE, uv_height: SIZE, particle: false, use_as_default: false, layers_enabled: false,
    sync_to_project: "", render_mode: "default", render_sides: "auto", frame_time: 1,
    frame_order_type: "loop", frame_order: "", frame_interpolate: false, visible: true,
    internal: true, saved: false, uuid: randomUUID(),
    source: "data:image/png;base64," + png().toString("base64"),
  }],
  animations,
};
writeFileSync(out, JSON.stringify(model, null, 2));
console.log("wrote", out, elements.length, "cubes,", Object.keys(bones).length, "bones,", animations.length, "animations");
