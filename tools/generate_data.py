#!/usr/bin/env python3
"""Generates Wonder Realms' data and text: the advancements (with their sky background), the chest loot tables
for sky islands, the dragon entity tag, and every line of text that isn't an item, block or entity name (chat
and overlay messages, item tooltips, the airship hold, advancement titles).

Run from the wonder-realms folder after the other generators (generate_assets.py starts the lang file afresh):
    python3 tools/generate_data.py
"""
import json
import os
from pathlib import Path

import item_art as art
from generate_dragon_assets import write_png

ROOT = Path(os.environ.get("WR_RESOURCES") or Path(__file__).resolve().parent.parent / "src" / "main" / "resources")
ASSETS = ROOT / "assets" / "wonderrealms"
DATA = ROOT / "data" / "wonderrealms"
NS = "wonderrealms"

DRAGON_KINDS = ("ember", "frost", "storm", "verdant", "tide", "crystal", "shadow", "earth", "honey", "rainbow", "air", "ender")
# 2.0: the dragons of the Overworld's wilds, and of the Overcloud.
WILD_KINDS = ("slime", "mushroom", "blossom", "iron", "bone", "jungle", "echo", "coral", "chameleon")
OVERCLOUD_KINDS = ("sun", "moon", "star", "aurora", "phoenix", "nimbus", "gold", "pearl")
# 2.1: thirty more (and the Chameleon, among the wilds above).
MORE_WILD_KINDS = ("ice", "snow", "abyss", "glow", "dripstone", "mud", "venom", "harvest", "sand", "tiger", "fang")
NETHER_KINDS = ("magma", "crimson", "warped", "soul", "basalt", "blaze", "ghast")
END_KINDS = ("void", "chorus", "shulker", "nebula")
MORE_OVERCLOUD_KINDS = ("hail", "eclipse", "prism", "zephyr", "phantom")
SKY_KINDS = ("redstone", "clockwork", "melody")
MORE_KINDS = MORE_WILD_KINDS + NETHER_KINDS + END_KINDS + MORE_OVERCLOUD_KINDS + SKY_KINDS
# 2.2: where the Sky Kingdom's Wyrm Map leads (the Storm Spire).
WYRM_MAP_TARGETS = [f"{NS}:storm_spire"]
# 2.2: the hybrids, bred and never found wild.
HYBRID_KINDS = ("steam", "obsidian", "typhoon", "plasma", "twilight", "geode", "galaxy", "wraith", "bramble", "nectar")
ALL_KINDS = DRAGON_KINDS + WILD_KINDS + OVERCLOUD_KINDS + MORE_KINDS + HYBRID_KINDS
DRAGONS = [f"{NS}:{element}_dragon" for element in ALL_KINDS]

# --- Text ------------------------------------------------------------------------------------------------------

