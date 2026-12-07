package com.terrachem.mod.client;

import com.terrachem.mod.network.TelexSyncPayload;
import net.minecraft.client.Minecraft;

public final class ClientTelexCache {
    private static TelexSyncPayload latest = null;

    private ClientTelexCache() {}

    public static TelexSyncPayload getLatest() {
        return latest;
    }

    public static void handleSync(TelexSyncPayload payload) {
        latest = payload;
        Minecraft mc = Minecraft.getInstance();
        if (payload.openScreen()) {
            mc.setScreen(new TelexScreen());
        } else if (mc.screen instanceof TelexScreen screen) {
            screen.refreshButtons();
        }
    }
}
