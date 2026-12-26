package com.chromeneon.client;

import com.chromeneon.block.TechBenchEntity;
import com.chromeneon.client.mesh.GlowLayer;
import com.chromeneon.client.mesh.MeshModels;
import com.chromeneon.config.ClientConfig;
import com.geckolib.animatable.GeoAnimatable;
import com.geckolib.cache.model.BakedGeoModel;
import com.geckolib.cache.model.GeoBone;
import com.geckolib.constant.dataticket.DataTicket;
import com.geckolib.model.DefaultedBlockGeoModel;
import com.geckolib.renderer.GeoBlockRenderer;
import com.geckolib.renderer.base.BoneSnapshots;
import com.geckolib.renderer.base.GeoRenderState;
import com.geckolib.renderer.base.GeoRenderer;
import com.geckolib.renderer.base.PerBoneRender;
import com.geckolib.renderer.base.RenderPassInfo;
import com.geckolib.renderer.layer.GeoRenderLayer;
import com.google.common.reflect.TypeToken;
import com.mojang.math.Axis;
import java.util.function.BiConsumer;
import net.minecraft.client.renderer.blockentity.BlockEntityRenderer;
import net.minecraft.client.renderer.blockentity.BlockEntityRendererProvider;
import net.minecraft.client.renderer.blockentity.state.BlockEntityRenderState;
import net.minecraft.client.renderer.item.ItemModelResolver;
import net.minecraft.client.renderer.item.ItemStackRenderState;
import net.minecraft.client.renderer.texture.OverlayTexture;
import net.minecraft.core.registries.BuiltInRegistries;
import net.minecraft.resources.Identifier;
import net.minecraft.world.item.ItemDisplayContext;
import net.minecraft.world.level.block.entity.BlockEntity;
import net.minecraft.world.level.block.entity.BlockEntityType;

/** Draws the Tech Bench and Ripperdoc Chair: the moving model, a glow pass, and the item being made. */
public class MachineRenderer<T extends BlockEntity & GeoAnimatable, R extends BlockEntityRenderState & GeoRenderState> extends GeoBlockRenderer<T, R> {
    public MachineRenderer(BlockEntityRendererProvider.Context context, BlockEntityType<T> type) {
        super(context, new DefaultedBlockGeoModel<T>(BuiltInRegistries.BLOCK_ENTITY_TYPE.getKey(type)) {
            private final Identifier texture = MeshModels.picture("block/" + BuiltInRegistries.BLOCK_ENTITY_TYPE.getKey(type).getPath());
            @Override public Identifier getTextureResource(GeoRenderState state) { return texture; }
            @Override public BakedGeoModel getBakedModel(Identifier model) { return MeshModels.dress(super.getBakedModel(model), model); }
        });
        withRenderLayer(new GlowLayer<>(this));
        withRenderLayer(new Hologram<>(this, context.itemModelResolver()));
    }

    /** With "reduce flashing" on, the welding flash is left out and only the sparks stay. */
    @Override
    public void adjustModelBonesForRender(RenderPassInfo<R> pass, BoneSnapshots bones) {
        super.adjustModelBonesForRender(pass, bones);
        if (ClientConfig.calm()) bones.ifPresent("flash", bone -> bone.setScale(0, 0, 0));
    }

    /** GeckoLib adds its own data to the game's render state while the game runs, which the compiler can't see. */
    @SuppressWarnings({"unchecked", "rawtypes"})
    public static <T extends BlockEntity & GeoAnimatable> BlockEntityRenderer<T, BlockEntityRenderState> create(
            BlockEntityRendererProvider.Context context, BlockEntityType<T> type) {
        return (BlockEntityRenderer) new MachineRenderer(context, type);
    }

    /** The item being made, turning above the bench at the "holo_item" part of the model. */
    private static class Hologram<T extends BlockEntity & GeoAnimatable, R extends BlockEntityRenderState & GeoRenderState> extends GeoRenderLayer<T, Void, R> {
        private static final DataTicket<ItemStackRenderState> ITEM = DataTicket.create("chromeneon_hologram_item", new TypeToken<>() {});
        private static final DataTicket<Float> SPIN = DataTicket.create("chromeneon_hologram_spin", new TypeToken<>() {});
        private final ItemModelResolver items;

        Hologram(GeoRenderer<T, Void, R> renderer, ItemModelResolver items) {
            super(renderer);
            this.items = items;
        }

        @Override
        public void addRenderData(T machine, Void nothing, R state, float partial) {
            if (!(machine instanceof TechBenchEntity bench) || bench.making().isEmpty()) return;
            ItemStackRenderState item = new ItemStackRenderState();
            items.updateForTopItem(item, bench.making(), ItemDisplayContext.GROUND, bench.getLevel(), null, 0);
            state.addGeckolibData(ITEM, item);
            state.addGeckolibData(SPIN, (bench.getLevel().getGameTime() % 360 + partial) * 4);
        }

        @Override
        public void addPerBoneRender(RenderPassInfo<R> pass, BiConsumer<GeoBone, PerBoneRender<R>> out) {
            ItemStackRenderState item = pass.renderState().getOrDefaultGeckolibData(ITEM, (ItemStackRenderState) null);
            if (item == null || item.isEmpty() || !pass.willRender()) return;
            float spin = pass.renderState().getOrDefaultGeckolibData(SPIN, 0F);
            pass.model().getBone("holo_item").ifPresent(bone -> out.accept(bone, (info, b, tasks) -> {
                info.poseStack().rotateDegrees(Axis.YP, spin);
                info.poseStack().rotateDegrees(Axis.XP, 32); // leaning over, so flat things are easy to see
                item.submit(info.poseStack(), tasks, 0xF000F0, OverlayTexture.NO_OVERLAY, 0);
            }));
        }
    }
}