TEXT = {
    "block.wonderrealms.pixelated_block": "Carved Block",
    "container.wonderrealms.airship": "Airship Hold",
    "container.wonderrealms.saddlebags": "Saddlebags",
    "message.wonderrealms.airship_fuel": "Fuel: %sm %ss",
    "message.wonderrealms.airship_no_fuel": "Out of fuel! Use coal on the airship.",
    "message.wonderrealms.outpost_held": "The pillagers still hold this outpost: %s left (glowing now). Drive them out first!",
    "message.wonderrealms.overcloud_rise": "The storm parts, and you rise above the sky!",
    "message.wonderrealms.overcloud_fall": "You fall through the clouds, back to the world below.",
    "message.wonderrealms.overcloud_pull": "The Storm Eye tugs upward... %s blocks to the storm",
    "message.wonderrealms.too_young": "This dragon is too young to ride. Feed it to help it grow.",
    "message.wonderrealms.dragon_sits": "Your dragon settles down to wait.",
    "message.wonderrealms.dragon_follows": "Your dragon follows you.",
    "message.wonderrealms.whistle_come": "Your dragons heard you! (%s on the way)",
    "message.wonderrealms.whistle_sit": "Your dragons settle down to wait. (%s)",
    "message.wonderrealms.whistle_unheard": "No dragon of yours is close enough to hear.",
    "message.wonderrealms.cannon_no_fuel": "The cannon needs fuel: each shot burns ten seconds of it.",
    "message.wonderrealms.saddle_first": "Saddle your dragon first: the saddlebags hang from the saddle.",
    "message.wonderrealms.beetle_too_big": "You're far too big to ride a beetle. Shrink first!",
    "message.wonderrealms.dragonfly_too_big": "You're far too big to ride a dragonfly. Shrink first!",
    "message.wonderrealms.grasshopper_too_big": "You're far too big to ride a grasshopper. Shrink first!",
    "message.wonderrealms.power_recharging": "Your dragon's power is recharging (%ss)",
    "message.wonderrealms.became_elder": "Your dragon has become an Elder!",
    "message.wonderrealms.already_elder": "Your dragon is already an Elder.",
    "message.wonderrealms.heart_too_young": "Your dragon must be fully grown to take a Dragon Heart.",
    "key.wonderrealms.dragon_power": "Dragon Power",
    "power.wonderrealms.ember": "Inferno!",
    "power.wonderrealms.frost": "Blizzard!",
    "power.wonderrealms.storm": "Thunderstorm!",
    "power.wonderrealms.verdant": "Bloom!",
    "power.wonderrealms.tide": "Tidal Wave!",
    "power.wonderrealms.crystal": "Crystal Shield!",
    "power.wonderrealms.shadow": "Shadow Cloak!",
    "power.wonderrealms.earth": "Earthquake!",
    "power.wonderrealms.honey": "Swarm!",
    "power.wonderrealms.rainbow": "Rainbow Burst!",
    "power.wonderrealms.air": "Tornado!",
    "power.wonderrealms.ender": "Void Rift!",
    "power.wonderrealms.slime": "Boing!",
    "power.wonderrealms.mushroom": "Fairy Ring!",
    "power.wonderrealms.blossom": "Petal Storm!",
    "power.wonderrealms.iron": "Iron Guard!",
    "power.wonderrealms.bone": "Grave Howl!",
    "power.wonderrealms.jungle": "Vine Snare!",
    "power.wonderrealms.echo": "Sonic Boom!",
    "power.wonderrealms.coral": "Bubble Trap!",
    "power.wonderrealms.chameleon": "Disguise!",
    "message.wonderrealms.disguised": "Your dragon looks just like a %s now",
    "message.wonderrealms.time_stopped": "Time stands still...",
    "message.wonderrealms.time_flows": "...and time flows on again.",
    "power.wonderrealms.sun": "Solar Flare!",
    "power.wonderrealms.moon": "Lullaby!",
    "power.wonderrealms.star": "Meteor Shower!",
    "power.wonderrealms.aurora": "Aurora Veil!",
    "power.wonderrealms.phoenix": "Rebirth Blaze!",
    "power.wonderrealms.nimbus": "Rain Cloud!",
    "power.wonderrealms.gold": "Golden Hoard!",
    "power.wonderrealms.pearl": "Blink!",
    "power.wonderrealms.ice": "Deep Freeze!",
    "power.wonderrealms.snow": "Snow Army!",
    "power.wonderrealms.abyss": "Whirlpool!",
    "power.wonderrealms.glow": "Glow Burst!",
    "power.wonderrealms.dripstone": "Stalactite Rain!",
    "power.wonderrealms.mud": "Mud Slide!",
    "power.wonderrealms.venom": "Venom Cloud!",
    "power.wonderrealms.harvest": "Harvest Moon!",
    "power.wonderrealms.sand": "Sandstorm!",
    "power.wonderrealms.tiger": "Pounce!",
    "power.wonderrealms.fang": "Howl!",
    "power.wonderrealms.magma": "Eruption!",
    "power.wonderrealms.crimson": "Crimson Snare!",
    "power.wonderrealms.warped": "Warp Field!",
    "power.wonderrealms.soul": "Soul Harvest!",
    "power.wonderrealms.basalt": "Basalt Burst!",
    "power.wonderrealms.blaze": "Fireball Volley!",
    "power.wonderrealms.ghast": "Wail!",
    "power.wonderrealms.void": "Black Hole!",
    "power.wonderrealms.chorus": "Chorus Launch!",
    "power.wonderrealms.shulker": "Shell Up!",
    "power.wonderrealms.nebula": "Supernova!",
    "power.wonderrealms.hail": "Hailstorm!",
    "power.wonderrealms.eclipse": "Eclipse!",
    "power.wonderrealms.prism": "Prism Beam!",
    "power.wonderrealms.zephyr": "Tailwind!",
    "power.wonderrealms.phantom": "Night Terror!",
    "power.wonderrealms.redstone": "Overload!",
    "power.wonderrealms.clockwork": "Time Stop!",
    "power.wonderrealms.melody": "Dance Party!",
    "power.wonderrealms.steam": "Steam Cloud!",
    "power.wonderrealms.obsidian": "Obsidian Skin!",
    "power.wonderrealms.typhoon": "Waterspout!",
    "power.wonderrealms.plasma": "Plasma Nova!",
    "power.wonderrealms.twilight": "Day and Night!",
    "power.wonderrealms.geode": "Ore Sight!",
    "power.wonderrealms.galaxy": "Meteor Shower!",
    "power.wonderrealms.wraith": "Soul Drain!",
    "power.wonderrealms.bramble": "Thorn Snare!",
    "power.wonderrealms.nectar": "Healing Bloom!",
    "credits.wonderrealms.dragon_intro": "The dragon has a message for you:",
    "credits.wonderrealms.dragon_riddle": "\"In the end the dragon speaks: it needs a fruit that no-one eats.\"",
    "message.wonderrealms.wyrm_rises": "The storm breaks open, and the Sky Wyrm rises from it!",
    "message.wonderrealms.wyrm_defeated": "The Sky Wyrm falls, and the storm round the spire goes quiet.",
    "message.wonderrealms.altar_wakes": "The altar crackles back to life. The Wyrm will come again.",
    "message.wonderrealms.dragon_in_love": "Your dragon is ready for a mate! Feed another of your grown dragons too.",
    "message.wonderrealms.dragon_resting": "This dragon laid an egg not long ago. Let it rest a few minutes.",
    "message.wonderrealms.egg_laid": "Your dragons laid an egg: %s!",
    "message.wonderrealms.hybrid_egg": "A hybrid egg! It will hatch a %s!",
    "effect.wonderrealms.asleep": "Asleep",
    "effect.wonderrealms.bouncy": "Bouncy",
}

TOOLTIPS = {
    "wyrm_crown": ["Won from the Sky Wyrm. Wild dragons take whoever wears it", "for their leader: they never attack, and tame as easily as hatchlings."],
    "wyrm_scale": ["Shed by the Sky Wyrm. Use one on a dark Storm Altar", "to wake the Wyrm for another fight."],
    "storm_altar": ["Atop every Storm Spire. While it's lit, the Sky Wyrm", "rises when anyone comes near."],
    "skyguard_blade": ["Sword of the Sky Kingdom's guard. Every blow lifts", "the foe on the wind; one in four calls down lightning."],
    "cloudstrider_boots": ["No fall can hurt you, you jump higher,", "and sneaking in the air, you drift down like a cloud."],
    "dragon_codex": ["Carry it, and it notes every kind of dragon", "you see, tame and ride. Use it to read up on them."],
    "shrinking_draught": ["Shrinks you to a tenth of your size for five minutes.",
                          "Tiny, you climb walls, spot dewdrops and can carve single pixels."],
    "growth_draught": ["Brings you back to your full size."],
    "storm_eye": ["Hold it high above the world, at y 300 or more, and the storm",
                  "lifts you (and your dragon or airship) into the Overcloud."],
    "cloud": ["Soft underfoot. Sneak to sink through.",
              "Sink through the Overcloud's sea of clouds to fall back home."],
    "dewdrop": ["Only tiny eyes can find these in the grass.",
                "Pixel Miners pay well for them."],
    "gem_pixel": ["Nine of them craft into a whole gem."],
    "airship": ["Place it on the ground, then fuel it with coal, charcoal or blaze rods.",
                "WASD steers, jump climbs, sprint descends.",
                "Sneak and use it empty-handed to open the cargo hold.",
                "Use dye on it to color the balloon."],
    "airship_cannon": ["Use on your airship to mount it at the bow.",
                       "At the helm, press V to fire. Each shot burns some fuel.",
                       "Planks patch a hull holed by cannon fire."],
    "dragon_armor": ["Use on your tamed dragon to armor it.",
                     "Shears take it off again."],
    "dragon_whistle": ["Calls every dragon of yours within earshot.",
                       "Sneak and use it to tell them to sit and wait."],
    "shrink_ray": ["Zap a mob to shrink it for 30 seconds.",
                   "Shrunken mobs can barely hurt you."],
    "pixel_chisel": ["Hold it to carve blocks pixel by pixel,",
                     "even at full size."],
    "dragon_egg": ["Set it down and wait: it hatches into a dragon",
                   "that bonds with whoever is closest."],
    "dragon_scale": ["Shed now and then by a grown, tamed dragon,",
                     "and dropped by wild ones. Craft it into dragonscale armor."],
    "clockwork_scale": ["Shed by a tamed Clockwork dragon, and dropped by one",
                        "that falls. Eight round a clock make a Time Clock."],
    "time_clock": ["Use it to stop time: everything but you stands still.",
                   "Use it again to set time going."],
    "elder_scale": ["Only the Elder Dragon of a Sky Citadel has these.",
                    "Eight around netherite dragon armor make Elder Dragon Armor."],
    "dragon_heart": ["Give it to your grown dragon to make it an Elder:",
                     "bigger, tougher, with stronger breath and a faster power."],
    "dragonscale_armor": ["Wear the full set: falls can't hurt you,",
                          "and neither can fire."],
    "elder_blade": ["Every blow lets loose one of the Elder Dragon's breaths:",
                    "fire, frost, lightning or shadow."],
    "firefly_jar": ["A jar of fireflies: a soft light that needs no fuel.",
                    "Catch fireflies on warm nights with a glass bottle."],
    "dragon_wings": ["Wear them like an elytra and glide.",
                     "Mend them with dragon scales."],
}

