package com.terrachem.mod.client;

import com.terrachem.mod.data.TerraChemSavedData;
import com.terrachem.mod.network.TelexActionPayload;
import com.terrachem.mod.network.TelexSyncPayload;
import net.minecraft.client.gui.GuiGraphics;
import net.minecraft.client.gui.components.Button;
import net.minecraft.client.gui.screens.Screen;
import net.minecraft.network.chat.Component;
import net.neoforged.neoforge.network.PacketDistributor;

/**
 * Retro-futuristic CRT Terminal UI for TerraChem Frontier Charter & Orbital Supply-Demand.
 */
public class TelexScreen extends Screen {
    private static final int PANEL_W = 340;
    private static final int PANEL_H = 224;

    // Retro CRT Palette
    private static final int COL_BG = 0xF20B1410;
    private static final int COL_BORDER = 0xFF39D98A;
    private static final int COL_SUBPANEL = 0xFF12211A;
    private static final int COL_PHOSPHOR = 0xFF66FFAA;
    private static final int COL_AMBER = 0xFFFFC15E;
    private static final int COL_DIM = 0xFF7CA692;
    private static final int COL_BAR_BG = 0xFF1D3328;

    private Button orderCoreBtn;
    private Button unlockPatentBtn;
    private Button cycleContractBtn;

    public TelexScreen() {
        super(Component.translatable("screen.terrachem.telex_title"));
    }

    @Override
    protected void init() {
        int left = (this.width - PANEL_W) / 2;
        int top = (this.height - PANEL_H) / 2;

        cycleContractBtn = Button.builder(Component.translatable("screen.terrachem.btn_cycle_contract"),
                        b -> PacketDistributor.sendToServer(new TelexActionPayload(TelexActionPayload.ACTION_CYCLE_CONTRACT)))
                .bounds(left + 176, top + 92, 152, 18)
                .build();

        orderCoreBtn = Button.builder(Component.translatable("screen.terrachem.btn_order_core", TerraChemSavedData.PRECISION_CORE_COST_CREDITS),
                        b -> PacketDistributor.sendToServer(new TelexActionPayload(TelexActionPayload.ACTION_ORDER_CORE)))
                .bounds(left + 176, top + 114, 152, 18)
                .build();

        unlockPatentBtn = Button.builder(Component.translatable("screen.terrachem.btn_unlock_tier2",
                                TerraChemSavedData.TIER2_PATENT_COST_CREDITS, TerraChemSavedData.TIER2_PATENT_COST_RESEARCH),
                        b -> PacketDistributor.sendToServer(new TelexActionPayload(TelexActionPayload.ACTION_UNLOCK_TIER2)))
                .bounds(left + 176, top + 136, 152, 18)
                .build();

        addRenderableWidget(cycleContractBtn);
        addRenderableWidget(orderCoreBtn);
        addRenderableWidget(unlockPatentBtn);
        refreshButtons();
    }

    public void refreshButtons() {
        TelexSyncPayload data = ClientTelexCache.getLatest();
        if (data == null || orderCoreBtn == null) return;
        orderCoreBtn.active = data.credits() >= TerraChemSavedData.PRECISION_CORE_COST_CREDITS;
        unlockPatentBtn.active = !data.tier2Unlocked()
                && data.credits() >= TerraChemSavedData.TIER2_PATENT_COST_CREDITS
                && data.researchData() >= TerraChemSavedData.TIER2_PATENT_COST_RESEARCH;
        if (data.tier2Unlocked()) {
            unlockPatentBtn.setMessage(Component.translatable("screen.terrachem.btn_tier2_unlocked"));
        }
    }

