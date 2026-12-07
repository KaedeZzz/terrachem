package com.terrachem.mod.block;

import net.minecraft.util.StringRepresentable;

/**
 * Real-time visual status lamp state for all TerraChem machines and controllers:
 * - RUNNING (Green LED): Actively processing / operating normally
 * - IDLE    (Yellow LED): Valid structure, waiting for input or minor warning (e.g. port short-circuit)
 * - BLOCKED (Red LED): Topology fault or output buffer full
 */
public enum MachineStatus implements StringRepresentable {
    RUNNING("running"),
    IDLE("idle"),
    BLOCKED("blocked");

    private final String serializedName;

    MachineStatus(String serializedName) {
        this.serializedName = serializedName;
    }

    @Override
    public String getSerializedName() {
        return serializedName;
    }
}