# --- Advancements ----------------------------------------------------------------------------------------------
# id: (parent, icon, title, description, frame, criteria). A criteria of None means the mod's code awards it
# (an impossible criterion named "done", granted by WonderAdvancements).


def entity(predicate):
    return {"type": "minecraft:entity_properties", "entity": "this", "predicate": predicate}


ADVANCEMENTS = {
    "root": (None, f"{NS}:shrinking_draught", "Dragons and Airships", "Shrink to the size of a bug, sail the skies, and tame a dragon",
             "task", {"joined": {"trigger": "minecraft:tick"}}),

    # Tiny Worlds
    "shrink": ("root", f"{NS}:shrinking_draught", "Honey, I Shrunk Myself", "Drink a Shrinking Draught", "task",
               {"shrunk": {"trigger": "minecraft:effects_changed", "conditions": {"effects": {f"{NS}:shrunken": {}}}}}),
    "dewdrop": ("shrink", f"{NS}:dewdrop", "Morning Dew", "Find a dewdrop in the grass while tiny, and drink it", "task",
                {"drank": {"trigger": "minecraft:consume_item", "conditions": {"item": {"items": f"{NS}:dewdrop"}}}}),
    "pixel_trade": ("dewdrop", f"{NS}:emerald_pixel", "Small Business", "Trade a dewdrop with a Pixel Miner", "task", None),
    "pixel_gem": ("pixel_trade", f"{NS}:diamond_pixel", "Nine Pixels Make a Gem", "Craft a whole diamond from Diamond Pixels", "goal",
                  {"crafted": {"trigger": "minecraft:recipe_crafted", "conditions": {"recipes": f"{NS}:diamond_from_pixels"}}}),
    "carve_pixel": ("shrink", "minecraft:iron_pickaxe", "Pixel Perfect", "While tiny, carve a single pixel out of a block", "task", None),
    "giant_slayer": ("shrink", "minecraft:spider_eye", "Giant Slayer", "Defeat a bug while you're tiny", "goal", None),

    # Dragons
    "find_egg": ("root", f"{NS}:ember_egg", "Here Be Dragons", "Win a dragon egg from a wild dragon", "task",
                 {"egg": {"trigger": "minecraft:inventory_changed",
                          "conditions": {"items": [{"items": [f"{NS}:{kind}_egg" for kind in ALL_KINDS if kind != "ender"]}]}}}),
    "hatch_dragon": ("find_egg", f"{NS}:frost_egg", "Hatchling", "Hatch a dragon egg", "task", None),
    "hatch_ender_dragon": ("hatch_dragon", "minecraft:dragon_egg", "The Dragon Reborn",
                           "Hatch an Ender Dragon by feeding the End's Dragon Egg chorus fruit", "challenge", None),
    "tame_dragon": ("root", "minecraft:lead", "Dragon Tamer", "Tame or hatch a dragon", "task",
                    {"tamed": {"trigger": "minecraft:tame_animal",
                               "conditions": {"entity": entity({"minecraft:entity_type": f"#{NS}:dragons"})}}}),
    "ride_dragon": ("tame_dragon", "minecraft:saddle", "Dragon Rider", "Saddle up and ride your grown dragon", "task",
                    {"rode": {"trigger": "minecraft:started_riding",
                              "conditions": {"player": entity({"minecraft:vehicle": {"minecraft:entity_type": f"#{NS}:dragons"}})}}}),
    "touch_the_sky": ("ride_dragon", "minecraft:elytra", "Touch the Sky", "Fly a dragon higher than y 256", "goal", None),
    "liberate_dragon": ("tame_dragon", "minecraft:iron_bars", "Liberator",
                        "Win over a pillager's dragon once you've conquered their sky outpost", "challenge", None),
    "stable_dragon": ("sky_village", "minecraft:saddle", "Stable Hand",
                      "Win over one of the dragons in a sky village's stable", "task", None),

    # Sky islands and airships
    "airship": ("root", f"{NS}:airship", "Up, Up and Away", "Climb aboard an airship", "task",
                {"boarded": {"trigger": "minecraft:started_riding",
                             "conditions": {"player": entity({"minecraft:vehicle": {"minecraft:entity_type": f"{NS}:airship"}})}}}),
    "sky_pirate": ("airship", "minecraft:crossbow", "Sky Pirate", "Take the helm of a captured pillager airship", "goal", None),

    # 1.2: more for dragons, Tiny Worlds and airships
    "dragon_armor": ("tame_dragon", f"{NS}:iron_dragon_armor", "Knight of the Sky", "Put armor on your dragon", "task", None),
    "netherite_dragon": ("dragon_armor", f"{NS}:netherite_dragon_armor", "Unbreakable", "Give your dragon netherite armor", "challenge", None),
    "whistle": ("tame_dragon", f"{NS}:dragon_whistle", "Here, Dragon!", "Call your dragons with a Dragon Whistle", "task", None),
    "green_thumb": ("tame_dragon", "minecraft:bone_meal", "Green Thumb", "Make plants grow with a Verdant dragon's breath", "task", None),
    "two_riders": ("ride_dragon", "minecraft:cake", "Room for Two", "Ride a dragon with a friend", "task", None),
    "all_dragons": ("tame_dragon", "minecraft:dragon_head", "Dragon Collector",
                    "Tame every kind of dragon: Ember, Frost, Storm, Verdant, Tide, Crystal, Shadow, Earth, Honey, Rainbow, Air and Ender",
                    "challenge", {element: {"trigger": "minecraft:tame_animal",
                                            "conditions": {"entity": entity({"minecraft:entity_type": f"{NS}:{element}_dragon"})}}
                    for element in DRAGON_KINDS}),
    "shrink_mob": ("shrink", f"{NS}:shrink_ray", "Honey, I Shrunk the Mobs", "Shrink a mob with a Shrink Ray", "task", None),
    "tiny_terror": ("shrink_mob", "minecraft:creeper_head", "Tiny Terror", "Shrink a creeper", "goal", None),
    "sculptor": ("carve_pixel", f"{NS}:pixel_chisel", "Sculptor", "Carve a pixel at full size with a Pixel Chisel", "task", None),
    "paint_the_sky": ("airship", "minecraft:light_blue_dye", "Paint the Sky", "Dye an airship's balloon", "task", None),
    "broadside": ("airship", f"{NS}:airship_cannon", "Broadside!", "Fire an airship's cannon", "task", None),
    "shot_down": ("broadside", "minecraft:fire_charge", "Shot Down", "Sink a pillager airship with cannon fire", "challenge", None),

    # 1.3: new dragons, saddlebags and beetles
    "saddlebags": ("ride_dragon", "minecraft:chest", "Packed for the Journey", "Give your dragon saddlebags", "task", None),
    "deep_dive": ("ride_dragon", "minecraft:heart_of_the_sea", "Deep Dive", "Ride a Tide dragon underwater", "goal", None),
    "crystal_glow": ("tame_dragon", "minecraft:amethyst_shard", "Shine Bright", "Make a mob glow with a Crystal dragon's breath", "task", None),
    "beetle_rider": ("shrink", "minecraft:saddle", "Beetle Rider", "Ride a rhino beetle while you're tiny", "goal", None),

    # 1.4: the Elder Dragon, dragon powers, scales and dragonflies
    "dragon_power": ("ride_dragon", "minecraft:blaze_powder", "Unleashed", "Use your dragon's special power", "task", None),
    "dragon_scale": ("tame_dragon", f"{NS}:dragon_scale", "Scale Collector", "Pick up a dragon scale", "task",
                     {"scale": {"trigger": "minecraft:inventory_changed", "conditions": {"items": [{"items": f"{NS}:dragon_scale"}]}}}),
    "dragonscale_armor": ("dragon_scale", f"{NS}:dragonscale_chestplate", "Scaled Up", "Wear a full set of dragonscale armor", "goal", None),
    "elder_awakens": ("root", f"{NS}:elder_scale", "The Elder Awakens", "Find a Sky Citadel and wake its Elder Dragon", "task", None),
    "elder_slayer": ("elder_awakens", f"{NS}:dragon_heart", "Dragonslayer", "Defeat the Elder Dragon", "challenge", None),
    "dragon_heart": ("elder_slayer", "minecraft:totem_of_undying", "Heart of a Dragon", "Give your dragon a Dragon Heart to make it an Elder",
                     "challenge", None),
    "elder_armor": ("elder_slayer", f"{NS}:elder_dragon_armor", "Ancient Armor", "Give your dragon Elder Dragon Armor", "goal", None),
    "dragonfly_rider": ("shrink", "minecraft:phantom_membrane", "Dragonfly Rider", "Fly a dragonfly while you're tiny", "goal", None),

    # 1.4, part two: Earth and Honey dragons, grasshoppers, fireflies, sky whales and the Elder Blade
    "tunnel_vision": ("tame_dragon", "minecraft:iron_pickaxe", "Tunnel Vision", "Dig through stone with an Earth dragon's breath", "task", None),
    "liquid_gold": ("tame_dragon", "minecraft:honey_bottle", "Liquid Gold", "Fill a beehive with a Honey dragon's breath", "task", None),
    "grasshopper_rider": ("shrink", "minecraft:wheat", "Leap of Faith", "Take a flying leap on a grasshopper while you're tiny", "goal", None),
    "firefly_jar": ("root", f"{NS}:firefly_jar", "Jar of Stars", "Catch fireflies in a glass bottle", "task", None),
    "sky_whale": ("root", "minecraft:cod", "Whale of a Time", "Ride on the back of a sky whale", "task", None),
    "whale_captain": ("sky_whale", "minecraft:saddle", "Captain of the Clouds", "Steer a saddled sky whale", "goal", None),
    # 1.4, part three: Rainbow and Air dragons, Dragon Wings, sky villages, whale calves and the Storm Leviathan
    "rainbow_sheep": ("tame_dragon", "minecraft:pink_wool", "Every Colour", "Turn a sheep a new colour with a Rainbow dragon's breath", "task", None),
    "gone_with_the_wind": ("dragon_power", "minecraft:wind_charge", "Gone with the Wind", "Fling foes sky-high with an Air dragon's Tornado",
                           "goal", None),
    "dragon_wings": ("dragon_scale", f"{NS}:dragon_wings", "Wings of a Dragon", "Glide on Dragon Wings", "goal", None),
    "sky_village": ("root", "minecraft:bell", "Village in the Clouds", "Find a sky village", "task", None),
    "whale_calf": ("sky_whale", "minecraft:salmon", "Little Whale", "Feed a fish to a sky whale calf", "task", None),
    "leviathan_sighted": ("sky_whale", "minecraft:lightning_rod", "Here Comes the Storm", "Meet the Storm Leviathan in a thunderstorm", "task", None),
    "storm_leviathan": ("leviathan_sighted", "minecraft:trident", "Leviathan Slayer", "Defeat the Storm Leviathan", "challenge", None),
    # The Overcloud
    "storm_eye": ("root", f"{NS}:storm_eye", "Eye of the Storm", "Get a Storm Eye, from the Storm Leviathan or made from Elder Scales",
                  "task", {"eye": {"trigger": "minecraft:inventory_changed", "conditions": {"items": [{"items": f"{NS}:storm_eye"}]}}}),
    "overcloud": ("storm_eye", f"{NS}:cloud", "Above the Storm", "Rise through the storm into the Overcloud", "goal", None),
    # 2.0: sixteen new dragons
    "wild_dragons": ("tame_dragon", f"{NS}:mushroom_egg", "Dragons of the Wild",
                     "Tame every dragon of the Overworld's wilds: Slime, Mushroom, Blossom, Iron, Bone, Jungle, Echo, Coral and Chameleon", "challenge",
                     {kind: {"trigger": "minecraft:tame_animal", "conditions": {"entity": entity({"minecraft:entity_type": f"{NS}:{kind}_dragon"})}}
                      for kind in WILD_KINDS}),
    "overcloud_dragons": ("overcloud", f"{NS}:star_egg", "Lords of the Overcloud",
                          "Tame every dragon of the Overcloud: Sun, Moon, Star, Aurora, Phoenix, Nimbus, Gold and Pearl", "challenge",
                          {kind: {"trigger": "minecraft:tame_animal", "conditions": {"entity": entity({"minecraft:entity_type": f"{NS}:{kind}_dragon"})}}
                           for kind in OVERCLOUD_KINDS}),
    "boing": ("tame_dragon", "minecraft:slime_ball", "Boing!", "Bounce a mob into the air with a Slime dragon", "task", None),
    "spring_fever": ("tame_dragon", "minecraft:pink_petals", "Spring Fever", "Make animals fall in love with a Blossom dragon's petals",
                     "task", None),
    "iron_ally": ("dragon_power", "minecraft:iron_block", "Iron Ally", "Call up an iron golem with an Iron dragon's power", "task", None),
    "bubble_trouble": ("tame_dragon", "minecraft:tube_coral", "Bubble Trouble", "Trap a mob in a bubble with a Coral dragon", "task", None),
    "sunbaked": ("tame_dragon", "minecraft:glass", "Sunbaked", "Bake sand into glass with a Sun dragon's breath", "task", None),
    "sweet_dreams": ("tame_dragon", "minecraft:red_bed", "Sweet Dreams", "Send a mob to sleep with a Moon dragon", "task", None),
    "cloud_builder": ("tame_dragon", f"{NS}:cloud", "Head in the Clouds", "Build clouds with a Nimbus dragon's breath", "task", None),
    "second_life": ("tame_dragon", "minecraft:totem_of_undying", "Second Life", "Be saved from death by your Phoenix dragon", "goal", None),
    "blink": ("dragon_power", "minecraft:ender_pearl", "Now You See Me", "Blink across the sky with a Pearl dragon's power", "task", None),
    "nether_dragons": ("tame_dragon", f"{NS}:magma_egg", "Dragons of the Nether",
                       "Tame every dragon of the Nether: Magma, Crimson, Warped, Soul, Basalt, Blaze and Ghast", "challenge",
                       {kind: {"trigger": "minecraft:tame_animal", "conditions": {"entity": entity({"minecraft:entity_type": f"{NS}:{kind}_dragon"})}}
                        for kind in NETHER_KINDS}),
    "end_dragons": ("tame_dragon", f"{NS}:void_egg", "Dragons of the End",
                    "Tame every dragon of the End: Void, Chorus, Shulker and Nebula", "challenge",
                    {kind: {"trigger": "minecraft:tame_animal", "conditions": {"entity": entity({"minecraft:entity_type": f"{NS}:{kind}_dragon"})}}
                     for kind in END_KINDS}),
    "proud_parents": ("tame_dragon", f"{NS}:verdant_egg", "Proud Parents",
                      "Feed two of your grown dragons their favourite food, and watch them lay an egg together", "task", None),
    "hybrid_egg": ("proud_parents", f"{NS}:steam_egg", "Something New",
                   "Have two dragons of different kinds lay a hybrid's egg", "goal", None),
    "hybrid_hatched": ("hybrid_egg", f"{NS}:plasma_egg", "Best of Both", "Hatch a hybrid dragon", "goal", None),
    "hybrid_dragons": ("hybrid_hatched", f"{NS}:galaxy_egg", "Dragon Breeder",
                       "Hatch or tame every hybrid: Steam, Obsidian, Typhoon, Plasma, Twilight, Geode, Galaxy, Wraith, Bramble and Nectar",
                       "challenge",
                       {kind: {"trigger": "minecraft:tame_animal", "conditions": {"entity": entity({"minecraft:entity_type": f"{NS}:{kind}_dragon"})}}
                        for kind in HYBRID_KINDS}),
    "lost_kingdom": ("overcloud", "minecraft:chiseled_quartz_block", "The Lost Kingdom", "Find the ruins of the Sky Kingdom, over the Overcloud",
                     "goal", None),
    "skyguard": ("lost_kingdom", f"{NS}:skyguard_blade", "Guard of the Sky", "Find the Skyguard Blade in the Sky Kingdom's ruins", "task",
                 {"blade": {"trigger": "minecraft:inventory_changed", "conditions": {"items": [{"items": f"{NS}:skyguard_blade"}]}}}),
    "cloudstrider": ("lost_kingdom", f"{NS}:cloudstrider_boots", "Walking on Air", "Find the Cloudstrider Boots in the Sky Kingdom's ruins", "task",
                     {"boots": {"trigger": "minecraft:inventory_changed", "conditions": {"items": [{"items": f"{NS}:cloudstrider_boots"}]}}}),
    "wyrm_awakened": ("lost_kingdom", f"{NS}:storm_altar", "The Storm Wakes", "Stand before the Sky Wyrm on its Storm Spire", "goal", None),
    "wyrmslayer": ("wyrm_awakened", f"{NS}:wyrm_crown", "Wyrmslayer", "Defeat the Sky Wyrm, the last foe of the Overcloud", "challenge", None),
    "dragon_leader": ("wyrmslayer", f"{NS}:wyrm_scale", "Leader of Dragons", "Wear the Wyrm Crown: every wild dragon will follow your lead", "goal",
                      None),
    "first_page": ("tame_dragon", f"{NS}:dragon_codex", "Field Notes", "Fill in a page of the Dragon Codex by meeting a dragon", "task", None),
    "dragon_scholar": ("first_page", "minecraft:enchanted_book", "Dragon Scholar",
                       "Fill in every page of the Dragon Codex: see all sixty-nine kinds of dragon", "challenge", None),
    "time_lord": ("tame_dragon", f"{NS}:time_clock", "Time Lord", "Stop time itself, with a Clockwork dragon or a Time Clock", "goal", None),
    "master_of_disguise": ("dragon_power", f"{NS}:chameleon_egg", "Master of Disguise",
                           "Disguise a Chameleon dragon as a different kind of dragon", "task", None),
    "elder_blade": ("elder_slayer", f"{NS}:elder_blade", "Elemental Edge", "Forge the Elder Blade from Elder Scales", "challenge",
                    {"blade": {"trigger": "minecraft:inventory_changed", "conditions": {"items": [{"items": f"{NS}:elder_blade"}]}}}),
}

