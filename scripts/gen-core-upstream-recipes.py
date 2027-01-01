#!/usr/bin/env python3
"""Generate CoreUpstreamRecipes.java from upstream Slimefun4 ItemSetup + machine recipe hooks."""
from __future__ import annotations

import re
import sys
from pathlib import Path

UP_ROOT = Path("/tmp/Slimefun4/src/main/java")
ITEM_SETUP = UP_ROOT / "io/github/thebusybiscuit/slimefun4/implementation/setup/SlimefunItemSetup.java"
SLIMEFUN_ITEMS = UP_ROOT / "io/github/thebusybiscuit/slimefun4/implementation/SlimefunItems.java"
ITEMS_ROOT = UP_ROOT / "io/github/thebusybiscuit/slimefun4/implementation/items"
OUT = Path("src/main/java/io/github/imazere/slimefun/api/catalog/CoreUpstreamRecipes.java")


def split_top_level_commas(text: str) -> list[str]:
    parts: list[str] = []
    depth = 0
    start = 0
    for i, ch in enumerate(text):
        if ch in "({<[":
            depth += 1
        elif ch in ")}>]":
            depth -= 1
        elif ch == "," and depth == 0:
            parts.append(text[start:i].strip())
            start = i + 1
    parts.append(text[start:].strip())
    return parts


def parse_slimefun_item_ids() -> dict[str, str]:
    text = SLIMEFUN_ITEMS.read_text()
    mapping: dict[str, str] = {}
    for m in re.finditer(
        r"public static final SlimefunItemStack (\w+) = new SlimefunItemStack\(\"([^\"]+)\"",
        text,
    ):
        mapping[m.group(1)] = m.group(2).lower()
    # SlimefunItemStack id strings are already snake_case paths.
    for m in re.finditer(r"public static final SlimefunItemStack (\w+) = new SlimefunItemStack\(", text):
        const = m.group(1)
        if const in mapping:
            continue
        mapping[const] = const.lower()
    return mapping


SF_MAP = parse_slimefun_item_ids()


def sf_path(const: str) -> str | None:
    const = const.strip()
    if not const:
        return None
    if const.startswith("SlimefunItems."):
        const = const[len("SlimefunItems.") :]
    return SF_MAP.get(const)


def ing_expr(ns: str, item: str, count: int = 1) -> str | None:
    if ns == "slimefun":
        path = sf_path(item)
        if not path:
            return None
        if count == 1:
            return f'RecipeIngredient.ofSlimefun(id("{path}"))'
        return f'RecipeIngredient.ofSlimefun(id("{path}"), {count})'
    item = item.lower()
    if count == 1:
        return f'RecipeIngredient.ofVanilla("minecraft:{item}")'
    return f'RecipeIngredient.ofVanilla("minecraft:{item}", {count})'


def parse_ingredient(tok: str) -> str | None:
    tok = tok.strip()
    if not tok or tok == "null":
        return None
    if tok == "weaknessPotion":
        return ing_expr("minecraft", "POTION", 1)
    patterns: list[tuple[str, object]] = [
        (
            r"new ItemStack\(Material\.(\w+)(?:,\s*(\d+))?\)",
            lambda m: ing_expr("minecraft", m.group(1), int(m.group(2) or 1)),
        ),
        (
            r"new SlimefunItemStack\(SlimefunItems\.(\w+),\s*(\d+)\)",
            lambda m: ing_expr("slimefun", m.group(1), int(m.group(2))),
        ),
        (
            r"CustomItemStack\.create\(SlimefunItems\.(\w+)\.item\(\),\s*(\d+)\)",
            lambda m: ing_expr("slimefun", m.group(1), int(m.group(2))),
        ),
        (r"SlimefunItems\.(\w+)\.item\(\)", lambda m: ing_expr("slimefun", m.group(1), 1)),
        (r"SlimefunItems\.(\w+)", lambda m: ing_expr("slimefun", m.group(1), 1)),
        (
            r"new SlimefunItemStack\(SlimefunItems\.(\w+),\s*[^)]+\)\.item\(\)",
            lambda m: ing_expr("slimefun", m.group(1), 1),
        ),
    ]
    for pat, fn in patterns:
        m = re.match(pat, tok)
        if m:
            return fn(m)  # type: ignore[operator]
    if "getRandom" in tok or "doubleOres" in tok or "getCoal" in tok or "getValue" in tok:
        return None
    return None


