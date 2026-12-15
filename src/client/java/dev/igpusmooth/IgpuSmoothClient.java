package dev.igpusmooth;

import net.fabricmc.api.ClientModInitializer;
import org.slf4j.Logger;
import org.slf4j.LoggerFactory;

public final class IgpuSmoothClient implements ClientModInitializer {
    public static final Logger LOGGER = LoggerFactory.getLogger("igpu_smooth");

    @Override
    public void onInitializeClient() {
        LOGGER.info("Bye Stutter 0.2.0 by CpsTaper: native-buffer fixes and block-lighting scratch reuse active; game options unchanged.");
    }
}