# Advancements whose criteria must all be met, rather than any one of them.
# Advancements kept out of sight until they're earned: how to hatch an Ender dragon is a secret.
HIDDEN = {"hatch_ender_dragon"}

ALL_REQUIRED = {"all_dragons", "wild_dragons", "overcloud_dragons", "nether_dragons", "end_dragons", "hybrid_dragons"}


def advancement(key, parent, icon, title, description, frame, criteria):
    display = {
        "icon": {"id": icon},
        "title": {"translate": f"advancements.{NS}.{key}.title"},
        "description": {"translate": f"advancements.{NS}.{key}.description"},
    }
    if frame != "task":
        display["frame"] = frame
    if key in HIDDEN:
        display["hidden"] = True
    if parent is None:
        display.update(background=f"{NS}:gui/advancements/backgrounds/sky", show_toast=False, announce_to_chat=False)
    if criteria is None:
        criteria = {"done": {"trigger": "minecraft:impossible"}}
    requirements = [[name] for name in criteria] if key in ALL_REQUIRED else [list(criteria)]
    result = {"criteria": criteria, "display": display, "requirements": requirements}
    if parent is not None:
        result["parent"] = f"{NS}:{parent}"
    return result


def sky_background():
    """The advancement screen's tile (drawn by item_art): a deep evening sky with soft clouds, seamless when tiled."""
    return art.sky_backdrop()


