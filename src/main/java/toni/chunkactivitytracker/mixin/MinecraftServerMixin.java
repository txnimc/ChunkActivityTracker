package toni.chunkactivitytracker.mixin;

import net.minecraft.server.MinecraftServer;
import org.spongepowered.asm.mixin.Mixin;
import org.spongepowered.asm.mixin.injection.At;
import org.spongepowered.asm.mixin.injection.Inject;
import org.spongepowered.asm.mixin.injection.callback.CallbackInfo;
import org.spongepowered.asm.mixin.injection.callback.CallbackInfoReturnable;
import toni.chunkactivitytracker.ChunkActivityTracker;

import java.util.function.BooleanSupplier;

@Mixin(MinecraftServer.class)
public abstract class MinecraftServerMixin {
    @Inject(method = "tickServer", at = @At("HEAD"))
    private void chunkactivitytracker$onTick(BooleanSupplier hasTimeLeft, CallbackInfo ci) {
        ChunkActivityTracker.onServerTick((MinecraftServer) (Object) this);
    }

    //? if >=1.17 {
    @Inject(method = "saveEverything", at = @At("TAIL"))
    //?} else {
    /*@Inject(method = "saveAllChunks", at = @At("TAIL"))
    *///?}
    private void chunkactivitytracker$onSave(boolean suppressLogs, boolean flush, boolean force, CallbackInfoReturnable<Boolean> cir) {
        ChunkActivityTracker.onServerSaved((MinecraftServer) (Object) this);
    }

    @Inject(method = "stopServer", at = @At("TAIL"))
    private void chunkactivitytracker$onStopped(CallbackInfo ci) {
        ChunkActivityTracker.onServerStopped();
    }
}
