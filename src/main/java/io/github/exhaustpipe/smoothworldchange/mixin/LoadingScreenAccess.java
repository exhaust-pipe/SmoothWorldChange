package io.github.exhaustpipe.smoothworldchange.mixin;

import net.minecraft.client.gui.screens.LevelLoadingScreen;
import net.minecraft.client.multiplayer.LevelLoadTracker;
import org.spongepowered.asm.mixin.Mixin;
import org.spongepowered.asm.mixin.gen.Accessor;

@Mixin(LevelLoadingScreen.class)
public interface LoadingScreenAccess {
    @Accessor("loadTracker")
    LevelLoadTracker smoothworldchange$tracker();
}
