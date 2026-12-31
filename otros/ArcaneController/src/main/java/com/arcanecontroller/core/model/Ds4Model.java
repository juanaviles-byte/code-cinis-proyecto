package com.arcanecontroller.core.model;

import java.util.Optional;

/** Variantes del DualShock 4 cuyos mapeos trae la {@code glfw.dll} de Minecraft 1.20.1 (TD-002). */
public enum Ds4Model {
    V1(0x05C4, "DualShock 4 v1 (CUH-ZCT1)"),
    V2(0x09CC, "DualShock 4 v2 (CUH-ZCT2)"),
    WIRELESS_ADAPTER(0x0BA0, "adaptador inalámbrico de DualShock 4");

    private final int productId;
    private final String description;

    Ds4Model(int productId, String description) {
        this.productId = productId;
        this.description = description;
    }

    public int productId() {
        return productId;
    }

    public String description() {
        return description;
    }

    static Optional<Ds4Model> fromProductId(int productId) {
        for (Ds4Model model : values()) {
            if (model.productId == productId) {
                return Optional.of(model);
            }
        }
        return Optional.empty();
    }
}
