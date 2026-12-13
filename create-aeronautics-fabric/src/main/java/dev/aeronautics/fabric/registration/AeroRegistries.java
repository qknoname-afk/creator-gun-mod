package dev.aeronautics.fabric.registration;

import dev.aeronautics.fabric.CreateAeronauticsFabric;
import dev.aeronautics.fabric.blocks.PhysicsAssemblerBlock;
import dev.aeronautics.fabric.entities.ContraptionEntity;
import dev.aeronautics.fabric.items.WrenchItem;
import net.fabricmc.fabric.api.creativetab.v1.FabricCreativeModeTab;
import net.minecraft.core.Registry;
import net.minecraft.core.registries.BuiltInRegistries;
import net.minecraft.core.registries.Registries;
import net.minecraft.network.chat.Component;
import net.minecraft.resources.Identifier;
import net.minecraft.resources.ResourceKey;
import net.minecraft.sounds.SoundEvent;
import net.minecraft.world.entity.EntityType;
import net.minecraft.world.entity.MobCategory;
import net.minecraft.world.item.BlockItem;
import net.minecraft.world.item.CreativeModeTab;
import net.minecraft.world.item.Item;
import net.minecraft.world.item.ItemStack;
import net.minecraft.world.level.block.Block;
import net.minecraft.world.level.block.state.BlockBehaviour;

import java.util.ArrayList;
import java.util.LinkedHashMap;
import java.util.List;
import java.util.Map;
import java.util.function.Function;

/**
 * Central Fabric registry for Create Aeronautics blocks, 16 dyed envelopes, items,
 * real extracted SoundEvents, contraption entity, and creative tab.
 */
public final class AeroRegistries {
    public static final String[] DYE_COLORS = {
            "white", "orange", "magenta", "light_blue", "yellow", "lime", "pink", "gray",
            "light_gray", "cyan", "purple", "blue", "brown", "green", "red", "black"
    };

    public static Block PHYSICS_ASSEMBLER;
    public static Block HELM;
    public static Block WHITE_ENVELOPE;
    public static final Map<String, Block> ENVELOPES = new LinkedHashMap<>();
    public static Block HOT_AIR_BURNER;
    public static Block STEAM_VENT;
    public static Block WOODEN_PROPELLER;
    public static Block ANDESITE_PROPELLER;
    public static Block SMART_PROPELLER;
    public static Block GYRO_PROPELLER;
    public static Block LEVITITE_BLOCK;
    public static Block PEARLESCENT_LEVITITE;
    public static Block WHEEL_MOUNT;
    public static Block KINETIC_SHAFT;
    public static Block THROTTLE_LEVER;
    public static Block ALTITUDE_SENSOR;
    public static Block VELOCITY_SENSOR;
    public static Block GIMBAL_SENSOR;
    public static Block ROPE_WINCH;
    public static Block ABSORBER;
    public static Block MOUNTED_POTATO_CANNON;

    public static Item WRENCH;
    public static Item TIRE;
    public static Item SMALL_TIRE;
    public static Item LARGE_TIRE;
    public static Item MONSTROUS_TIRE;
    public static Item AVIATORS_GOGGLES;
    public static Item ENGINE_ASSEMBLY;
    public static Item GYROSCOPIC_MECHANISM;
    public static Item CONTRAPTION_DIAGRAM;

    public static SoundEvent SOUND_ASSEMBLE;
    public static SoundEvent SOUND_DISASSEMBLE;
    public static SoundEvent SOUND_ASSEMBLE_FAIL;
    public static SoundEvent SOUND_BURNER;
    public static SoundEvent SOUND_PROPELLER;
    public static SoundEvent SOUND_STEAM_VENT;

    public static EntityType<ContraptionEntity> CONTRAPTION_ENTITY;
    public static CreativeModeTab CREATIVE_TAB;

    private static final List<Item> TAB_ITEMS = new ArrayList<>();

    private AeroRegistries() {}

