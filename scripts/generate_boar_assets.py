"""Generate Boar Prime Incarnon Bedrock 1.12.0 geometry, 256x256 UV texture,
slot icon, and a 4-panel preview render for TaCZ in Warframe_Weapon."""

from __future__ import annotations

import json
import math
from pathlib import Path
from typing import Dict, List, Tuple

from PIL import Image, ImageDraw, ImageFilter

ROOT = Path(r"e:\仓库\代码项目\MOD\MC MOD\1.20.1 Forge\Warframe_Weapon")
GEO_OUT = ROOT / "ToridPack" / "assets" / "torid" / "geo_models" / "gun" / "boar_incarnon_geo.json"
TEX_OUT = ROOT / "ToridPack" / "assets" / "torid" / "textures" / "gun" / "uv" / "boar_incarnon.png"
SLOT_OUT = ROOT / "ToridPack" / "assets" / "torid" / "textures" / "gun" / "slot" / "boar_incarnon.png"
PREVIEW_OUT = ROOT / "previews" / "boar_incarnon_v1_preview.png"

TEX_SIZE = 256

# Named 32x32 / 64x32 material swatches on the 256x256 atlas: (u, v, w, h)
SWATCHES: Dict[str, Tuple[int, int, int, int]] = {
    "obsidian": (0, 0, 64, 64),          # Dark matte Prime gunmetal
    "obsidian_rib": (64, 0, 64, 64),     # Ribbed drum / barrel dark metal
    "gold": (128, 0, 64, 64),            # Orokin brushed gold trim
    "gold_ornate": (192, 0, 64, 64),     # Ornate gold drum medallion
    "pearl": (0, 64, 64, 64),            # Prime pearl-white / warm silver plate
    "slate": (64, 64, 64, 64),           # Mid-dark gunmetal rail & grip
    "barrel_bore": (128, 64, 32, 32),    # Deep muzzle bore
    "energy_cyan": (160, 64, 32, 32),    # Bright cyan energy node
    "void_shell": (0, 128, 128, 64),     # Incarnon Damascus void-silver armor
    "void_energy": (128, 128, 64, 64),   # Glowing cyan-white void rift
    "gold_dark": (192, 64, 64, 64),      # Shaded antique gold
}