def grid_to_ings(grid: str) -> list[str] | None:
    ings: list[str] = []
    for tok in split_top_level_commas(grid):
        if tok == "null":
            ings.append("RecipeIngredient.EMPTY_SLOT")
        else:
            ing = parse_ingredient(tok)
            if ing is None:
                return None
            ings.append(ing)
    while len(ings) < 9:
        ings.append("RecipeIngredient.EMPTY_SLOT")
    return ings[:9]


RTYPE_JAVA: dict[str, str] = {
    "RecipeType.ENHANCED_CRAFTING_TABLE": "RecipeType.ENHANCED_CRAFTING_TABLE",
    "RecipeType.GRIND_STONE": "RecipeType.GRIND_STONE",
    "RecipeType.SMELTERY": "RecipeType.SMELTERY",
    "RecipeType.ORE_CRUSHER": "RecipeType.ORE_CRUSHER",
    "RecipeType.ARMOR_FORGE": "RecipeType.ARMOR_FORGE",
    "RecipeType.MAGIC_WORKBENCH": "RecipeType.MAGIC_WORKBENCH",
    "RecipeType.ANCIENT_ALTAR": "RecipeType.ANCIENT_ALTAR",
    "RecipeType.NULL": "RecipeType.NULL",
    "RecipeType.MOB_DROP": 'requireType(api, "slimefun:mob_drop")',
    "RecipeType.BARTER_DROP": 'requireType(api, "slimefun:barter_drop")',
    "RecipeType.INTERACT": 'requireType(api, "slimefun:interact")',
    "RecipeType.MULTIBLOCK": 'requireType(api, "slimefun:multiblock")',
    "RecipeType.GOLD_PAN": 'requireType(api, "slimefun:gold_pan")',
    "RecipeType.COMPRESSOR": 'requireType(api, "slimefun:compressor")',
    "RecipeType.PRESSURE_CHAMBER": 'requireType(api, "slimefun:pressure_chamber")',
    "RecipeType.ORE_WASHER": 'requireType(api, "slimefun:ore_washer")',
    "RecipeType.JUICER": 'requireType(api, "slimefun:juicer")',
    "RecipeType.HEATED_PRESSURE_CHAMBER": 'requireType(api, "slimefun:heated_pressure_chamber")',
    "RecipeType.FOOD_FABRICATOR": 'requireType(api, "slimefun:food_fabricator")',
    "RecipeType.FOOD_COMPOSTER": 'requireType(api, "slimefun:food_composter")',
    "RecipeType.FREEZER": 'requireType(api, "slimefun:freezer")',
    "RecipeType.REFINERY": 'requireType(api, "slimefun:refinery")',
    "RecipeType.GEO_MINER": 'requireType(api, "slimefun:geo_miner")',
    "RecipeType.NUCLEAR_REACTOR": 'requireType(api, "slimefun:nuclear_reactor")',
    "RecipeType.MACHINE": "RecipeType.MACHINE",
}


ZERO_INPUT_TYPES = frozenset(
    {
        "RecipeType.MOB_DROP",
        "RecipeType.BARTER_DROP",
        "RecipeType.INTERACT",
        "RecipeType.NULL",
        "RecipeType.MULTIBLOCK",
    }
)


def collapse_ings(ings: list[str]) -> list[str]:
    non_empty = [i for i in ings if i != "RecipeIngredient.EMPTY_SLOT"]
    if len(ings) == 9 and len(non_empty) <= 3:
        return non_empty
    if len(ings) == 9:
        return ings
    return non_empty


