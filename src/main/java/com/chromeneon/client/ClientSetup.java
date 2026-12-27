package com.chromeneon.client;

import com.chromeneon.ChromeNeon;
import com.chromeneon.block.RipperdocChairEntity;
import com.chromeneon.block.TechBenchEntity;
import com.chromeneon.client.body.FirstPersonArms;
import com.chromeneon.client.body.Looks;
import com.chromeneon.client.mob.MobRenderers;
import com.chromeneon.client.screen.ChairScreen;
import com.chromeneon.client.screen.Neon;
import com.chromeneon.client.screen.SettingsScreen;
import com.chromeneon.client.screen.TechBenchScreen;
import com.chromeneon.client.weapon.BulletRenderer;
import com.chromeneon.client.weapon.FirstPersonWeapon;
import com.chromeneon.client.weapon.GunHud;
import com.chromeneon.client.weapon.Holding;
import com.chromeneon.client.weapon.Trigger;
import com.chromeneon.config.ClientConfig;
import com.chromeneon.entity.Burst;
import com.chromeneon.entity.ChairSeat;
import com.chromeneon.entity.ScanPulse;
import com.chromeneon.entity.TimeField;
import com.chromeneon.menu.ChairMenu;
import com.chromeneon.menu.TechBenchMenu;
import com.chromeneon.registry.ModBlocks;
import com.chromeneon.weapon.Bullet;
import net.minecraft.client.Minecraft;
import net.minecraft.client.core.registries.ClientRegistries;
import net.minecraft.client.gui.screens.MenuScreens;
import net.minecraft.client.renderer.blockentity.BlockEntityRendererProvider;
import net.minecraft.client.renderer.blockentity.state.BlockEntityRenderState;
import net.minecraft.client.renderer.entity.EntityRendererProvider;
import net.minecraft.client.renderer.entity.NoopRenderer;
import net.minecraft.core.registries.BuiltInRegistries;
import net.minecraftforge.client.ConfigScreenHandler;
import net.minecraftforge.client.event.AddGuiOverlayLayersEvent;
import net.minecraftforge.client.event.RegisterKeyMappingsEvent;
import net.minecraftforge.client.event.ViewportEvent;
import net.minecraftforge.client.gui.overlay.ForgeLayeredDraw;
import net.minecraftforge.event.TickEvent;
import net.minecraftforge.event.entity.player.ItemTooltipEvent;
import net.minecraftforge.fml.config.ModConfig;
import net.minecraftforge.fml.javafmlmod.FMLJavaModLoadingContext;
import net.minecraftforge.registries.DeferredRegister;

/** Everything that only matters on a player's own computer: drawing, screen effects and settings. */
public final class ClientSetup {
    private static final DeferredRegister<EntityRendererProvider<?>> RENDERERS =
            DeferredRegister.create(ClientRegistries.ENTITY_RENDERER, ChromeNeon.MOD_ID);

    private static final DeferredRegister<BlockEntityRendererProvider<?, ?>> BLOCK_RENDERERS =
            DeferredRegister.create(ClientRegistries.BLOCK_ENTITY_RENDERER, ChromeNeon.MOD_ID);
    private static final DeferredRegister<MenuScreens.ScreenConstructor<?, ?>> SCREENS =
            DeferredRegister.create(ClientRegistries.MENU_SCREEN, ChromeNeon.MOD_ID);

