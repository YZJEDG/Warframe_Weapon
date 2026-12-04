"""Generate Boar Prime Incarnon TaCZ pack assets, animations, Lua state machine,
unified primary ammo, 6 Warframe shotgun attachments, recipes, and slot icons."""

from __future__ import annotations

import json
from pathlib import Path
from PIL import Image, ImageDraw

ROOT = Path(r"e:\仓库\代码项目\MOD\MC MOD\1.20.1 Forge\Warframe_Weapon")
PACK = ROOT / "prototype" / "pack"


def write_json(rel: str, obj: object) -> None:
    p = PACK / rel
    p.parent.mkdir(parents=True, exist_ok=True)
    p.write_text(json.dumps(obj, indent=2, ensure_ascii=False) + "\n", encoding="utf-8")


def write_text(rel: str, text: str) -> None:
    p = PACK / rel
    p.parent.mkdir(parents=True, exist_ok=True)
    p.write_text(text, encoding="utf-8")


def remove_if_exists(rel: str) -> None:
    p = PACK / rel
    if p.exists():
        p.unlink()


def make_primary_ammo_icon(path: Path) -> None:
    """Draw a 32x32 Warframe Primary Ammo box/shell icon."""
    path.parent.mkdir(parents=True, exist_ok=True)
    img = Image.new("RGBA", (32, 32), (0, 0, 0, 0))
    d = ImageDraw.Draw(img)
    # Warframe Primary Ammo crate silhouette: dark gunmetal casing + glowing cyan/gold core strips
    d.rounded_rectangle((4, 8, 27, 25), radius=3, fill=(32, 36, 44, 255), outline=(14, 16, 20, 255), width=1)
    # Gold corner brackets
    d.rectangle((5, 9, 26, 11), fill=(214, 178, 76, 255))
    d.rectangle((5, 22, 26, 24), fill=(214, 178, 76, 255))
    # Glowing cyan energy cell window in center
    d.rectangle((8, 14, 23, 19), fill=(24, 52, 64, 255), outline=(72, 226, 255, 255))
    d.rectangle((10, 15, 21, 18), fill=(110, 244, 255, 255))
    # Top handle bar
    d.rectangle((11, 5, 20, 8), fill=(72, 78, 90, 255), outline=(18, 20, 24, 255))
    img.save(path)


def make_mod_card_icon(path: Path, border_col, accent_col, glyph: str) -> None:
    """Draw a 32x32 Warframe-style Mod card icon."""
    path.parent.mkdir(parents=True, exist_ok=True)
    img = Image.new("RGBA", (32, 32), (0, 0, 0, 0))
    d = ImageDraw.Draw(img)
    d.rounded_rectangle((4, 2, 27, 29), radius=3, fill=(24, 27, 34, 255), outline=border_col, width=2)
    d.rectangle((6, 4, 25, 7), fill=border_col)
    d.rectangle((7, 9, 24, 21), fill=(36, 42, 54, 255), outline=accent_col)
    if glyph == "dmg":
        d.polygon([(15, 10), (20, 15), (15, 20), (10, 15)], fill=accent_col)
        d.polygon([(15, 12), (18, 15), (15, 18), (12, 15)], fill=(255, 244, 200, 255))
    elif glyph == "multi":
        for px, py in [(11, 12), (16, 15), (21, 12), (13, 18), (19, 18)]:
            d.ellipse((px - 2, py - 2, px + 1, py + 1), fill=accent_col)
    elif glyph == "rpm":
        for x0 in (9, 14, 19):
            d.line([(x0, 11), (x0 + 3, 15), (x0, 19)], fill=accent_col, width=2)
    elif glyph == "speed":
        # Fatal Acceleration: forward velocity bolt + range rings
        d.line([(9, 15), (22, 15)], fill=accent_col, width=2)
        d.polygon([(23, 15), (18, 11), (18, 19)], fill=(255, 246, 205, 255))
        d.line([(10, 11), (14, 15), (10, 19)], fill=(120, 236, 255, 255), width=1)
    elif glyph == "crit":
        # Ravage: glowing crosshair / fang burst
        d.ellipse((11, 11, 20, 20), outline=accent_col, width=2)
        d.line([(15, 9), (15, 21)], fill=(255, 220, 140, 255), width=1)
        d.line([(9, 15), (21, 15)], fill=(255, 220, 140, 255), width=1)
    elif glyph == "mag":
        # Ammo Stock: stacked drum / mag bars
        for ry in (11, 14, 17):
            d.rectangle((10, ry, 21, ry + 2), fill=accent_col)
    for rx in (10, 13, 16, 19, 22):
        d.rectangle((rx, 24, rx + 1, 26), fill=accent_col)
    img.save(path)