def extract_elemental_runes(text: str) -> list[tuple[str, str, list[str]]]:
    out: list[tuple[str, str, list[str]]] = []
    rtype_java = RTYPE_JAVA["RecipeType.ANCIENT_ALTAR"]
    for m in re.finditer(
        r"new ElementalRune\([^,]+,\s*SlimefunItems\.(\w+)\s*,\s*new ItemStack\[\]\s*\{([^}]*)\}",
        text,
        re.S,
    ):
        result = sf_path(m.group(1))
        if not result:
            continue
        ings = grid_to_ings(m.group(2))
        if ings is None:
            continue
        collapsed = collapse_ings(ings)
        if collapsed:
            out.append((result, rtype_java, collapsed))
    return out


def extract_talismans(text: str) -> list[tuple[str, str, list[str]]]:
    out: list[tuple[str, str, list[str]]] = []
    rtype_java = RTYPE_JAVA["RecipeType.MAGIC_WORKBENCH"]
    for m in re.finditer(
        r"new (?:Magician)?Talisman\(\s*SlimefunItems\.(\w+)\s*,\s*new ItemStack\[\]\s*\{([^}]*)\}",
        text,
        re.S,
    ):
        result = sf_path(m.group(1))
        if not result:
            continue
        ings = grid_to_ings(m.group(2))
        if ings is None:
            continue
        collapsed = collapse_ings(ings)
        if collapsed:
            out.append((result, rtype_java, collapsed))
    return out


def extract_enhanced_furnaces(text: str) -> list[tuple[str, str, list[str]]]:
    out: list[tuple[str, str, list[str]]] = []
    rtype_java = RTYPE_JAVA["RecipeType.ENHANCED_CRAFTING_TABLE"]
    for m in re.finditer(
        r"new EnhancedFurnace\([^,]+,[^,]+,[^,]+,[^,]+,\s*SlimefunItems\.(\w+)\s*,\s*new ItemStack\[\]\s*\{([^}]*)\}",
        text,
        re.S,
    ):
        result = sf_path(m.group(1))
        if not result:
            continue
        ings = grid_to_ings(m.group(2))
        if ings is None:
            continue
        collapsed = collapse_ings(ings)
        if collapsed:
            out.append((result, rtype_java, collapsed))
    return out


def extract_jet_gear(text: str) -> list[tuple[str, str, list[str]]]:
    out: list[tuple[str, str, list[str]]] = []
    rtype_java = RTYPE_JAVA["RecipeType.ENHANCED_CRAFTING_TABLE"]
    for m in re.finditer(
        r"new Jet(?:pack|Boots)\(\s*[^,]+,\s*SlimefunItems\.(\w+)\s*,\s*new ItemStack\[\]\s*\{([^}]*)\}",
        text,
        re.S,
    ):
        result = sf_path(m.group(1))
        if not result:
            continue
        ings = grid_to_ings(m.group(2))
        if ings is None:
            continue
        collapsed = collapse_ings(ings)
        if collapsed:
            out.append((result, rtype_java, collapsed))
            ender = "ender_" + result
            ender_ings = [
                'RecipeIngredient.ofSlimefun(id("ender_lump_3"))',
                "RecipeIngredient.EMPTY_SLOT",
                'RecipeIngredient.ofSlimefun(id("ender_lump_3"))',
                "RecipeIngredient.EMPTY_SLOT",
                f'RecipeIngredient.ofSlimefun(id("{result}"))',
                "RecipeIngredient.EMPTY_SLOT",
                'RecipeIngredient.ofSlimefun(id("ender_lump_3"))',
                "RecipeIngredient.EMPTY_SLOT",
                'RecipeIngredient.ofSlimefun(id("ender_lump_3"))',
            ]
            out.append((ender, rtype_java, ender_ings))
    return out


def extract_broken_spawner(text: str) -> list[tuple[str, str, list[str]]]:
    out: list[tuple[str, str, list[str]]] = []
    rtype_java = RTYPE_JAVA["RecipeType.ENHANCED_CRAFTING_TABLE"]
    m = re.search(
        r"new BrokenSpawner\([^,]+,\s*SlimefunItems\.(\w+)\s*,.+?new ItemStack\[\]\s*\{([^}]*)\}",
        text,
        re.S,
    )
    if not m:
        return out
    result = sf_path(m.group(1))
    if not result:
        return out
    ings = grid_to_ings(m.group(2))
    if ings is None:
        return out
    collapsed = collapse_ings(ings)
    if collapsed:
        out.append((result, rtype_java, collapsed))
    return out


