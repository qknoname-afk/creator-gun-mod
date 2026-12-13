package com.tacz.fabric.ammunition;

import net.minecraft.world.item.Item;

public class AmmoItem extends Item {
    private final String ammoId;

    public AmmoItem(String ammoId, Properties properties) {
        super(properties.stacksTo(64));
        this.ammoId = ammoId;
    }

    public String getAmmoId() {
        return ammoId;
    }
}
