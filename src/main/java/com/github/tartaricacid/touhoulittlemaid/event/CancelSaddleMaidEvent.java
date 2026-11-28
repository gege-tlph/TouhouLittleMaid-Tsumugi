package com.github.tartaricacid.touhoulittlemaid.event;

import com.github.tartaricacid.touhoulittlemaid.entity.passive.EntityMaid;
import com.github.tartaricacid.touhoulittlemaid.mixin.client.MultiPlayerGameModeInvoker;
import net.fabricmc.api.EnvType;
import net.fabricmc.api.Environment;
import net.minecraft.client.Minecraft;
import net.minecraft.network.protocol.game.ServerboundUseItemPacket;
import net.minecraft.world.InteractionHand;
import net.minecraft.world.InteractionResult;
import net.minecraft.world.entity.player.Player;
import net.minecraft.world.item.ItemStack;
import net.minecraft.world.item.Items;
import net.minecraft.world.level.Level;

public class CancelSaddleMaidEvent {
    public static InteractionResult onItemRightClick(Player player, Level world, InteractionHand hand) {
        ItemStack itemStack = player.getItemInHand(hand);
        if (player.getFirstPassenger() instanceof EntityMaid && itemStack.is(Items.SADDLE)) {
            player.ejectPassengers();
            if (world.isClientSide()) {
                sendUseItemToServer(player, hand);
            }
            return InteractionResult.FAIL;
        }
        return InteractionResult.PASS;
    }

    /**
     * 把这次右键补发给服务端，让服务端也放下女仆。
     *
     * <p>Fabric 的 {@code UseItemCallback} 只在返回 SUCCESS 时向服务端发使用物品的包，返回 FAIL 时
     * 只在客户端生效。NeoForge 原版取消 {@code RightClickItem} 时包照发，服务端会触发同一个事件，
     * 所以两端都会放下女仆；Fabric 移植改成返回 FAIL 后，只有客户端放下了她。服务端从不同步乘客
     * 的位置，于是客户端那只女仆定格在放下的位置——抱着跳起时放下就卡在半空——而服务端的她
     * 仍骑在玩家身上。
     *
     * <p>这里照 Fabric 在 SUCCESS 分支里的做法补发同一个包，服务端会在自己那一侧再走一遍本回调。
     * 客户端仍返回 FAIL，因此不挥手、也不会把这次右键交给副手，与原先一致。
     */
    @Environment(EnvType.CLIENT)
    private static void sendUseItemToServer(Player player, InteractionHand hand) {
        Minecraft minecraft = Minecraft.getInstance();
        if (minecraft.gameMode == null || minecraft.level == null) {
            return;
        }
        ((MultiPlayerGameModeInvoker) minecraft.gameMode).tlm$startPrediction(minecraft.level,
                sequence -> new ServerboundUseItemPacket(hand, sequence, player.getYRot(), player.getXRot()));
    }
}