    public static void registerAll() {
        TAB_ITEMS.clear();
        ENVELOPES.clear();

        PHYSICS_ASSEMBLER = registerBlock("physics_assembler",
                PhysicsAssemblerBlock::new,
                BlockBehaviour.Properties.of().strength(3.0f).noOcclusion());
        HELM = registerBlock("helm",
                Block::new,
                BlockBehaviour.Properties.of().strength(2.5f).noOcclusion());

        for (String color : DYE_COLORS) {
            Block env = registerBlock(color + "_envelope",
                    Block::new,
                    BlockBehaviour.Properties.of().strength(0.8f));
            ENVELOPES.put(color, env);
        }
        WHITE_ENVELOPE = ENVELOPES.get("white");

        HOT_AIR_BURNER = registerBlock("hot_air_burner",
                Block::new,
                BlockBehaviour.Properties.of().strength(3.5f).lightLevel(s -> 12).noOcclusion());
        STEAM_VENT = registerBlock("steam_vent",
                Block::new,
                BlockBehaviour.Properties.of().strength(2.0f).noOcclusion());
        WOODEN_PROPELLER = registerBlock("wooden_propeller",
                Block::new,
                BlockBehaviour.Properties.of().strength(2.0f).noOcclusion());
        ANDESITE_PROPELLER = registerBlock("andesite_propeller",
                Block::new,
                BlockBehaviour.Properties.of().strength(3.0f).noOcclusion());
        SMART_PROPELLER = registerBlock("smart_propeller",
                Block::new,
                BlockBehaviour.Properties.of().strength(3.5f).noOcclusion());
        GYRO_PROPELLER = registerBlock("gyro_propeller",
                Block::new,
                BlockBehaviour.Properties.of().strength(4.0f).noOcclusion());
        LEVITITE_BLOCK = registerBlock("levitite_block",
                Block::new,
                BlockBehaviour.Properties.of().strength(3.0f).lightLevel(s -> 9));
        PEARLESCENT_LEVITITE = registerBlock("pearlescent_levitite",
                Block::new,
                BlockBehaviour.Properties.of().strength(3.0f).lightLevel(s -> 12));
        WHEEL_MOUNT = registerBlock("wheel_mount",
                Block::new,
                BlockBehaviour.Properties.of().strength(3.0f).noOcclusion());
        KINETIC_SHAFT = registerBlock("kinetic_shaft",
                Block::new,
                BlockBehaviour.Properties.of().strength(2.5f));
        THROTTLE_LEVER = registerBlock("throttle_lever",
                Block::new,
                BlockBehaviour.Properties.of().strength(1.5f).noOcclusion());
        ALTITUDE_SENSOR = registerBlock("altitude_sensor",
                Block::new,
                BlockBehaviour.Properties.of().strength(2.0f).noOcclusion());
        VELOCITY_SENSOR = registerBlock("velocity_sensor",
                Block::new,
                BlockBehaviour.Properties.of().strength(2.0f).noOcclusion());
        GIMBAL_SENSOR = registerBlock("gimbal_sensor",
                Block::new,
                BlockBehaviour.Properties.of().strength(2.0f).noOcclusion());
        ROPE_WINCH = registerBlock("rope_winch",
                Block::new,
                BlockBehaviour.Properties.of().strength(2.5f).noOcclusion());
        ABSORBER = registerBlock("absorber",
                Block::new,
                BlockBehaviour.Properties.of().strength(2.5f).noOcclusion());
        MOUNTED_POTATO_CANNON = registerBlock("mounted_potato_cannon",
                Block::new,
                BlockBehaviour.Properties.of().strength(3.0f).noOcclusion());

        WRENCH = registerItem("wrench", props -> new WrenchItem(props.stacksTo(1)));
        TIRE = registerItem("tire", props -> new Item(props.stacksTo(16)));
        SMALL_TIRE = registerItem("small_tire", props -> new Item(props.stacksTo(16)));
        LARGE_TIRE = registerItem("large_tire", props -> new Item(props.stacksTo(16)));
        MONSTROUS_TIRE = registerItem("monstrous_tire", props -> new Item(props.stacksTo(16)));
        AVIATORS_GOGGLES = registerItem("aviators_goggles", props -> new Item(props.stacksTo(1)));
        ENGINE_ASSEMBLY = registerItem("engine_assembly", props -> new Item(props.stacksTo(16)));
        GYROSCOPIC_MECHANISM = registerItem("gyroscopic_mechanism", props -> new Item(props.stacksTo(16)));
        CONTRAPTION_DIAGRAM = registerItem("contraption_diagram", props -> new Item(props.stacksTo(1)));

        SOUND_ASSEMBLE = registerSound("simulated", "block.physics_assembler.assemble");
        SOUND_DISASSEMBLE = registerSound("simulated", "block.physics_assembler.disassemble");
        SOUND_ASSEMBLE_FAIL = registerSound("simulated", "block.physics_assembler.fail");
        SOUND_BURNER = registerSound("aeronautics", "block.hot_air_burner.idle");
        SOUND_PROPELLER = registerSound("aeronautics", "block.propeller_bearing.small_loop");
        SOUND_STEAM_VENT = registerSound("aeronautics", "block.steam_vent.open");

        ResourceKey<EntityType<?>> entityKey = ResourceKey.create(
                Registries.ENTITY_TYPE,
                CreateAeronauticsFabric.id("contraption")
        );
        CONTRAPTION_ENTITY = Registry.register(
                BuiltInRegistries.ENTITY_TYPE,
                entityKey,
                EntityType.Builder.<ContraptionEntity>of(ContraptionEntity::new, MobCategory.MISC)
                        .sized(2.5f, 2.0f)
                        .clientTrackingRange(16)
                        .updateInterval(1)
                        .build(entityKey)
        );

        CREATIVE_TAB = Registry.register(
                BuiltInRegistries.CREATIVE_MODE_TAB,
                CreateAeronauticsFabric.id("main"),
                FabricCreativeModeTab.builder()
                        .title(Component.translatable("itemGroup.create_aeronautics.main"))
                        .icon(() -> new ItemStack(PHYSICS_ASSEMBLER))
                        .displayItems((params, output) -> {
                            for (Item item : TAB_ITEMS) {
                                output.accept(item);
                            }
                        })
                        .build()
        );
    }

