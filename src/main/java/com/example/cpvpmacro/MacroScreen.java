package com.example.cpvpmacro;

import net.minecraft.ChatFormatting;
import net.minecraft.client.gui.GuiGraphics;
import net.minecraft.client.gui.components.AbstractSliderButton;
import net.minecraft.client.gui.components.Button;
import net.minecraft.client.gui.screens.Screen;
import net.minecraft.network.chat.Component;
import java.util.function.BooleanSupplier;
import java.util.function.Consumer;
import java.util.function.IntConsumer;
import java.util.function.IntSupplier;

/** Dark two-column menu: module list on the left, selected module's settings on the right. */
public class MacroScreen extends Screen {
    private static int selected = 0;
    private static final String[] MODULES = {"Crystal", "Anchor", "Double Anchor", "Auto Totem"};

    private static final int W = 340, H = 200;
    private int px, py;

    public MacroScreen() { super(Component.literal("CPvP Macro")); }

    private static class IntSlider extends AbstractSliderButton {
        private final String label; private final int min, max; private final IntConsumer set;
        IntSlider(int x, int y, int w, String label, int min, int max, IntSupplier get, IntConsumer set) {
            super(x, y, w, 20, Component.empty(), (get.getAsInt() - min) / (double) (max - min));
            this.label = label; this.min = min; this.max = max; this.set = set;
            updateMessage();
        }
        private int val() { return min + (int) Math.round(this.value * (max - min)); }
        @Override protected void updateMessage() { setMessage(Component.literal(label + ": " + val())); }
        @Override protected void applyValue() { set.accept(val()); Config.save(); }
    }

    private boolean enabled(int i) {
        Config c = Config.INSTANCE;
        return switch (i) { case 0 -> c.crystal; case 1 -> c.anchor; case 2 -> c.doubleAnchor; default -> c.autoTotem; };
    }
    private void setEnabled(int i, boolean v) {
        Config c = Config.INSTANCE;
        switch (i) { case 0 -> c.crystal = v; case 1 -> c.anchor = v; case 2 -> c.doubleAnchor = v; default -> c.autoTotem = v; }
        Config.save();
    }

    @Override
    protected void init() {
        Config c = Config.INSTANCE;
        px = (this.width - W) / 2;
        py = (this.height - H) / 2;

        // left: module list
        for (int i = 0; i < MODULES.length; i++) {
            final int idx = i;
            Component name = Component.literal((i == selected ? "> " : "  ") + MODULES[i])
                    .withStyle(enabled(i) ? ChatFormatting.GREEN : ChatFormatting.GRAY);
            addRenderableWidget(Button.builder(name, b -> { selected = idx; rebuildWidgets(); })
                    .bounds(px + 8, py + 34 + i * 26, 100, 20).build());
        }

        // right: settings of selected module
        int rx = px + 122, rw = W - 122 - 10, y = py + 34;
        Button toggle = Button.builder(onOff("Enabled", enabled(selected)), b -> {
            setEnabled(selected, !enabled(selected));
            rebuildWidgets();
        }).bounds(rx, y, rw, 20).build();
        addRenderableWidget(toggle);
        y += 28;

        switch (selected) {
            case 0 -> {
                addRenderableWidget(new IntSlider(rx, y, rw, "Place delay", 0, 10, () -> c.placeDelay, v -> c.placeDelay = v)); y += 24;
                addRenderableWidget(new IntSlider(rx, y, rw, "Hit delay", 0, 10, () -> c.hitDelay, v -> c.hitDelay = v)); y += 24;
                addRenderableWidget(new IntSlider(rx, y, rw, "Switch delay", 0, 10, () -> c.switchDelay, v -> c.switchDelay = v));
            }
            case 1, 2 -> {
                addRenderableWidget(new IntSlider(rx, y, rw, "Glowstone delay", 0, 10, () -> c.glowstoneDelay, v -> c.glowstoneDelay = v)); y += 24;
                addRenderableWidget(new IntSlider(rx, y, rw, "Explode delay", 0, 10, () -> c.explodeDelay, v -> c.explodeDelay = v)); y += 24;
                addRenderableWidget(new IntSlider(rx, y, rw, "Switch delay", 0, 10, () -> c.switchDelay, v -> c.switchDelay = v)); y += 24;
                addRenderableWidget(new IntSlider(rx, y, rw, "Explode slot", 1, 9, () -> c.explodeSlot, v -> c.explodeSlot = v));
            }
            default -> { /* auto totem: toggle only */ }
        }

        addRenderableWidget(Button.builder(Component.literal("Close"), b -> onClose())
                .bounds(px + W - 70, py + H - 28, 60, 20).build());
    }

    private static Component onOff(String n, boolean on) {
        return Component.literal(n + ": " + (on ? "ON" : "OFF"))
                .withStyle(on ? ChatFormatting.GREEN : ChatFormatting.RED);
    }

    @Override
    public void render(GuiGraphics g, int mouseX, int mouseY, float delta) {
        g.fill(0, 0, this.width, this.height, 0x80000000);                 // dim background
        g.fill(px, py, px + W, py + H, 0xF0101018);                        // panel
        g.fill(px, py, px + W, py + 3, 0xFF7B5CFF);                        // accent bar
        g.fill(px, py + 3, px + 116, py + H, 0xF0181822);                  // sidebar
        g.drawString(this.font, "CPvP Macro", px + 8, py + 10, 0xFFFFFFFF);
        g.drawString(this.font, MODULES[selected], px + 122, py + 10, 0xFFB9A8FF);
        String hint = selected == 3 ? "Press B to toggle in game"
                : "Hold " + new String[]{"Z", "X", "V"}[selected] + " in game (rebind in Controls)";
        g.drawString(this.font, hint, px + 8, py + H - 20, 0xFF8888AA);
        super.render(g, mouseX, mouseY, delta);
    }
}
