#!/usr/bin/env python3
"""Map Thaumcraft 6 BETA26's vanilla registrations to 26.3 item IDs."""
import argparse
import json
import re
from pathlib import Path
from zipfile import ZipFile

ROOT = Path(__file__).resolve().parents[1]
LEGACY = ROOT / 'src/main/java/thaumcraft'
OUTPUT = ROOT / 'src/modern/resources/assets/thaumcraft/knowledge/vanilla-tc6-aspects.json'
COLORS = 'white orange magenta light_blue yellow lime pink gray light_gray cyan purple blue brown green red black'.split()
WOODS = 'oak spruce birch jungle acacia dark_oak'.split()

# Items that flattened from metadata or changed registry names.
VARIANTS = {
    'coal': 'coal charcoal',
    'fish': 'cod salmon tropical_fish pufferfish',
    'cooked_fish': 'cooked_cod cooked_salmon',
    'dirt': 'dirt coarse_dirt podzol',
    'dye': 'ink_sac red_dye green_dye cocoa_beans lapis_lazuli purple_dye cyan_dye light_gray_dye gray_dye pink_dye lime_dye yellow_dye light_blue_dye magenta_dye orange_dye bone_meal',
    'golden_apple': 'golden_apple enchanted_golden_apple',
    'skull': 'skeleton_skull wither_skeleton_skull zombie_head player_head creeper_head dragon_head',
    'sponge': 'sponge wet_sponge',
    'tallgrass': 'dead_bush short_grass fern',
    'double_plant': 'sunflower lilac tall_grass large_fern rose_bush peony',
    'red_flower': 'poppy blue_orchid allium azure_bluet red_tulip orange_tulip white_tulip pink_tulip oxeye_daisy',
    'stonebrick': 'stone_bricks mossy_stone_bricks cracked_stone_bricks chiseled_stone_bricks',
    'sandstone': 'sandstone chiseled_sandstone cut_sandstone',
    'concrete': ' '.join(c + '_concrete' for c in COLORS),
    'concrete_powder': ' '.join(c + '_concrete_powder' for c in COLORS),
    'stained_hardened_clay': ' '.join(c + '_terracotta' for c in COLORS),
}
RENAMES = {
    'boat': 'oak_boat', 'chorus_fruit_popped': 'popped_chorus_fruit', 'lit_redstone_ore': 'redstone_ore', 'deadbush': 'dead_bush', 'golden_rail': 'powered_rail',
    'grass_path': 'dirt_path', 'hardened_clay': 'terracotta', 'lit_pumpkin': 'jack_o_lantern',
    'magma': 'magma_block', 'melon_block': 'melon', 'melon': 'melon_slice',
    'mob_spawner': 'spawner', 'noteblock': 'note_block', 'portal': 'nether_portal',
    'silver_glazed_terracotta': 'light_gray_glazed_terracotta', 'silver_shulker_box': 'light_gray_shulker_box',
    'speckled_melon': 'glistering_melon_slice', 'trapdoor': 'oak_trapdoor',
    'waterlily': 'lily_pad', 'wooden_button': 'oak_button', 'wooden_pressure_plate': 'oak_pressure_plate',
    'web': 'cobweb', 'yellow_flower': 'dandelion', 'wool': 'white_wool',
}

# These were vanilla members of Forge's OreDictionary. New members of modern tags
# intentionally remain catalog or recipe adaptations.
ORE = dict(
    gunpowder='gunpowder', cropWheat='wheat', egg='egg', gemDiamond='diamond',
    gemEmerald='emerald', gemQuartz='quartz', dustRedstone='redstone', dustGlowstone='glowstone_dust',
    ingotIron='iron_ingot', ingotGold='gold_ingot', ingotCopper='copper_ingot',
    oreIron='iron_ore', oreGold='gold_ore', oreCopper='copper_ore', oreLapis='lapis_ore',
    oreDiamond='diamond_ore', oreRedstone='redstone_ore', oreEmerald='emerald_ore', oreQuartz='nether_quartz_ore',
    glowstone='glowstone',
    stone='stone granite diorite andesite', stoneGranite='granite', stoneDiorite='diorite',
    stoneAndesite='andesite', cobblestone='cobblestone', dirt='dirt coarse_dirt podzol',
    sand='sand red_sand', grass='grass_block', endstone='end_stone', gravel='gravel',
    netherrack='netherrack', obsidian='obsidian', blockGlass='glass',
    ingotBrickNether='nether_brick', stickWood='stick', paper='paper', string='string',
    leather='leather', feather='feather', bone='bone', slimeball='slime_ball', vine='vine',
    cropNetherWart='nether_wart', blockCactus='cactus', sugarcane='sugar_cane',
    cropCarrot='carrot', cropPotato='potato', enderpearl='ender_pearl', netherStar='nether_star',
    foodMeatRaw='beef porkchop chicken mutton rabbit', blockWool=' '.join(c + '_wool' for c in COLORS),
)
for ore, suffix in [('logWood','log'), ('plankWood','planks'), ('treeLeaves','leaves'), ('treeSapling','sapling')]:
    ORE[ore] = ' '.join(f'{wood}_{suffix}' for wood in WOODS)
