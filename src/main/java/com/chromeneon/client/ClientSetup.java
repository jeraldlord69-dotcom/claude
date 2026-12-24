package com.chromeneon.client;

import com.chromeneon.ChromeNeon;
import com.chromeneon.config.ClientConfig;
import com.chromeneon.entity.ScanPulse;
import net.minecraft.client.core.registries.ClientRegistries;
import net.minecraft.client.renderer.entity.EntityRendererProvider;
import net.minecraftforge.client.event.AddGuiOverlayLayersEvent;
import net.minecraftforge.client.event.ViewportEvent;
import net.minecraftforge.fml.config.ModConfig;
import net.minecraftforge.fml.javafmlmod.FMLJavaModLoadingContext;
import net.minecraftforge.registries.DeferredRegister;

/** Everything that only matters on a player's own computer: drawing, screen effects and settings. */
public final class ClientSetup {
    private static final DeferredRegister<EntityRendererProvider<?>> RENDERERS =
            DeferredRegister.create(ClientRegistries.ENTITY_RENDERER, ChromeNeon.MOD_ID);

    public static void init(FMLJavaModLoadingContext context) {
        context.registerConfig(ModConfig.Type.CLIENT, ClientConfig.SPEC);
        RENDERERS.register("scan_pulse", () -> (EntityRendererProvider<ScanPulse>) ScanPulseRenderer::new);
        RENDERERS.register(context.getModBusGroup());
        ScanPulse.onClientStart = ScanHud::start;
        ScanPulse.onClientTick = ScanHud::tick;
        AddGuiOverlayLayersEvent.BUS.addListener((AddGuiOverlayLayersEvent event) ->
                event.getLayeredDraw().add(ChromeNeon.id("scan_hud"), ScanHud::draw));
        ViewportEvent.ComputeFov.BUS.addListener((ViewportEvent.ComputeFov event) ->
                event.setFOV(event.getFOV() + ScanHud.zoom(event.getPartialTick())));
    }

    private ClientSetup() {}
}
