package torid.prototype;

import com.tacz.guns.api.event.common.GunFireEvent;
import com.tacz.guns.api.event.common.GunFireSelectEvent;
import com.tacz.guns.api.event.common.GunShootEvent;
import com.tacz.guns.api.item.IGun;
import com.tacz.guns.client.input.ShootKey;
import net.minecraft.client.Minecraft;
import net.minecraft.client.player.LocalPlayer;
import net.minecraft.network.chat.Component;
import net.minecraft.world.item.ItemStack;
import net.minecraftforge.api.distmarker.Dist;
import net.minecraftforge.client.event.RenderGuiOverlayEvent;
import net.minecraftforge.client.gui.overlay.VanillaGuiOverlay;
import net.minecraftforge.event.TickEvent;
import net.minecraftforge.eventbus.api.EventPriority;
import net.minecraftforge.eventbus.api.SubscribeEvent;
import net.minecraftforge.fml.LogicalSide;
import net.minecraftforge.fml.common.Mod;
import torid.prototype.mixin.BoarShootKeyAccessor;

@Mod.EventBusSubscriber(modid = ToridPrototype.MOD_ID, value = Dist.CLIENT)
public final class BoarHud {
    private static LocalPlayer lastPlayer;
    private static boolean wasActive;
    private static boolean waitForRelease;
    private static int lastSlot = -1;

    @SubscribeEvent(priority = EventPriority.LOWEST)
    public static void select(GunFireSelectEvent event) {
        ItemStack stack = event.getGunItemStack();
        if (event.getLogicalSide() == LogicalSide.CLIENT && event.getShooter() instanceof LocalPlayer player
                && BoarPrototype.isBoar(stack)) {
            event.setCanceled(true);
            BoarBeamPacket.select(player.m_150109_().f_35977_, BoarPrototype.isIncarnon(stack));
        }
    }

    @SubscribeEvent
    public static void shoot(GunShootEvent event) {
        if (event.getLogicalSide() == LogicalSide.CLIENT && event.getShooter() instanceof LocalPlayer player
                && BoarPrototype.isBoar(event.getGunItemStack())) {
            updateInput(player);
            if (waitForRelease) {
                event.setCanceled(true);
            }
        }
    }

    @SubscribeEvent(priority = EventPriority.LOWEST)
    public static void suppressShotgunEffects(GunFireEvent event) {
        if (event.getLogicalSide() == LogicalSide.CLIENT && BoarPrototype.isIncarnon(event.getGunItemStack())) {
            event.setCanceled(true);
        }
    }

    static boolean triggerHeld() {
        return ShootKey.SHOOT_KEY.m_90857_() || BoarShootKeyAccessor.boarControllerShootDown();
    }

    private static void updateInput(LocalPlayer player) {
        int slot = player.m_150109_().f_35977_;
        ItemStack stack = player.m_21205_();
        boolean active = BoarPrototype.isIncarnon(stack);
        boolean pressed = triggerHeld();
        if (player != lastPlayer || slot != lastSlot || !BoarPrototype.isBoar(stack) || !pressed || active) {
            waitForRelease = false;
        } else if (wasActive) {
            waitForRelease = true;
        }
        lastPlayer = player;
        lastSlot = slot;
        wasActive = active;
    }

    @SubscribeEvent
    public static void tick(TickEvent.ClientTickEvent event) {
        if (event.phase != TickEvent.Phase.END) {
            return;
        }
        LocalPlayer player = Minecraft.m_91087_().f_91074_;
        if (player == null) {
            lastPlayer = null;
            return;
        }
        updateInput(player);
    }

    @SubscribeEvent
    public static void render(RenderGuiOverlayEvent.Post event) {
        if (!event.getOverlay().id().equals(VanillaGuiOverlay.HOTBAR.id())) {
            return;
        }
        Minecraft game = Minecraft.m_91087_();
        LocalPlayer player = game.f_91074_;
        if (player == null || !player.m_6084_()) {
            return;
        }
        ItemStack stack = player.m_21205_();
        if (!BoarPrototype.isBoar(stack) || BoarPrototype.isIncarnon(stack)) {
            return;
        }
        Component status = Component.m_237110_("torid.prototype.boar.charge", BoarPrototype.charge(stack), BoarPrototype.MAX_CHARGE);
        var graphics = event.getGuiGraphics();
        graphics.m_280653_(game.f_91062_, status, graphics.m_280182_() / 2, graphics.m_280206_() - 66, 0xFFFFFF);
    }
}
