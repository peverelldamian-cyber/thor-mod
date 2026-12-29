package dev.thor;

import net.minecraft.core.particles.ParticleTypes;
import net.minecraft.server.level.ServerLevel;
import net.minecraft.sounds.SoundEvents;
import net.minecraft.sounds.SoundSource;
import net.minecraft.world.InteractionHand;
import net.minecraft.world.InteractionResultHolder;
import net.minecraft.world.entity.LivingEntity;
import net.minecraft.world.entity.player.Player;
import net.minecraft.world.item.Item;
import net.minecraft.world.item.ItemStack;
import net.minecraft.world.level.Level;
import net.minecraftforge.client.extensions.common.IClientItemExtensions;
import java.util.function.Consumer;

public class MjolnirItem extends Item {
    public MjolnirItem(Properties p) { super(p); }

    public static boolean spinning(Player p) {
        return p.isUsingItem() && p.getUseItem().getItem() instanceof MjolnirItem;
    }

    @Override public int getUseDuration(ItemStack s) { return 72000; }

    @Override public InteractionResultHolder<ItemStack> use(Level level, Player p, InteractionHand hand) {
        p.startUsingItem(hand);
        return InteractionResultHolder.consume(p.getItemInHand(hand));
    }

    @Override public void onUseTick(Level level, LivingEntity user, ItemStack stack, int left) {
        if (!(level instanceof ServerLevel server) || !(user instanceof Player p)) return;
        int t = getUseDuration(stack) - left;
        // hafif toz
        if (t % 2 == 0) {
            double a = t * 0.7;
            server.sendParticles(ParticleTypes.POOF, p.getX() + Math.cos(a) * 1.3, p.getY() + 0.1,
                    p.getZ() + Math.sin(a) * 1.3, 1, 0.1, 0.02, 0.1, 0.01);
        }
        if (t % 6 == 0) level.playSound(null, p.blockPosition(), SoundEvents.PLAYER_ATTACK_SWEEP, SoundSource.PLAYERS, 0.5f, 0.6f);
        // yakındakileri geri it
        if (t % 8 == 0) {
            for (LivingEntity e : level.getEntitiesOfClass(LivingEntity.class, p.getBoundingBox().inflate(1.8), x -> x != p && x.isAlive())) {
                if (e.hurt(p.damageSources().playerAttack(p), 6))
                    e.knockback(1.4, p.getX() - e.getX(), p.getZ() - e.getZ());
            }
        }
    }

    @Override public void releaseUsing(ItemStack stack, Level level, LivingEntity user, int left) {
        if (level.isClientSide || !(user instanceof Player p)) return;
        if (getUseDuration(stack) - left < 10) return;
        // uçarken bırakınca fırlatma
        if (p.getPersistentData().getLong("thorFlyUntil") >= level.getGameTime()) return;
        MjolnirEntity e = new MjolnirEntity(ThorMod.THROWN.get(), level);
        e.launch(p, stack.copy());
        level.addFreshEntity(e);
        level.playSound(null, p.blockPosition(), SoundEvents.TRIDENT_THROW, SoundSource.PLAYERS, 1, 0.8f);
        stack.shrink(1);
    }

    @Override public void initializeClient(Consumer<IClientItemExtensions> c) { c.accept(ClientSpin.EXT); }
}