# --- Loot ------------------------------------------------------------------------------------------------------


def item(name, weight=1, count=None, enchant=False):
    entry = {"type": "minecraft:item", "name": name if ":" in name else f"minecraft:{name}"}
    if weight != 1:
        entry["weight"] = weight
    if count:
        entry["modifier"] = {"type": "minecraft:set_count", "count": {"type": "minecraft:uniform", "min": count[0], "max": count[1]}}
    elif enchant:
        entry["modifier"] = {"type": "minecraft:enchant_randomly", "options": "#minecraft:on_random_loot"}
    return entry


def empty(weight):
    return {"type": "minecraft:empty", "weight": weight}


def pool(rolls, *entries):
    rolls = rolls if isinstance(rolls, int) else {"type": "minecraft:uniform", "min": rolls[0], "max": rolls[1]}
    return {"rolls": rolls, "entries": list(entries)}


def chest(name, *pools):
    return {"type": "minecraft:chest", "pools": list(pools), "random_sequence": f"{NS}:chests/{name}"}


LOOT = {
    # A ruined shrine on a wild island: travelling gear, a little treasure, and Tiny Worlds draughts.
    "sky_island": chest("sky_island",
        pool((3, 6),
             item("gold_ingot", 15, (2, 5)), item("iron_ingot", 15, (3, 7)), item("emerald", 8, (1, 4)),
             item("diamond", 4, (1, 2)), item("golden_apple", 6), item("feather", 10, (4, 10)), item("coal", 10, (4, 12)),
             item("bread", 10, (2, 5)), item(f"{NS}:shrinking_draught", 8, (1, 2)), item(f"{NS}:growth_draught", 5),
             item("saddle", 4), item("book", 4, enchant=True), item("name_tag", 3),
             item(f"{NS}:pixel_chisel", 4), item(f"{NS}:dragon_whistle", 3), item(f"{NS}:shrink_ray", 2)),
        pool(1, item(f"{NS}:airship"), empty(11))),
    # What a roost's dragon guards: gold above all, and always a saddle for whoever means to ride.
    "dragon_hoard": chest("dragon_hoard",
        pool((4, 7),
             item("gold_ingot", 20, (3, 8)), item("gold_nugget", 15, (6, 16)), item("raw_gold", 10, (2, 5)),
             item("emerald", 10, (2, 6)), item("diamond", 6, (1, 3)), item("golden_apple", 6), item("golden_carrot", 6, (2, 5)),
             item("lapis_lazuli", 8, (3, 9)), item("amethyst_shard", 8, (2, 6)), item("golden_horse_armor", 3),
             item("bone", 10, (2, 6)), item(f"{NS}:iron_dragon_armor", 4), item(f"{NS}:golden_dragon_armor", 3),
             item(f"{NS}:diamond_dragon_armor", 1)),
        pool(1, item("saddle")),
        pool(1, item("enchanted_golden_apple"), empty(12))),
    # An ocean island's sunken treasure, half buried at the bottom of its sea: a sailor's hoard, often a Heart of the Sea.
    "sunken_treasure": chest("sunken_treasure",
        pool((4, 7),
             item("gold_ingot", 12, (2, 6)), item("gold_nugget", 12, (4, 12)), item("emerald", 10, (2, 6)), item("diamond", 5, (1, 3)),
             item("iron_ingot", 10, (2, 6)), item("prismarine_shard", 12, (3, 9)), item("prismarine_crystals", 10, (2, 7)),
             item("nautilus_shell", 8, (1, 3)), item("cod", 6, (2, 6)), item("tropical_fish", 4, (1, 3)), item("sponge", 3, (1, 2)),
             item("compass", 3), item("book", 4, enchant=True), item("golden_apple", 4)),
        pool(1, item("heart_of_the_sea"), empty(2)),
        pool(1, item("trident"), empty(12)),
        pool(1, item("turtle_helmet"), empty(8))),
    # A sky outpost's lookout: pillager supplies, and sometimes a spare airship.
    "sky_outpost": chest("sky_outpost",
        pool(1, item("crossbow"), empty(1)),
        pool((2, 4),
             item("arrow", 10, (6, 16)), item("emerald", 8, (2, 5)), item("iron_ingot", 8, (2, 6)), item("coal", 8, (4, 12)),
             item("dark_oak_log", 5, (2, 4)), item("string", 8, (2, 6)), item("wheat", 6, (3, 7)), item("golden_apple", 3),
             item(f"{NS}:shrinking_draught", 2), item("saddle", 3)),
        pool(1, item(f"{NS}:airship"), empty(4)),
        pool(1, item(f"{NS}:airship_cannon"), empty(5)),
        pool(1, item("book", enchant=True), empty(3))),
    # The tack room of a sky village's dragon stable: riding gear, dragon food of every kind, and once in a while an egg.
    "dragon_stable": chest("dragon_stable",
        pool((4, 7),
             item("saddle", 12), item("lead", 10, (1, 3)), item("leather", 8, (2, 5)), item("wheat", 8, (4, 12)),
             item("hay_block", 6, (1, 3)), item("apple", 6, (2, 5)), item("cod", 6, (2, 6)), item("bone", 6, (2, 6)),
             item("slime_ball", 4, (2, 5)), item("gold_nugget", 4, (3, 9)), item("iron_nugget", 4, (3, 9)), item("cookie", 4, (2, 6)),
             item("glow_berries", 3, (2, 5)), item("melon_slice", 3, (2, 6)), item("snowball", 3, (2, 8)), item("blaze_powder", 2, (1, 3)),
             item(f"{NS}:dragon_scale", 4, (1, 3)), item(f"{NS}:iron_dragon_armor", 3), item(f"{NS}:golden_dragon_armor", 2),
             item(f"{NS}:dragon_whistle", 3)),
        pool(1, item(f"{NS}:dragon_codex"), empty(2)),
        pool(1, *[item(f"{NS}:{kind}_egg") for kind in DRAGON_KINDS + WILD_KINDS if kind != "ender"], empty(100))),
    # 2.2: the Sky Kingdom's ruins. Its chests: what was left behind, and in the throne room the last of the royal treasure,
    # with the map to the Storm Spire.
    "sky_ruins": chest("sky_ruins",
        pool((3, 6),
             item("gold_ingot", 12, (2, 6)), item("gold_nugget", 12, (4, 12)), item("emerald", 8, (2, 5)), item("quartz", 8, (4, 12)),
             item("book", 6, enchant=True), item("golden_apple", 4), item("name_tag", 3), item("saddle", 3), item("diamond", 3, (1, 2)),
             item("experience_bottle", 5, (2, 5)), item(f"{NS}:dragon_scale", 4, (1, 3)), item("golden_carrot", 5, (2, 5))),
        pool(1, item(f"{NS}:skyguard_blade"), item(f"{NS}:cloudstrider_boots"), empty(6)),
        pool(1, *[item(f"{NS}:{kind}_egg") for kind in OVERCLOUD_KINDS + MORE_OVERCLOUD_KINDS], empty(30))),
    "sky_ruins_throne": chest("sky_ruins_throne",
        pool(1, {"type": "minecraft:item", "name": "minecraft:filled_map", "modifier": [
            {"type": "minecraft:exploration_map", "decoration": "minecraft:red_x", "destination": f"#{NS}:on_wyrm_maps",
             "skip_existing_chunks": False, "zoom": 2, "search_radius": 80},
            {"type": "minecraft:set_name", "name": {"translate": f"item.{NS}.wyrm_map", "color": "aqua"}, "target": "item_name"},
            {"type": "minecraft:filtered", "item_filter": {"predicates": {"minecraft:map_id": {}}}, "on_fail": {"type": "minecraft:discard"}}]}),
        pool((4, 7),
             item("gold_block", 6, (1, 2)), item("diamond", 8, (2, 4)), item("emerald", 8, (3, 8)), item("golden_apple", 6, (1, 2)),
             item("book", 8, enchant=True), item("gold_ingot", 10, (4, 9))),
        pool(1, item(f"{NS}:skyguard_blade", 2), item(f"{NS}:cloudstrider_boots", 2), empty(1)),
        pool(1, item("enchanted_golden_apple"), empty(3)),
        pool(1, item(f"{NS}:dragon_heart"), empty(5))),
    # The chest beside a Storm Spire's altar.
    "storm_spire": chest("storm_spire",
        pool((4, 7),
             item("diamond", 8, (2, 5)), item("emerald", 8, (3, 8)), item("gold_ingot", 10, (4, 9)), item("book", 8, enchant=True),
             item("experience_bottle", 8, (4, 8)), item("golden_apple", 5, (1, 3)), item("prismarine_crystals", 5, (4, 10)),
             item("trident", 2, enchant=True), item(f"{NS}:dragon_scale", 6, (2, 5))),
        pool(1, *[item(f"{NS}:{kind}_egg") for kind in ("storm", "hail", "phantom", "nimbus", "eclipse")], empty(6)),
        pool(1, item(f"{NS}:storm_eye"), empty(2))),
    # The Elder Dragon's hoard in a Sky Citadel: the richest treasure in the sky.
    "sky_citadel": chest("sky_citadel",
        pool((5, 8),
             item("gold_ingot", 15, (4, 10)), item("diamond", 10, (2, 5)), item("emerald", 10, (3, 8)),
             item("golden_apple", 8, (1, 3)), item("netherite_scrap", 4, (1, 2)), item("experience_bottle", 8, (3, 8)),
             item("book", 8, enchant=True), item("diamond_sword", 3, enchant=True), item("diamond_chestplate", 3, enchant=True),
             item(f"{NS}:dragon_scale", 10, (2, 5)), item(f"{NS}:diamond_dragon_armor", 3), item(f"{NS}:netherite_dragon_armor", 1),
             item(f"{NS}:dragon_whistle", 3), item("saddle", 4)),
        pool(1, item("enchanted_golden_apple"), empty(4)),
        pool(1, item("elytra"), empty(9))),
}


