package com.github.tartaricacid.touhoulittlemaid.event.maid;

import com.github.tartaricacid.touhoulittlemaid.advancements.maid.TriggerType;
import com.github.tartaricacid.touhoulittlemaid.api.event.InteractMaidEvent;
import com.github.tartaricacid.touhoulittlemaid.entity.passive.EntityMaid;
import com.github.tartaricacid.touhoulittlemaid.init.InitTrigger;
import net.fabricmc.api.EnvType;
import net.fabricmc.api.Environment;
import net.fabricmc.loader.api.FabricLoader;
import net.minecraft.client.Minecraft;
import net.minecraft.network.chat.Component;
import net.minecraft.server.MinecraftServer;
import net.minecraft.server.level.ServerPlayer;
import net.minecraft.world.entity.player.Player;
import net.minecraft.world.item.ItemStack;
import net.minecraft.world.item.Items;

public class SaddleMaidEvent {
    public static void onInteract(InteractMaidEvent event) {
        Player player = event.getPlayer();
        EntityMaid maid = event.getMaid();
        ItemStack stack = event.getStack();
        if (stack.is(Items.SADDLE)) {
            if (player.getPassengers().isEmpty() && maid.getPassengers().isEmpty()) {
                // FIXME 抱起后概率导致女仆留在原地悬空
                boolean success = maid.startRiding(player);
                if (success && FabricLoader.getInstance().getEnvironmentType() == EnvType.CLIENT) {
                    SaddleMaidEvent.showTips();
                }
                if (maid.isHomeModeEnable()) {
                    maid.setHomeModeEnable(false);
                }
                if (player instanceof ServerPlayer serverPlayer) {
                    InitTrigger.MAID_EVENT.trigger(serverPlayer, TriggerType.PICKUP_MAID);
                }
                event.setCanceled(true);
                return;
            }
            if (!player.getPassengers().isEmpty()) {
                player.ejectPassengers();
                event.setCanceled(true);
            }
        }
    }

    /**
     * 关服前放下玩家抱着的女仆，否则她会随这次关服永久消失。
     *
     * <p>抱起的女仆是玩家的乘客。关服时 {@code PlayerList.removeAll()} 只给每个玩家发断开包，
     * 断开要等连接真正关闭后才处理，而 {@code stopServer} 在同一线程里紧接着就保存了玩家与区块，
     * 所以保存时玩家还在世界里，女仆仍是乘客。乘客不进区块存档（{@code Entity.shouldBeSaved()}），
     * 只被写进玩家存档的 {@code Passengers} 列表；而玩家登录时原版只读 {@code RootVehicle}，
     * 从不读这个列表，于是重启后哪里都没有她。正常退出登录不受影响：那条路径会经
     * {@code Entity.setRemoved} 让乘客下车，女仆留在原地随区块存档。
     *
     * <p>这里在 {@code SERVER_STOPPING}（{@code stopServer} 开头、保存玩家与区块之前）做同一件事。
     * 与 {@code origin/1.21.1} 及上游 NeoForge 相同的缺陷，不是移植回归。
     */
    public static void onServerStopping(MinecraftServer server) {
        for (ServerPlayer player : server.getPlayerList().getPlayers()) {
            player.getPassengers().forEach(passenger -> {
                if (passenger instanceof EntityMaid) {
                    passenger.stopRiding();
                }
            });
        }
    }

    @Environment(EnvType.CLIENT)
    public static void showTips() {
        Minecraft minecraft = Minecraft.getInstance();
        Component component = Component.translatable("message.touhou_little_maid.saddle.how_to_eject");
        minecraft.gui.setOverlayMessage(component, false);
        // B6b: 1.21.11 GameNarrator.sayNow(Component) → saySystemNow(Component)（javap 确认）
        minecraft.getNarrator().saySystemNow(component);
    }
}