def extract_organic_fertilizers(text: str) -> list[tuple[str, str, list[str]]]:
    out: list[tuple[str, str, list[str]]] = []
    rtype_java = RTYPE_JAVA["RecipeType.FOOD_COMPOSTER"]
    for m in re.finditer(
        r"new OrganicFertilizer\(\s*[^,]+,\s*SlimefunItems\.(\w+)\s*,\s*SlimefunItems\.(\w+)\s*\)",
        text,
    ):
        fert = sf_path(m.group(1))
        ing = ing_expr("slimefun", m.group(2), 1)
        if fert and ing:
            out.append((fert, rtype_java, [ing]))
    return out


def extract_special_weapons(text: str) -> list[tuple[str, str, list[str]]]:
    out: list[tuple[str, str, list[str]]] = []
    rtype_java = RTYPE_JAVA["RecipeType.MAGIC_WORKBENCH"]
    for m in re.finditer(
        r"new (?:ExplosiveBow|IcyBow)\(\s*[^,]+,\s*SlimefunItems\.(\w+)\s*,\s*new ItemStack\[\]\s*\{([^}]*)\}",
        text,
        re.S,
    ):
        result = sf_path(m.group(1))
        if not result:
            continue
        ings = grid_to_ings(m.group(2))
        if ings is None:
            continue
        collapsed = collapse_ings(ings)
        if collapsed:
            out.append((result, rtype_java, collapsed))
    return out


def extract_armor_sets(text: str) -> list[tuple[str, str, list[str]]]:
    """registerArmorSet(...) → four ARMOR_FORGE shaped recipes."""
    out: list[tuple[str, str, list[str]]] = []
    rtype_java = RTYPE_JAVA["RecipeType.ARMOR_FORGE"]
    slot_patterns = [
        [0, 1, 2, 3, -1, 5, -1, -1, -1],
        [0, -1, 2, 3, 4, 5, 6, 7, 8],
        [0, 1, 2, 3, -1, 5, 6, -1, 8],
        [-1, -1, -1, 3, -1, 5, 6, -1, 8],
    ]
    for m in re.finditer(
        r"registerArmorSet\(\s*[^,]+,\s*(?:new ItemStack\(Material\.(\w+)\)|SlimefunItems\.(\w+)(?:\.item\(\))?)\s*,\s*new ItemStack\[\]\s*\{[^}]*\},\s*\"([^\"]+)\"",
        text,
        re.S,
    ):
        mat = m.group(1)
        sf_const = m.group(2)
        id_syntax = m.group(3).lower()
        if mat:
            base = ing_expr("minecraft", mat, 1)
        else:
            path = sf_path(sf_const or "")
            if not path:
                continue
            base = f'RecipeIngredient.ofSlimefun(id("{path}"))'
        if base is None:
            continue
        suffixes = ["_helmet", "_chestplate", "_leggings", "_boots"]
        for suffix, slots in zip(suffixes, slot_patterns):
            result = id_syntax + suffix
            ings = ["RecipeIngredient.EMPTY_SLOT"] * 9
            for idx in slots:
                if idx >= 0:
                    ings[idx] = base
            out.append((result, rtype_java, ings))
    return out


def extract_alloy_ingots(text: str) -> list[tuple[str, str, list[str]]]:
    out: list[tuple[str, str, list[str]]] = []
    rtype_java = RTYPE_JAVA["RecipeType.SMELTERY"]
    for m in re.finditer(
        r"new AlloyIngot\([^,]+,\s*SlimefunItems\.(\w+)\s*,\s*new ItemStack\[\]\s*\{([^}]*)\}\s*\)\s*\n\s*\.register\(plugin\)",
        text,
        re.S,
    ):
        result = sf_path(m.group(1))
        if not result:
            continue
        ings = grid_to_ings(m.group(2))
        if ings is None:
            continue
        collapsed = collapse_ings(ings)
        if collapsed:
            out.append((result, rtype_java, collapsed))
    return out


