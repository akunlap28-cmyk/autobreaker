package id.autobreaker;

import net.minecraft.block.BlockState;
import net.minecraft.client.MinecraftClient;
import net.minecraft.client.network.ClientPlayerEntity;
import net.minecraft.registry.Registries;
import net.minecraft.util.Hand;
import net.minecraft.util.hit.BlockHitResult;
import net.minecraft.util.hit.HitResult;
import net.minecraft.util.math.BlockPos;
import net.minecraft.util.math.Box;
import net.minecraft.util.math.Direction;
import net.minecraft.util.math.MathHelper;
import net.minecraft.util.math.Vec3d;
import net.minecraft.util.shape.VoxelShape;
import net.minecraft.world.RaycastContext;

/** Memakai alur interaksi normal client; server tetap penentu. */
public final class Breaker {
    private static final int MAX_MINING_TICKS = 200;

    private final RejectionTracker tracker = new RejectionTracker();
    private boolean enabled;
    private BlockHitResult mining;
    private int miningTicks;
    private int cooldown;
    private long tick;
    private String target = "-";
    private boolean rejected;

    public boolean isEnabled() { return enabled; }
    public boolean isMining() { return mining != null; }
    public String target() { return target; }
    public boolean wasRejected() { return rejected; }

    public void setEnabled(MinecraftClient client, boolean value) {
        enabled = value;
        stop(client);
        target = "-";
        rejected = false;
        tracker.clear();
    }

    private void stop(MinecraftClient client) {
        if (mining != null && client.interactionManager != null) {
            client.interactionManager.cancelBlockBreaking();
        }
        if (mining != null) tracker.forget(mining.getBlockPos().asLong());
        mining = null;
    }

    public static String idOf(BlockState state) {
        return Registries.BLOCK.getId(state.getBlock()).toString();
    }

    public void tick(MinecraftClient client) {
        tick++;
        ClientPlayerEntity player = client.player;
        if (!enabled) return;
        if (player == null || client.world == null || client.interactionManager == null
                || client.currentScreen != null || !player.isAlive() || player.isSpectator()
                || player.isUsingItem() || client.options.attackKey.isPressed()) {
            stop(client);
            return;
        }
        if (mining != null) {
            continueMining(client);
            return;
        }
        if (cooldown > 0) {
            cooldown--;
            return;
        }
        ModConfig config = AutoBreakerMod.config;
        BlockHitResult hit = config.aim == ModConfig.Aim.CROSSHAIR ? crosshair(client) : nearest(client);
        if (hit == null) {
            target = "-";
            return;
        }
        BlockPos pos = hit.getBlockPos();
        target = idOf(client.world.getBlockState(pos));
        rejected = tracker.attempt(pos.asLong(), tick);
        if (rejected) return; // block muncul lagi: anggap ditolak, jangan paksa
        cooldown = config.intervalTicks;
        if (client.interactionManager.attackBlock(pos, hit.getSide())) {
            player.swingHand(Hand.MAIN_HAND);
            if (client.interactionManager.isBreakingBlock()) {
                mining = hit;
                miningTicks = 0;
            }
        }
    }

    private void continueMining(MinecraftClient client) {
        BlockPos pos = mining.getBlockPos();
        if (++miningTicks > MAX_MINING_TICKS || !eligible(client, pos)
                || (AutoBreakerMod.config.aim == ModConfig.Aim.CROSSHAIR && !isUnderCrosshair(client, pos))) {
            stop(client);
            return;
        }
        if (client.interactionManager.updateBlockBreakingProgress(pos, mining.getSide())) {
            client.player.swingHand(Hand.MAIN_HAND);
        }
        if (!client.interactionManager.isBreakingBlock()) {
            mining = null;
            cooldown = AutoBreakerMod.config.intervalTicks;
        }
    }

    private static boolean isUnderCrosshair(MinecraftClient client, BlockPos pos) {
        return client.crosshairTarget instanceof BlockHitResult h
                && h.getType() == HitResult.Type.BLOCK && h.getBlockPos().equals(pos);
    }

    private boolean eligible(MinecraftClient client, BlockPos pos) {
        BlockState state = client.world.getBlockState(pos);
        if (state.isAir() || !AutoBreakerMod.config.allows(idOf(state))) return false;
        if (state.getHardness(client.world, pos) < 0 && !client.player.isCreative()) return false;
        if (!client.world.getWorldBorder().contains(pos)) return false;
        if (client.player.isBlockBreakingRestricted(client.world, pos,
                client.interactionManager.getCurrentGameMode())) return false;
        VoxelShape shape = state.getOutlineShape(client.world, pos);
        if (shape.isEmpty()) return false;
        double range = Math.min(AutoBreakerMod.config.range, client.player.getBlockInteractionRange());
        Vec3d eye = client.player.getEyePos();
        return squaredDistance(eye, shape.getBoundingBox().offset(pos)) <= range * range;
    }

    private static double squaredDistance(Vec3d p, Box b) {
        double dx = p.x - MathHelper.clamp(p.x, b.minX, b.maxX);
        double dy = p.y - MathHelper.clamp(p.y, b.minY, b.maxY);
        double dz = p.z - MathHelper.clamp(p.z, b.minZ, b.maxZ);
        return dx * dx + dy * dy + dz * dz;
    }

    private BlockHitResult crosshair(MinecraftClient client) {
        if (!(client.crosshairTarget instanceof BlockHitResult hit) || hit.getType() != HitResult.Type.BLOCK) {
            return null;
        }
        BlockPos pos = hit.getBlockPos();
        return eligible(client, pos) && !tracker.isBlocked(pos.asLong(), tick) ? hit : null;
    }

    /** Block terdekat yang terlihat langsung (tidak menembus dinding). */
    private BlockHitResult nearest(MinecraftClient client) {
        Vec3d eye = client.player.getEyePos();
        BlockPos center = BlockPos.ofFloored(eye);
        int r = MathHelper.ceil(AutoBreakerMod.config.range);
        BlockHitResult best = null;
        double bestDistance = Double.MAX_VALUE;
        for (int x = -r; x <= r; x++) {
            for (int y = -r; y <= r; y++) {
                for (int z = -r; z <= r; z++) {
                    BlockPos pos = center.add(x, y, z);
                    if (tracker.isBlocked(pos.asLong(), tick) || !eligible(client, pos)) continue;
                    Vec3d aim = client.world.getBlockState(pos).getOutlineShape(client.world, pos)
                            .getBoundingBox().offset(pos).getCenter();
                    double distance = eye.squaredDistanceTo(aim);
                    if (distance >= bestDistance) continue;
                    BlockHitResult ray = client.world.raycast(new RaycastContext(eye, aim,
                            RaycastContext.ShapeType.OUTLINE, RaycastContext.FluidHandling.NONE, client.player));
                    if (ray.getType() == HitResult.Type.BLOCK && ray.getBlockPos().equals(pos)) {
                        best = ray;
                        bestDistance = distance;
                    }
                }
            }
        }
        return best;
    }
}
