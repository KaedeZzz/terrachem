package com.terrachem.mod.client;

import com.terrachem.mod.blockentity.ChemicalMachineAccess;
import com.terrachem.mod.menu.IndustrialMachineMenu;
import net.minecraft.client.gui.GuiGraphics;
import net.minecraft.client.gui.screens.inventory.AbstractContainerScreen;
import net.minecraft.network.chat.Component;
import net.minecraft.world.entity.player.Inventory;
import net.minecraft.world.inventory.ContainerData;
import net.minecraft.world.inventory.Slot;

/**
 * Natural-Metal Industrial Machine GUI:
 * Brushed dark steel frame, live Green/Yellow/Red LED status indicator,
 * vertical fluid gauge columns, progress bar, and real-time physical topology diagnostics.
 */
public class IndustrialMachineScreen extends AbstractContainerScreen<IndustrialMachineMenu> {
    private static final int COL_FRAME_OUTER = 0xFF15191F;
    private static final int COL_FRAME_RIM = 0xFF6B7888;
    private static final int COL_BG = 0xFF232932;
    private static final int COL_PANEL = 0xFF181D24;
    private static final int COL_SLOT_BG = 0xFF12161C;
    private static final int COL_SLOT_RIM = 0xFF475261;
    private static final int COL_TEXT = 0xFFDDE6F0;
    private static final int COL_SUBTEXT = 0xFF8C9CAC;

    public IndustrialMachineScreen(IndustrialMachineMenu menu, Inventory playerInventory, Component title) {
        super(menu, playerInventory, title);
        this.imageWidth = 176;
        this.imageHeight = 186;
        this.titleLabelX = 8;
        this.titleLabelY = 6;
        this.inventoryLabelX = 8;
        this.inventoryLabelY = 93;
    }

    @Override
    protected void renderBg(GuiGraphics g, float partialTick, int mouseX, int mouseY) {
        int x = leftPos;
        int y = topPos;

        // Outer metallic bezel
        g.fill(x - 1, y - 1, x + imageWidth + 1, y + imageHeight + 1, COL_FRAME_OUTER);
        g.fill(x, y, x + imageWidth, y + imageHeight, COL_FRAME_RIM);
        g.fill(x + 1, y + 1, x + imageWidth - 1, y + imageHeight - 1, COL_BG);

        // Header bar & upper telemetry strip
        g.fill(x + 6, y + 16, x + imageWidth - 6, y + 30, COL_PANEL);
        // Machine workspace area
        g.fill(x + 6, y + 32, x + imageWidth - 6, y + 89, COL_PANEL);

        ContainerData d = menu.getData();
        int status = d.get(IndustrialMachineMenu.IDX_STATUS);
        int ledCol = switch (status) {
            case 0 -> 0xFF4DFF88; // RUNNING green
            case 1 -> 0xFFF2C84B; // IDLE yellow
            default -> 0xFFFF5252; // BLOCKED red
        };
        // Status LED pill at top-right
        g.fill(x + imageWidth - 22, y + 5, x + imageWidth - 8, y + 13, 0xFF0E1216);
        g.fill(x + imageWidth - 21, y + 6, x + imageWidth - 9, y + 12, ledCol);

        // Left fluid tank gauge (Input fluid: x+14..x+30, y+36..y+78)
        drawFluidGauge(g, x + 14, y + 36, 16, 42,
                d.get(IndustrialMachineMenu.IDX_IN_FLUID_AMT),
                d.get(IndustrialMachineMenu.IDX_IN_FLUID_CAP),
                d.get(IndustrialMachineMenu.IDX_IN_FLUID_ID));

        // Right fluid tank gauge (Output fluid: x+146..x+162, y+36..y+78)
        drawFluidGauge(g, x + 146, y + 36, 16, 42,
                d.get(IndustrialMachineMenu.IDX_OUT_FLUID_AMT),
                d.get(IndustrialMachineMenu.IDX_OUT_FLUID_CAP),
                d.get(IndustrialMachineMenu.IDX_OUT_FLUID_ID));

        // Progress bar (x+78..x+108, y+51..y+58)
        int prog = d.get(IndustrialMachineMenu.IDX_PROGRESS);
        int maxP = Math.max(1, d.get(IndustrialMachineMenu.IDX_MAX_PROGRESS));
        g.fill(x + 78, y + 51, x + 108, y + 58, COL_SLOT_BG);
        int fillW = (int) Math.round(30.0 * Math.min(1.0, (double) prog / maxP));
        if (fillW > 0) {
            g.fill(x + 78, y + 51, x + 78 + fillW, y + 58, ledCol);
        }

        // Draw crisp metallic recessed frames for every slot
        for (Slot slot : menu.slots) {
            int sx = x + slot.x;
            int sy = y + slot.y;
            g.fill(sx - 1, sy - 1, sx + 17, sy + 17, COL_SLOT_RIM);
            g.fill(sx, sy, sx + 16, sy + 16, COL_SLOT_BG);
        }
    }

