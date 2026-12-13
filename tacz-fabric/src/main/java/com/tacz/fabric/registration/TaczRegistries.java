package com.tacz.fabric.registration;

import com.tacz.fabric.TaczFabric;
import com.tacz.fabric.ammunition.AmmoItem;
import com.tacz.fabric.attachment.AttachmentDefinition;
import com.tacz.fabric.attachment.AttachmentItem;
import com.tacz.fabric.projectile.KineticBulletEntity;
import com.tacz.fabric.weapon.GunpackLoader;
import com.tacz.fabric.weapon.ModernKineticGunItem;
import com.tacz.fabric.weapon.WeaponDefinition;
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

import java.util.*;
import java.util.function.Function;

/**
 * Central Fabric 26.4 registry for all 70 TACZ weapons, ammunition, attachments,
 * gunsmith workbench, ballistic range target, ammo box, real SoundEvents, and bullet entity.
 */
public final class TaczRegistries {
    public static Block GUN_SMITH_TABLE;
    public static Block TARGET_BLOCK;

    public static final Map<String, Item> GUN_ITEMS = new LinkedHashMap<>();
    public static Item AK47;
    public static Item AMMO_BOX;

    public static Item AMMO_762X39;
    public static Item AMMO_556X45;
    public static Item AMMO_9MM;
    public static Item AMMO_338;
    public static Item AMMO_12G;

    public static Item ATT_RED_DOT;
    public static Item ATT_ACOG_4X;
    public static Item ATT_SNIPER_8X;
    public static Item ATT_SUPPRESSOR;
    public static Item ATT_COMPENSATOR;
    public static Item ATT_VERTICAL_GRIP;
    public static Item ATT_TACTICAL_STOCK;
    public static Item ATT_EXTENDED_MAG_2;

    public static SoundEvent SOUND_SHOOT_RIFLE;
    public static SoundEvent SOUND_SHOOT_SNIPER;
    public static SoundEvent SOUND_SHOOT_PISTOL;
    public static SoundEvent SOUND_SHOOT_SILENCE;
    public static SoundEvent SOUND_RELOAD;
    public static SoundEvent SOUND_DRY_FIRE;
    public static SoundEvent SOUND_HEADSHOT;

    public static EntityType<KineticBulletEntity> KINETIC_BULLET;
    public static CreativeModeTab CREATIVE_TAB;

    private static final Map<String, Item> AMMO_MAP = new HashMap<>();
    private static final List<Item> TAB_ITEMS = new ArrayList<>();

    private TaczRegistries() {}

