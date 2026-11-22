package org.mesdag.portlib.diff;

import it.unimi.dsi.fastutil.objects.Object2ObjectOpenHashMap;
import net.minecraft.core.registries.Registries;
import net.minecraft.tags.TagKey;
import net.minecraft.tags.TagManager;
import net.minecraft.world.item.Item;
import net.minecraft.world.level.biome.Biome;
import net.minecraft.world.level.block.Block;
import net.minecraftforge.common.Tags;
import org.mesdag.portlib.wrapper.common.PortTags;

import java.util.Map;

@Diff
public class PortTagRedirector {
    private static final Map<String, Map<String, String>> MAPPING = new Object2ObjectOpenHashMap<>();
    private static final String BIOME = TagManager.getTagDir(Registries.BIOME);
    private static final String BLOCK = TagManager.getTagDir(Registries.BLOCK);
    private static final String ITEM = TagManager.getTagDir(Registries.ITEM);

    public static String getRedirect(String key, String common) {
        Map<String, String> map = MAPPING.get(key);
        if (map == null) return common;
        return map.getOrDefault(common, common);
    }

    private static <T> void add(String key, TagKey<T> forge, TagKey<T> common) {
        MAPPING.computeIfAbsent(key, k -> new Object2ObjectOpenHashMap<>())
                .put(common.location().getPath(), forge.location().getPath());
    }

    private static void biome(TagKey<Biome> forge, TagKey<Biome> common) {
        add(BIOME, forge, common);
    }

    private static void block(TagKey<Block> forge, TagKey<Block> common) {
        add(BLOCK, forge, common);
    }

    private static void item(TagKey<Item> forge, TagKey<Item> common) {
        add(ITEM, forge, common);
    }

