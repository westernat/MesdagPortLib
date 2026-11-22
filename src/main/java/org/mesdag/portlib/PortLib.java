package org.mesdag.portlib;

import com.google.common.base.Supplier;
import com.mojang.serialization.Codec;
import net.minecraft.core.registries.Registries;
import net.minecraft.resources.ResourceLocation;
import net.minecraft.world.entity.EntityType;
import net.minecraft.world.entity.LivingEntity;
import net.minecraft.world.entity.ai.attributes.Attribute;
import net.minecraft.world.entity.ai.attributes.Attributes;
import net.minecraft.world.entity.ai.attributes.RangedAttribute;
import net.minecraft.world.item.CreativeModeTabs;
import net.minecraft.world.item.Item;
import net.minecraft.world.level.block.*;
import net.minecraft.world.level.block.state.BlockBehaviour;
import net.minecraftforge.common.loot.IGlobalLootModifier;
import net.minecraftforge.common.world.BiomeModifier;
import net.minecraftforge.event.BuildCreativeModeTabContentsEvent;
import net.minecraftforge.event.entity.EntityAttributeModificationEvent;
import net.minecraftforge.eventbus.api.IEventBus;
import net.minecraftforge.fml.common.Mod;
import net.minecraftforge.fml.javafmlmod.FMLJavaModLoadingContext;
import net.minecraftforge.registries.DeferredRegister;
import net.minecraftforge.registries.ForgeRegistries;
import net.minecraftforge.registries.RegistryObject;
import org.jetbrains.annotations.ApiStatus;
import org.mesdag.portlib.datamap.PortDataMapType;
import org.mesdag.portlib.datamap.builtin.PortCompostable;
import org.mesdag.portlib.datamap.builtin.PortFurnaceFuel;
import org.mesdag.portlib.diff.PortAdvancedAddEntityPayload;
import org.mesdag.portlib.diff.PortRegistries;
import org.mesdag.portlib.diff.PortSyncEffectParticlesS2C;
import org.mesdag.portlib.diff.PortTagRedirector;
import org.mesdag.portlib.diff.attachment.PortAttachmentInternals;
import org.mesdag.portlib.diff.attachment.PortAttachmentSync;
import org.mesdag.portlib.diff.attachment.PortSyncAttachmentsPayload;
import org.mesdag.portlib.diff.datamap.PortDataMapLoader;
import org.mesdag.portlib.event.PortEventHandler;
import org.mesdag.portlib.event.PortEventHooks;
import org.mesdag.portlib.event.network.PortRegisterPayloadHandlersEvent;
import org.mesdag.portlib.event.other.PortModifyDefaultComponentsEvent;
import org.mesdag.portlib.event.registries.PortRegisterDataMapTypesEvent;
import org.mesdag.portlib.loot.PortAddTableLootModifier;
import org.mesdag.portlib.network.PortNetworkHandler;
import org.mesdag.portlib.network.config.PortConfigurationFinishedPayload;
import org.mesdag.portlib.network.config.PortConfigurationFragmentPayload;
import org.mesdag.portlib.registries.*;
import org.mesdag.portlib.wrapper.PortEnvironment;
import org.mesdag.portlib.wrapper.common.PortBooleanAttribute;
import org.mesdag.portlib.wrapper.common.extensions.IPortAttributeExtension;
import org.mesdag.portlib.wrapper.common.extensions.IPortSoundTypeExtension;
import org.mesdag.portlib.wrapper.common.world.PortAddCarversBiomeModifier;
import org.mesdag.portlib.wrapper.sounds.PortSoundEvents;
import org.slf4j.Logger;
import org.slf4j.LoggerFactory;

@Mod(PortLib.MODID)
public class PortLib {
    public static final String MODID = "portlib";
    public static final Logger LOGGER = LoggerFactory.getLogger("PortLib");
    public static final boolean SINYTRA_CONNECTOR_LOADED = PortEnvironment.isModLoaded("connectormod");
    private static PortNetworkHandler NETWORK_HANDLER;