def extract_item_setup(text: str) -> list[tuple[str, str, list[str]]]:
    out: list[tuple[str, str, list[str]]] = []
    out.extend(extract_alloy_ingots(text))
    out.extend(extract_elemental_runes(text))
    out.extend(extract_talismans(text))
    out.extend(extract_enhanced_furnaces(text))
    out.extend(extract_jet_gear(text))
    out.extend(extract_broken_spawner(text))
    out.extend(extract_organic_fertilizers(text))
    out.extend(extract_special_weapons(text))
    out.extend(extract_armor_sets(text))
    skip_near = re.compile(
        r"new (?:Magician)?Talisman\(|new EnhancedFurnace\(|new Jet(?:pack|Boots)\(|new BrokenSpawner\(|new OrganicFertilizer\(|new (?:ExplosiveBow|IcyBow)\(|registerArmorSet\(",
        re.S,
    )
    for m in re.finditer(r"\.register\(plugin\)", text):
        chunk = text[max(0, m.start() - 12000) : m.start()]
        near = text[max(0, m.start() - 600) : m.start() + len(".register(plugin)")]
        if re.search(r"new AlloyIngot\([^;]+\)\s*\.register\(plugin\)", near, re.S):
            continue
        if re.search(r"new ElementalRune\([^;]+\)\s*\.register\(plugin\)", near, re.S):
            continue
        if skip_near.search(near):
            continue
        hits = re.findall(r"SlimefunItems\.(\w+)\s*,\s*(RecipeType\.\w+)", chunk)
        if not hits:
            continue
        result_const, rtype_key = hits[-1]
        result = sf_path(result_const)
        if not result:
            continue
        rtype_java = RTYPE_JAVA.get(rtype_key)
        if not rtype_java:
            continue
        if rtype_key in ZERO_INPUT_TYPES:
            out.append((result, rtype_java, []))
            continue
        arr_m = re.findall(r"new ItemStack\[\]\s*\{([^}]*)\}", chunk, re.S)
        if not arr_m:
            if rtype_key in ZERO_INPUT_TYPES:
                out.append((result, rtype_java, []))
            continue
        grid = arr_m[-1]
        ings = grid_to_ings(grid)
        if ings is None:
            if rtype_key in ZERO_INPUT_TYPES:
                out.append((result, rtype_java, []))
            continue
        collapsed = collapse_ings(ings)
        if collapsed:
            out.append((result, rtype_java, collapsed))
    return out


FILE_RECIPE_TYPE: dict[str, str] = {
    "OreCrusher.java": "RecipeType.ORE_CRUSHER",
    "GrindStone.java": "RecipeType.GRIND_STONE",
    "Smeltery.java": "RecipeType.SMELTERY",
    "MakeshiftSmeltery.java": "RecipeType.SMELTERY",
    "Compressor.java": 'requireType(api, "slimefun:compressor")',
    "OreWasher.java": 'requireType(api, "slimefun:ore_washer")',
    "Juicer.java": 'requireType(api, "slimefun:juicer")',
    "PressureChamber.java": 'requireType(api, "slimefun:pressure_chamber")',
    "TableSaw.java": "RecipeType.MACHINE",
    "ArmorForge.java": "RecipeType.ARMOR_FORGE",
    "MagicWorkbench.java": "RecipeType.MAGIC_WORKBENCH",
    "CarbonPress.java": 'requireType(api, "slimefun:compressor")',
    "ElectricPress.java": 'requireType(api, "slimefun:compressor")',
    "Freezer.java": 'requireType(api, "slimefun:freezer")',
    "FoodFabricator.java": 'requireType(api, "slimefun:food_fabricator")',
    "FoodComposter.java": 'requireType(api, "slimefun:food_composter")',
    "Refinery.java": 'requireType(api, "slimefun:refinery")',
    "HeatedPressureChamber.java": 'requireType(api, "slimefun:heated_pressure_chamber")',
    "ElectricIngotPulverizer.java": "RecipeType.GRIND_STONE",
    "ElectricFurnace.java": "RecipeType.SMELTERY",
    "ElectricDustWasher.java": 'requireType(api, "slimefun:ore_washer")',
    "ElectricOreGrinder.java": "RecipeType.ORE_CRUSHER",
    "AutoDrier.java": "RecipeType.MACHINE",
    "ElectrifiedCrucible.java": "RecipeType.SMELTERY",
    "ProduceCollector.java": "RecipeType.MACHINE",
    "ElectricGoldPan.java": 'requireType(api, "slimefun:gold_pan")',
    "ElectricIngotFactory.java": "RecipeType.MACHINE",
    "ElectricIngotFactory2.java": "RecipeType.MACHINE",
    "OilPump.java": "RecipeType.MACHINE",
    "AutomatedPanningMachine.java": 'requireType(api, "slimefun:gold_pan")',
}


