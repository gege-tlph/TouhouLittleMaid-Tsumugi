package com.github.tartaricacid.touhoulittlemaid.entity.passive;

import com.github.tartaricacid.touhoulittlemaid.init.InitEntities;
import net.fabricmc.fabric.api.gametest.v1.GameTest;
import net.minecraft.core.BlockPos;
import net.minecraft.gametest.framework.GameTestHelper;
import net.minecraft.nbt.CompoundTag;
import net.minecraft.server.level.ServerPlayer;
import net.minecraft.util.ProblemReporter;
import net.minecraft.world.level.storage.TagValueOutput;

/**
 * 拴绳数据存档门禁（issue #3：拴过再解开的女仆用智能方块收起时崩溃）。
 *
 * <p>崩溃发生在客户端：解开拴绳后客户端经 {@code setDelayedLeashHolderId(0)} 留下一个无挂点的
 * {@code LeashData}，随后智能方块在客户端对女仆调 {@code saveWithoutId}，{@code LeashData.CODEC}
 * 对它 {@code requireNonNull} 抛出。这里在服务端用同一个公开方法复刻那个状态——崩溃只取决于
 * 数据形状，与哪一端无关。
 */
public class MaidLeashSaveGameTest {
    private static final BlockPos MAID_POS = new BlockPos(1, 2, 1);

    @GameTest(maxTicks = 20)
    public void unleashedClientShapeSavesWithoutLeash(GameTestHelper helper) {
        EntityMaid maid = helper.spawn(InitEntities.MAID, MAID_POS);
        // 与客户端收到 ClientboundSetEntityLinkPacket(entity, null) 后的处理完全相同
        maid.setDelayedLeashHolderId(0);
        assertTrue(helper, maid.getLeashData() != null && !maid.isLeashed(),
                "fixture must reproduce the client-side state: leash data present, no holder");

        CompoundTag tag = saveMaid(helper, maid);
        assertTrue(helper, !tag.contains("leash"),
                "leash data without an attachment must not be written, as in 1.21.1");
        helper.succeed();
    }

    @GameTest(maxTicks = 20)
    public void leashedMaidStillSavesLeash(GameTestHelper helper) {
        EntityMaid maid = helper.spawn(InitEntities.MAID, MAID_POS);
        ServerPlayer holder = helper.makeMockServerPlayerInLevel();
        maid.setLeashedTo(holder, true);
        assertTrue(helper, maid.isLeashed(), "fixture must leash the maid to a real holder");

        CompoundTag tag = saveMaid(helper, maid);
        assertTrue(helper, tag.contains("leash"),
                "a maid leashed to a real holder must keep her leash in the save");
        helper.succeed();
    }

    private static CompoundTag saveMaid(GameTestHelper helper, EntityMaid maid) {
        TagValueOutput output = TagValueOutput.createWithContext(
                ProblemReporter.DISCARDING, helper.getLevel().registryAccess());
        maid.saveWithoutId(output);
        return output.buildResult();
    }

    private static void assertTrue(GameTestHelper helper, boolean condition, String message) {
        if (!condition) {
            throw helper.assertionException(message);
        }
    }
}
