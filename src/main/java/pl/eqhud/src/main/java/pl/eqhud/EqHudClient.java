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

        Vec3d camPos = camera.getPos();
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
                    || !client.player.canSee(player)) continue; // nie pokazuje przez sciany

            Vec3d pos = player.getLerpedPos(tickDelta).add(0, player.getHeight() + 0.8, 0);
            Vec3d rel = pos.subtract(camPos);
            Vector3f v = new Vector3f((float) rel.x, (float) rel.y, (float) rel.z).rotate(inv);
            float depth = -v.z;
            if (depth <= 0.05f) continue; // za plecami

            float ndcX = v.x / (depth * tanHalf * aspect);
            float ndcY = v.y / (depth * tanHalf);
            int x = (int) ((ndcX + 1f) * 0.5f * sw);
            int y = (int) ((1f - ndcY) * 0.5f * sh);
            if (x < -100 || x > sw + 100 || y < -50 || y > sh + 50) continue;

            List<ItemStack> items = new ArrayList<>();
            for (ItemStack stack : new ItemStack[]{
                    player.getMainHandStack(),
                    player.getEquippedStack(EquipmentSlot.HEAD),
                    player.getEquippedStack(EquipmentSlot.CHEST),
                    player.getEquippedStack(EquipmentSlot.LEGS),
                    player.getEquippedStack(EquipmentSlot.FEET),
                    player.getOffHandStack()}) {
                if (!stack.isEmpty()) items.add(stack);
            }

            int startX = x - items.size() * 18 / 2;
            for (int i = 0; i < items.size(); i++) {
                ItemStack stack = items.get(i);
                int itemX = startX + i * 18;
                ctx.drawItem(stack, itemX, y - 16);
                ctx.drawStackOverlay(client.textRenderer, stack, itemX, y - 16);
            }
        }
    }
}
