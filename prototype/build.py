"""Build the Torid prototype against a local Minecraft 1.20.1 Forge installation."""

import argparse
import copy
import json
import os
from pathlib import Path
import subprocess
import tempfile
import zipfile

MOD_VERSION = "0.7.1"
PACK_VERSION = "0.7.1"

def build_mod(args, source, output):
    libraries = [
        "net/minecraft/client/1.20.1-20230612.114412/client-1.20.1-20230612.114412-srg.jar",
        "net/minecraftforge/forge/1.20.1-47.4.28/forge-1.20.1-47.4.28-universal.jar",
        "net/minecraftforge/javafmllanguage/1.20.1-47.4.28/javafmllanguage-1.20.1-47.4.28.jar",
        "net/minecraftforge/fmlcore/1.20.1-47.4.28/fmlcore-1.20.1-47.4.28.jar",
        "net/minecraftforge/mergetool/1.1.5/mergetool-1.1.5-api.jar",
        "net/minecraftforge/eventbus/6.2.33/eventbus-6.2.33.jar",
        "com/mojang/brigadier/1.1.8/brigadier-1.1.8.jar",
        "com/mojang/datafixerupper/6.0.8/datafixerupper-6.0.8.jar",
        "org/apache/commons/commons-lang3/3.12.0/commons-lang3-3.12.0.jar",
        "org/joml/joml/1.10.5/joml-1.10.5.jar",
        "org/spongepowered/mixin/0.8.5/mixin-0.8.5.jar",
        "io/netty/netty-buffer/4.1.82.Final/netty-buffer-4.1.82.Final.jar",
        "io/netty/netty-common/4.1.82.Final/netty-common-4.1.82.Final.jar",
    ]
    classpath = [args.libraries / name for name in libraries] + [args.tacz]
    for path in classpath:
        if not path.is_file():
            raise FileNotFoundError(path)
    with tempfile.TemporaryDirectory(prefix="torid-classes-") as directory:
        classes = Path(directory)
        subprocess.run(
            [args.jdk / "bin/javac.exe", "--release", "17", "-proc:none", "-encoding", "UTF-8",
             "-cp", os.pathsep.join(map(str, classpath)), "-d", classes, *sorted((source / "src").rglob("*.java"))],
            check=True,
        )
        with zipfile.ZipFile(output / f"Warframe_Gunpack-{MOD_VERSION}.jar", "w", zipfile.ZIP_DEFLATED) as archive:
            archive.write(source / "mods.toml", "META-INF/mods.toml")
            archive.write(source / "pack.mcmeta", "pack.mcmeta")
            archive.write(source / "torid_prototype.mixins.json", "torid_prototype.mixins.json")
            archive.writestr("META-INF/MANIFEST.MF",
                             "Manifest-Version: 1.0\r\nMixinConfigs: torid_prototype.mixins.json\r\n\r\n")
            for path in sorted((source / "data").rglob("*.json")):
                archive.write(path, path.relative_to(source).as_posix())
            for path in sorted((source / "assets").rglob("*")):
                if path.is_file():
                    archive.write(path, path.relative_to(source).as_posix())
            for path in sorted(classes.rglob("*.class")):
                archive.write(path, path.relative_to(classes).as_posix())


