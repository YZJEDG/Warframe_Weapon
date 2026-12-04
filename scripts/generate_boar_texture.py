"""Render the Boar material palette and color atlas with Pillow and NumPy."""

from pathlib import Path
import sys

import numpy as np
from PIL import Image, ImageDraw, ImageFont

# Reuse the geometry generator's UV layout without creating a bytecode file.
sys.dont_write_bytecode = True
from generate_boar_assets import SWATCHES, TEX_SIZE

ROOT = Path(__file__).resolve().parents[1]
PALETTE_PATH = ROOT / "previews/boar_palette_sheet.png"
ATLAS_PATH = ROOT / "ToridPack/assets/torid/textures/gun/uv/boar_incarnon.png"
PADDING = 2
SAMPLES = 4

# Shadow, base and highlight anchors used directly by the material shaders.
PALETTES = {
    "obsidian": ("101216", "27292B", "535653"),
    "obsidian_rib": ("0B0D10", "282C30", "727775"),
    "gold": ("634719", "BA9547", "FFF0AF"),
    "gold_ornate": ("18191A", "AD8538", "FCE8A0"),
    "pearl": ("666461", "BAB8B0", "F5F2E5"),
    "slate": ("191D22", "44494E", "818987"),
    "barrel_bore": ("050608", "292E33", "858983"),
    "energy_cyan": ("102227", "20BBCE", "DEFFFF"),
    "void_shell": ("333735", "858780", "DCDCCD"),
    "void_energy": ("10272C", "17ABC0", "EDFFFF"),
    "gold_dark": ("362812", "7E622C", "D6B772"),
}


def ramp(name, light):
    colors = np.array([tuple(bytes.fromhex(color)) for color in PALETTES[name]])
    return np.stack(
        [np.interp(light, (0, 0.5, 1), channel) for channel in colors.T], axis=-1
    )


def mix(base, overlay, mask):
    weight = np.clip(mask, 0, 1)[..., None]
    return base * (1 - weight) + overlay * weight


def band(distance, width):
    return np.exp(-np.square(distance / width))


def render_material(name, width, height):
    nx, ny = width * SAMPLES, height * SAMPLES
    x, y = np.meshgrid((np.arange(nx) + 0.5) / nx, (np.arange(ny) + 0.5) / ny)
    rng = np.random.default_rng(2913)
    grain = rng.normal(0, 0.017, x.shape)
    brush = 0.021 * np.sin(410 * y + 2 * np.sin(11 * x)) + 0.014 * np.sin(719 * y + 9 * x)
    edge = np.minimum(np.minimum(x, 1 - x), np.minimum(y, 1 - y))
    ao = 0.19 * np.exp(-edge / 0.036)
    sheen = band(y + 0.31 * x - 0.48, 0.27)
    light = 0.40 + 0.22 * sheen + grain + brush - ao
    seam = y - (0.71 - 0.18 * x + 0.045 * np.sin(8 * x))

    if name == "obsidian":
        light -= 0.11 * band(seam, 0.013)
        light += 0.08 * band(seam - 0.019, 0.013)
    elif name == "obsidian_rib":
        rib = np.remainder(y * 5, 1)
        light += 0.34 * band(rib - 0.31, 0.12) - 0.26 * band(rib - 0.79, 0.14)
    elif name in ("gold", "gold_dark"):
        light += 0.26 * band(y + 0.22 * x - 0.40, 0.075)
        light += 0.24 * band(edge - 0.045, 0.025) - 0.12 * band(edge - 0.095, 0.018)
        if name == "gold_dark":
            light -= 0.13 * band(seam, 0.022)
    elif name == "gold_ornate":
        dy = (y - 0.49) / 0.35
        dx = (x - 0.50) / (0.31 * (1 - 0.35 * np.clip(dy, -1, 1)))
        ring = np.hypot(dx, dy) - 1
        metal = ramp("gold_ornate", 0.65 + 0.19 * np.sin(4 * x - 5 * y) + brush)
        base = ramp("obsidian", light - 0.24 * band(ring, 0.29))
        base = mix(base, metal, band(ring, 0.13))
        inner = ramp("gold_dark", 0.59 + 0.17 * sheen)
        return material_image(mix(base, inner, 0.8 * band(ring + 0.23, 0.060)), width, height)
    elif name == "pearl":
        light += 0.12 + 0.16 * band(y + 0.46 * x - 0.65, 0.19)
        light -= 0.28 * band(seam, 0.012)
        light += 0.15 * band(seam - 0.018, 0.012)
        etch = y - (0.27 + 0.05 * np.sin(13 * x) - 0.11 * x)
        gold = ramp("gold", 0.54 + 0.26 * sheen)
        etched = band(etch, 0.011) * np.clip(12 * (edge - 0.023), 0, 1)
        return material_image(mix(ramp(name, light), gold, etched), width, height)
    elif name == "slate":
        light -= 0.20 * band(edge - 0.087, 0.019)
        light += 0.22 * band(edge - 0.127, 0.020)
    elif name == "barrel_bore":
        radius = np.hypot(x - 0.50, y - 0.50) * 2
        bevel = np.clip((radius - 0.60) / 0.25, 0, 1) * np.clip((1.04 - radius) / 0.15, 0, 1)
        light = 0.035 + 0.10 * radius + bevel * (0.59 + 0.20 * (1 - x - y))
        light += 0.12 * band(radius - 0.72, 0.047) + grain
    elif name == "energy_cyan":
        radius = np.hypot((x - 0.5) * 1.34, (y - 0.50) * 0.80)
        light = 0.06 + 0.34 * band(radius, 0.26) + 0.65 * band(radius, 0.12)
    elif name == "void_shell":
        flow = 21 * y + 7 * x + 2.3 * np.sin(8 * x + 3 * y) + 0.68 * np.sin(17 * x - 7 * y)
        light += 0.12 + 0.13 * np.sin(flow) + 0.08 * np.sin(2.2 * flow + 1.1)
        light += 0.08 * np.power(0.5 + 0.5 * np.cos(3.2 * flow), 5)
    elif name == "void_energy":
        center = 0.51 + 0.12 * np.sin(8 * y) + 0.038 * np.sin(27 * y) + 0.025 * np.sin(63 * y)
        delta = x - center
        fork = delta - 0.59 * (y - 0.29) - 0.025 * np.sin(39 * y)
        branch = band(fork, 0.023) * band(y - 0.49, 0.19)
        halo = band(delta, 0.19) * (0.9 + 0.1 * np.sin(75 * y))
        light = 0.04 + 0.30 * halo + 0.28 * band(delta, 0.056) + 0.40 * band(delta, 0.020)
        light += 0.51 * branch + 0.10 * band(fork, 0.10) * band(y - 0.49, 0.23)
    return material_image(ramp(name, light), width, height)


