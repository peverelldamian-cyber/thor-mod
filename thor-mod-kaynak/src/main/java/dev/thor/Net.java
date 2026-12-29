package dev.thor;

import net.minecraft.network.chat.Component;
import net.minecraft.resources.ResourceLocation;
import net.minecraft.server.level.ServerPlayer;
import net.minecraftforge.network.NetworkRegistry;
import net.minecraftforge.network.simple.SimpleChannel;

public class Net {
    public static final byte RECALL = 0, TOGGLE = 1, FLY = 2;
    public record Msg(byte type) {}
    public static final SimpleChannel CH = NetworkRegistry.newSimpleChannel(
            new ResourceLocation(ThorMod.ID, "main"), () -> "1", "1"::equals, "1"::equals);

    static void register() {
        CH.registerMessage(0, Msg.class, (m, b) -> b.writeByte(m.type()), b -> new Msg(b.readByte()), (m, ctx) -> {
            ctx.get().enqueueWork(() -> handle(m.type(), ctx.get().getSender()));
            ctx.get().setPacketHandled(true);
        });
    }

    private static void handle(byte type, ServerPlayer p) {
        if (p == null) return;
        if (type == RECALL) {
            for (MjolnirEntity e : p.serverLevel().getEntities(ThorMod.THROWN.get(), x -> x.ownedBy(p))) e.recall();
        } else if (type == TOGGLE) {
            boolean off = !p.getPersistentData().getBoolean("thorNoLightning");
            p.getPersistentData().putBoolean("thorNoLightning", off);
            p.displayClientMessage(Component.literal(off ? "Yıldırım: KAPALI" : "Yıldırım: AÇIK"), true);
        } else if (type == FLY && MjolnirItem.spinning(p)) {
            p.getPersistentData().putLong("thorFlyUntil", p.level().getGameTime() + 5);
            p.fallDistance = 0;
        }
    }
}