def build_gunpack(pack, extra, output):
    data_path = "data/torid/data/guns/torid_incarnon_data.json"
    data = json.loads((pack / data_path).read_bytes())
    data.update(ammo_amount=5, rpm=150, fire_mode=["semi", "auto"],
                fire_mode_adjust={"auto": {"rpm": 330}}, allow_ammo_unload=False,
                force_aim_exit_on_reload=True, draw_time=0.45, put_away_time=0.43)
    data.update(ammo="torid:primary_ammo", script="torid:torid_multishot",
                extended_mag_ammo_amount=[data["ammo_amount"] * 3 // 2, data["ammo_amount"], data["ammo_amount"]],
                allow_attachment_types=["stock", "muzzle", "grip", "laser", "scope", "extended_mag"])
    data["bullet"].update(damage=15, speed=48, gravity=0.1427, friction=0.015, life=3, pierce=1,
                          extra_damage={"armor_ignore": 0.5, "head_shot_multiplier": 2.0})
    data["reload"].update(feed={"empty": 1.15, "tactical": 1.15},
                          cooldown={"empty": 1.85, "tactical": 1.85})
    data["recoil"] = {
        "pitch": [
            {"time": 0, "value": [0, 0]},
            {"time": 0.055, "value": [2.0, 2.5]},
            {"time": 0.14, "value": [0.8, 1.0]},
            {"time": 0.29, "value": [0.2, 0.35]},
        ],
        "yaw": [
            {"time": 0, "value": [0, 0]},
            {"time": 0.055, "value": [-0.3, 0.3]},
            {"time": 0.23, "value": [0, 0]},
        ],
    }
    meta_path = "gunpack.meta.json"
    meta = json.loads((pack / meta_path).read_bytes())
    meta["name"] = "Warframe_Gunpack"
    overrides = {data_path: data, meta_path: meta}
    display_path = "assets/torid/display/guns/torid_incarnon_display.json"
    display = json.loads((pack / display_path).read_bytes())
    extra_resources = {"assets/torid/display/guns/torid_base_external.json": display}
    overrides[display_path] = {
        **display, "animation": "torid:torid_forms", "state_machine": "torid:torid_forms",
        "use_default_animation": "rifle",
        "model": "torid:gun/torid_incarnon_shell_geo", "texture": "torid:gun/uv/torid_incarnon_shell",
        "sounds": {
            **display.get("sounds", {}),
            "draw": "tacz:m4a1/m4a1_draw",
            "put_away": "tacz:m4a1/m4a1_put_away",
        },
    }
    geometry_path = "assets/torid/geo_models/gun/torid_incarnon_geo.json"
    geometry = json.loads((pack / geometry_path).read_bytes())
    bones = geometry["minecraft:geometry"][0]["bones"]
    iron_view = next(bone for bone in bones if bone["name"] == "iron_view")
    scope_mount = [0, 11.9, 8.3]
    bones.append({"name": "scope_pos", "parent": "receiver", "pivot": scope_mount})
    # Vital Sense uses the scope slot but keeps the same eye position as the iron sights.
    vital_eye = [round(eye - mount, 4) for eye, mount in zip(iron_view["pivot"], scope_mount)]
    extra_resources["assets/torid/geo_models/attachment/vital_sense_view.json"] = {
        "format_version": "1.12.0",
        "minecraft:geometry": [{
            "description": {
                "identifier": "geometry.torid_vital_sense_view",
                "texture_width": 32, "texture_height": 32,
                "visible_bounds_width": 1, "visible_bounds_height": 1, "visible_bounds_offset": [0, 0, 0],
            },
            "bones": [{"name": "scope_view", "pivot": vital_eye}],
        }],
    }
    bones.append(
        {"name": "muzzle_flash", "parent": "incarnon_front", "pivot": [0, 6.35, -39.4]}
    )
    overrides[geometry_path] = geometry
    shell_geometry = copy.deepcopy(geometry)
    shell_model = shell_geometry["minecraft:geometry"][0]
    shell_model["description"].update(identifier="geometry.torid_incarnon_shell", texture_width=512)
    shell_model["bones"].extend(json.loads((extra.parent / "shell_geometry.json").read_bytes()))
    left_hand = next(bone for bone in shell_model["bones"] if bone["name"] == "lefthand_pos")
    right_hand = next(bone for bone in shell_model["bones"] if bone["name"] == "righthand_pos")
    # The TaCZ player-arm mesh has a lateral offset from each hand bone.
    left_hand.update(pivot=[12.71, -7.88, 0.35], rotation=[40, 23, -13])
    right_hand.update(pivot=[-9.36, -6.36, 15.79], rotation=[65, -28, -16])
    refit_view = {"parent": "positioning", "pivot": [45, 6.7, -9.15], "rotation": [0, 90, 0]}
    shell_model["bones"].append({"name": "refit_view", **refit_view})
    for slot in data["allow_attachment_types"]:
        shell_model["bones"].append({"name": f"refit_{slot}_view", **refit_view})
    receiver = next(bone for bone in shell_model["bones"] if bone["name"] == "receiver")
    housing = next(cube for cube in receiver["cubes"] if cube.get("pivot") == [0, 4.4, -3])
    receiver["cubes"].remove(housing)
    shell_model["bones"].append(
        {"name": "feed_guard", "parent": "receiver", "pivot": [0, 4.8, 0.6], "cubes": [housing]}
    )
    extra_resources["assets/torid/geo_models/gun/torid_incarnon_shell_geo.json"] = shell_geometry
    action_path = "assets/torid/animations/torid_forms.animation.json"
    action_file = json.loads((extra / action_path).read_bytes())
    action_file["animations"]["inspect_empty"] = action_file["animations"]["inspect"]
    extra_resources[action_path] = action_file
    for locale, charge in [
        ("zh_cn", "灵化充能 %s/%s"),
        ("en_us", "Incarnon charge %s/%s"),
    ]:
        path = f"assets/torid/lang/{locale}.json"
        language = json.loads((pack / path).read_bytes())
        language.update(json.loads((extra / path).read_bytes()))
        language["torid.prototype.charge"] = charge
        language["torid.prototype.base_form"] = "普通形态" if locale == "zh_cn" else "Base form"
        language["torid.prototype.incarnon_form"] = "灵化形态" if locale == "zh_cn" else "Incarnon form"
        overrides[path] = language

    boar_display_path = "assets/torid/display/guns/boar_incarnon_display.json"
    if (extra / boar_display_path).is_file():
        boar_display = json.loads((extra / boar_display_path).read_bytes())
        boar_geometry = json.loads((pack / "assets/torid/geo_models/gun/boar_incarnon_geo.json").read_bytes())
        boar_model = boar_geometry["minecraft:geometry"][0]
        boar_model["description"]["identifier"] = "geometry.boar_base_external"
        hidden = {"incarnon_shell"}
        for bone in boar_model["bones"]:
            if bone.get("parent") in hidden:
                hidden.add(bone["name"])
            if bone["name"] in hidden:
                bone.pop("cubes", None)
        extra_resources["assets/torid/geo_models/gun/boar_base_external.json"] = boar_geometry
        extra_resources["assets/torid/display/guns/boar_base_external.json"] = {
            **boar_display, "model": "torid:gun/boar_base_external",
        }

    entries = {path.relative_to(pack).as_posix(): path for path in sorted(pack.rglob("*")) if path.is_file()}
    for path in sorted(extra.rglob("*")):
        if not path.is_file():
            continue
        name = path.relative_to(extra).as_posix()
        if name in overrides or name == action_path:
            continue
        if name in entries or name in extra_resources:
            raise ValueError(f"Unexpected gun pack entry collision: {name}")
        entries[name] = path
    for name, resource in overrides.items():
        entries[name] = resource
    for name, resource in extra_resources.items():
        if name in entries:
            raise ValueError(f"Generated gun pack entry already exists: {name}")
        entries[name] = resource

    with zipfile.ZipFile(output / f"Warframe_Gunpack-{PACK_VERSION}.zip", "w", zipfile.ZIP_DEFLATED) as archive:
        for name, entry in sorted(entries.items()):
            if isinstance(entry, Path):
                archive.write(entry, name)
            else:
                archive.writestr(name, json.dumps(entry, ensure_ascii=False, indent=2) + "\n")


def main():
    parser = argparse.ArgumentParser()
    parser.add_argument("--jdk", type=Path)
    parser.add_argument("--libraries", type=Path)
    parser.add_argument("--tacz", type=Path)
    parser.add_argument("--pack-only", action="store_true")
    parser.add_argument("--output", type=Path, required=True)
    args = parser.parse_args()
    if not args.pack_only and not all((args.jdk, args.libraries, args.tacz)):
        parser.error("--jdk, --libraries and --tacz are required to build the companion JAR")
    source = Path(__file__).resolve().parent
    args.output.mkdir(parents=True, exist_ok=True)
    if not args.pack_only:
        build_mod(args, source, args.output)
    build_gunpack(source.parent / "ToridPack", source / "pack", args.output)


if __name__ == "__main__":
    main()