    private static final PortAttributeRegistration ATTRIBUTES = PortRegisterHandler.attribute(MODID);
    public static final PortRegistryEntry<Attribute, RangedAttribute> BLOCK_BREAK_SPEED = ATTRIBUTES.register(
            "player.block_break_speed",
            () -> new RangedAttribute("attribute.name.player.block_break_speed", 1.0, 0.0, 1024.0),
            maker -> maker.setSyncable(true)
    );
    public static final PortRegistryEntry<Attribute, RangedAttribute> BURNING_TIME = ATTRIBUTES.register(
            "generic.burning_time",
            () -> new RangedAttribute("attribute.name.generic.burning_time", 1.0, 0.0, 1024.0),
            maker -> maker.setSyncable(true).setSentiment(IPortAttributeExtension.Sentiment.NEGATIVE)
    );
    public static final PortRegistryEntry<Attribute, RangedAttribute> EXPLOSION_KNOCKBACK_RESISTANCE = ATTRIBUTES.register(
            "generic.explosion_knockback_resistance",
            () -> new RangedAttribute("attribute.name.generic.explosion_knockback_resistance", 0.0, 0.0, 1.0),
            maker -> maker.setSyncable(true)
    );
    public static final PortRegistryEntry<Attribute, RangedAttribute> FALL_DAMAGE_MULTIPLIER = ATTRIBUTES.register(
            "generic.fall_damage_multiplier",
            () -> new RangedAttribute("attribute.name.generic.fall_damage_multiplier", 1.0, 0.0, 100.0),
            maker -> maker.setSyncable(true).setSentiment(IPortAttributeExtension.Sentiment.NEGATIVE)
    );
    public static final PortRegistryEntry<Attribute, RangedAttribute> JUMP_STRENGTH_1211 = ATTRIBUTES.register(
            "generic.jump_strength",
            () -> new RangedAttribute("attribute.name.generic.jump_strength", 0.42F, 0.0, 32.0),
            maker -> maker.setSyncable(true)
    );
    public static final PortRegistryEntry<Attribute, RangedAttribute> MAX_ABSORPTION = ATTRIBUTES.register(
            "generic.max_absorption",
            () -> new RangedAttribute("attribute.name.generic.max_absorption", 0.0, 0.0, 2048.0),
            maker -> maker.setSyncable(true)
    );
    public static final PortRegistryEntry<Attribute, RangedAttribute> MINING_EFFICIENCY = ATTRIBUTES.register(
            "player.mining_efficiency",
            () -> new RangedAttribute("attribute.name.player.mining_efficiency", 0.0, 0.0, 1024.0),
            maker -> maker.setSyncable(true)
    );
    public static final PortRegistryEntry<Attribute, RangedAttribute> MOVEMENT_EFFICIENCY = ATTRIBUTES.register(
            "generic.movement_efficiency",
            () -> new RangedAttribute("attribute.name.generic.movement_efficiency", 0.0, 0.0, 1.0),
            maker -> maker.setSyncable(true)
    );
    public static final PortRegistryEntry<Attribute, RangedAttribute> OXYGEN_BONUS = ATTRIBUTES.register(
            "generic.oxygen_bonus",
            () -> new RangedAttribute("attribute.name.generic.oxygen_bonus", 0.0, 0.0, 1024.0),
            maker -> maker.setSyncable(true)
    );
    public static final PortRegistryEntry<Attribute, RangedAttribute> SAFE_FALL_DISTANCE = ATTRIBUTES.register(
            "generic.safe_fall_distance",
            () -> new RangedAttribute("attribute.name.generic.safe_fall_distance", 3.0, -1024.0, 1024.0),
            maker -> maker.setSyncable(true)
    );
    public static final PortRegistryEntry<Attribute, RangedAttribute> SCALE = ATTRIBUTES.register(
            "generic.scale",
            () -> new RangedAttribute("attribute.name.generic.scale", 1.0, 0.0625, 16.0),
            maker -> maker.setSyncable(true).setSentiment(IPortAttributeExtension.Sentiment.NEUTRAL)
    );
    public static final PortRegistryEntry<Attribute, RangedAttribute> SNEAKING_SPEED = ATTRIBUTES.register(
            "player.sneaking_speed",
            () -> new RangedAttribute("attribute.name.player.sneaking_speed", 0.3, 0.0, 1.0),
            maker -> maker.setSyncable(true)
    );
    public static final PortRegistryEntry<Attribute, RangedAttribute> SUBMERGED_MINING_SPEED = ATTRIBUTES.register(
            "player.submerged_mining_speed",
            () -> new RangedAttribute("attribute.name.player.submerged_mining_speed", 0.2, 0.0, 20.0),
            maker -> maker.setSyncable(true)
    );
    public static final PortRegistryEntry<Attribute, RangedAttribute> SWEEPING_DAMAGE_RATIO = ATTRIBUTES.register(
            "player.sweeping_damage_ratio",
            () -> new RangedAttribute("attribute.name.player.sweeping_damage_ratio", 0.0, 0.0, 1.0),
            maker -> maker.setSyncable(true)
    );
    public static final PortRegistryEntry<Attribute, RangedAttribute> WATER_MOVEMENT_EFFICIENCY = ATTRIBUTES.register(
            "generic.water_movement_efficiency",
            () -> new RangedAttribute("attribute.name.generic.water_movement_efficiency", 0.0, 0.0, 1.0),
            maker -> maker.setSyncable(true)
    );
    public static final PortRegistryEntry<Attribute, PortBooleanAttribute> CREATIVE_FLIGHT = ATTRIBUTES.register(
            "player.creative_flight",
            () -> new PortBooleanAttribute("attribute.name.player.creative_flight", false),
            maker -> maker.setSyncable(true)
    );

