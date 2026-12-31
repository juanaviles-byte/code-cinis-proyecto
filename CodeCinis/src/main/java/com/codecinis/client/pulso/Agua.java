package com.codecinis.client.pulso;

import net.minecraft.resources.ResourceLocation;
import net.minecraftforge.client.extensions.common.IClientFluidTypeExtensions;

/** Como se ve el agua del pozo: la de siempre, granate. */
public final class Agua {
    public static final IClientFluidTypeExtensions VE = new IClientFluidTypeExtensions() {
        private static final ResourceLocation QUIETA = new ResourceLocation("block/water_still"), CORRE = new ResourceLocation("block/water_flow");
        @Override public ResourceLocation getStillTexture() { return QUIETA; } @Override public ResourceLocation getFlowingTexture() { return CORRE; } @Override public int getTintColor() { return 0xF0B01C34; }
        @Override public org.joml.Vector3f modifyFogColor(net.minecraft.client.Camera c, float t, net.minecraft.client.multiplayer.ClientLevel l, int d, float o, org.joml.Vector3f f) { return new org.joml.Vector3f(.28F, .03F, .07F); }
        @Override public void modifyFogRender(net.minecraft.client.Camera c, net.minecraft.client.renderer.FogRenderer.FogMode m, float d, float t, float a, float b, com.mojang.blaze3d.shaders.FogShape s) { com.mojang.blaze3d.systems.RenderSystem.setShaderFogStart(-4); com.mojang.blaze3d.systems.RenderSystem.setShaderFogEnd(9); }
    };
    private Agua() { }
}
