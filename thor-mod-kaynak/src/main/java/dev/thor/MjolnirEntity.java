package dev.thor;

import net.minecraft.nbt.CompoundTag;
import net.minecraft.network.syncher.EntityDataAccessor;
import net.minecraft.network.syncher.EntityDataSerializers;
import net.minecraft.network.syncher.SynchedEntityData;
import net.minecraft.sounds.SoundEvents;
import net.minecraft.sounds.SoundSource;
import net.minecraft.world.entity.*;
import net.minecraft.world.entity.player.Player;
import net.minecraft.world.item.ItemStack;
import net.minecraft.world.level.ClipContext;
import net.minecraft.world.level.Level;
import net.minecraft.world.phys.BlockHitResult;
import net.minecraft.world.phys.HitResult;
import net.minecraft.world.phys.Vec3;
import java.util.HashSet;
import java.util.Set;
import java.util.UUID;

public class MjolnirEntity extends Entity {
    private static final EntityDataAccessor<Boolean> STUCK =
            SynchedEntityData.defineId(MjolnirEntity.class, EntityDataSerializers.BOOLEAN);
    private UUID owner;
    private ItemStack stack = ItemStack.EMPTY;
    private int age, recall;
    private boolean falling, struck;
    private final Set<Integer> hit = new HashSet<>();

    public MjolnirEntity(EntityType<? extends MjolnirEntity> type, Level level) { super(type, level); }

    public void launch(Player p, ItemStack s) {
        owner = p.getUUID();
        stack = s;
        setPos(p.getX(), p.getEyeY() - 0.3, p.getZ());
        setDeltaMovement(p.getLookAngle().scale(1.8));
    }

    public boolean stuck() { return entityData.get(STUCK); }
    public boolean ownedBy(Player p) { return p.getUUID().equals(owner); }
    public void recall() { recall = 4; }

    @Override public void tick() {
        super.tick();
        if (level().isClientSide) return;
        Player p = owner == null ? null : level().getPlayerByUUID(owner);
        if (recall > 0 && p != null && p.isAlive()) {
            recall--;
            falling = true; // bırakırsan olduğu yerden düşer
            entityData.set(STUCK, false);
            Vec3 d = p.position().add(0, 1.1, 0).subtract(position());
            if (d.length() < 1.6) { giveBack(p); return; }
            Vec3 v = d.normalize().scale(Math.min(1.6, d.length()));
            damage(v, p);
            setPos(position().add(v));
            setDeltaMovement(Vec3.ZERO);
            return;
        }
        if (stuck()) return;
        if (++age > 40) falling = true;
        Vec3 v = getDeltaMovement();
        if (falling) v = new Vec3(v.x * 0.9, Math.max(v.y - 0.08, -1.5), v.z * 0.9);
        setDeltaMovement(v);
        BlockHitResult b = level().clip(new ClipContext(position(), position().add(v),
                ClipContext.Block.COLLIDER, ClipContext.Fluid.NONE, this));
        damage(v, p);
        if (b.getType() == HitResult.Type.BLOCK) {
            setPos(b.getLocation().subtract(v.normalize().scale(0.25)));
            setDeltaMovement(Vec3.ZERO);
            entityData.set(STUCK, true);
            level().playSound(null, blockPosition(), SoundEvents.ANVIL_LAND, SoundSource.PLAYERS, 0.7f, 0.7f);
            strike(p);
        } else {
            setPos(position().add(v));
        }
        if (getY() < level().getMinBuildHeight() && p != null) giveBack(p);
    }

    private void damage(Vec3 v, Player p) {
        if (p == null || v.lengthSqr() < 0.25) return;
        for (LivingEntity e : level().getEntitiesOfClass(LivingEntity.class,
                getBoundingBox().expandTowards(v).inflate(0.4), x -> x != p && x.isAlive())) {
            if (hit.add(e.getId()) && e.hurt(damageSources().playerAttack(p), 14)) {
                e.knockback(1.2, -v.x, -v.z);
                strike(p);
            }
        }
    }

    private void strike(Player p) {
        if (struck || p == null || p.getPersistentData().getBoolean("thorNoLightning")) return;
        struck = true;
        LightningBolt bolt = EntityType.LIGHTNING_BOLT.create(level());
        if (bolt != null) {
            bolt.moveTo(position());
            level().addFreshEntity(bolt);
        }
    }

    private void giveBack(Player p) {
        if (p.getMainHandItem().isEmpty()) p.setItemInHand(net.minecraft.world.InteractionHand.MAIN_HAND, stack);
        else if (!p.getInventory().add(stack)) p.drop(stack, false);
        p.getCooldowns().addCooldown(ThorMod.MJOLNIR.get(), 10);
        level().playSound(null, p.blockPosition(), SoundEvents.TRIDENT_RETURN, SoundSource.PLAYERS, 1, 0.8f);
        discard();
    }

    @Override protected void defineSynchedData() { entityData.define(STUCK, false); }

    @Override protected void addAdditionalSaveData(CompoundTag t) {
        if (owner != null) t.putUUID("owner", owner);
        t.put("item", stack.save(new CompoundTag()));
        t.putBoolean("stuck", stuck());
    }

    @Override protected void readAdditionalSaveData(CompoundTag t) {
        if (t.hasUUID("owner")) owner = t.getUUID("owner");
        stack = ItemStack.of(t.getCompound("item"));
        entityData.set(STUCK, t.getBoolean("stuck"));
        falling = true;
    }
}
