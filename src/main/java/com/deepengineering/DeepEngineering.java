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
    public static MachineBlock BASIC_DRILL, ADVANCED_DRILL, CRUSHER, SHAFT_SINKER;
    public static IndustrialTntBlock QUARRY_TNT, HEAVY_TNT, DEEP_TNT, LIGHT_CHARGE, MINING_CHARGE, DEEP_CHARGE;
    public static BlockEntityType<MachineEntity> MACHINE_TYPE;
    public static IndustryBlock MINI_QUARRY, INDUSTRIAL_QUARRY, MEGA_QUARRY, QUARRY_DEPOT, INDUSTRIAL_SILO;
    public static PipeBlock ITEM_PIPE, EXTRACTION_PIPE, EXPRESS_PIPE, FLUID_PIPE, POWER_PIPE;
    public static UtilityBlock COAL_GENERATOR, FLUID_PUMP, FLUID_TANK;
    public static BlockEntityType<UtilityEntity> UTILITY_TYPE;
    public static Block QUARRY_MARKER, QUARRY_HEAD;
    public static BlockEntityType<IndustryEntity> INDUSTRY_TYPE;
    public static BlockEntityType<PipeEntity> PIPE_TYPE;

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
        SHAFT_SINKER = block("shaft_sinker", machine());
        QUARRY_TNT = explosive("quarry_tnt", 4.5f, 60, false);
        HEAVY_TNT = explosive("heavy_tnt", 7.0f, 80, false);
        DEEP_TNT = explosive("deep_tnt", 9.5f, 100, false);
        LIGHT_CHARGE = explosive("light_charge", 3.0f, 40, true);
        MINING_CHARGE = explosive("mining_charge", 4.5f, 50, true);
        DEEP_CHARGE = explosive("deep_charge", 6.0f, 60, true);
        MACHINE_TYPE = Registry.register(Registries.BLOCK_ENTITY_TYPE, id("machine"),
            BlockEntityType.Builder.create(MachineEntity::new, BASIC_DRILL, ADVANCED_DRILL, CRUSHER, SHAFT_SINKER).build(null));
        blueprint("basic_drill_blueprint", BASIC_DRILL);
        blueprint("advanced_drill_blueprint", ADVANCED_DRILL);
        blueprint("crusher_blueprint", CRUSHER);
        blueprint("shaft_blueprint", SHAFT_SINKER);
        MINI_QUARRY = block("mini_quarry", industry());
        INDUSTRIAL_QUARRY = block("industrial_quarry", industry());
        MEGA_QUARRY = block("mega_quarry", industry());
        QUARRY_DEPOT = block("quarry_depot", industry());
        INDUSTRIAL_SILO = block("industrial_silo", industry());
        INDUSTRY_TYPE = Registry.register(Registries.BLOCK_ENTITY_TYPE, id("industry"),
            BlockEntityType.Builder.create(IndustryEntity::new, MINI_QUARRY, INDUSTRIAL_QUARRY, MEGA_QUARRY, QUARRY_DEPOT, INDUSTRIAL_SILO).build(null));
        ITEM_PIPE = block("item_pipe", pipe());
        EXTRACTION_PIPE = block("extraction_pipe", pipe());
        EXPRESS_PIPE = block("express_pipe", pipe());
        FLUID_PIPE = block("fluid_pipe", pipe());
        POWER_PIPE = block("power_pipe", pipe());
        PIPE_TYPE = Registry.register(Registries.BLOCK_ENTITY_TYPE, id("pipe"),
            BlockEntityType.Builder.create(PipeEntity::new, ITEM_PIPE, EXTRACTION_PIPE, EXPRESS_PIPE, FLUID_PIPE, POWER_PIPE).build(null));
        COAL_GENERATOR = block("coal_generator", utility());
        FLUID_PUMP = block("fluid_pump", utility());
        FLUID_TANK = block("fluid_tank", utility());
        UTILITY_TYPE = Registry.register(Registries.BLOCK_ENTITY_TYPE, id("utility"),
            BlockEntityType.Builder.create(UtilityEntity::new, COAL_GENERATOR, FLUID_PUMP, FLUID_TANK).build(null));
        QUARRY_HEAD = Registry.register(Registries.BLOCK, id("quarry_head"), new Block(AbstractBlock.Settings.copy(Blocks.IRON_BLOCK).nonOpaque()));
        Compatibility.register();
        QUARRY_MARKER = block("quarry_marker", new Block(AbstractBlock.Settings.copy(Blocks.IRON_BLOCK).luminance(s -> 8)));
        ITEMS.put("survey_tool", Registry.register(Registries.ITEM, id("survey_tool"), new SurveyItem(new Item.Settings().maxCount(1))));
        Registry.register(Registries.FEATURE, id("terraced_quarry"), new TerracedQuarryFeature());
        BiomeModifications.addFeature(BiomeSelectors.includeByKey(net.minecraft.world.biome.BiomeKeys.PLAINS,
            net.minecraft.world.biome.BiomeKeys.SUNFLOWER_PLAINS, net.minecraft.world.biome.BiomeKeys.MEADOW,
            net.minecraft.world.biome.BiomeKeys.SAVANNA, net.minecraft.world.biome.BiomeKeys.STONY_PEAKS),
            GenerationStep.Feature.LOCAL_MODIFICATIONS,
            RegistryKey.of(RegistryKeys.PLACED_FEATURE, id("terraced_quarry")));
        Registry.register(Registries.ITEM_GROUP, RegistryKey.of(RegistryKeys.ITEM_GROUP, id("engineering")),
            FabricItemGroup.builder().displayName(Text.translatable("itemGroup.deep_engineering.engineering"))
                .icon(() -> new ItemStack(BASIC_DRILL))
                .entries((context, entries) -> ITEMS.values().forEach(entries::add)).build());
    }

    private static IndustryBlock industry() {
        return new IndustryBlock(AbstractBlock.Settings.copy(Blocks.IRON_BLOCK).strength(5.0f, 10.0f)
            .luminance(s -> s.get(IndustryBlock.ACTIVE) ? 5 : 0));
    }
    private static UtilityBlock utility() {
        return new UtilityBlock(AbstractBlock.Settings.copy(Blocks.IRON_BLOCK).strength(4.0f,8.0f)
            .luminance(s -> s.get(UtilityBlock.ACTIVE) ? 5 : 0));
    }
    private static PipeBlock pipe() {
        return new PipeBlock(AbstractBlock.Settings.copy(Blocks.GLASS).strength(1.5f).nonOpaque());
    }

    private static void blueprint(String name, MachineBlock machine) {
        ITEMS.put(name, Registry.register(Registries.ITEM, id(name),
            new BlueprintItem(new Item.Settings().maxCount(16), machine)));
    }

    private static IndustrialTntBlock explosive(String name, float power, int fuse, boolean small) {
        AbstractBlock.Settings settings = AbstractBlock.Settings.copy(Blocks.TNT)
            .nonOpaque().luminance(s -> s.get(IndustrialTntBlock.LIT) ? 9 : 0);
        return block(name, new IndustrialTntBlock(settings, power, fuse, small));
    }

    private static MachineBlock machine() {
        return new MachineBlock(AbstractBlock.Settings.copy(Blocks.IRON_BLOCK)
            .strength(4.0f, 8.0f).luminance(s -> s.get(MachineBlock.ACTIVE) ? 5 : 0));
    }
}