    public static void init(FMLJavaModLoadingContext context) {
        ConfigScreenHandler.ConfigScreenFactory.register(context, back -> new SettingsScreen(back));
        context.registerConfig(ModConfig.Type.CLIENT, ClientConfig.SPEC);
        RENDERERS.register("scan_pulse", () -> (EntityRendererProvider<ScanPulse>) ScanPulseRenderer::new);
        RENDERERS.register("time_field", () -> (EntityRendererProvider<TimeField>) TimeFieldRenderer::new);
        RENDERERS.register("ashwing", () -> (EntityRendererProvider<com.chromeneon.entity.Ashwing>) AshwingRenderer::new);
        RENDERERS.register("bike", () -> (EntityRendererProvider<com.chromeneon.entity.Bike>) BikeRenderer::new);
        RENDERERS.register("burst", () -> (EntityRendererProvider<Burst>) BurstRenderer::new);
        RENDERERS.register("bullet", () -> (EntityRendererProvider<Bullet>) BulletRenderer::new);
        RENDERERS.register("chair_seat", () -> (EntityRendererProvider<ChairSeat>) NoopRenderer::new);
        RENDERERS.register("ganger", () -> (EntityRendererProvider<com.chromeneon.mob.Ganger>) MobRenderers.OfGanger::new);
        RENDERERS.register("security_drone", () -> (EntityRendererProvider<com.chromeneon.mob.SecurityDrone>) MobRenderers.OfDrone::new);
        RENDERERS.register("cyberpsycho", () -> (EntityRendererProvider<com.chromeneon.mob.Cyberpsycho>) MobRenderers.OfPsycho::new);
        RENDERERS.register("kiln", () -> (EntityRendererProvider<com.chromeneon.mob.Kiln>) MobRenderers.OfKiln::new);
        RENDERERS.register("rook", () -> (EntityRendererProvider<com.chromeneon.mob.Rook>) MobRenderers.OfRook::new);
        RENDERERS.register("grenade", () -> (EntityRendererProvider<com.chromeneon.weapon.Grenade>) com.chromeneon.client.weapon.GrenadeRenderer::new);
        RENDERERS.register("thrown_knife", () -> (EntityRendererProvider<com.chromeneon.weapon.ThrownKnife>) com.chromeneon.client.weapon.KnifeRenderer::new);
        RENDERERS.register("rocket", () -> (EntityRendererProvider<com.chromeneon.weapon.Rocket>) com.chromeneon.client.weapon.RocketRenderer::new);
        RENDERERS.register("grist", () -> (EntityRendererProvider<com.chromeneon.mob.Grist>) given -> new MobRenderers.OfKeeper<>(given, "grist", new com.chromeneon.client.mob.KeeperModels.Grist(), com.chromeneon.mob.Grist.SIZE, 0.8F));
        RENDERERS.register("vesper", () -> (EntityRendererProvider<com.chromeneon.mob.Vesper>) given -> new MobRenderers.OfKeeper<>(given, "vesper", new com.chromeneon.client.mob.KeeperModels.Vesper(), com.chromeneon.mob.Vesper.SIZE, 0.5F));
        RENDERERS.register("kessa", () -> (EntityRendererProvider<com.chromeneon.mob.Kessa>) given -> new MobRenderers.OfKeeper<>(given, "kessa", new com.chromeneon.client.mob.KeeperModels.Kessa(), com.chromeneon.mob.Kessa.SIZE, 0.5F));
        RENDERERS.register("matron", () -> (EntityRendererProvider<com.chromeneon.mob.Matron>) given -> new MobRenderers.OfKeeper<>(given, "matron", new com.chromeneon.client.mob.KeeperModels.TheMatron(), 1.35F, 1.3F));
        RENDERERS.register("fixer", () -> (EntityRendererProvider<com.chromeneon.mob.Fixer>) MobRenderers.OfFixer::new);
        RENDERERS.register(context.getModBusGroup());
        BLOCK_RENDERERS.register("tech_bench", () -> (BlockEntityRendererProvider<TechBenchEntity, BlockEntityRenderState>)
                c -> MachineRenderer.create(c, ModBlocks.TECH_BENCH_ENTITY.get()));
        BLOCK_RENDERERS.register("ripperdoc_chair", () -> (BlockEntityRendererProvider<RipperdocChairEntity, BlockEntityRenderState>)
                c -> MachineRenderer.create(c, ModBlocks.RIPPERDOC_CHAIR_ENTITY.get()));
        BLOCK_RENDERERS.register(context.getModBusGroup());
        SCREENS.register("tech_bench", () -> (MenuScreens.ScreenConstructor<TechBenchMenu, TechBenchScreen>) TechBenchScreen::new);
        SCREENS.register("ripperdoc_chair", () -> (MenuScreens.ScreenConstructor<ChairMenu, ChairScreen>) ChairScreen::new);
        SCREENS.register("fixer", () -> (MenuScreens.ScreenConstructor<com.chromeneon.menu.FixerMenu, com.chromeneon.client.screen.FixerScreen>) com.chromeneon.client.screen.FixerScreen::new);
        SCREENS.register(context.getModBusGroup());
        ScanPulse.onClientStart = ScanHud::start;
        ScanPulse.onClientTick = ScanHud::tick;
        TimeField.onClientTick = TimeFieldRenderer::record;
        com.chromeneon.cyberware.Quiet.hiddenOnScreen = player -> com.chromeneon.client.body.Looks.hidden(player.getId());
        com.chromeneon.cyberware.Deck.overclockedHere = () -> HackMarks.mine(com.chromeneon.cyberware.Hack.OVERCLOCK, 0) > 0;
        com.chromeneon.entity.Bike.keys = () -> Minecraft.getInstance().player == null ? net.minecraft.world.entity.player.Input.EMPTY : Minecraft.getInstance().player.input.keyPresses;
        com.chromeneon.entity.Ashwing.ownEyes = () -> Minecraft.getInstance().options.getCameraType().isFirstPerson();
        com.chromeneon.entity.Bike.onClientStart = BikeHud::start;
        Burst.onClientStart = burst -> { if (burst.kind() == Burst.Kind.LEAP) Looks.leapt(burst); else if (burst.kind() == Burst.Kind.ARMS) Looks.struck(burst); };
        RegisterKeyMappingsEvent.BUS.addListener((RegisterKeyMappingsEvent event) -> {
            event.register(CyberHud.SCAN);
            event.register(CyberHud.NIGHT);
            event.register(CyberHud.SANDEVISTAN);
            event.register(CyberHud.BLADES);
            event.register(CyberHud.SETTINGS);
            event.register(CyberHud.RELOAD);
            event.register(CyberHud.PUMP);
            event.register(CyberHud.DODGE);
            event.register(CyberHud.CAMO);
            event.register(CyberHud.HACKS);
            event.register(CyberHud.HACK_WHEEL);
            event.register(CyberHud.PARTS);
            event.register(CyberHud.SKILLS);
            event.register(CyberHud.STRIKE);
            event.register(GuestHud.MENU);
            event.register(GuestHud.CALL);
        });
        ImplantMoves.listen();
        net.minecraftforge.client.event.InputEvent.MouseScrollingEvent.BUS.addListener((net.minecraftforge.client.event.InputEvent.MouseScrollingEvent event) -> CyberHud.wheel(event.getDeltaY()));
        FirstPersonArms.listen();
        FirstPersonWeapon.listen();
        Trigger.listen(CyberHud.RELOAD);
        ItemTooltipEvent.BUS.addListener((ItemTooltipEvent event) -> {
            if (BuiltInRegistries.ITEM.getKey(event.getItemStack().getItem()).getNamespace().equals(ChromeNeon.MOD_ID)) Neon.restyle(event.getToolTip());
        });
        TickEvent.ClientTickEvent.Pre.BUS.addListener((TickEvent.ClientTickEvent.Pre event) -> {
            if (Minecraft.getInstance().isPaused()) return;
            ImplantMoves.before();
            Trigger.before();
        });
        TickEvent.ClientTickEvent.Post.BUS.addListener((TickEvent.ClientTickEvent.Post event) -> {
            if (Minecraft.getInstance().isPaused()) return;
            CyberHud.tick();
            Optics.tick();
            HackMarks.tick();
            PerkHud.tick();
            ScreenEffects.tick();
            BikeHud.tick();
            ImplantMoves.after();
            Looks.tick();
            Holding.tickAll();
            Trigger.after();
        });
        AddGuiOverlayLayersEvent.BUS.addListener((AddGuiOverlayLayersEvent event) -> {
            event.getLayeredDraw().add(ChromeNeon.id("hack_marks"), HackMarks::draw);
            event.getLayeredDraw().add(ChromeNeon.id("damage_hud"), DamageHud::draw);
            event.getLayeredDraw().add(ChromeNeon.id("gun_hud"), GunHud::draw);
            event.getLayeredDraw().add(ChromeNeon.id("bike_hud"), BikeHud::draw);
            event.getLayeredDraw().add(ChromeNeon.id("cyber_hud"), CyberHud::draw);
            event.getLayeredDraw().add(ChromeNeon.id("perk_hud"), PerkHud::draw);
            event.getLayeredDraw().add(ChromeNeon.id("guest_hud"), GuestHud::draw);
            event.getLayeredDraw().addConditionTo(ForgeLayeredDraw.PRE_SLEEP_STACK, ForgeLayeredDraw.CROSSHAIR, () -> !GunHud.hasCrosshair());
            event.getLayeredDraw().add(ChromeNeon.id("scan_hud"), ScanHud::draw);
        });
        ViewportEvent.ComputeFov.BUS.addListener((ViewportEvent.ComputeFov event) ->
                event.setFOV(event.getFOV() + ScanHud.zoom(event.getPartialTick()) + ScreenEffects.zoom((float) event.getPartialTick())));
    }

    private ClientSetup() {}
}
