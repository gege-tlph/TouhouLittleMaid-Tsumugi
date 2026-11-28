package com.github.tartaricacid.touhoulittlemaid.event.maid;

import com.github.tartaricacid.touhoulittlemaid.entity.passive.EntityMaid;
import com.github.tartaricacid.touhoulittlemaid.init.InitEntities;
import net.fabricmc.fabric.api.gametest.v1.GameTest;
import net.minecraft.core.BlockPos;
import net.minecraft.gametest.framework.GameTestHelper;
import net.minecraft.server.level.ServerPlayer;

/**
 * 关服时被抱着的女仆不得丢失。
 *
 * <p>被抱起的女仆是玩家的乘客，乘客不进区块存档；关服时玩家来不及被移出世界，于是她只被写进
 * 玩家存档里原版登录时从不读取的 {@code Passengers} 列表，重启后永久消失。这里复刻「她正骑在
 * 玩家身上」这一状态，断言关服钩子之后她已下车、会随区块存档。
 */
public class CarriedMaidServerStopGameTest {
    private static final BlockPos MAID_POS = new BlockPos(1, 2, 1);

    @GameTest(maxTicks = 20)
    public void carriedMaidIsPutDownBeforeServerSaves(GameTestHelper helper) {
        ServerPlayer player = helper.makeMockServerPlayerInLevel();
        EntityMaid maid = helper.spawn(InitEntities.MAID, MAID_POS);
        maid.setRideable(true);
        // 与用鞍抱起时同一个调用
        assertTrue(helper, maid.startRiding(player) && maid.getVehicle() == player,
                "fixture must let the maid ride the player, as the saddle does");
        assertTrue(helper, !maid.shouldBeSaved(),
                "fixture must reproduce the loss: a carried maid is not written to chunks");

        SaddleMaidEvent.onServerStopping(helper.getLevel().getServer());

        assertTrue(helper, !maid.isPassenger() && player.getPassengers().isEmpty(),
                "the maid must be put down before the server saves");
        assertTrue(helper, maid.shouldBeSaved(),
                "a put-down maid must be written to chunks so she survives the restart");
        helper.succeed();
    }

    private static void assertTrue(GameTestHelper helper, boolean condition, String message) {
        if (!condition) {
            throw helper.assertionException(message);
        }
    }
}