    private static final DeferredRegister<Codec<? extends IGlobalLootModifier>> GLOBAL_LOOT_MODIFIERS = DeferredRegister.create(ForgeRegistries.Keys.GLOBAL_LOOT_MODIFIER_SERIALIZERS, MODID);
    public static final RegistryObject<Codec<PortAddTableLootModifier>> ADD_TABLE_LOOT_MODIFIER = GLOBAL_LOOT_MODIFIERS.register("add_table", () -> PortAddTableLootModifier.CODEC);

    public static final PortDataMapType<Item, PortCompostable> COMPOSTABLES = PortDataMapType.builder(
            asResource("compostables"),
            Registries.ITEM,
            PortCompostable.CODEC
    ).synced(PortCompostable.CHANCE_CODEC, false).build();
    public static final PortDataMapType<Item, PortFurnaceFuel> FURNACE_FUELS = PortDataMapType.builder(asResource("furnace_fuels"), Registries.ITEM, PortFurnaceFuel.CODEC).synced(PortFurnaceFuel.BURN_TIME_CODEC, false).build();

    private static final DeferredRegister<Codec<? extends BiomeModifier>> BIOME_MODIFIER_SERIALIZERS = DeferredRegister.create(ForgeRegistries.Keys.BIOME_MODIFIER_SERIALIZERS, MODID);
    public static final RegistryObject<Codec<PortAddCarversBiomeModifier>> ADD_CARVERS_BIOME_MODIFIER_TYPE = BIOME_MODIFIER_SERIALIZERS.register("add_carvers", () -> PortAddCarversBiomeModifier.CODEC);

    @ApiStatus.Internal
    public static final PortBlockRegistration BLOCKS = PortRegisterHandler.block(MODID);
    private static final PortItemRegistration ITEMS = PortRegisterHandler.item(MODID);
    public static final PortDeferredBlock<SlabBlock> TUFF_SLAB = registerBlock("tuff_slab", () -> new SlabBlock(BlockBehaviour.Properties.copy(Blocks.TUFF)));
    public static final PortDeferredBlock<StairBlock> TUFF_STAIRS = registerBlock("tuff_stairs", () -> new StairBlock(Blocks.TUFF::defaultBlockState, BlockBehaviour.Properties.copy(Blocks.TUFF)));
    public static final PortDeferredBlock<WallBlock> TUFF_WALL = registerBlock("tuff_wall", () -> new WallBlock(BlockBehaviour.Properties.copy(Blocks.TUFF).forceSolidOn()));
    public static final PortDeferredBlock<Block> POLISHED_TUFF = registerBlock("polished_tuff", () -> new Block(BlockBehaviour.Properties.copy(Blocks.TUFF).sound(IPortSoundTypeExtension.POLISHED_TUFF)));
    public static final PortDeferredBlock<SlabBlock> POLISHED_TUFF_SLAB = registerBlock("polished_tuff_slab", () -> new SlabBlock(BlockBehaviour.Properties.copy(Blocks.TUFF).sound(IPortSoundTypeExtension.POLISHED_TUFF)));
    public static final PortDeferredBlock<StairBlock> POLISHED_TUFF_STAIRS = registerBlock("polished_tuff_stairs", () -> new StairBlock(() -> POLISHED_TUFF.get().defaultBlockState(), BlockBehaviour.Properties.copy(Blocks.TUFF).sound(IPortSoundTypeExtension.POLISHED_TUFF)));
    public static final PortDeferredBlock<WallBlock> POLISHED_TUFF_WALL = registerBlock("polished_tuff_wall", () -> new WallBlock(BlockBehaviour.Properties.copy(Blocks.TUFF).sound(IPortSoundTypeExtension.POLISHED_TUFF).forceSolidOn()));
    public static final PortDeferredBlock<Block> CHISELED_TUFF = registerBlock("chiseled_tuff", () -> new Block(BlockBehaviour.Properties.copy(Blocks.TUFF)));
    public static final PortDeferredBlock<Block> TUFF_BRICKS = registerBlock("tuff_bricks", () -> new Block(BlockBehaviour.Properties.copy(Blocks.TUFF).sound(IPortSoundTypeExtension.TUFF_BRICKS)));
    public static final PortDeferredBlock<SlabBlock> TUFF_BRICK_SLAB = registerBlock("tuff_brick_slab", () -> new SlabBlock(BlockBehaviour.Properties.copy(Blocks.TUFF).sound(IPortSoundTypeExtension.TUFF_BRICKS)));
    public static final PortDeferredBlock<StairBlock> TUFF_BRICK_STAIRS = registerBlock("tuff_brick_stairs", () -> new StairBlock(() -> TUFF_BRICKS.get().defaultBlockState(), BlockBehaviour.Properties.copy(Blocks.TUFF).sound(IPortSoundTypeExtension.TUFF_BRICKS)));
    public static final PortDeferredBlock<WallBlock> TUFF_BRICK_WALL = registerBlock("tuff_brick_wall", () -> new WallBlock(BlockBehaviour.Properties.copy(Blocks.TUFF).sound(IPortSoundTypeExtension.TUFF_BRICKS).forceSolidOn()));
    public static final PortDeferredBlock<Block> CHISELED_TUFF_BRICKS = registerBlock("chiseled_tuff_bricks", () -> new Block(BlockBehaviour.Properties.copy(Blocks.TUFF).sound(IPortSoundTypeExtension.TUFF_BRICKS)));