def build_texture() -> Image.Image:
    img = Image.new("RGBA", (TEX_SIZE, TEX_SIZE), (18, 20, 24, 255))
    px = img.load()

    def fill_rect(name: str, fn):
        u0, v0, w, h = SWATCHES[name]
        for y in range(h):
            for x in range(w):
                px[u0 + x, v0 + y] = fn(x, y, w, h)

    # 1. Obsidian dark metal with subtle brushed grain and panel border
    def obsidian_fn(x, y, w, h):
        grain = int(6 * math.sin(x * 0.45) + 4 * math.cos(y * 0.8))
        edge = -8 if (x in (0, w - 1) or y in (0, h - 1)) else 0
        b = max(12, min(48, 28 + grain // 2 + edge))
        return (b, b + 2, b + 5, 255)

    # 2. Ribbed obsidian (for drum and barrels)
    def obsidian_rib_fn(x, y, w, h):
        rib = 10 if (y % 8 < 2) else (-4 if (y % 8 == 3) else 0)
        sheen = int(8 * math.sin((x / w) * math.pi))
        v = max(14, min(64, 30 + rib + sheen))
        return (v, v + 1, v + 4, 255)

    # 3. Brushed Orokin gold
    def gold_fn(x, y, w, h):
        sheen = int(26 * math.sin((x + y * 0.5) / w * math.pi))
        grain = int(7 * math.sin(y * 0.9))
        r = max(140, min(245, 202 + sheen + grain))
        g = max(112, min(215, 172 + int(sheen * 0.85) + grain))
        b = max(42, min(120, 74 + int(sheen * 0.45)))
        return (r, g, b, 255)

    # 4. Ornate gold drum medallion (obsidian core with bold Orokin gold rim)
    def gold_ornate_fn(x, y, w, h):
        nx = (x - w / 2) / (w / 2)
        ny = (y - h / 2) / (h / 2)
        dist = math.hypot(nx * 1.05, ny)
        if 0.48 <= dist <= 0.88:
            sheen = int(24 * math.cos((nx + ny) * 2.2))
            return (min(250, 214 + sheen), min(220, 182 + sheen), 76, 255)
        return (24, 26, 32, 255)

    # 5. Prime pearl-white / warm silver plate
    def pearl_fn(x, y, w, h):
        sheen = int(14 * math.sin((x / w) * math.pi))
        seam = -18 if (x in (0, w - 1) or y in (0, h - 1)) else 0
        v = max(165, min(242, 216 + sheen + seam))
        return (v, v - 2, v - 6, 255)

    # 6. Slate gunmetal
    def slate_fn(x, y, w, h):
        sheen = int(10 * math.sin((y / h) * math.pi))
        v = max(48, min(105, 70 + sheen))
        return (v, v + 3, v + 7, 255)

    # 7. Deep barrel bore
    def bore_fn(x, y, w, h):
        nx = (x - w / 2) / (w / 2)
        ny = (y - h / 2) / (h / 2)
        d = math.hypot(nx, ny)
        if d > 0.78:
            return (54, 56, 62, 255)
        v = int(max(6, 20 * d))
        return (v, v, v + 2, 255)

    # 8. Bright cyan energy node
    def cyan_fn(x, y, w, h):
        nx = (x - w / 2) / (w / 2)
        ny = (y - h / 2) / (h / 2)
        d = min(1.0, math.hypot(nx, ny))
        r = int(185 * (1 - d) + 28 * d)
        g = int(252 * (1 - d) + 205 * d)
        b = int(255 * (1 - d) + 238 * d)
        return (r, g, b, 255)

    # 9. Void-silver Damascus Incarnon shell (swirling metallic bands)
    def void_shell_fn(x, y, w, h):
        wave = math.sin(x * 0.19 + math.sin(y * 0.14) * 2.4) + 0.5 * math.cos((x + y) * 0.25)
        band = int(28 * wave)
        base = max(92, min(226, 166 + band))
        return (base, base + 4, min(240, base + 8), 255)

    # 10. Void rift cyan-white plasma glow
    def void_energy_fn(x, y, w, h):
        wisp = 0.5 + 0.5 * math.sin(x * 0.35 + math.cos(y * 0.28) * 2.0)
        r = int(85 + 145 * wisp)
        g = int(220 + 35 * wisp)
        b = 255
        return (r, g, b, 255)

    # 11. Dark antique gold
    def gold_dark_fn(x, y, w, h):
        sheen = int(16 * math.sin((x / w) * math.pi))
        return (148 + sheen, 122 + int(sheen * 0.8), 48, 255)

    fill_rect("obsidian", obsidian_fn)
    fill_rect("obsidian_rib", obsidian_rib_fn)
    fill_rect("gold", gold_fn)
    fill_rect("gold_ornate", gold_ornate_fn)
    fill_rect("pearl", pearl_fn)
    fill_rect("slate", slate_fn)
    fill_rect("barrel_bore", bore_fn)
    fill_rect("energy_cyan", cyan_fn)
    fill_rect("void_shell", void_shell_fn)
    fill_rect("void_energy", void_energy_fn)
    fill_rect("gold_dark", gold_dark_fn)

    return img


def face_uv(swatch: str) -> Dict[str, List[int]]:
    u, v, w, h = SWATCHES[swatch]
    return {"uv": [u + 2, v + 2], "uv_size": [w - 4, h - 4]}


def make_cube(
    origin: Tuple[float, float, float],
    size: Tuple[float, float, float],
    swatch: str,
    rotation: Tuple[float, float, float] | None = None,
    pivot: Tuple[float, float, float] | None = None,
    face_overrides: Dict[str, str] | None = None,
) -> dict:
    faces = ["north", "east", "south", "west", "up", "down"]
    uv_map = {}
    for f in faces:
        sw = (face_overrides or {}).get(f, swatch)
        uv_map[f] = face_uv(sw)
    cube = {
        "origin": [round(origin[0], 3), round(origin[1], 3), round(origin[2], 3)],
        "size": [round(size[0], 3), round(size[1], 3), round(size[2], 3)],
        "uv": uv_map,
    }
    if rotation is not None:
        cube["rotation"] = [round(r, 2) for r in rotation]
    if pivot is not None:
        cube["pivot"] = [round(p, 3) for p in pivot]
    return cube


def build_geometry() -> dict:
    # Coordinate convention (matches ToridPack):
    # -Z = forward (muzzle), +Z = rear (stock), +Y = up, X = left/right symmetric
    drum_cy = 6.2
    drum_cz = -2.8

    # 1. RECEIVER: central chassis, twin side Prime rails, forward gold shroud
    receiver_cubes: List[dict] = []
    # Core spine behind drum
    receiver_cubes.append(make_cube((-1.4, 5.2, 1.5), (2.8, 2.2, 6.2), "obsidian"))
    receiver_cubes.append(make_cube((-1.55, 7.25, 1.2), (3.1, 0.45, 6.4), "gold"))
    # Forward barrel mount block (bridges drum front to triple barrels)
    receiver_cubes.append(make_cube((-2.1, 4.4, -12.6), (4.2, 4.0, 3.2), "obsidian"))
    # Distinctive tall gold & pearl forward shroud/collar in front of drum
    receiver_cubes.append(make_cube((-2.5, 4.0, -11.4), (5.0, 5.4, 1.6), "gold"))
    receiver_cubes.append(make_cube((-2.65, 5.0, -11.1), (5.3, 3.6, 0.9), "pearl"))
    receiver_cubes.append(make_cube((-1.9, 9.2, -11.1), (3.8, 1.5, 1.1), "gold"))
    receiver_cubes.append(make_cube((-1.5, 9.5, -10.85), (3.0, 1.0, 0.65), "pearl"))
    # Lower forward gold chin guard wrapping bottom-front of drum
    receiver_cubes.append(make_cube((-2.25, 0.2, -8.5), (4.5, 1.3, 5.2), "gold", rotation=(26, 0, 0), pivot=(0, 0.85, -6.0)))
    receiver_cubes.append(make_cube((-2.05, 1.9, -11.0), (4.1, 2.6, 1.4), "gold", rotation=(-24, 0, 0), pivot=(0, 3.2, -10.3)))

    # Symmetric side Prime rails crossing over the drum (left & right)
    for side in (-1, 1):
        sx = side * 2.15
        ox = sx - (0.45 if side < 0 else 0.0)
        # Upper diagonal gold rail
        receiver_cubes.append(
            make_cube((ox, 7.4, -10.2), (0.45, 0.55, 12.6), "gold", rotation=(-8, 0, 0), pivot=(sx, 7.6, -3.5))
        )
        # Mid bold pearl-white & gold chevron arm sweeping across drum center
        receiver_cubes.append(
            make_cube((ox - side * 0.08, 5.4, -10.6), (0.55, 1.25, 8.6), "pearl", rotation=(-6, 0, 0), pivot=(sx, 6.0, -6.5))
        )
        receiver_cubes.append(
            make_cube((ox - side * 0.12, 6.55, -10.5), (0.42, 0.35, 8.4), "gold", rotation=(-6, 0, 0), pivot=(sx, 6.0, -6.5))
        )
        # Rear lower diagonal strut from drum bottom-rear up to trigger guard
        receiver_cubes.append(
            make_cube((ox, 3.1, -3.4), (0.48, 0.9, 9.6), "slate", rotation=(26, 0, 0), pivot=(sx, 3.6, 1.2))
        )
        receiver_cubes.append(
            make_cube((ox - side * 0.06, 2.9, -3.2), (0.38, 0.3, 9.2), "gold", rotation=(26, 0, 0), pivot=(sx, 3.6, 1.2))
        )
        # Cyan indicator pips along side rail
        receiver_cubes.append(make_cube((ox - side * 0.14, 5.75, -7.8), (0.22, 0.32, 0.9), "energy_cyan"))
        receiver_cubes.append(make_cube((ox - side * 0.14, 4.95, -2.6), (0.22, 0.28, 0.8), "energy_cyan"))

    # 2. GRIP & HOLLOW PRIME STOCK (matches official icon + side green-screen shots)
    grip_cubes: List[dict] = []
    # Curved white-gold handguard crest right behind drum
    grip_cubes.append(make_cube((-1.6, 4.5, 4.4), (3.2, 3.2, 2.2), "pearl", rotation=(-18, 0, 0), pivot=(0, 6.1, 5.5)))
    grip_cubes.append(make_cube((-1.75, 4.3, 4.2), (3.5, 0.45, 2.5), "gold", rotation=(-18, 0, 0), pivot=(0, 6.1, 5.5)))
    # Main pistol grip
    grip_cubes.append(make_cube((-1.05, 0.8, 6.0), (2.1, 4.4, 2.0), "obsidian", rotation=(22, 0, 0), pivot=(0, 4.6, 7.0)))
    grip_cubes.append(make_cube((-0.5, 2.2, 4.8), (1.0, 1.5, 1.4), "gold"))  # trigger guard
    # Upper stock spine (strictly horizontal & parallel to barrel axis)
    grip_cubes.append(make_cube((-1.15, 5.75, 6.6), (2.3, 1.7, 10.4), "pearl"))
    grip_cubes.append(make_cube((-0.95, 7.35, 8.0), (1.9, 0.55, 7.2), "obsidian"))
    grip_cubes.append(make_cube((-1.3, 5.5, 6.8), (2.6, 0.4, 10.2), "gold"))
    # Buttpad (aligned with horizontal stock axis)
    grip_cubes.append(make_cube((-1.25, 2.35, 16.6), (2.5, 5.1, 1.35), "obsidian"))
    grip_cubes.append(make_cube((-1.38, 2.2, 16.2), (2.76, 5.35, 0.55), "gold"))
    # Iconic hollow golden lower stock loop connecting grip bottom seamlessly to buttpad
    grip_cubes.append(make_cube((-0.85, 0.9, 6.8), (1.7, 0.9, 5.8), "gold", rotation=(-2, 0, 0), pivot=(0, 1.35, 6.8)))
    grip_cubes.append(make_cube((-0.85, 1.15, 11.8), (1.7, 0.95, 5.2), "gold", rotation=(18, 0, 0), pivot=(0, 1.6, 11.8)))

    # 3. DRUM MAGAZINE (pivots around [0, drum_cy, drum_cz] on X axis during firing!)
    drum_cubes: List[dict] = []
    # 12-segment cylindrical disc core
    radius = 6.3
    chord = 2.0 * radius * math.tan(math.pi / 12.0) + 0.15
    for i in range(12):
        angle = i * 30.0
        drum_cubes.append(
            make_cube(
                (-1.65, drum_cy - radius, drum_cz - chord / 2.0),
                (3.3, radius * 2.0, chord),
                "obsidian_rib",
                rotation=(angle, 0, 0),
                pivot=(0, drum_cy, drum_cz),
            )
        )
    # 6 outer cylindrical shell pods + 6 ornate gold medallions + cyan energy pips
    for i in range(6):
        ang_deg = i * 60.0
        ang_rad = math.radians(ang_deg)
        # Outer cylindrical pod protruding along drum rim
        pod_r = 5.4
        py = drum_cy + pod_r * math.cos(ang_rad)
        pz = drum_cz + pod_r * math.sin(ang_rad)
        drum_cubes.append(
            make_cube(
                (-1.95, py - 1.15, pz - 1.15),
                (3.9, 2.3, 2.3),
                "obsidian",
                rotation=(ang_deg, 0, 0),
                pivot=(0, py, pz),
            )
        )
        drum_cubes.append(
            make_cube(
                (-2.02, py - 0.85, pz - 0.85),
                (4.04, 1.7, 1.7),
                "gold",
                rotation=(ang_deg, 0, 0),
                pivot=(0, py, pz),
            )
        )
        # Gold medallion between pods (offset 30 deg)
        m_deg = ang_deg + 30.0
        m_rad = math.radians(m_deg)
        med_r = 4.1
        my = drum_cy + med_r * math.cos(m_rad)
        mz = drum_cz + med_r * math.sin(m_rad)
        drum_cubes.append(
            make_cube(
                (-1.82, my - 1.25, mz - 1.25),
                (3.64, 2.5, 2.5),
                "gold_ornate",
                rotation=(m_deg, 0, 0),
                pivot=(0, my, mz),
            )
        )
        # Glowing cyan energy cell
        c_r = 2.4
        cy = drum_cy + c_r * math.cos(ang_rad)
        cz = drum_cz + c_r * math.sin(ang_rad)
        drum_cubes.append(
            make_cube(
                (-1.88, cy - 0.35, cz - 0.35),
                (3.76, 0.7, 0.7),
                "energy_cyan",
                rotation=(ang_deg, 0, 0),
                pivot=(0, cy, cz),
            )
        )
    # Central axle hub
    drum_cubes.append(make_cube((-2.05, drum_cy - 1.3, drum_cz - 1.3), (4.1, 2.6, 2.6), "gold_dark"))

    # 4. TRIPLE BARREL GROUP (品字形: 1 top center, 2 bottom left/right)
    barrel_cubes: List[dict] = []
    barrel_positions = [
        (0.0, 7.65),    # top center barrel
        (-1.25, 5.45),  # bottom left barrel
        (1.25, 5.45),   # bottom right barrel
    ]
    b_start_z = -25.6
    b_len = 13.6
    for bx, by in barrel_positions:
        # Octagonal barrel approximated by 2 rotated overlapping prisms
        barrel_cubes.append(
            make_cube(
                (bx - 0.92, by - 0.92, b_start_z),
                (1.84, 1.84, b_len),
                "obsidian_rib",
                face_overrides={"north": "barrel_bore"},
            )
        )
        barrel_cubes.append(
            make_cube(
                (bx - 0.92, by - 0.92, b_start_z + 0.1),
                (1.84, 1.84, b_len - 0.2),
                "obsidian",
                rotation=(0, 0, 45),
                pivot=(bx, by, b_start_z + b_len / 2.0),
                face_overrides={"north": "barrel_bore"},
            )
        )
        # Muzzle gold ring & cap
        barrel_cubes.append(
            make_cube(
                (bx - 1.05, by - 1.05, b_start_z - 0.55),
                (2.1, 2.1, 1.25),
                "obsidian",
                face_overrides={"north": "barrel_bore"},
            )
        )
        barrel_cubes.append(
            make_cube(
                (bx - 1.12, by - 1.12, b_start_z + 0.7),
                (2.24, 2.24, 0.55),
                "gold",
            )
        )
        # Gold longitudinal rib along outer side of each barrel
        barrel_cubes.append(
            make_cube(
                (bx - 0.28, by + (0.85 if by > 6.5 else -1.12), b_start_z + 0.8),
                (0.56, 0.32, b_len - 1.4),
                "gold",
            )
        )
    # Top front gold sight loop on top barrel
    barrel_cubes.append(make_cube((-0.75, 8.75, b_start_z + 0.1), (1.5, 0.95, 0.55), "gold"))
    # Central barrel clamp spacer between the 3 barrels
    barrel_cubes.append(make_cube((-1.15, 5.4, -19.5), (2.3, 2.2, 1.4), "gold_dark"))

    # 5. INCARNON VOID SHELL (hidden in normal form via scale [0.001], revealed in Incarnon form)
    # Smoothly segmented organic void-silver curve matching the green-screen Incarnon references
    shell_cubes: List[dict] = []

    def add_curve_tube(points: List[Tuple[float, float, float, float, float]], swatch: str):
        """points: list of (x, y, z, width_x, thickness_yz)"""
        for i in range(len(points) - 1):
            x0, y0, z0, w0, t0 = points[i]
            x1, y1, z1, w1, t1 = points[i + 1]
            mx, my, mz = (x0 + x1) / 2.0, (y0 + y1) / 2.0, (z0 + z1) / 2.0
            dx, dy, dz = x1 - x0, y1 - y0, z1 - z0
            seg_len = math.sqrt(dx * dx + dy * dy + dz * dz) + 0.65
            # In Bedrock geometry, a segment along +Z rotated by +rx tilts +Z downward (-Y)
            # So to align local +Z with (dx, dy, dz): rx = -atan2(dy, dz) when dz>0, handled via atan2(-dy, hypot(dx, dz)) with sign of dz
            horiz = math.hypot(dx, dz)
            if dz >= 0:
                pitch = math.degrees(math.atan2(dy, horiz))
                yaw = math.degrees(math.atan2(dx, dz))
            else:
                pitch = -math.degrees(math.atan2(dy, horiz))
                yaw = math.degrees(math.atan2(-dx, -dz))
            wx = (w0 + w1) / 2.0
            ty = (t0 + t1) / 2.0
            shell_cubes.append(
                make_cube(
                    (mx - wx / 2.0, my - ty / 2.0, mz - seg_len / 2.0),
                    (wx, ty, seg_len),
                    swatch,
                    rotation=(pitch, yaw, 0),
                    pivot=(mx, my, mz),
                )
            )

    # Upper sweeping main Incarnon crest from curled stock tip -> high arch -> drum crown
    upper_arch = [
        (0.0, 10.6, 17.6, 0.8, 0.7),
        (0.0, 8.6, 16.4, 1.2, 1.1),
        (0.0, 8.2, 14.2, 1.7, 1.3),
        (0.0, 9.4, 11.4, 2.2, 1.6),
        (0.0, 10.8, 8.0, 2.8, 1.9),
        (0.0, 11.3, 4.4, 3.4, 2.1),
        (0.0, 10.6, 1.2, 4.0, 2.2),
        (0.0, 9.2, -1.2, 3.2, 1.7),
    ]
    add_curve_tube(upper_arch, "void_shell")

    # Inner curled rear hook beneath the arch (classic Boar Incarnon rear spiral)
    rear_hook = [
        (0.0, 8.4, 14.0, 1.4, 1.0),
        (0.0, 6.2, 12.6, 1.7, 1.1),
        (0.0, 4.8, 10.2, 1.4, 0.9),
        (0.0, 4.6, 7.8, 1.0, 0.7),
    ]
    add_curve_tube(rear_hook, "void_shell")

    # Twin symmetric C-crescent void blades embracing the rear/bottom of the drum + inner cyan plasma rift
    for side in (-1, 1):
        flank_curve = [
            (side * 2.15, 10.2, 1.5, 0.95, 1.8),
            (side * 2.55, 7.8, 2.6, 1.05, 2.0),
            (side * 2.65, 4.8, 2.4, 1.05, 1.9),
            (side * 2.50, 2.0, 0.8, 0.95, 1.6),
            (side * 2.20, 0.1, -2.0, 0.85, 1.3),
            (side * 1.85, -0.5, -5.2, 0.65, 0.9),
        ]
        add_curve_tube(flank_curve, "void_shell")

        rift_curve = [
            (side * 1.95, 9.4, 2.4, 0.42, 1.1),
            (side * 2.15, 6.8, 3.2, 0.45, 1.2),
            (side * 2.15, 3.8, 2.9, 0.45, 1.2),
            (side * 1.95, 1.4, 1.2, 0.42, 1.0),
        ]
        add_curve_tube(rift_curve, "void_energy")

    # Bottom glowing void energy wisp under drum
    shell_cubes.append(make_cube((-1.5, -1.25, -5.4), (3.0, 1.1, 4.8), "void_energy", rotation=(6, 0, 0), pivot=(0, -0.7, -3.0)))

    refit_pose = {"parent": "positioning", "pivot": [42, 6.5, -3.5], "rotation": [0, 90, 0]}
    bones = [
        {"name": "root", "pivot": [0, 5, 11]},
        {"name": "receiver", "parent": "root", "pivot": [0, 6, 0], "cubes": receiver_cubes},
        {"name": "lefthand_pos", "parent": "receiver", "pivot": [11.8, -7.2, -3.5], "rotation": [40, 23, -13]},
        {"name": "scope_pos", "parent": "receiver", "pivot": [0, 10.5, -2.0]},
        {"name": "grip", "parent": "root", "pivot": [0, 4.5, 7.0], "cubes": grip_cubes},
        {"name": "righthand_pos", "parent": "grip", "pivot": [-9.2, -6.2, 13.8], "rotation": [65, -28, -16]},
        {"name": "drum_mag", "parent": "root", "pivot": [0, drum_cy, drum_cz], "cubes": drum_cubes},
        {"name": "barrel_group", "parent": "root", "pivot": [0, 6.4, -14.0], "cubes": barrel_cubes},
        {"name": "muzzle_flash", "parent": "barrel_group", "pivot": [0, 6.4, -27.2]},
        {"name": "shell", "parent": "receiver", "pivot": [-2.4, 5.2, -1.5]},
        {"name": "incarnon_shell", "parent": "root", "pivot": [0, 6.5, 4.0], "cubes": shell_cubes},
        {"name": "positioning", "pivot": [0, 0, 0]},
        {"name": "iron_view", "parent": "positioning", "pivot": [0, 14.2, 26.5]},
        {"name": "idle_view", "parent": "positioning", "pivot": [7.2, 14.0, 27.5]},
        {"name": "ground", "parent": "positioning", "pivot": [0, -2.0, -4.0]},
        {"name": "thirdperson_hand", "parent": "positioning", "pivot": [0, 3.5, 9.5]},
        {"name": "fixed", "parent": "positioning", "pivot": [1.2, 5.2, -4.0]},
        {"name": "refit_view", **refit_pose},
        {"name": "refit_stock_view", **refit_pose},
        {"name": "refit_muzzle_view", **refit_pose},
        {"name": "refit_grip_view", **refit_pose},
        {"name": "refit_laser_view", **refit_pose},
        {"name": "refit_scope_view", **refit_pose},
        {"name": "refit_extended_mag_view", **refit_pose},
    ]

    return {
        "format_version": "1.12.0",
        "minecraft:geometry": [
            {
                "description": {
                    "identifier": "geometry.boar_incarnon",
                    "texture_width": TEX_SIZE,
                    "texture_height": TEX_SIZE,
                    "visible_bounds_width": 5,
                    "visible_bounds_height": 2.5,
                    "visible_bounds_offset": [0, 0.75, 0],
                },
                "bones": bones,
            }
        ],
    }


def _rot_point(p: Tuple[float, float, float], rot_deg: Tuple[float, float, float], pivot: Tuple[float, float, float]) -> Tuple[float, float, float]:
    x, y, z = p[0] - pivot[0], p[1] - pivot[1], p[2] - pivot[2]
    rx, ry, rz = (math.radians(a) for a in rot_deg)
    # Bedrock rotation order: X, Y, Z
    if rx:
        cy, sy = math.cos(rx), math.sin(rx)
        y, z = y * cy - z * sy, y * sy + z * cy
    if ry:
        cx, sx = math.cos(ry), math.sin(ry)
        x, z = x * cx + z * sx, -x * sx + z * cx
    if rz:
        cz, sz = math.cos(rz), math.sin(rz)
        x, y = x * cz - y * sz, x * sz + y * cz
    return (x + pivot[0], y + pivot[1], z + pivot[2])


def _sample_swatch_color(tex: Image.Image, uv_entry: dict) -> Tuple[int, int, int]:
    u, v = uv_entry["uv"]
    w, h = uv_entry["uv_size"]
    cx = min(tex.width - 1, int(u + w / 2))
    cy = min(tex.height - 1, int(v + h / 2))
    r, g, b, _ = tex.getpixel((cx, cy))
    return (r, g, b)


def render_view(geo: dict, tex: Image.Image, yaw_deg: float, pitch_deg: float, include_incarnon: bool, size: Tuple[int, int], bg=(38, 128, 72, 255)) -> Image.Image:
    w, h = size
    img = Image.new("RGBA", (w, h), bg)
    draw = ImageDraw.Draw(img)

    yaw = math.radians(yaw_deg)
    pitch = math.radians(pitch_deg)
    light_dir = (0.45, 0.75, -0.48)
    l_len = math.sqrt(sum(c * c for c in light_dir))
    light_dir = tuple(c / l_len for c in light_dir)

    def project(pt):
        # Center model around (0, 5.5, -2.5)
        x, y, z = pt[0], pt[1] - 5.5, pt[2] + 2.5
        # Yaw around Y
        x1 = x * math.cos(yaw) - z * math.sin(yaw)
        z1 = x * math.sin(yaw) + z * math.cos(yaw)
        # Pitch around X
        y2 = y * math.cos(pitch) - z1 * math.sin(pitch)
        z2 = y * math.sin(pitch) + z1 * math.cos(pitch)
        scale = min(w, h) / 48.0
        sx = w * 0.50 + x1 * scale
        sy = h * 0.52 - y2 * scale
        return (sx, sy, z2)

    quads = []
    face_defs = [
        ("north", (0, 1, 2, 3), (0, 0, -1)),
        ("south", (5, 4, 7, 6), (0, 0, 1)),
        ("west", (4, 0, 3, 7), (-1, 0, 0)),
        ("east", (1, 5, 6, 2), (1, 0, 0)),
        ("up", (4, 5, 1, 0), (0, 1, 0)),
        ("down", (3, 2, 6, 7), (0, -1, 0)),
    ]

    for bone in geo["minecraft:geometry"][0]["bones"]:
        if bone["name"] == "incarnon_shell" and not include_incarnon:
            continue
        for cube in bone.get("cubes", []):
            ox, oy, oz = cube["origin"]
            sx, sy, sz = cube["size"]
            corners = [
                (ox, oy + sy, oz),           # 0: north-west-up
                (ox + sx, oy + sy, oz),      # 1: north-east-up
                (ox + sx, oy, oz),           # 2: north-east-down
                (ox, oy, oz),                # 3: north-west-down
                (ox, oy + sy, oz + sz),      # 4: south-west-up
                (ox + sx, oy + sy, oz + sz), # 5: south-east-up
                (ox + sx, oy, oz + sz),      # 6: south-east-down
                (ox, oy, oz + sz),           # 7: south-west-down
            ]
            rot = cube.get("rotation")
            piv = cube.get("pivot")
            if rot and piv:
                corners = [_rot_point(c, rot, piv) for c in corners]
            proj = [project(c) for c in corners]
            for fname, idxs, _ in face_defs:
                pts3 = [corners[i] for i in idxs]
                # Face normal in world space
                ux, uy, uz = (pts3[1][k] - pts3[0][k] for k in range(3))
                vx, vy, vz = (pts3[2][k] - pts3[0][k] for k in range(3))
                nx, ny, nz = (uy * vz - uz * vy, uz * vx - ux * vz, ux * vy - uy * vx)
                nlen = math.sqrt(nx * nx + ny * ny + nz * nz) or 1.0
                nx, ny, nz = nx / nlen, ny / nlen, nz / nlen
                ndotl = max(0.0, nx * light_dir[0] + ny * light_dir[1] + nz * light_dir[2])
                shade = 0.48 + 0.52 * ndotl
                base_col = _sample_swatch_color(tex, cube["uv"][fname])
                # Emissive boost for cyan energy
                if base_col[2] > 210 and base_col[1] > 180 and base_col[0] < 190:
                    col = base_col
                else:
                    col = tuple(min(255, int(c * shade)) for c in base_col)
                pts2 = [(proj[i][0], proj[i][1]) for i in idxs]
                depth = sum(proj[i][2] for i in idxs) / 4.0
                quads.append((depth, pts2, col))

    quads.sort(key=lambda item: item[0])
    for _, pts2, col in quads:
        draw.polygon(pts2, fill=col + (255,), outline=None)

    return img


def build_slot_icon(geo: dict, tex: Image.Image) -> Image.Image:
    # Render crisp side silhouette at 256x256 transparent, then downscale to 64x64 with subtle outline
    hi = render_view(geo, tex, yaw_deg=90, pitch_deg=0, include_incarnon=False, size=(256, 256), bg=(0, 0, 0, 0))
    # Rotate slightly like Warframe / TaCZ weapon slot icon
    hi = hi.rotate(24, resample=Image.Resampling.BICUBIC, expand=False)
    icon = hi.resize((64, 64), Image.Resampling.LANCZOS)
    return icon


def main() -> None:
    TEX_OUT.parent.mkdir(parents=True, exist_ok=True)
    GEO_OUT.parent.mkdir(parents=True, exist_ok=True)
    SLOT_OUT.parent.mkdir(parents=True, exist_ok=True)
    PREVIEW_OUT.parent.mkdir(parents=True, exist_ok=True)

    if TEX_OUT.is_file():
        tex = Image.open(TEX_OUT).convert("RGBA")
    else:
        tex = build_texture()
        tex.save(TEX_OUT)

    geo = build_geometry()
    GEO_OUT.write_text(json.dumps(geo, indent=2, ensure_ascii=False) + "\n", encoding="utf-8")

    slot = build_slot_icon(geo, tex)
    slot.save(SLOT_OUT)

    # 4-panel preview matching user's 4 green-screen reference angles
    p1 = render_view(geo, tex, yaw_deg=90, pitch_deg=4, include_incarnon=False, size=(480, 320))
    p2 = render_view(geo, tex, yaw_deg=42, pitch_deg=12, include_incarnon=False, size=(480, 320))
    p3 = render_view(geo, tex, yaw_deg=90, pitch_deg=4, include_incarnon=True, size=(480, 320))
    p4 = render_view(geo, tex, yaw_deg=42, pitch_deg=12, include_incarnon=True, size=(480, 320))

    sheet = Image.new("RGBA", (960, 640), (24, 26, 30, 255))
    sheet.paste(p1, (0, 0))
    sheet.paste(p2, (480, 0))
    sheet.paste(p3, (0, 320))
    sheet.paste(p4, (480, 320))

    draw = ImageDraw.Draw(sheet)
    labels = [
        (12, 10, "Boar Prime - Normal Side"),
        (492, 10, "Boar Prime - Normal Front 45"),
        (12, 330, "Boar Prime - Incarnon Side"),
        (492, 330, "Boar Prime - Incarnon Front 45"),
    ]
    for lx, ly, text in labels:
        draw.rectangle((lx - 4, ly - 2, lx + len(text) * 7 + 8, ly + 16), fill=(15, 18, 22, 200))
        draw.text((lx, ly), text, fill=(240, 240, 240, 255))

    sheet.save(PREVIEW_OUT)

    total_cubes = sum(len(b.get("cubes", [])) for b in geo["minecraft:geometry"][0]["bones"])
    print(f"GENERATED: geo={GEO_OUT.name} ({total_cubes} cubes), tex={TEX_OUT.name}, slot={SLOT_OUT.name}, preview={PREVIEW_OUT.name}")


if __name__ == "__main__":
    main()