    public static void registerAll() {
        TAB_ITEMS.clear();
        GUN_ITEMS.clear();
        AMMO_MAP.clear();

        GUN_SMITH_TABLE = registerBlock("gun_smith_table", Block::new, BlockBehaviour.Properties.of().strength(2.5f));
        TARGET_BLOCK = registerBlock("target", Block::new, BlockBehaviour.Properties.of().strength(1.5f));
        AMMO_BOX = registerItem("ammo_box", p -> new Item(p.stacksTo(1)));

        // Register all 70 weapons loaded from TACZ gunpack manifest
        for (WeaponDefinition def : GunpackLoader.all()) {
            String path = def.id().contains(":") ? def.id().substring(def.id().indexOf(':') + 1) : def.id();
            if (!GUN_ITEMS.containsKey(def.id())) {
                Item gunItem = registerItem(path, p -> new ModernKineticGunItem(def.id(), p));
                GUN_ITEMS.put(def.id(), gunItem);
            }
        }
        AK47 = GUN_ITEMS.getOrDefault("tacz_fabric:ak47", GUN_ITEMS.values().iterator().next());

        AMMO_762X39 = registerAmmo("ammo_762x39", "tacz_fabric:762x39");
        AMMO_556X45 = registerAmmo("ammo_556x45", "tacz_fabric:556x45");
        AMMO_9MM = registerAmmo("ammo_9mm", "tacz_fabric:9mm");
        AMMO_338 = registerAmmo("ammo_338", "tacz_fabric:338");
        AMMO_12G = registerAmmo("ammo_12g", "tacz_fabric:12g");

        ATT_RED_DOT = registerItem("att_red_dot", p -> new AttachmentItem(AttachmentDefinition.RED_DOT_SIGHT, p));
        ATT_ACOG_4X = registerItem("att_acog_4x", p -> new AttachmentItem(AttachmentDefinition.ACOG_4X, p));
        ATT_SNIPER_8X = registerItem("att_sniper_8x", p -> new AttachmentItem(AttachmentDefinition.SNIPER_8X, p));
        ATT_SUPPRESSOR = registerItem("att_suppressor", p -> new AttachmentItem(AttachmentDefinition.SUPPRESSOR, p));
        ATT_COMPENSATOR = registerItem("att_compensator", p -> new AttachmentItem(AttachmentDefinition.COMPENSATOR, p));
        ATT_VERTICAL_GRIP = registerItem("att_vertical_grip", p -> new AttachmentItem(AttachmentDefinition.VERTICAL_GRIP, p));
        ATT_TACTICAL_STOCK = registerItem("att_tactical_stock", p -> new AttachmentItem(AttachmentDefinition.TACTICAL_STOCK, p));
        ATT_EXTENDED_MAG_2 = registerItem("att_extended_mag_2", p -> new AttachmentItem(AttachmentDefinition.EXTENDED_MAG_2, p));

        SOUND_SHOOT_RIFLE = registerSound("gun_shoot_rifle");
        SOUND_SHOOT_SNIPER = registerSound("gun_shoot_sniper");
        SOUND_SHOOT_PISTOL = registerSound("gun_shoot_pistol");
        SOUND_SHOOT_SILENCE = registerSound("gun_shoot_silence");
        SOUND_RELOAD = registerSound("gun_reload");
        SOUND_DRY_FIRE = registerSound("gun_dry_fire");
        SOUND_HEADSHOT = registerSound("gun_headshot");

        ResourceKey<EntityType<?>> bulletKey = ResourceKey.create(
                Registries.ENTITY_TYPE,
                TaczFabric.id("kinetic_bullet")
        );
        KINETIC_BULLET = Registry.register(
                BuiltInRegistries.ENTITY_TYPE,
                bulletKey,
                EntityType.Builder.<KineticBulletEntity>of(KineticBulletEntity::new, MobCategory.MISC)
                        .noSummon()
                        .fireImmune()
                        .sized(0.0625f, 0.0625f)
                        .clientTrackingRange(6)
                        .updateInterval(1)
                        .build(bulletKey)
        );

        CREATIVE_TAB = Registry.register(
                BuiltInRegistries.CREATIVE_MODE_TAB,
                TaczFabric.id("main"),
                FabricCreativeModeTab.builder()
                        .title(Component.translatable("itemGroup.tacz_fabric.main"))
                        .icon(() -> new ItemStack(AK47))
                        .displayItems((params, output) -> {
                            for (Item item : TAB_ITEMS) {
                                output.accept(item);
                            }
                        })
                        .build()
        );
    }

    public static Item getAmmoItem(String ammoId) {
        return AMMO_MAP.get(ammoId);
    }

    private static SoundEvent registerSound(String name) {
        Identifier id = TaczFabric.id(name);
        return Registry.register(BuiltInRegistries.SOUND_EVENT, id, SoundEvent.createVariableRangeEvent(id));
    }

    private static Item registerAmmo(String path, String ammoId) {
        Item item = registerItem(path, p -> new AmmoItem(ammoId, p));
        AMMO_MAP.put(ammoId, item);
        return item;
    }

    private static Block registerBlock(String name, Function<BlockBehaviour.Properties, Block> factory, BlockBehaviour.Properties props) {
        Identifier id = TaczFabric.id(name);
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
        Identifier id = TaczFabric.id(name);
        ResourceKey<Item> itemKey = ResourceKey.create(Registries.ITEM, id);
        Item item = factory.apply(new Item.Properties().setId(itemKey));
        Registry.register(BuiltInRegistries.ITEM, itemKey, item);
        TAB_ITEMS.add(item);
        return item;
    }
}