def extract_register_recipe_blocks(body: str, rtype_java: str) -> list[tuple[str, str, list[str]]]:
    out: list[tuple[str, str, list[str]]] = []
    for m in re.finditer(
        r"registerRecipe\(\s*\d+\s*,\s*new ItemStack\[\]\s*\{([^}]*)\}\s*,\s*new ItemStack\[\]\s*\{([^}]*)\}\s*\)",
        body,
        re.S,
    ):
        inputs = split_top_level_commas(m.group(1))
        outputs = split_top_level_commas(m.group(2))
        in_ings = []
        for tok in inputs:
            ing = parse_ingredient(tok)
            if ing is None:
                in_ings = []
                break
            in_ings.append(ing)
        if not in_ings:
            continue
        out_tok = outputs[0] if outputs else ""
        out_ing = parse_ingredient(out_tok)
        if out_ing is None:
            # try slimefun result from second output slot ignored
            continue
        # derive result path from out_ing
        res_m = re.search(r'id\("([^"]+)"\)', out_ing)
        if not res_m:
            continue
        out.append((res_m.group(1), rtype_java, in_ings))
    return out


def extract_default_recipe_pairs(body: str, rtype_java: str) -> list[tuple[str, str, list[str]]]:
    out: list[tuple[str, str, list[str]]] = []
    block_m = re.search(
        r"void registerDefaultRecipes\(List<ItemStack> recipes\)\s*\{([^}]*(?:\{[^}]*\}[^}]*)*)\}",
        body,
        re.S,
    )
    if not block_m:
        return out
    block = block_m.group(1)
    adds = re.findall(r"recipes\.add\(([^;]+)\);", block)
    i = 0
    while i + 1 < len(adds):
        in_tok = adds[i]
        out_tok = adds[i + 1]
        in_ing = parse_ingredient(in_tok)
        out_ing = parse_ingredient(out_tok)
        if in_ing and out_ing:
            res_m = re.search(r'id\("([^"]+)"\)', out_ing)
            if res_m:
                out.append((res_m.group(1), rtype_java, [in_ing]))
        i += 2
    return out


def extract_machine_recipes() -> list[tuple[str, str, list[str]]]:
    recipes: list[tuple[str, str, list[str]]] = []
    for path in list(ITEMS_ROOT.rglob("*.java")):
        name = path.name
        if name not in FILE_RECIPE_TYPE:
            continue
        body = path.read_text()
        rtype = FILE_RECIPE_TYPE[name]
        recipes.extend(extract_register_recipe_blocks(body, rtype))
        recipes.extend(extract_default_recipe_pairs(body, rtype))
    return recipes


