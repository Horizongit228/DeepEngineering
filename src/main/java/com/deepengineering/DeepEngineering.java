package com.deepengineering;

import java.util.LinkedHashMap;
import java.util.Map;
import net.fabricmc.api.ModInitializer;
import net.fabricmc.fabric.api.biome.v1.BiomeModifications;
import net.fabricmc.fabric.api.biome.v1.BiomeSelectors;
import net.fabricmc.fabric.api.itemgroup.v1.FabricItemGroup;
import net.minecraft.block.AbstractBlock;
import net.minecraft.block.Block;
import net.minecraft.block.Blocks;
import net.minecraft.block.entity.BlockEntityType;
import net.minecraft.item.BlockItem;
import net.minecraft.item.Item;
import net.minecraft.item.ItemGroup;
import net.minecraft.item.ItemStack;
import net.minecraft.registry.Registries;
import net.minecraft.registry.Registry;
import net.minecraft.registry.RegistryKey;
import net.minecraft.registry.RegistryKeys;
import net.minecraft.text.Text;
import net.minecraft.util.Identifier;
import net.minecraft.world.gen.GenerationStep;

public final class DeepEngineering implements ModInitializer {
    public static final String MOD_ID = "deep_engineering";
    public static final Map<String, Item> ITEMS = new LinkedHashMap<>();
    public static final Map<Item, Item> CRUSHING = new LinkedHashMap<>();
    public static final String[] METALS = {"tin", "lead", "silver", "tungsten"};
    public static MachineBlock BASIC_DRILL, ADVANCED_DRILL, CRUSHER;
    public static BlockEntityType<MachineEntity> MACHINE_TYPE;

    public static Identifier id(String path) { return Identifier.of(MOD_ID, path); }

    private static Item item(String name) {
        Item result = Registry.register(Registries.ITEM, id(name), new Item(new Item.Settings()));
        ITEMS.put(name, result);
        return result;
    }

    private static <T extends Block> T block(String name, T block) {
        Registry.register(Registries.BLOCK, id(name), block);
        ITEMS.put(name, Registry.register(Registries.ITEM, id(name), new BlockItem(block, new Item.Settings())));
        return block;
    }

    @Override public void onInitialize() {
        for (String metal : METALS) {
            Item raw = item("raw_" + metal);
            Item crushed = item("crushed_" + metal);
            item(metal + "_ingot");
            CRUSHING.put(raw, crushed);
            block(metal + "_ore", new Block(AbstractBlock.Settings.copy(Blocks.IRON_ORE)));
            block("deepslate_" + metal + "_ore", new Block(AbstractBlock.Settings.copy(Blocks.DEEPSLATE_IRON_ORE)));
            block(metal + "_block", new Block(AbstractBlock.Settings.copy(Blocks.IRON_BLOCK)));
            BiomeModifications.addFeature(BiomeSelectors.foundInOverworld(),
                GenerationStep.Feature.UNDERGROUND_ORES,
                RegistryKey.of(RegistryKeys.PLACED_FEATURE, id(metal + "_ore")));
        }
        item("bronze_ingot");
        item("bronze_plate");
        item("mechanical_gear");
        item("drill_head");
        item("hardened_drill_head");
        block("machine_casing", new Block(AbstractBlock.Settings.copy(Blocks.IRON_BLOCK)));
        BASIC_DRILL = block("basic_drill", machine());
        ADVANCED_DRILL = block("advanced_drill", machine());
        CRUSHER = block("ore_crusher", machine());
        MACHINE_TYPE = Registry.register(Registries.BLOCK_ENTITY_TYPE, id("machine"),
            BlockEntityType.Builder.create(MachineEntity::new, BASIC_DRILL, ADVANCED_DRILL, CRUSHER).build(null));
        Registry.register(Registries.ITEM_GROUP, RegistryKey.of(RegistryKeys.ITEM_GROUP, id("engineering")),
            FabricItemGroup.builder().displayName(Text.translatable("itemGroup.deep_engineering.engineering"))
                .icon(() -> new ItemStack(BASIC_DRILL))
                .entries((context, entries) -> ITEMS.values().forEach(entries::add)).build());
    }

    private static MachineBlock machine() {
        return new MachineBlock(AbstractBlock.Settings.copy(Blocks.IRON_BLOCK)
            .strength(4.0f, 8.0f).luminance(s -> s.get(MachineBlock.ACTIVE) ? 5 : 0));
    }
}
