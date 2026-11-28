package com.github.tartaricacid.touhoulittlemaid.mixin.client;

import net.minecraft.client.multiplayer.ClientLevel;
import net.minecraft.client.multiplayer.MultiPlayerGameMode;
import net.minecraft.client.multiplayer.prediction.PredictiveAction;
import org.spongepowered.asm.mixin.Mixin;
import org.spongepowered.asm.mixin.gen.Invoker;

/**
 * 供 {@code CancelSaddleMaidEvent} 以原版的序列号机制向服务端发使用物品的包。
 */
@Mixin(MultiPlayerGameMode.class)
public interface MultiPlayerGameModeInvoker {
    @Invoker("startPrediction")
    void tlm$startPrediction(ClientLevel level, PredictiveAction action);
}