    public static void init() {
        // 1.21.1 common (`c:`) tags -> 1.20.1 Forge (`forge:`) tags.
        // Only the path is redirected; the namespace is supplied by the caller.

        // Biomes
        biome(Tags.Biomes.IS_CONIFEROUS, PortTags.Biomes.IS_CONIFEROUS_TREE);
        biome(Tags.Biomes.IS_SNOWY, PortTags.Biomes.IS_SNOWY);
        biome(Tags.Biomes.IS_DESERT, PortTags.Biomes.IS_DESERT);
        biome(Tags.Biomes.IS_WATER, PortTags.Biomes.IS_AQUATIC);
        biome(Tags.Biomes.IS_UNDERGROUND, PortTags.Biomes.IS_UNDERGROUND);
        biome(Tags.Biomes.IS_LUSH, PortTags.Biomes.IS_LUSH);
        biome(Tags.Biomes.IS_SWAMP, PortTags.Biomes.IS_SWAMP);
        biome(Tags.Biomes.IS_COLD_OVERWORLD, PortTags.Biomes.IS_COLD_OVERWORLD);
        biome(Tags.Biomes.IS_MUSHROOM, PortTags.Biomes.IS_MUSHROOM);
        biome(Tags.Biomes.IS_PLAINS, PortTags.Biomes.IS_PLAINS);

        // Blocks
        block(Tags.Blocks.FENCES, PortTags.Blocks.FENCES);
        block(Tags.Blocks.FENCES_NETHER_BRICK, PortTags.Blocks.FENCES_NETHER_BRICK);
        block(Tags.Blocks.FENCES_WOODEN, PortTags.Blocks.FENCES_WOODEN);
        block(Tags.Blocks.FENCE_GATES, PortTags.Blocks.FENCE_GATES);
        block(Tags.Blocks.FENCE_GATES_WOODEN, PortTags.Blocks.FENCE_GATES_WOODEN);
        block(Tags.Blocks.GLASS, PortTags.Blocks.GLASS_BLOCKS);
        block(Tags.Blocks.GLASS_COLORLESS, PortTags.Blocks.GLASS_BLOCKS_COLORLESS);
        block(Tags.Blocks.GLASS_SILICA, PortTags.Blocks.GLASS_BLOCKS_CHEAP);
        block(Tags.Blocks.GLASS_TINTED, PortTags.Blocks.GLASS_BLOCKS_TINTED);
        block(Tags.Blocks.ORE_BEARING_GROUND_DEEPSLATE, PortTags.Blocks.ORE_BEARING_GROUND_DEEPSLATE);
        block(Tags.Blocks.ORE_BEARING_GROUND_NETHERRACK, PortTags.Blocks.ORE_BEARING_GROUND_NETHERRACK);
        block(Tags.Blocks.ORE_BEARING_GROUND_STONE, PortTags.Blocks.ORE_BEARING_GROUND_STONE);
        block(Tags.Blocks.ORE_RATES_DENSE, PortTags.Blocks.ORE_RATES_DENSE);
        block(Tags.Blocks.ORE_RATES_SINGULAR, PortTags.Blocks.ORE_RATES_SINGULAR);
        block(Tags.Blocks.ORE_RATES_SPARSE, PortTags.Blocks.ORE_RATES_SPARSE);
        block(Tags.Blocks.ORES, PortTags.Blocks.ORES);
        block(Tags.Blocks.ORES_COAL, PortTags.Blocks.ORES_COAL);
        block(Tags.Blocks.ORES_COPPER, PortTags.Blocks.ORES_COPPER);
        block(Tags.Blocks.ORES_DIAMOND, PortTags.Blocks.ORES_DIAMOND);
        block(Tags.Blocks.ORES_EMERALD, PortTags.Blocks.ORES_EMERALD);
        block(Tags.Blocks.ORES_GOLD, PortTags.Blocks.ORES_GOLD);
        block(Tags.Blocks.ORES_IRON, PortTags.Blocks.ORES_IRON);
        block(Tags.Blocks.ORES_LAPIS, PortTags.Blocks.ORES_LAPIS);
        block(Tags.Blocks.ORES_NETHERITE_SCRAP, PortTags.Blocks.ORES_NETHERITE_SCRAP);
        block(Tags.Blocks.ORES_QUARTZ, PortTags.Blocks.ORES_QUARTZ);
        block(Tags.Blocks.ORES_REDSTONE, PortTags.Blocks.ORES_REDSTONE);
        block(Tags.Blocks.ORES_IN_GROUND_DEEPSLATE, PortTags.Blocks.ORES_IN_GROUND_DEEPSLATE);
        block(Tags.Blocks.ORES_IN_GROUND_NETHERRACK, PortTags.Blocks.ORES_IN_GROUND_NETHERRACK);
        block(Tags.Blocks.ORES_IN_GROUND_STONE, PortTags.Blocks.ORES_IN_GROUND_STONE);
        block(Tags.Blocks.GRAVEL, PortTags.Blocks.GRAVELS);
        block(Tags.Blocks.SANDSTONE, PortTags.Blocks.SANDSTONE_BLOCKS);
        block(Tags.Blocks.STORAGE_BLOCKS, PortTags.Blocks.STORAGE_BLOCKS);
        block(Tags.Blocks.STORAGE_BLOCKS_COAL, PortTags.Blocks.STORAGE_BLOCKS_COAL);
        block(Tags.Blocks.STORAGE_BLOCKS_COPPER, PortTags.Blocks.STORAGE_BLOCKS_COPPER);
        block(Tags.Blocks.STORAGE_BLOCKS_DIAMOND, PortTags.Blocks.STORAGE_BLOCKS_DIAMOND);
        block(Tags.Blocks.STORAGE_BLOCKS_EMERALD, PortTags.Blocks.STORAGE_BLOCKS_EMERALD);
        block(Tags.Blocks.STORAGE_BLOCKS_GOLD, PortTags.Blocks.STORAGE_BLOCKS_GOLD);
        block(Tags.Blocks.STORAGE_BLOCKS_IRON, PortTags.Blocks.STORAGE_BLOCKS_IRON);
        block(Tags.Blocks.STORAGE_BLOCKS_LAPIS, PortTags.Blocks.STORAGE_BLOCKS_LAPIS);
        block(Tags.Blocks.STORAGE_BLOCKS_NETHERITE, PortTags.Blocks.STORAGE_BLOCKS_NETHERITE);
        block(Tags.Blocks.STORAGE_BLOCKS_RAW_COPPER, PortTags.Blocks.STORAGE_BLOCKS_RAW_COPPER);
        block(Tags.Blocks.STORAGE_BLOCKS_RAW_GOLD, PortTags.Blocks.STORAGE_BLOCKS_RAW_GOLD);
        block(Tags.Blocks.STORAGE_BLOCKS_RAW_IRON, PortTags.Blocks.STORAGE_BLOCKS_RAW_IRON);
        block(Tags.Blocks.STORAGE_BLOCKS_REDSTONE, PortTags.Blocks.STORAGE_BLOCKS_REDSTONE);
        block(Tags.Blocks.COBBLESTONE, PortTags.Blocks.COBBLESTONES);
        block(Tags.Blocks.COBBLESTONE_NORMAL, PortTags.Blocks.COBBLESTONES_NORMAL);
        block(Tags.Blocks.COBBLESTONE_INFESTED, PortTags.Blocks.COBBLESTONES_INFESTED);
        block(Tags.Blocks.COBBLESTONE_MOSSY, PortTags.Blocks.COBBLESTONES_MOSSY);
        block(Tags.Blocks.COBBLESTONE_DEEPSLATE, PortTags.Blocks.COBBLESTONES_DEEPSLATE);
        block(Tags.Blocks.CHESTS, PortTags.Blocks.CHESTS);
        block(Tags.Blocks.CHESTS_ENDER, PortTags.Blocks.CHESTS_ENDER);
        block(Tags.Blocks.CHESTS_TRAPPED, PortTags.Blocks.CHESTS_TRAPPED);
        block(Tags.Blocks.CHESTS_WOODEN, PortTags.Blocks.CHESTS_WOODEN);
        block(Tags.Blocks.SAND, PortTags.Blocks.SANDS);
        block(Tags.Blocks.SAND_COLORLESS, PortTags.Blocks.SANDS_COLORLESS);
        block(Tags.Blocks.SAND_RED, PortTags.Blocks.SANDS_RED);
        block(Tags.Blocks.STONE, PortTags.Blocks.STONES);
        block(Tags.Blocks.OBSIDIAN, PortTags.Blocks.OBSIDIANS);
        block(Tags.Blocks.OBSIDIAN, PortTags.Blocks.OBSIDIANS_NORMAL);

        // Items
        item(Tags.Items.TOOLS, PortTags.Items.TOOLS);
        item(Tags.Items.TOOLS_SHIELDS, PortTags.Items.TOOLS_SHIELD);
        item(Tags.Items.TOOLS_BOWS, PortTags.Items.TOOLS_BOW);
        item(Tags.Items.TOOLS_CROSSBOWS, PortTags.Items.TOOLS_CROSSBOW);
        item(Tags.Items.TOOLS_FISHING_RODS, PortTags.Items.TOOLS_FISHING_ROD);
        item(Tags.Items.TOOLS_TRIDENTS, PortTags.Items.TOOLS_SPEAR);
        item(Tags.Items.SHEARS, PortTags.Items.TOOLS_SHEAR);
        item(Tags.Items.ARMORS, PortTags.Items.ARMORS);
        item(Tags.Items.SEEDS, PortTags.Items.SEEDS);
        item(Tags.Items.SEEDS_BEETROOT, PortTags.Items.SEEDS_BEETROOT);
        item(Tags.Items.SEEDS_MELON, PortTags.Items.SEEDS_MELON);
        item(Tags.Items.SEEDS_PUMPKIN, PortTags.Items.SEEDS_PUMPKIN);
        item(Tags.Items.SEEDS_WHEAT, PortTags.Items.SEEDS_WHEAT);
        item(Tags.Items.GLASS, PortTags.Items.GLASS_BLOCKS);
        item(Tags.Items.GLASS_COLORLESS, PortTags.Items.GLASS_BLOCKS_COLORLESS);
        item(Tags.Items.GLASS_SILICA, PortTags.Items.GLASS_BLOCKS_CHEAP);
        item(Tags.Items.GLASS_TINTED, PortTags.Items.GLASS_BLOCKS_TINTED);
        item(Tags.Items.GRAVEL, PortTags.Items.GRAVELS);
        item(Tags.Items.STONE, PortTags.Items.STONES);
        item(Tags.Items.SAND, PortTags.Items.SANDS);
        item(Tags.Items.SAND_COLORLESS, PortTags.Items.SANDS_COLORLESS);
        item(Tags.Items.SAND_RED, PortTags.Items.SANDS_RED);
        item(Tags.Items.SANDSTONE, PortTags.Items.SANDSTONE_BLOCKS);
        item(Tags.Items.BONES, PortTags.Items.BONES);
        item(Tags.Items.INGOTS_BRICK, PortTags.Items.BRICKS_NORMAL);
        item(Tags.Items.INGOTS_NETHER_BRICK, PortTags.Items.BRICKS_NETHER);
        item(Tags.Items.CHESTS, PortTags.Items.CHESTS);
        item(Tags.Items.CHESTS_ENDER, PortTags.Items.CHESTS_ENDER);
        item(Tags.Items.CHESTS_TRAPPED, PortTags.Items.CHESTS_TRAPPED);
        item(Tags.Items.CHESTS_WOODEN, PortTags.Items.CHESTS_WOODEN);
        item(Tags.Items.CROPS, PortTags.Items.CROPS);
        item(Tags.Items.CROPS_BEETROOT, PortTags.Items.CROPS_BEETROOT);
        item(Tags.Items.CROPS_CARROT, PortTags.Items.CROPS_CARROT);
        item(Tags.Items.CROPS_NETHER_WART, PortTags.Items.CROPS_NETHER_WART);
        item(Tags.Items.CROPS_POTATO, PortTags.Items.CROPS_POTATO);
        item(Tags.Items.CROPS_WHEAT, PortTags.Items.CROPS_WHEAT);
        item(Tags.Items.DUSTS, PortTags.Items.DUSTS);
        item(Tags.Items.DUSTS_REDSTONE, PortTags.Items.DUSTS_REDSTONE);
        item(Tags.Items.DUSTS_GLOWSTONE, PortTags.Items.DUSTS_GLOWSTONE);
        item(Tags.Items.FENCE_GATES, PortTags.Items.FENCE_GATES);
        item(Tags.Items.FENCE_GATES_WOODEN, PortTags.Items.FENCE_GATES_WOODEN);
        item(Tags.Items.GEMS, PortTags.Items.GEMS);
        item(Tags.Items.GEMS_DIAMOND, PortTags.Items.GEMS_DIAMOND);
        item(Tags.Items.GEMS_EMERALD, PortTags.Items.GEMS_EMERALD);
        item(Tags.Items.GEMS_AMETHYST, PortTags.Items.GEMS_AMETHYST);
        item(Tags.Items.GEMS_LAPIS, PortTags.Items.GEMS_LAPIS);
        item(Tags.Items.GEMS_PRISMARINE, PortTags.Items.GEMS_PRISMARINE);
        item(Tags.Items.GEMS_QUARTZ, PortTags.Items.GEMS_QUARTZ);
        item(Tags.Items.INGOTS, PortTags.Items.INGOTS);
        item(Tags.Items.INGOTS_COPPER, PortTags.Items.INGOTS_COPPER);
        item(Tags.Items.INGOTS_GOLD, PortTags.Items.INGOTS_GOLD);
        item(Tags.Items.INGOTS_IRON, PortTags.Items.INGOTS_IRON);
        item(Tags.Items.INGOTS_NETHERITE, PortTags.Items.INGOTS_NETHERITE);
        item(Tags.Items.MUSHROOMS, PortTags.Items.MUSHROOMS);
        item(Tags.Items.NUGGETS, PortTags.Items.NUGGETS);
        item(Tags.Items.NUGGETS_GOLD, PortTags.Items.NUGGETS_GOLD);
        item(Tags.Items.NUGGETS_IRON, PortTags.Items.NUGGETS_IRON);
        item(Tags.Items.ORE_BEARING_GROUND_DEEPSLATE, PortTags.Items.ORE_BEARING_GROUND_DEEPSLATE);
        item(Tags.Items.ORE_BEARING_GROUND_NETHERRACK, PortTags.Items.ORE_BEARING_GROUND_NETHERRACK);
        item(Tags.Items.ORE_BEARING_GROUND_STONE, PortTags.Items.ORE_BEARING_GROUND_STONE);
        item(Tags.Items.ORE_RATES_DENSE, PortTags.Items.ORE_RATES_DENSE);
        item(Tags.Items.ORE_RATES_SINGULAR, PortTags.Items.ORE_RATES_SINGULAR);
        item(Tags.Items.ORE_RATES_SPARSE, PortTags.Items.ORE_RATES_SPARSE);
        item(Tags.Items.ORES, PortTags.Items.ORES);
        item(Tags.Items.ORES_COAL, PortTags.Items.ORES_COAL);
        item(Tags.Items.ORES_COPPER, PortTags.Items.ORES_COPPER);
        item(Tags.Items.ORES_DIAMOND, PortTags.Items.ORES_DIAMOND);
        item(Tags.Items.ORES_EMERALD, PortTags.Items.ORES_EMERALD);
        item(Tags.Items.ORES_GOLD, PortTags.Items.ORES_GOLD);
        item(Tags.Items.ORES_IRON, PortTags.Items.ORES_IRON);
        item(Tags.Items.ORES_LAPIS, PortTags.Items.ORES_LAPIS);
        item(Tags.Items.ORES_NETHERITE_SCRAP, PortTags.Items.ORES_NETHERITE_SCRAP);
        item(Tags.Items.ORES_QUARTZ, PortTags.Items.ORES_QUARTZ);
        item(Tags.Items.ORES_REDSTONE, PortTags.Items.ORES_REDSTONE);
        item(Tags.Items.ORES_IN_GROUND_DEEPSLATE, PortTags.Items.ORES_IN_GROUND_DEEPSLATE);
        item(Tags.Items.ORES_IN_GROUND_NETHERRACK, PortTags.Items.ORES_IN_GROUND_NETHERRACK);
        item(Tags.Items.ORES_IN_GROUND_STONE, PortTags.Items.ORES_IN_GROUND_STONE);
        item(Tags.Items.OBSIDIAN, PortTags.Items.OBSIDIANS);
        item(Tags.Items.OBSIDIAN, PortTags.Items.OBSIDIANS_NORMAL);
        item(Tags.Items.RAW_MATERIALS, PortTags.Items.RAW_MATERIALS);
        item(Tags.Items.RAW_MATERIALS_COPPER, PortTags.Items.RAW_MATERIALS_COPPER);
        item(Tags.Items.RAW_MATERIALS_GOLD, PortTags.Items.RAW_MATERIALS_GOLD);
        item(Tags.Items.RAW_MATERIALS_IRON, PortTags.Items.RAW_MATERIALS_IRON);
        item(Tags.Items.STORAGE_BLOCKS, PortTags.Items.STORAGE_BLOCKS);
        item(Tags.Items.STORAGE_BLOCKS_COAL, PortTags.Items.STORAGE_BLOCKS_COAL);
        item(Tags.Items.STORAGE_BLOCKS_COPPER, PortTags.Items.STORAGE_BLOCKS_COPPER);
        item(Tags.Items.STORAGE_BLOCKS_DIAMOND, PortTags.Items.STORAGE_BLOCKS_DIAMOND);
        item(Tags.Items.STORAGE_BLOCKS_EMERALD, PortTags.Items.STORAGE_BLOCKS_EMERALD);
        item(Tags.Items.STORAGE_BLOCKS_GOLD, PortTags.Items.STORAGE_BLOCKS_GOLD);
        item(Tags.Items.STORAGE_BLOCKS_IRON, PortTags.Items.STORAGE_BLOCKS_IRON);
        item(Tags.Items.STORAGE_BLOCKS_LAPIS, PortTags.Items.STORAGE_BLOCKS_LAPIS);
        item(Tags.Items.STORAGE_BLOCKS_NETHERITE, PortTags.Items.STORAGE_BLOCKS_NETHERITE);
        item(Tags.Items.STORAGE_BLOCKS_RAW_COPPER, PortTags.Items.STORAGE_BLOCKS_RAW_COPPER);
        item(Tags.Items.STORAGE_BLOCKS_RAW_GOLD, PortTags.Items.STORAGE_BLOCKS_RAW_GOLD);
        item(Tags.Items.STORAGE_BLOCKS_RAW_IRON, PortTags.Items.STORAGE_BLOCKS_RAW_IRON);
        item(Tags.Items.STORAGE_BLOCKS_REDSTONE, PortTags.Items.STORAGE_BLOCKS_REDSTONE);
        item(Tags.Items.COBBLESTONE, PortTags.Items.COBBLESTONES);
        item(Tags.Items.COBBLESTONE_NORMAL, PortTags.Items.COBBLESTONES_NORMAL);
        item(Tags.Items.COBBLESTONE_INFESTED, PortTags.Items.COBBLESTONES_INFESTED);
        item(Tags.Items.COBBLESTONE_MOSSY, PortTags.Items.COBBLESTONES_MOSSY);
        item(Tags.Items.COBBLESTONE_DEEPSLATE, PortTags.Items.COBBLESTONES_DEEPSLATE);
    }
}