    private void drawFluidGauge(GuiGraphics g, int x, int y, int w, int h, int amount, int cap, int fluidId) {
        g.fill(x - 1, y - 1, x + w + 1, y + h + 1, COL_SLOT_RIM);
        g.fill(x, y, x + w, y + h, COL_SLOT_BG);
        if (amount > 0 && cap > 0) {
            int fh = Math.max(2, (int) Math.round(h * Math.min(1.0, (double) amount / cap)));
            int col = ChemicalMachineAccess.fluidColor(fluidId);
            g.fill(x, y + h - fh, x + w, y + h, col);
        }
        // Subtle scale ticks
        for (int ty = y + 8; ty < y + h; ty += 10) {
            g.fill(x, ty, x + 4, ty + 1, 0x88DDE6F0);
        }
    }

    @Override
    protected void renderLabels(GuiGraphics g, int mouseX, int mouseY) {
        g.drawString(font, title, titleLabelX, titleLabelY, COL_TEXT, false);

        ContainerData d = menu.getData();
        double speed = d.get(IndustrialMachineMenu.IDX_SPEED_X10) / 10.0;
        int valid = d.get(IndustrialMachineMenu.IDX_VALID);
        int status = d.get(IndustrialMachineMenu.IDX_STATUS);

        String diag;
        if (menu.getBlockEntity() instanceof ChemicalMachineAccess acc && !acc.getDiagnosticText().isEmpty()) {
            diag = acc.getDiagnosticText();
        } else {
            diag = valid == 1 ? ("拓扑正常 | 速度 " + String.format("%.1fx", speed)) : "拓扑异常: 请检查模块";
        }
        int diagCol = valid == 0 ? 0xFFFF7A7A : (status == 1 ? 0xFFF2D479 : 0xFF7DFFB0);
        g.drawString(font, font.plainSubstrByWidth(diag, 158), 9, 19, diagCol, false);

        // Speed badge under progress bar
        String spdText = String.format("%.1fx", speed);
        g.drawString(font, spdText, 82, 62, COL_SUBTEXT, false);

        // Fluid mB micro-labels
        int inAmt = d.get(IndustrialMachineMenu.IDX_IN_FLUID_AMT);
        int outAmt = d.get(IndustrialMachineMenu.IDX_OUT_FLUID_AMT);
        g.drawString(font, (inAmt / 1000) + "B", 15, 80, COL_SUBTEXT, false);
        g.drawString(font, (outAmt / 1000) + "B", 147, 80, COL_SUBTEXT, false);

        g.drawString(font, playerInventoryTitle, inventoryLabelX, inventoryLabelY, COL_SUBTEXT, false);
    }

    @Override
    public void render(GuiGraphics g, int mouseX, int mouseY, float partialTick) {
        renderBackground(g, mouseX, mouseY, partialTick);
        super.render(g, mouseX, mouseY, partialTick);
        renderTooltip(g, mouseX, mouseY);

        // Hover tooltips for input/output fluid gauges
        ContainerData d = menu.getData();
        if (isHovering(14, 36, 16, 42, mouseX, mouseY)) {
            int amt = d.get(IndustrialMachineMenu.IDX_IN_FLUID_AMT);
            int cap = d.get(IndustrialMachineMenu.IDX_IN_FLUID_CAP);
            int id = d.get(IndustrialMachineMenu.IDX_IN_FLUID_ID);
            g.renderTooltip(font, Component.literal("输入液罐: " + ChemicalMachineAccess.fluidLabel(id) + " (" + amt + "/" + cap + " mB)"), mouseX, mouseY);
        } else if (isHovering(146, 36, 16, 42, mouseX, mouseY)) {
            int amt = d.get(IndustrialMachineMenu.IDX_OUT_FLUID_AMT);
            int cap = d.get(IndustrialMachineMenu.IDX_OUT_FLUID_CAP);
            int id = d.get(IndustrialMachineMenu.IDX_OUT_FLUID_ID);
            g.renderTooltip(font, Component.literal("输出液罐: " + ChemicalMachineAccess.fluidLabel(id) + " (" + amt + "/" + cap + " mB)"), mouseX, mouseY);
        }
    }
}