def build_animations() -> dict:
    return {
        "format_version": "1.8.0",
        "animations": {
            "shoot": {
                "animation_length": 0.22,
                "bones": {
                    "root": {
                        "rotation": {"0.0": [0, 0, 0], "0.04": [5.5, 0, 0], "0.12": [1.5, 0, 0], "0.22": [0, 0, 0]},
                        "position": {"0.0": [0, 0, 0], "0.04": [0, 0.25, 1.35], "0.12": [0, 0.08, 0.35], "0.22": [0, 0, 0]},
                    },
                    "drum_mag": {
                        "rotation": {"0.0": [0, 0, 0], "0.08": [30, 0, 0], "0.22": [30, 0, 0]},
                    },
                },
            },
            "reload_tactical": {
                "animation_length": 2.1,
                "bones": {
                    "root": {
                        "rotation": {
                            "0.0": [0, 0, 0],
                            "0.22": [-12, -8, 18],
                            "0.55": [-22, -14, 30],
                            "1.25": [-20, -12, 26],
                            "1.55": [-14, -8, 18],
                            "1.82": [-4, -2, 5],
                            "2.1": [0, 0, 0],
                        },
                        "position": {
                            "0.0": [0, 0, 0],
                            "0.45": [0.25, -0.35, 0.6],
                            "1.35": [0.15, 0.15, 0.4],
                            "2.1": [0, 0, 0],
                        },
                    },
                    "drum_mag": {
                        "position": {
                            "0.0": [0, 0, 0],
                            "0.35": [0, 0, 0],
                            "0.68": [2.2, -9.5, 1.2],
                            "1.05": [2.2, -10.5, 1.2],
                            "1.42": [0, -0.6, 0],
                            "1.55": [0, 0, 0],
                            "2.1": [0, 0, 0],
                        },
                        "rotation": {
                            "0.0": [0, 0, 0],
                            "0.35": [0, 0, 0],
                            "0.68": [-25, 0, 12],
                            "1.05": [-25, 0, 12],
                            "1.42": [45, 0, 0],
                            "1.68": [0, 0, 0],
                            "2.1": [0, 0, 0],
                        },
                    },
                    "lefthand_pos": {
                        "position": {
                            "0.0": [0, 0, 0],
                            "0.35": [-0.5, -1.2, 0.8],
                            "0.68": [-1.2, -5.8, 1.8],
                            "1.05": [-1.2, -6.2, 1.8],
                            "1.42": [-0.4, -0.8, 0.4],
                            "1.68": [0, 0, 0],
                            "2.1": [0, 0, 0],
                        }
                    },
                },
            },
            "reload_empty": {
                "animation_length": 2.35,
                "bones": {
                    "root": {
                        "rotation": {
                            "0.0": [0, 0, 0],
                            "0.24": [-14, -9, 20],
                            "0.6": [-25, -15, 34],
                            "1.4": [-22, -13, 28],
                            "1.75": [-12, -6, 16],
                            "1.98": [-6, -2, 6],
                            "2.35": [0, 0, 0],
                        },
                        "position": {
                            "0.0": [0, 0, 0],
                            "0.5": [0.3, -0.45, 0.7],
                            "1.5": [0.15, 0.2, 0.45],
                            "2.35": [0, 0, 0],
                        },
                    },
                    "drum_mag": {
                        "position": {
                            "0.0": [0, 0, 0],
                            "0.38": [0, 0, 0],
                            "0.75": [2.5, -10.5, 1.4],
                            "1.18": [2.5, -11.0, 1.4],
                            "1.58": [0, -0.5, 0],
                            "1.72": [0, 0, 0],
                            "2.35": [0, 0, 0],
                        },
                        "rotation": {
                            "0.0": [0, 0, 0],
                            "0.38": [0, 0, 0],
                            "0.75": [-30, 0, 15],
                            "1.18": [-30, 0, 15],
                            "1.58": [60, 0, 0],
                            "1.92": [0, 0, 0],
                            "2.35": [0, 0, 0],
                        },
                    },
                    "lefthand_pos": {
                        "position": {
                            "0.0": [0, 0, 0],
                            "0.38": [-0.6, -1.4, 0.9],
                            "0.75": [-1.4, -6.4, 2.0],
                            "1.18": [-1.4, -6.8, 2.0],
                            "1.58": [-0.4, -0.9, 0.4],
                            "1.92": [0, 0, 0],
                            "2.35": [0, 0, 0],
                        }
                    },
                },
            },
            "inspect": {
                "animation_length": 3.2,
                "bones": {
                    "root": {
                        "rotation": {
                            "0.0": [0, 0, 0],
                            "0.6": [-8, 28, -14],
                            "1.3": [-10, 32, -16],
                            "2.0": [-10, -24, 22],
                            "2.6": [-6, -16, 14],
                            "3.2": [0, 0, 0],
                        },
                        "position": {
                            "0.0": [0, 0, 0],
                            "0.6": [1.8, -0.5, 0.8],
                            "2.0": [-0.8, -1.2, 0.4],
                            "3.2": [0, 0, 0],
                        },
                    },
                    "drum_mag": {
                        "rotation": {"0.0": [0, 0, 0], "0.8": [60, 0, 0], "1.8": [180, 0, 0], "3.2": [360, 0, 0]}
                    },
                },
            },
            "inspect_empty": {
                "animation_length": 3.2,
                "bones": {
                    "root": {
                        "rotation": {
                            "0.0": [0, 0, 0],
                            "0.6": [-8, 28, -14],
                            "1.3": [-10, 32, -16],
                            "2.0": [-10, -24, 22],
                            "2.6": [-6, -16, 14],
                            "3.2": [0, 0, 0],
                        },
                        "position": {
                            "0.0": [0, 0, 0],
                            "0.6": [1.8, -0.5, 0.8],
                            "2.0": [-0.8, -1.2, 0.4],
                            "3.2": [0, 0, 0],
                        },
                    },
                    "drum_mag": {
                        "rotation": {"0.0": [0, 0, 0], "0.8": [60, 0, 0], "1.8": [180, 0, 0], "3.2": [360, 0, 0]}
                    },
                },
            },
            "inspect_incarnon": {
                "animation_length": 3.3,
                "bones": {
                    "root": {
                        "rotation": {
                            "0.0": {"post": [0, 0, 0], "lerp_mode": "catmullrom"},
                            "0.25": {"post": [-3, 8, -4], "lerp_mode": "catmullrom"},
                            "0.72": {"post": [-12, 34, -17], "lerp_mode": "catmullrom"},
                            "1.05": {"post": [-11, 36, -17], "lerp_mode": "catmullrom"},
                            "1.32": {"post": [-10, 32, -14], "lerp_mode": "catmullrom"},
                            "1.75": {"post": [-14, 1, 8], "lerp_mode": "catmullrom"},
                            "2.16": {"post": [-11, -24, 25], "lerp_mode": "catmullrom"},
                            "2.5": {"post": [-10, -24, 25], "lerp_mode": "catmullrom"},
                            "2.77": {"post": [-7, -18, 18], "lerp_mode": "catmullrom"},
                            "3.12": {"post": [-2, -5, 4], "lerp_mode": "catmullrom"},
                            "3.3": {"post": [0, 0, 0], "lerp_mode": "catmullrom"},
                        },
                        "position": {
                            "0.0": {"post": [0, 0, 0], "lerp_mode": "catmullrom"},
                            "0.25": {"post": [0.35, -0.35, 0.1], "lerp_mode": "catmullrom"},
                            "0.72": {"post": [2.15, -0.65, 0.9], "lerp_mode": "catmullrom"},
                            "1.05": {"post": [2.15, -0.5, 0.95], "lerp_mode": "catmullrom"},
                            "1.32": {"post": [1.75, -0.65, 0.85], "lerp_mode": "catmullrom"},
                            "1.75": {"post": [0.65, -1.4, 0.65], "lerp_mode": "catmullrom"},
                            "2.16": {"post": [-0.65, -1.9, 0.3], "lerp_mode": "catmullrom"},
                            "2.5": {"post": [-0.65, -1.8, 0.35], "lerp_mode": "catmullrom"},
                            "2.77": {"post": [-0.35, -1.2, 0.3], "lerp_mode": "catmullrom"},
                            "3.12": {"post": [0, -0.35, 0.1], "lerp_mode": "catmullrom"},
                            "3.3": {"post": [0, 0, 0], "lerp_mode": "catmullrom"},
                        },
                    },
                },
            },
            "boar_form_base": {
                "animation_length": 0.05,
                "bones": {
                    "incarnon_shell": {"scale": [0.001, 0.001, 0.001]},
                },
            },
            "boar_form_incarnon": {
                "animation_length": 0.05,
                "bones": {
                    "incarnon_shell": {"scale": [1, 1, 1]},
                },
            },
            "boar_form_enter": {
                "animation_length": 0.45,
                "bones": {
                    "root": {
                        "rotation": {"0.0": [0, 0, 0], "0.18": [-6, 4, -8], "0.45": [0, 0, 0]},
                    },
                    "drum_mag": {
                        "rotation": {"0.0": [0, 0, 0], "0.45": [180, 0, 0]},
                    },
                    "incarnon_shell": {
                        "scale": {
                            "0.0": [0.001, 0.001, 0.001],
                            "0.22": [1.08, 1.08, 1.08],
                            "0.45": [1, 1, 1],
                        }
                    },
                },
            },
            "boar_form_exit": {
                "animation_length": 0.35,
                "bones": {
                    "root": {
                        "rotation": {"0.0": [0, 0, 0], "0.15": [4, -3, 5], "0.35": [0, 0, 0]},
                    },
                    "incarnon_shell": {
                        "scale": {
                            "0.0": [1, 1, 1],
                            "0.18": [0.6, 0.6, 0.6],
                            "0.35": [0.001, 0.001, 0.001],
                        }
                    },
                },
            },
        },
    }