def dump(path, data):
    path.parent.mkdir(parents=True, exist_ok=True)
    path.write_text(json.dumps(data, indent=2) + "\n")


def main():
    lang_path = ASSETS / "lang" / "en_us.json"
    lang = json.loads(lang_path.read_text())
    lang.update(TEXT)
    for key, lines in TOOLTIPS.items():
        for i, line in enumerate(lines, 1):
            lang[f"tooltip.{NS}.{key}.{i}"] = line

    for key, (parent, icon, title, description, frame, criteria) in ADVANCEMENTS.items():
        dump(DATA / "advancement" / f"{key}.json", advancement(key, parent, icon, title, description, frame, criteria))
        lang[f"advancements.{NS}.{key}.title"] = title
        lang[f"advancements.{NS}.{key}.description"] = description
    write_png(ASSETS / "textures" / "gui" / "advancements" / "backgrounds" / "sky.png", sky_background())

    for name, table in LOOT.items():
        dump(DATA / "loot_table" / "chests" / f"{name}.json", table)
    # Blocks that drop themselves: every dragon egg (mined with a pickaxe, carefully) and the Firefly Jar.
    for block in [f"{kind}_egg" for kind in ALL_KINDS if kind != "ender"] + ["firefly_jar"]:
        pool = {"rolls": 1, "entries": [{"type": "minecraft:item", "name": f"{NS}:{block}"}]}
        if block == "firefly_jar":
            pool["conditions"] = [{"condition": "minecraft:survives_explosion"}]
        dump(DATA / "loot_table" / "blocks" / f"{block}.json", {"type": "minecraft:block", "pools": [pool], "random_sequence": f"{NS}:blocks/{block}"})
    dump(DATA / "tags" / "entity_type" / "dragons.json", {"values": DRAGONS})
    # The Echo dragon's lairs: on cave floors in the Deep Dark (the feature type is registered in Dragons).
    dump(DATA / "worldgen" / "feature" / "echo_lair.json", {"type": f"{NS}:echo_lair"})
    dump(DATA / "worldgen" / "placed_feature" / "echo_lair.json", {"feature": f"{NS}:echo_lair", "placement": [
        {"type": "minecraft:rarity_filter", "chance": 5},
        {"type": "minecraft:in_square"},
        {"type": "minecraft:height_range", "height": {"type": "minecraft:uniform", "min_inclusive": {"above_bottom": 6},
                                                      "max_inclusive": {"absolute": 0}}},
        {"type": "minecraft:environment_scan", "direction_of_search": "down", "max_steps": 24,
         "target_condition": {"type": "minecraft:solid"},
         "allowed_search_condition": {"type": "minecraft:matching_block_tag", "tag": "minecraft:air"}},
        {"type": "minecraft:offset", "x": 0, "y": 1, "z": 0},
        {"type": "minecraft:biome"}]})

    # Sky villages (the structure type is registered in SkyVillages): far apart in the Overworld's sky, closer together over
    # the Overcloud. Built after the plants, so no ground plant ever lands on one.
    overcloud_biomes = [f"{NS}:{b}" for b in ("sunlit_meadows", "storm_heights", "crystal_reaches", "dragon_peaks")]
    for name, overcloud, biomes, spacing, separation, salt in (
            ("sky_village", False, ["#minecraft:is_overworld"], 34, 14, 1704321983),
            ("overcloud_village", True, overcloud_biomes, 20, 9, 1305527714)):
        dump(DATA / "tags" / "worldgen" / "biome" / "has_structure" / f"{name}.json", {"values": biomes})
        dump(DATA / "worldgen" / "structure" / f"{name}.json", {
            "type": f"{NS}:sky_village", "biomes": f"#{NS}:has_structure/{name}", "step": "top_layer_modification",
            "spawn_overrides": {}, "terrain_adaptation": "none", "overcloud": overcloud})
        dump(DATA / "worldgen" / "structure_set" / f"{name}s.json", {
            "structures": [{"structure": f"{NS}:{name}", "weight": 1}],
            "placement": {"type": "minecraft:random_spread", "spacing": spacing, "separation": separation, "salt": salt}})

    # 2.2: the Sky Kingdom's ruins float over every part of the Overcloud, rarer than its villages (the same structure type,
    # building ruins instead). Its throne room's map leads to the nearest Storm Spire.
    dump(DATA / "tags" / "worldgen" / "biome" / "has_structure" / "sky_ruins.json", {"values": overcloud_biomes})
    dump(DATA / "worldgen" / "structure" / "sky_ruins.json", {
        "type": f"{NS}:sky_village", "biomes": f"#{NS}:has_structure/sky_ruins", "step": "top_layer_modification",
        "spawn_overrides": {}, "terrain_adaptation": "none", "overcloud": True, "ruins": True})
    dump(DATA / "worldgen" / "structure_set" / "sky_ruins.json", {
        "structures": [{"structure": f"{NS}:sky_ruins", "weight": 1}],
        "placement": {"type": "minecraft:random_spread", "spacing": 36, "separation": 14, "salt": 2120511979,
                      "exclusion_zone": {"other_set": f"{NS}:overcloud_villages", "chunk_count": 7}}})
    dump(DATA / "tags" / "worldgen" / "structure" / "on_wyrm_maps.json", {"values": WYRM_MAP_TARGETS})
    # 2.2: the Storm Spires, where the Sky Wyrm coils: on the Overcloud's peaks and stormy heights, wherever there's land.
    dump(DATA / "tags" / "worldgen" / "biome" / "has_structure" / "storm_spire.json",
         {"values": [f"{NS}:dragon_peaks", f"{NS}:storm_heights"]})
    dump(DATA / "worldgen" / "structure" / "storm_spire.json", {
        "type": f"{NS}:storm_spire", "biomes": f"#{NS}:has_structure/storm_spire", "step": "surface_structures",
        "spawn_overrides": {}, "terrain_adaptation": "none"})
    dump(DATA / "worldgen" / "structure_set" / "storm_spires.json", {
        "structures": [{"structure": f"{NS}:storm_spire", "weight": 1}],
        "placement": {"type": "minecraft:random_spread", "spacing": 40, "separation": 16, "salt": 1843325471,
                      "exclusion_zone": {"other_set": f"{NS}:overcloud_villages", "chunk_count": 5}}})
    TEXT[f"item.{NS}.wyrm_map"] = "Wyrm Map"
    lang[f"item.{NS}.wyrm_map"] = "Wyrm Map"

    for kind in ("abyss", "glow", "dripstone"):
        dump(DATA / "worldgen" / "feature" / f"{kind}_lair.json", {"type": f"{NS}:{kind}_lair"})
    dump(DATA / "worldgen" / "placed_feature" / "abyss_lair.json", {"feature": f"{NS}:abyss_lair", "placement": [
        {"type": "minecraft:rarity_filter", "chance": 7},
        {"type": "minecraft:in_square"},
        {"type": "minecraft:heightmap", "heightmap": "OCEAN_FLOOR_WG"},
        {"type": "minecraft:biome"}]})
    for kind, chance in (("glow", 3), ("dripstone", 3)):
        dump(DATA / "worldgen" / "placed_feature" / f"{kind}_lair.json", {"feature": f"{NS}:{kind}_lair", "placement": [
            {"type": "minecraft:rarity_filter", "chance": chance},
            {"type": "minecraft:in_square"},
            {"type": "minecraft:height_range", "height": {"type": "minecraft:uniform", "min_inclusive": {"absolute": -50},
                                                          "max_inclusive": {"absolute": 40}}},
            {"type": "minecraft:environment_scan", "direction_of_search": "down", "max_steps": 24,
             "target_condition": {"type": "minecraft:solid"},
             "allowed_search_condition": {"type": "minecraft:matching_block_tag", "tag": "minecraft:air"}},
            {"type": "minecraft:offset", "x": 0, "y": 1, "z": 0},
            {"type": "minecraft:biome"}]})

    lang_path.write_text(json.dumps(dict(sorted(lang.items())), indent=2) + "\n")
    print(f"Wrote {len(ADVANCEMENTS)} advancements, {len(LOOT)} loot tables, the dragon tag and {len(lang)} lang entries")


if __name__ == "__main__":
    main()