    @Override
    public void render(GuiGraphics g, int mouseX, int mouseY, float partialTick) {
        renderBackground(g, mouseX, mouseY, partialTick);

        int left = (this.width - PANEL_W) / 2;
        int top = (this.height - PANEL_H) / 2;

        // Outer CRT bezel & frame
        g.fill(left - 2, top - 2, left + PANEL_W + 2, top + PANEL_H + 2, COL_BORDER);
        g.fill(left, top, left + PANEL_W, top + PANEL_H, COL_BG);

        // Header bar
        g.fill(left + 4, top + 4, left + PANEL_W - 4, top + 24, COL_SUBPANEL);
        g.drawString(font, Component.translatable("screen.terrachem.telex_header"), left + 10, top + 10, COL_PHOSPHOR, false);

        TelexSyncPayload data = ClientTelexCache.getLatest();
        if (data != null) {
            String stats = "CR: " + data.credits() + "  |  RD: " + data.researchData()
                    + "  |  " + (data.tier2Unlocked() ? "TIER II" : "TIER I");
            int sw = font.width(stats);
            g.drawString(font, stats, left + PANEL_W - 10 - sw, top + 10, COL_AMBER, false);

            // Left panel: Outpost Continuous Throughput Telemetry
            g.fill(left + 8, top + 30, left + 166, top + 158, COL_SUBPANEL);
            g.drawString(font, Component.translatable("screen.terrachem.outpost_section", data.outpostLevel()), left + 14, top + 36, COL_PHOSPHOR, false);

            drawMeter(g, left + 14, top + 54, 144, Component.translatable("screen.terrachem.prosperity").getString(),
                    data.outpostProsperity(), 1000, COL_AMBER);
            drawMeter(g, left + 14, top + 84, 144, Component.translatable("screen.terrachem.fuel_flow").getString(),
                    data.fuelThroughputPct(), 100, COL_PHOSPHOR);
            drawMeter(g, left + 14, top + 114, 144, Component.translatable("screen.terrachem.nutrient_flow").getString(),
                    data.nutrientThroughputPct(), 100, 0xFF5CE07A);

            g.drawString(font, Component.translatable("screen.terrachem.flow_hint"), left + 14, top + 144, COL_DIM, false);

            // Right panel: Active Orbital Contract & Drops
            g.fill(left + 172, top + 30, left + PANEL_W - 8, top + 158, COL_SUBPANEL);
            g.drawString(font, Component.translatable("screen.terrachem.contract_section"), left + 178, top + 36, COL_AMBER, false);

            Component contractLabel = Component.translatable(data.contractLabelKey());
            g.drawString(font, contractLabel, left + 178, top + 50, COL_PHOSPHOR, false);
            drawMeter(g, left + 178, top + 64, 148,
                    "+" + data.contractRewardCredits() + " CR" + (data.contractBonusCores() > 0 ? " +" + data.contractBonusCores() + " Core" : ""),
                    data.contractProgress(), Math.max(1, data.contractTarget()), COL_AMBER);

            // Bottom panel: Orbital Telex Log
            g.fill(left + 8, top + 164, left + PANEL_W - 8, top + PANEL_H - 8, COL_SUBPANEL);
            g.drawString(font, Component.translatable("screen.terrachem.telex_log_header"), left + 14, top + 169, COL_DIM, false);
            int y = top + 181;
            int shown = 0;
            for (String line : data.telexLog()) {
                if (shown >= 3) break;
                String trimmed = font.plainSubstrByWidth(line, PANEL_W - 28);
                g.drawString(font, "> " + trimmed, left + 14, y, COL_PHOSPHOR, false);
                y += 11;
                shown++;
            }
        }

        super.render(g, mouseX, mouseY, partialTick);
    }

    private void drawMeter(GuiGraphics g, int x, int y, int w, String label, int val, int max, int barColor) {
        g.drawString(font, label + ": " + val + "/" + max, x, y, COL_DIM, false);
        g.fill(x, y + 10, x + w, y + 17, COL_BAR_BG);
        int fillW = (int) Math.round(w * Math.min(1.0, (double) val / (double) Math.max(1, max)));
        if (fillW > 0) {
            g.fill(x, y + 10, x + fillW, y + 17, barColor);
        }
    }

    @Override
    public boolean isPauseScreen() {
        return false;
    }
}
