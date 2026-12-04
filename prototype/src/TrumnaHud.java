package torid.prototype;

import com.tacz.guns.api.event.common.GunFireSelectEvent;
import net.minecraft.client.Minecraft;
import net.minecraft.client.player.LocalPlayer;
import net.minecraft.network.chat.Component;
import net.minecraft.world.item.ItemStack;
import net.minecraftforge.api.distmarker.Dist;
import net.minecraftforge.client.event.RenderGuiOverlayEvent;
import net.minecraftforge.client.gui.overlay.VanillaGuiOverlay;
import net.minecraftforge.eventbus.api.EventPriority;
import net.minecraftforge.eventbus.api.SubscribeEvent;
import net.minecraftforge.fml.LogicalSide;
import net.minecraftforge.fml.common.Mod;

@Mod.EventBusSubscriber(modid = ToridPrototype.MOD_ID, value = Dist.CLIENT)
public final class TrumnaHud {
    private static int altFireSequence = 0;

    public static int altFireSeq() {
        return altFireSequence;
    }

    @SubscribeEvent(priority = EventPriority.LOWEST)
    public static void select(GunFireSelectEvent event) {
        ItemStack stack = event.getGunItemStack();
        if (event.getLogicalSide() == LogicalSide.CLIENT && event.getShooter() instanceof LocalPlayer player
                && TrumnaPrototype.isTrumna(stack)) {
            event.setCanceled(true);
            if (TrumnaPrototype.charge(stack) >= TrumnaPrototype.MAX_CHARGE) {
                altFireSequence++;
                BoarBeamPacket.fireTrumna(player.m_150109_().f_35977_);
            }
        }
    }

    @SubscribeEvent
    public static void render(RenderGuiOverlayEvent.Post event) {
        if (!event.getOverlay().id().equals(VanillaGuiOverlay.HOTBAR.id())) {
            return;
        }
        Minecraft game = Minecraft.m_91087_();
        LocalPlayer player = game.f_91074_;
        if (player == null || !player.m_6084_() || !TrumnaPrototype.isTrumna(player.m_21205_())) {
            return;
        }
        int charge = TrumnaPrototype.charge(player.m_21205_());
        boolean ready = charge == TrumnaPrototype.MAX_CHARGE;
        String key = ready ? "torid.prototype.trumna.ready" : "torid.prototype.trumna.charge";
        Component status = Component.m_237110_(key, charge, TrumnaPrototype.MAX_CHARGE);
        var graphics = event.getGuiGraphics();
        graphics.m_280653_(game.f_91062_, status, graphics.m_280182_() / 2, graphics.m_280206_() - 66,
                ready ? 0xFFAA00 : 0xFFFFFF);
    }
}