ORE['logWood'] += ' ' + ' '.join(f'{wood}_wood' for wood in WOODS)

STACK = r'new ItemStack\((Items|Blocks)\.(\w+)(?:, 1, (\d+))?\)'
TAG = r'register(ObjectTag|ComplexObjectTag)\((' + STACK + r'|"\w+"), new AspectList\((' + STACK + r')?\)([^;]*)\);'
OP = r'\.(add|merge|remove)\(Aspect\.(\w+), (\d+)\)'


def flatten(owner, name, metadata):
    name = name.lower()
    if name.startswith('record_'):
        return ['music_disc_' + name.removeprefix('record_')]
    if name == 'melon' and owner == 'Blocks':
        return ['melon']
    if name in VARIANTS:
        choices = VARIANTS[name].split()
        # Metadata 0 is an old technical dead bush. The real dead bush was a different block.
        if name == 'tallgrass' and metadata == 32767:
            return choices[1:]
        return choices if metadata == 32767 else choices[metadata:metadata+1]
    return [RENAMES.get(name, name)]


def generate(item_ids):
    aspect_source = (LEGACY / 'api/aspects/Aspect.java').read_text()
    names = dict(re.findall(r'public static Aspect (\w+) = new Aspect\("([^"]+)"', aspect_source))
    source = (LEGACY / 'common/config/ConfigAspects.java').read_text()
    direct, complex_tags, copies = {}, {}, {}
    for match in re.finditer(TAG, source):
        mode, selector, owner, name, metadata, base, base_owner, base_name, base_meta, formula = match.groups()
        targets = flatten(owner, name, int(metadata or 0)) if name else ORE.get(selector.strip('"'), '').split()
        if not targets:
            continue
        additions, minimums = {}, {}
        for op, aspect, count in re.findall(OP, formula):
            tag, count = names[aspect], int(count)
            if op == 'add':
                additions[tag] = additions.get(tag, 0) + count
            elif op == 'merge':
                minimums[tag] = max(minimums.get(tag, 0), count)
            elif tag in additions:
                additions[tag] = max(0, additions[tag] - count)
        flat = {key: max(additions.get(key, 0), minimums.get(key, 0)) for key in additions.keys() | minimums.keys()}
        for target in targets:
            if target not in item_ids:
                continue
            key = 'minecraft:' + target
            if base:
                bases = flatten(base_owner, base_name, int(base_meta or 0))
                # The original wildcard concrete registration refers to white powder.
                parent = bases[0]
                if parent in item_ids and parent != target:
                    copies[key] = {'item': 'minecraft:' + parent, 'add': additions, 'min': minimums}
            elif mode == 'ComplexObjectTag':
                complex_tags[key] = flat
            elif flat:
                direct[key] = flat

    minimums, adapted = {}, {}
    for material, tool, sword, hoe in [('wooden',4,4,4), ('golden',4,4,4), ('stone',8,8,8),
                                      ('iron',12,12,12), ('diamond',16,16,16),
                                      ('copper',8,8,8), ('netherite',20,20,20)]:
        table = adapted if material in ('copper','netherite') else minimums
        for kind in ('pickaxe','axe','shovel','hoe','sword'):
            table[f'minecraft:{material}_{kind}'] = {'aversio': sword} if kind == 'sword' else {'instrumentum': hoe if kind == 'hoe' else tool}
    for material, protection in {
        'leather': (1,3,2,1), 'golden': (2,5,3,1), 'chainmail': (2,5,4,1),
        'iron': (2,6,5,2), 'diamond': (3,8,6,3), 'netherite': (3,8,6,3), 'copper': (2,4,3,1),
    }.items():
        table = adapted if material in ('copper','netherite') else minimums
        for piece, strength in zip(('helmet','chestplate','leggings','boots'), protection):
            table[f'minecraft:{material}_{piece}'] = {'praemunio': strength * 4}
    minimums.update({'minecraft:shears': {'instrumentum': 16}, 'minecraft:bow': {'aversio': 10, 'volatus': 5}})
    # Vanilla Forge dyes had a Sensus floor. White dye, black dye and blue dye were
    # later additions; the corresponding original materials were bone meal, ink and lapis.
    for dye in [c + '_dye' for c in COLORS if c not in ('white','black','blue')] + ['bone_meal','ink_sac','lapis_lazuli','cocoa_beans']:
        minimums['minecraft:' + dye] = {'sensus': 5}
    return {'items': direct, 'copies': copies, 'complex': complex_tags, 'minimums': minimums, 'adapted_minimums': adapted}


if __name__ == '__main__':
    parser = argparse.ArgumentParser(description=__doc__)
    parser.add_argument('client_jar', type=Path)
    args = parser.parse_args()
    with ZipFile(args.client_jar) as jar:
        items = {Path(path).stem for path in jar.namelist() if path.startswith('assets/minecraft/items/') and path.endswith('.json')}
    OUTPUT.write_text(json.dumps(generate(items), indent=2, sort_keys=True) + '\n')