    private static <B extends Block> PortDeferredBlock<B> registerBlock(String name, Supplier<B> sup) {
        PortDeferredBlock<B> block = BLOCKS.register(name, sup);
        ITEMS.registerSimpleBlockItem(block);
        return block;
    }

    public PortLib(FMLJavaModLoadingContext context) {
        PortRegisterHandler.init(context.getModEventBus());
        PortRegistries.init();
        PortAttachmentSync.init();
        PortEventHooks.init();
        PortAttachmentInternals.init();
        PortDataMapLoader.init();
        if (!SINYTRA_CONNECTOR_LOADED) {
            PortTagRedirector.init();
        }
        IEventBus eventBus = context.getModEventBus();
        PortSoundEvents.register(eventBus);
        GLOBAL_LOOT_MODIFIERS.register(eventBus);
        BIOME_MODIFIER_SERIALIZERS.register(eventBus);
        BLOCKS.getEntries().forEach(block -> BLOCKS.addAlias(ResourceLocation.withDefaultNamespace(block.getId().getPath()), block.getId()));
        ITEMS.getEntries().forEach(item -> ITEMS.addAlias(ResourceLocation.withDefaultNamespace(item.getId().getPath()), item.getId()));

        PortEventHandler.addListener((EntityAttributeModificationEvent event) -> {
//            ForcedChunkManager
            PortDataMapLoader.initDataMaps();
            PortModifyDefaultComponentsEvent.modifyComponents();
//            extendPoiTypes

            for (EntityType<? extends LivingEntity> type : event.getTypes()) {
                if (type == EntityType.PLAYER) continue;
                for (PortRegistryEntry<Attribute, Attribute> entry : ATTRIBUTES.getEntries()) {
                    if (entry.getId().getPath().startsWith("player.")) continue;
                    event.add(type, entry.value());
                }
            }
            for (PortRegistryEntry<Attribute, Attribute> entry : ATTRIBUTES.getEntries()) {
                event.add(EntityType.PLAYER, entry.value());
            }
            event.add(EntityType.PLAYER, Attributes.FLYING_SPEED, 1.0);
        });

        PortEventHandler.addListener((PortRegisterDataMapTypesEvent event) -> {
            event.register(COMPOSTABLES);
            event.register(FURNACE_FUELS);
        });

        PortEventHandler.addListener((BuildCreativeModeTabContentsEvent event) -> {
            if (CreativeModeTabs.BUILDING_BLOCKS.equals(event.getTabKey())) {
                ITEMS.getEntries().forEach(event::accept);
            }
        });

        PortEventHandler.addListener((PortRegisterPayloadHandlersEvent event) -> {
            NETWORK_HANDLER = event.registrar("1")
                    .registerInGameS2C(PortSyncEffectParticlesS2C.class, PortSyncEffectParticlesS2C.IDENTIFIER, PortSyncEffectParticlesS2C.STREAM_CODEC)
                    .registerInGameS2C(PortAdvancedAddEntityPayload.class, PortAdvancedAddEntityPayload.ID, PortAdvancedAddEntityPayload.STREAM_CODEC, PortAdvancedAddEntityPayload::handle)
                    .registerInGameS2C(PortSyncAttachmentsPayload.class, PortSyncAttachmentsPayload.IDENTIFIER, PortSyncAttachmentsPayload.STREAM_CODEC)

                    .registerLoginS2C(PortConfigurationFinishedPayload.class, PortConfigurationFinishedPayload.IDENTIFIER, PortConfigurationFinishedPayload.STREAM_CODEC)
                    .registerLoginS2C(PortConfigurationFragmentPayload.class, PortConfigurationFragmentPayload.IDENTIFIER, PortConfigurationFragmentPayload.STREAM_CODEC)

                    .getDelegate();
        });
    }

    public static PortNetworkHandler getNetworkHandler() {
        return NETWORK_HANDLER;
    }

    public static ResourceLocation asResource(String path) {
        return ResourceLocation.fromNamespaceAndPath(MODID, path);
    }
}