def material_image(rgb, width, height):
    image = Image.fromarray(np.rint(rgb).astype(np.uint8))
    return image.resize((width, height), Image.Resampling.LANCZOS)


def make_palette_sheet(materials, atlas):
    sheet = Image.new("RGB", (1320, 1112), "#121418")
    draw = ImageDraw.Draw(sheet)
    title = ImageFont.truetype("arialbd.ttf", 40)
    label = ImageFont.truetype("arialbd.ttf", 21)
    small = ImageFont.truetype("arial.ttf", 16)
    draw.text((32, 27), "Boar Prime Incarnon", font=title, fill="#F5F2E5")
    draw.text((34, 81), "MATERIAL PALETTE  /  256 x 256 COLOR ATLAS", font=small, fill="#D6B772")
    for index, (name, material) in enumerate(materials.items()):
        x, y = 32 + (index % 3) * 424, 124 + (index // 3) * 244
        draw.rectangle((x, y, x + 407, y + 226), fill="#1D2025", outline="#383C41")
        draw.text((x + 16, y + 12), name, font=label, fill="#F5F2E5")
        u, v, w, h = SWATCHES[name]
        draw.text((x + 391, y + 16), f"{u}, {v}   /   {w} x {h}", anchor="ra", font=small, fill="#BCC0C2")
        # Enlarge the actual texels and preserve their aspect ratio.
        scale = 2 if material.height >= 60 else 4
        enlarged = material.resize((material.width * scale, material.height * scale), Image.Resampling.NEAREST)
        sheet.paste(enlarged, (x + (408 - enlarged.width) // 2, y + 44 + (120 - enlarged.height) // 2))
        for column, (tone, color) in enumerate(zip(("Shadow", "Base", "Highlight"), PALETTES[name])):
            left = x + 16 + column * 128
            draw.rectangle((left, y + 180, left + 22, y + 211), fill="#" + color, outline="#53565B")
            draw.text((left + 30, y + 177), tone, font=small, fill="#BCC0C2")
            draw.text((left + 30, y + 197), "#" + color, font=small, fill="#F5F2E5")

    x, y = 880, 856
    draw.rectangle((x, y, x + 407, y + 226), fill="#1D2025", outline="#383C41")
    draw.text((x + 16, y + 12), "UV atlas", font=label, fill="#F5F2E5")
    sheet.paste(atlas.resize((160, 160), Image.Resampling.NEAREST), (x + 16, y + 47))
    draw.text((x + 195, y + 78), "256 x 256 px\n2 px edge extension", font=small, fill="#BCC0C2", spacing=6)
    return sheet


def main():
    atlas = Image.new("RGBA", (TEX_SIZE, TEX_SIZE), (18, 20, 24, 255))
    materials = {}
    for name, (u, v, w, h) in SWATCHES.items():
        material = render_material(name, w - 2 * PADDING, h - 2 * PADDING)
        materials[name] = material
        # Extend edge texels into the UV gutter, including the four corners.
        padded = np.pad(np.asarray(material), ((PADDING, PADDING), (PADDING, PADDING), (0, 0)), mode="edge")
        atlas.paste(Image.fromarray(padded).convert("RGBA"), (u, v))

    for path, image in ((PALETTE_PATH, make_palette_sheet(materials, atlas)), (ATLAS_PATH, atlas)):
        path.parent.mkdir(parents=True, exist_ok=True)
        image.save(path)
        print(f"{path.relative_to(ROOT)}  {image.width} x {image.height}")


if __name__ == "__main__":
    main()