def build_lua() -> str:
    return """local default = require("tacz_default_state_machine_v2")
local FORM_TRACK = default.static_track_top.value
local form = {}
local idle_state = setmetatable({}, {__index = default.main_track_states.idle})
local main_states = setmetatable({idle = idle_state}, {__index = default.main_track_states})
local M = setmetatable({main_track_states = main_states}, {__index = default})

local function read_incarnon(context)
    if context.isBoarIncarnon then
        local ok, val = pcall(function() return context:isBoarIncarnon() end)
        if ok then
            return val == true
        end
    end
    return false
end

function idle_state.transition(this, context, input)
    if input == INPUT_INSPECT and read_incarnon(context) then
        local track = context:getTrack(default.STATIC_TRACK_LINE, default.MAIN_TRACK)
        context:runAnimation("inspect_incarnon", track, false, PLAY_ONCE_STOP, 0.2)
        return this.main_track_states.inspect
    end
    return default.main_track_states.idle.transition(this, context, input)
end

local function play(context, animation, blend)
    local track = context:getTrack(default.STATIC_TRACK_LINE, FORM_TRACK)
    context:runAnimation(animation, track, false, PLAY_ONCE_HOLD, blend)
end

function form.entry(this, context)
    this.formIsActive = read_incarnon(context)
    play(context, this.formIsActive and "boar_form_incarnon" or "boar_form_base", 0)
end

function form.update(this, context)
    local isActive = read_incarnon(context)
    if isActive ~= this.formIsActive then
        this.formIsActive = isActive
        play(context, isActive and "boar_form_enter" or "boar_form_exit", 0.08)
    end
end

function M:initialize(context)
    default.initialize(self, context)
    context:ensureTracksAmount(default.STATIC_TRACK_LINE, FORM_TRACK + 1)
end

function M:states()
    local states = default.states(self)
    table.insert(states, form)
    return states
end

return M
"""


