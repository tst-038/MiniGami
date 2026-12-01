package io.github.tst_038.minigami.race;

import org.bukkit.entity.Vehicle;
import org.bukkit.entity.boat.AcaciaBoat;
import org.bukkit.entity.boat.BambooRaft;
import org.bukkit.entity.boat.BirchBoat;
import org.bukkit.entity.boat.CherryBoat;
import org.bukkit.entity.boat.DarkOakBoat;
import org.bukkit.entity.boat.JungleBoat;
import org.bukkit.entity.boat.MangroveBoat;
import org.bukkit.entity.boat.OakBoat;
import org.bukkit.entity.boat.PaleOakBoat;
import org.bukkit.entity.boat.PoplarBoat;
import org.bukkit.entity.boat.SpruceBoat;

/** The vehicles a racer may be given. */
enum VehicleType {
    OAK_BOAT(OakBoat.class),
    SPRUCE_BOAT(SpruceBoat.class),
    BIRCH_BOAT(BirchBoat.class),
    JUNGLE_BOAT(JungleBoat.class),
    ACACIA_BOAT(AcaciaBoat.class),
    DARK_OAK_BOAT(DarkOakBoat.class),
    MANGROVE_BOAT(MangroveBoat.class),
    CHERRY_BOAT(CherryBoat.class),
    PALE_OAK_BOAT(PaleOakBoat.class),
    POPLAR_BOAT(PoplarBoat.class),
    BAMBOO_RAFT(BambooRaft.class);

    private final Class<? extends Vehicle> entity;

    VehicleType(Class<? extends Vehicle> entity) {
        this.entity = entity;
    }

    Class<? extends Vehicle> entity() {
        return entity;
    }
}