    private static SoundEvent registerSound(String namespace, String path) {
        Identifier id = Identifier.fromNamespaceAndPath(namespace, path);
        return Registry.register(BuiltInRegistries.SOUND_EVENT, id, SoundEvent.createVariableRangeEvent(id));
    }

    private static Block registerBlock(String name, Function<BlockBehaviour.Properties, Block> factory, BlockBehaviour.Properties props) {
        Identifier id = CreateAeronauticsFabric.id(name);
        ResourceKey<Block> blockKey = ResourceKey.create(Registries.BLOCK, id);
        Block block = factory.apply(props.setId(blockKey));
        Registry.register(BuiltInRegistries.BLOCK, blockKey, block);

        ResourceKey<Item> itemKey = ResourceKey.create(Registries.ITEM, id);
        Item blockItem = new BlockItem(block, new Item.Properties().setId(itemKey).useBlockDescriptionPrefix());
        Registry.register(BuiltInRegistries.ITEM, itemKey, blockItem);
        TAB_ITEMS.add(blockItem);
        return block;
    }

    private static Item registerItem(String name, Function<Item.Properties, Item> factory) {
        Identifier id = CreateAeronauticsFabric.id(name);
        ResourceKey<Item> itemKey = ResourceKey.create(Registries.ITEM, id);
        Item item = factory.apply(new Item.Properties().setId(itemKey));
        Registry.register(BuiltInRegistries.ITEM, itemKey, item);
        TAB_ITEMS.add(item);
        return item;
    }
}
