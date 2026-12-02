package com.wonderrealms.client;

import com.geckolib.constant.dataticket.DataTicket;
import com.geckolib.model.DefaultedEntityGeoModel;
import com.geckolib.renderer.GeoEntityRenderer;
import com.geckolib.renderer.base.GeoRenderState;
import com.geckolib.renderer.base.RenderPassInfo;
import com.geckolib.renderer.layer.GeoRenderLayer;
import com.geckolib.renderer.layer.builtin.AutoGlowingGeoLayer;
import com.mojang.blaze3d.vertex.PoseStack;
import com.mojang.math.Axis;
import com.wonderrealms.WonderRealms;
import com.wonderrealms.wyrm.SkyWyrmEntity;
import com.wonderrealms.wyrm.WyrmSegmentEntity;
import net.minecraft.client.renderer.entity.EntityRendererProvider;
import net.minecraft.client.renderer.entity.state.LivingEntityRenderState;
import net.minecraft.resources.Identifier;
import net.minecraft.world.entity.Entity;
import net.minecraft.world.phys.AABB;

/**
 * Draws the Sky Wyrm: its head, and each length of its body (one model for every segment, its skin choosing whether
 * the legs or the tail fin show). Its lightning streaks and eyes glow full bright. Every part tips up or down with the
 * way it's flying, about its middle, so the body curves smoothly through a climb or a dive.
 */
public final class SkyWyrmRenderer {
	static final DataTicket<Integer> SEGMENT_KIND = DataTicket.create("wonderrealms_wyrm_segment", Integer.class);

	private SkyWyrmRenderer() {
	}

	/** Tips the model by the entity's pitch (nose up when it climbs), turning about its middle. */
	@SuppressWarnings("rawtypes")
	static void pitch(RenderPassInfo info, PoseStack poseStack, float middle) {
		if (info.renderState() instanceof LivingEntityRenderState state) {
			poseStack.rotateAround(Axis.XP.rotationDegrees(-state.xRot), 0F, middle, 0F);
		}
	}

	public static class Head extends GeoEntityRenderer<SkyWyrmEntity, LivingEntityRenderState> {
		@SuppressWarnings({"unchecked", "rawtypes"})
		public Head(EntityRendererProvider.Context context) {
			super(context, new DefaultedEntityGeoModel<SkyWyrmEntity>(WonderRealms.id("sky_wyrm")));
			this.withRenderLayer((GeoRenderLayer) new AutoGlowingGeoLayer(this));
		}

		@Override
		@SuppressWarnings({"rawtypes", "unchecked"})
		protected void applyRotations(RenderPassInfo info, PoseStack poseStack, float nativeScale) {
			super.applyRotations(info, poseStack, nativeScale);
			pitch(info, poseStack, 0.6F);
		}

		@Override
		protected AABB getBoundingBoxForCulling(SkyWyrmEntity wyrm, float partialTick) {
			return super.getBoundingBoxForCulling(wyrm, partialTick).inflate(wyrm.getBbWidth());
		}
	}

	public static class Segment extends GeoEntityRenderer<WyrmSegmentEntity, LivingEntityRenderState> {
		@SuppressWarnings({"unchecked", "rawtypes"})
		public Segment(EntityRendererProvider.Context context) {
			super(context, new SegmentModel());
			this.withRenderLayer((GeoRenderLayer) new AutoGlowingGeoLayer(this));
		}

		@Override
		public void addRenderData(WyrmSegmentEntity segment, Void relatedObject, LivingEntityRenderState state, float partialTick) {
			super.addRenderData(segment, relatedObject, state, partialTick);
			((GeoRenderState) state).addGeckolibData(SEGMENT_KIND, segment.kind());
		}

		@Override
		@SuppressWarnings({"rawtypes", "unchecked"})
		protected void applyRotations(RenderPassInfo info, PoseStack poseStack, float nativeScale) {
			super.applyRotations(info, poseStack, nativeScale);
			pitch(info, poseStack, 0.56F);
		}

		@Override
		protected AABB getBoundingBoxForCulling(WyrmSegmentEntity segment, float partialTick) {
			return super.getBoundingBoxForCulling(segment, partialTick).inflate(segment.getBbWidth() * 0.6);
		}

		@Override
		public boolean shouldShowName(WyrmSegmentEntity segment, double distance) {
			return false;
		}
	}

	static class SegmentModel extends DefaultedEntityGeoModel<WyrmSegmentEntity> {
		private final Identifier[] skins = {this.buildFormattedTexturePath(WonderRealms.id("sky_wyrm_segment")),
			this.buildFormattedTexturePath(WonderRealms.id("sky_wyrm_segment_legs")), this.buildFormattedTexturePath(WonderRealms.id("sky_wyrm_tail"))};

		SegmentModel() {
			super(WonderRealms.id("sky_wyrm_segment"));
		}

		@Override
		public Identifier getTextureResource(GeoRenderState state) {
			int kind = state.getOrDefaultGeckolibData(SEGMENT_KIND, 0);
			return this.skins[kind >= 0 && kind < this.skins.length ? kind : 0];
		}
	}

	static boolean isWyrm(Entity entity) {
		return entity instanceof SkyWyrmEntity || entity instanceof WyrmSegmentEntity;
	}
}
