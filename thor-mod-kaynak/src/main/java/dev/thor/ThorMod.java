package dev.thor;

import net.minecraft.resources.ResourceLocation;
import net.minecraft.world.entity.EntityType;
import net.minecraft.world.entity.MobCategory;
import net.minecraft.world.item.CreativeModeTabs;
import net.minecraft.world.item.Item;
import net.minecraftforge.common.MinecraftForge;
import net.minecraftforge.event.BuildCreativeModeTabContentsEvent;
import net.minecraftforge.event.entity.ProjectileImpactEvent;
import net.minecraftforge.event.entity.living.LivingAttackEvent;
import net.minecraftforge.eventbus.api.IEventBus;
import net.minecraftforge.fml.common.Mod;
import net.minecraftforge.fml.javafmlmod.FMLJavaModLoadingContext;
import net.minecraftforge.registries.DeferredRegister;
import net.minecraftforge.registries.ForgeRegistries;
import net.minecraftforge.registries.RegistryObject;
import net.minecraft.world.entity.player.Player;
import net.minecraft.world.phys.EntityHitResult;

@Mod(ThorMod.ID)
public class ThorMod {
    public static final String ID = "thor";
    static final DeferredRegister<Item> ITEMS = DeferredRegister.create(ForgeRegistries.ITEMS, ID);
    static final DeferredRegister<EntityType<?>> ENTITIES = DeferredRegister.create(ForgeRegistries.ENTITY_TYPES, ID);

    public static final RegistryObject<Item> MJOLNIR = ITEMS.register("mjolnir",
            () -> new MjolnirItem(new Item.Properties().stacksTo(1).fireResistant()));
    public static final RegistryObject<EntityType<MjolnirEntity>> THROWN = ENTITIES.register("thrown_mjolnir",
            () -> EntityType.Builder.<MjolnirEntity>of(MjolnirEntity::new, MobCategory.MISC)
                    .sized(0.6f, 0.6f).clientTrackingRange(10).updateInterval(1).fireImmune()
                    .build(new ResourceLocation(ID, "thrown_mjolnir").toString()));

    public ThorMod() {
        IEventBus bus = FMLJavaModLoadingContext.get().getModEventBus();
        ITEMS.register(bus);
        ENTITIES.register(bus);
        Net.register();
        bus.addListener((BuildCreativeModeTabContentsEvent e) -> {
            if (e.getTabKey() == CreativeModeTabs.COMBAT) e.accept(MJOLNIR);
        });
        // Kalkan: çekiç dönerken mermiler ve saldırılar işlemez
        MinecraftForge.EVENT_BUS.addListener((ProjectileImpactEvent e) -> {
            if (e.getRayTraceResult() instanceof EntityHitResult hit
                    && hit.getEntity() instanceof Player p && MjolnirItem.spinning(p)) {
                e.setCanceled(true);
                if (!p.level().isClientSide) e.getProjectile().discard();
            }
        });
        MinecraftForge.EVENT_BUS.addListener((LivingAttackEvent e) -> {
            if (e.getEntity() instanceof Player p && MjolnirItem.spinning(p)
                    && e.getSource().getDirectEntity() != null) e.setCanceled(true);
        });
    }
}