def main() -> None:
    # Clean up replaced attachment boar_accelerated_blast
    for stale in [
        "data/torid/index/attachments/boar_accelerated_blast.json",
        "data/torid/data/attachments/boar_accelerated_blast_data.json",
        "data/torid/recipes/attachments/boar_accelerated_blast.json",
        "assets/torid/display/attachments/boar_accelerated_blast_display.json",
        "assets/torid/textures/attachment/slot/boar_accelerated_blast.png",
        "data/torid/recipes/ammo/boar_shell.json",
    ]:
        remove_if_exists(stale)

    # 1. Animations & Lua state machine
    write_json("assets/torid/animations/boar_forms.animation.json", build_animations())
    write_text("assets/torid/scripts/boar_forms.lua", build_lua())

    # 2. Gun index, data, display (unified primary_ammo, 35% armor ignore, 6 attachment slots)
    write_json(
        "data/torid/index/guns/boar_incarnon.json",
        {
            "name": "torid.gun.boar_incarnon.name",
            "display": "torid:boar_incarnon_display",
            "data": "torid:boar_incarnon_data",
            "tooltip": "torid.gun.boar_incarnon.desc",
            "type": "shotgun",
            "sort": 1010,
        },
    )

    write_json(
        "data/torid/data/guns/boar_incarnon_data.json",
        {
            "ammo": "torid:primary_ammo",
            "ammo_amount": 20,
            "extended_mag_ammo_amount": [32, 32, 32],
            "bolt": "open_bolt",
            "rpm": 280,
            "bullet": {
                "life": 0.45,
                "bullet_amount": 8,
                "damage": 18.0,
                "tracer_count_interval": 0,
                "extra_damage": {
                    "armor_ignore": 0.35,
                    "head_shot_multiplier": 1.65,
                    "damage_adjust": [
                        {"distance": 12, "damage": 18.0},
                        {"distance": 24, "damage": 12.0},
                        {"distance": "infinite", "damage": 6.0},
                    ],
                },
                "speed": 180,
                "gravity": 0.02,
                "knockback": 0.15,
                "friction": 0.04,
                "ignite": False,
                "pierce": 1,
            },
            "reload": {
                "type": "magazine",
                "feed": {"empty": 1.58, "tactical": 1.42},
                "cooldown": {"empty": 2.35, "tactical": 2.1},
            },
            "draw_time": 0.45,
            "put_away_time": 0.35,
            "aim_time": 0.22,
            "sprint_time": 0.2,
            "weight": 4.2,
            "movement_speed": {"base": 0.0, "aim": -0.15, "reload": -0.1},
            "fire_mode": ["auto"],
            "recoil": {
                "pitch": [
                    {"time": 0, "value": [1.4, 1.8]},
                    {"time": 0.12, "value": [0.9, 1.2]},
                    {"time": 0.28, "value": [-0.2, -0.1]},
                    {"time": 0.45, "value": [0, 0]},
                ],
                "yaw": [
                    {"time": 0, "value": [-0.45, 0.45]},
                    {"time": 0.18, "value": [-0.15, 0.15]},
                    {"time": 0.35, "value": [0, 0]},
                ],
            },
            "inaccuracy": {
                "stand": 4.2,
                "move": 5.4,
                "sneak": 3.4,
                "lie": 2.8,
                "aim": 2.6,
            },
            "allow_attachment_types": ["stock", "muzzle", "grip", "laser", "scope", "extended_mag"],
        },
    )

    write_json(
        "assets/torid/display/guns/boar_incarnon_display.json",
        {
            "model": "torid:gun/boar_incarnon_geo",
            "texture": "torid:gun/uv/boar_incarnon",
            "slot": "torid:gun/slot/boar_incarnon",
            "hud": "torid:gun/hud/boar_incarnon",
            "animation": "torid:boar_forms",
            "state_machine": "torid:boar_forms",
            "use_default_animation": "rifle",
            "model_fov": 70,
            "zoom_model_fov": 64,
            "iron_zoom": 1.15,
            "shell": {
                "initial_velocity": [-4.5, 2.0, -0.5],
                "random_velocity": [1.0, 0.6, 0.4],
                "acceleration": [0.0, -10.0, 0.0],
                "angular_velocity": [360, -720, 90],
                "living_time": 1.0,
            },
            "transform": {
                "scale": {
                    "thirdperson": [0.46, 0.46, 0.46],
                    "ground": [0.42, 0.42, 0.42],
                    "fixed": [0.28, 0.28, 0.28],
                }
            },
            "muzzle_flash": {
                "texture": "tacz:flash/common_muzzle_flash",
                "scale": 0.9,
            },
            "sounds": {
                "shoot": "torid_prototype:boar_fire",
                "shoot_3p": "torid_prototype:boar_fire",
                "reload_empty": "torid_prototype:boar_reload",
                "reload_tactical": "torid_prototype:boar_reload",
                "dry_fire": "tacz:dry_fire",
                "fire_select": "tacz:fire_select",
                "head_hit": "tacz:head_hit",
                "flesh_hit": "tacz:flesh_hit",
                "kill": "tacz:kill",
            },
            "player_animator_3rd": "tacz:rifle_default.player_animation",
        },
    )

    # 3. Unified Primary Ammo (torid:primary_ammo) using Boar's ammo recipe
    write_json(
        "data/torid/index/ammo/primary_ammo.json",
        {
            "name": "torid.ammo.primary_ammo.name",
            "display": "torid:primary_ammo_display",
            "stack_size": 64,
        },
    )
    write_json(
        "assets/torid/display/ammo/primary_ammo_display.json",
        {
            "slot": "torid:ammo/slot/primary_ammo",
            "tracer_color": "#FFD873",
        },
    )
    make_primary_ammo_icon(PACK / "assets/torid/textures/ammo/slot/primary_ammo.png")

    write_json(
        "data/torid/recipes/ammo/primary_ammo.json",
        {
            "type": "tacz:gun_smith_table_crafting",
            "materials": [
                {"item": {"item": "minecraft:copper_ingot"}, "count": 2},
                {"item": {"item": "minecraft:gunpowder"}, "count": 2},
                {"item": {"item": "minecraft:blaze_powder"}, "count": 1},
            ],
            "result": {"type": "ammo", "id": "torid:primary_ammo", "count": 128},
        },
    )

    # 4. Ravage scope_view geometry aligned with Boar iron_view [0,14.6,32.0] - scope_pos [0,10.5,-2.0]
    write_json(
        "assets/torid/geo_models/attachment/boar_ravage_view.json",
        {
            "format_version": "1.12.0",
            "minecraft:geometry": [
                {
                    "description": {
                        "identifier": "geometry.torid_boar_ravage_view",
                        "texture_width": 32,
                        "texture_height": 32,
                        "visible_bounds_width": 1,
                        "visible_bounds_height": 1,
                        "visible_bounds_offset": [0, 0, 0],
                    },
                    "bones": [{"name": "scope_view", "pivot": [0.0, 3.7, 28.5]}],
                }
            ],
        },
    )

    # 5. Six Warframe Shotgun Mod attachments
    attachments = [
        (
            "boar_point_blank",
            "stock",
            1,
            {"weight": 0, "damage": {"percent": 0.9}},
            {"slot": "torid:attachment/slot/boar_point_blank"},
            ((212, 175, 76, 255), (255, 200, 92, 255), "dmg"),
            [{"item": {"item": "minecraft:iron_ingot"}, "count": 4}, {"item": {"item": "minecraft:gold_ingot"}, "count": 4}],
        ),
        (
            "boar_hells_chamber",
            "muzzle",
            2,
            {"weight": 0},  # +120% multishot handled by Java (pellets in normal, damage in beam)
            {"slot": "torid:attachment/slot/boar_hells_chamber"},
            ((212, 175, 76, 255), (255, 128, 72, 255), "multi"),
            [{"item": {"item": "minecraft:diamond"}, "count": 2}, {"item": {"item": "minecraft:blaze_powder"}, "count": 4}],
        ),
        (
            "boar_shotgun_barrage",
            "grip",
            3,
            {"weight": 0, "rpm": {"percent": 0.9}},
            {"slot": "torid:attachment/slot/boar_shotgun_barrage"},
            ((96, 198, 224, 255), (120, 236, 255, 255), "rpm"),
            [{"item": {"item": "minecraft:redstone"}, "count": 8}, {"item": {"item": "minecraft:copper_ingot"}, "count": 6}],
        ),
        (
            "boar_fatal_acceleration",
            "laser",
            4,
            {"weight": 0},  # +40% projectile speed & +40% beam range handled by Java
            {"slot": "torid:attachment/slot/boar_fatal_acceleration"},
            ((110, 210, 235, 255), (170, 245, 255, 255), "speed"),
            [{"item": {"item": "minecraft:quartz"}, "count": 6}, {"item": {"item": "minecraft:glowstone_dust"}, "count": 6}],
        ),
        (
            "boar_ravage",
            "scope",
            5,
            {"weight": 0, "head_shot": {"percent": 0.6}},
            {"slot": "torid:attachment/slot/boar_ravage", "model": "torid:attachment/boar_ravage_view", "zoom": [1.0]},
            ((212, 175, 76, 255), (255, 110, 110, 255), "crit"),
            [{"item": {"item": "minecraft:amethyst_shard"}, "count": 4}, {"item": {"item": "minecraft:ender_pearl"}, "count": 2}],
        ),
        (
            "boar_ammo_stock",
            "extended_mag",
            6,
            {"weight": 0, "extended_mag_level": 1},
            {"slot": "torid:attachment/slot/boar_ammo_stock"},
            ((160, 178, 198, 255), (218, 232, 248, 255), "mag"),
            [{"item": {"item": "minecraft:copper_ingot"}, "count": 8}, {"item": {"item": "minecraft:iron_ingot"}, "count": 4}],
        ),
    ]

    for att_id, slot_type, sort_idx, data_cfg, display_cfg, icon_spec, mats in attachments:
        write_json(
            f"data/torid/index/attachments/{att_id}.json",
            {
                "name": f"torid.attachment.{att_id}.name",
                "tooltip": f"torid.attachment.{att_id}.desc",
                "display": f"torid:{att_id}_display",
                "data": f"torid:{att_id}_data",
                "type": slot_type,
                "sort": sort_idx,
            },
        )
        write_json(f"data/torid/data/attachments/{att_id}_data.json", data_cfg)
        write_json(f"assets/torid/display/attachments/{att_id}_display.json", display_cfg)
        write_json(
            f"data/torid/recipes/attachments/{att_id}.json",
            {
                "type": "tacz:gun_smith_table_crafting",
                "materials": mats,
                "result": {"type": "attachment", "id": f"torid:{att_id}", "count": 1},
            },
        )
        make_mod_card_icon(PACK / f"assets/torid/textures/attachment/slot/{att_id}.png", *icon_spec)

    # 6. Allow-list & gun recipe
    write_json(
        "data/torid/tacz_tags/attachments/allow_attachments/boar_incarnon.json",
        [f"torid:{a[0]}" for a in attachments],
    )
    write_json(
        "data/torid/recipes/gun/boar_incarnon.json",
        {
            "type": "tacz:gun_smith_table_crafting",
            "materials": [
                {"item": {"item": "minecraft:netherite_ingot"}, "count": 2},
                {"item": {"item": "minecraft:gold_block"}, "count": 2},
                {"item": {"item": "minecraft:diamond"}, "count": 4},
                {"item": {"item": "minecraft:iron_ingot"}, "count": 24},
                {"item": {"item": "minecraft:blaze_rod"}, "count": 6},
                {"item": {"item": "minecraft:amethyst_shard"}, "count": 16},
                {"item": {"item": "minecraft:ender_eye"}, "count": 2},
            ],
            "result": {"type": "gun", "id": "torid:boar_incarnon"},
        },
    )

    print("BOAR_PACK_DATA_060_GENERATED")


if __name__ == "__main__":
    main()