def main() -> int:
    if not ITEM_SETUP.is_file():
        print("missing upstream clone at", ITEM_SETUP, file=sys.stderr)
        return 1
    setup_text = ITEM_SETUP.read_text()
    recipes = extract_item_setup(setup_text)
    recipes.extend(extract_machine_recipes())
    r_ff = RTYPE_JAVA["RecipeType.FOOD_FABRICATOR"]
    r_fc = RTYPE_JAVA["RecipeType.FOOD_COMPOSTER"]
    r_mw = RTYPE_JAVA["RecipeType.MAGIC_WORKBENCH"]
    recipes.append((
        "organic_food",
        r_ff,
        [
            'RecipeIngredient.ofSlimefun(id("can"))',
            'RecipeIngredient.ofVanilla("minecraft:wheat")',
        ],
    ))
    recipes.append((
        "fertilizer",
        r_fc,
        ['RecipeIngredient.ofSlimefun(id("organic_food_wheat"))'],
    ))
    recipes.append((
        "ender_talisman",
        r_mw,
        [
            'RecipeIngredient.ofSlimefun(id("ender_lump_3"))',
            "RecipeIngredient.EMPTY_SLOT",
            'RecipeIngredient.ofSlimefun(id("ender_lump_3"))',
            "RecipeIngredient.EMPTY_SLOT",
            'RecipeIngredient.ofSlimefun(id("anvil_talisman"))',
            "RecipeIngredient.EMPTY_SLOT",
            'RecipeIngredient.ofSlimefun(id("ender_lump_3"))',
            "RecipeIngredient.EMPTY_SLOT",
            'RecipeIngredient.ofSlimefun(id("ender_lump_3"))',
        ],
    ))
    print(f"raw extracted: {len(recipes)}", file=sys.stderr)

    seen: set[tuple[str, str, tuple[str, ...]]] = set()
    unique: list[tuple[str, str, list[str]]] = []
    for result, rtype, ings in recipes:
        key = (result, rtype, tuple(ings))
        if key in seen:
            continue
        seen.add(key)
        unique.append((result, rtype, ings))

    lines = [
        "package io.github.imazere.slimefun.api.catalog;",
        "",
        "import io.github.imazere.slimefun.api.SlimefunApi;",
        "import io.github.imazere.slimefun.api.item.SlimefunItemId;",
        "import io.github.imazere.slimefun.api.recipe.RecipeIngredient;",
        "import io.github.imazere.slimefun.api.recipe.RecipeType;",
        "import io.github.imazere.slimefun.api.recipe.SlimefunRecipe;",
        "",
        "/** Upstream-shaped recipes from SlimefunItemSetup + machine hooks (scripts/gen-core-upstream-recipes.py). */",
        "public final class CoreUpstreamRecipes {",
        "    private CoreUpstreamRecipes() {}",
        "",
        "    public static void registerAll(SlimefunApi api) {",
        "        registerRecipeFamilies(api);",
    ]

    shaped = 0
    shapeless = 0
    for result, rtype_java, ings in sorted(unique, key=lambda x: (x[1], x[0])):
        if not ings:
            shapeless += 1
            lines.append(
                f"        api.recipes().register(SlimefunRecipe.ofIngredients(id(\"{result}\"), {rtype_java}));"
            )
            continue
        if len(ings) == 9:
            shaped += 1
        else:
            shapeless += 1
        lines.append(
            f"        api.recipes().register(SlimefunRecipe.ofIngredients(id(\"{result}\"), {rtype_java},"
        )
        lines.append("                " + ",\n                ".join(ings) + "));")

    lines.extend(
        [
            "    }",
            "",
            "    private static void registerRecipeFamilies(SlimefunApi api) {",
            '        CoreFeatureSeeds.registerRecipeFamiliesOnly(api);',
            "    }",
            "",
            "    private static RecipeType requireType(SlimefunApi api, String typeId) {",
            "        return api.recipes()",
            "                .getType(typeId)",
            "                .orElseGet(() -> {",
            '                    String[] parts = typeId.split(":", 2);',
            "                    RecipeType type = new RecipeType(parts[0], parts[1]);",
            "                    try {",
            "                        api.recipes().registerType(type);",
            "                    } catch (IllegalStateException ignored) {",
            "                        // race / already registered",
            "                    }",
            "                    return api.recipes().getType(typeId).orElse(type);",
            "                });",
            "    }",
            "",
            "    private static SlimefunItemId id(String path) {",
            '        return SlimefunItemId.parse("slimefun:" + path);',
            "    }",
            "}",
            "",
        ]
    )
    OUT.parent.mkdir(parents=True, exist_ok=True)
    OUT.write_text("\n".join(lines))
    print(f"wrote {len(unique)} recipes ({shaped} shaped, {shapeless} shapeless) to {OUT}", file=sys.stderr)
    return 0


if __name__ == "__main__":
    raise SystemExit(main())