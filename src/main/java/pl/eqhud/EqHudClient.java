package pl.eqhud;

import net.fabricmc.api.ClientModInitializer;
import net.fabricmc.fabric.api.client.rendering.v1.hud.HudElementRegistry;
import net.fabricmc.fabric.api.client.rendering.v1.hud.VanillaHudElements;
import net.minecraft.client.MinecraftClient;
import net.minecraft.client.gui.DrawContext;
import net.minecraft.client.render.Camera;
import net.minecraft.client.render.RenderTickCounter;
import net.minecraft.entity.EquipmentSlot;
import net.minecraft.entity.player.PlayerEntity;
import net.minecraft.item.ItemStack;
import net.minecraft.util.Identifier;
import net.minecraft.util.math.Vec3d;
import org.joml.Quaternionf;
import org.joml.Vector3f;

import java.util.ArrayList;
import java.util.List;

public class EqHudClient implements ClientModInitializer {
    private static final double MAX_DISTANCE = 64.0;

    @Override
    public void onInitializeClient() {
        HudElementRegistry.attachElementAfter(
                VanillaHudElements.MISC_OVERLAYS,
                Identifier.of("eqhud", "players"),
                this::render);
    }

    private void render(DrawContext ctx, RenderTickCounter tickCounter) {
        MinecraftClient client = MinecraftClient.getInstance();
        if (client.world == null || client.player == null || client.options.hudHidden) return;

        Camera camera = client.gameRenderer.getCamera();
        if (camera == null || !camera.isReady()) return;
        float tickDelta = tickCounter.getTickProgress(false);

        Vec3d camPos = client.getCameraEntity() != null
                ? client.getCameraEntity().getLerpedEyePos(tickDelta)
                : client.player.getLerpedEyePos(tickDelta);
        Quaternionf inv = new Quaternionf(camera.getRotation()).conjugate();
        double fov = client.options.getFov().getValue();
        float tanHalf = (float) Math.tan(Math.toRadians(fov) / 2.0);
        int sw = ctx.getScaledWindowWidth();
        int sh = ctx.getScaledWindowHeight();
        float aspect = (float) sw / (float) sh;

        for (PlayerEntity player : client.world.getPlayers()) {
            if (player == client.player || player.isSpectator() || player.isSneaking()
                    || player.isInvisibleTo(client.player)
                    || client.player.distanceTo(player) > MAX_DISTANCE
                    || !client.player.canSee(player)) continue;

            Vec3d pos =
