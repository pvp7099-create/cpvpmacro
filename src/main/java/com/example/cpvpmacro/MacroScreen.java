package com.example.cpvpmacro;

import net.minecraft.client.gui.components.AbstractSliderButton;
import net.minecraft.client.gui.components.Button;
import net.minecraft.client.gui.screens.Screen;
import net.minecraft.network.chat.Component;
import java.util.function.IntConsumer;
import java.util.function.IntSupplier;
import java.util.function.BooleanSupplier;
import java.util.function.Consumer;

public class MacroScreen extends Screen {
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

    private void toggle(int x, int y, int w, String name, BooleanSupplier get, Consumer<Boolean> set) {
        addRenderableWidget(Button.builder(label(name, get.getAsBoolean()), b -> {
            set.accept(!get.getAsBoolean());
            b.setMessage(label(name, get.getAsBoolean()));
            Config.save();
        }).bounds(x, y, w, 20).build());
    }
    private static Component label(String n, boolean on) { return Component.literal(n + ": " + (on ? "ON" : "OFF")); }

    @Override
    protected void init() {
        Config c = Config.INSTANCE;
        int w = 150, gap = 6, left = this.width / 2 - w - gap / 2, right = this.width / 2 + gap / 2, y = 40;
        addRenderableWidget(Button.builder(Component.literal("CPvP Macro  -  keys: Controls menu"), b -> {})
                .bounds(this.width / 2 - 156, 12, 312, 20).build()).active = false;
        toggle(left, y, w, "Crystal", () -> c.crystal, v -> c.crystal = v);
        toggle(right, y, w, "Anchor", () -> c.anchor, v -> c.anchor = v);
        y += 26;
        toggle(left, y, w, "Double Anchor", () -> c.doubleAnchor, v -> c.doubleAnchor = v);
        toggle(right, y, w, "Auto Totem", () -> c.autoTotem, v -> c.autoTotem = v);
        y += 36;
        addRenderableWidget(new IntSlider(left, y, w, "Place delay", 0, 10, () -> c.placeDelay, v -> c.placeDelay = v));
        addRenderableWidget(new IntSlider(right, y, w, "Hit delay", 0, 10, () -> c.hitDelay, v -> c.hitDelay = v));
        y += 26;
        addRenderableWidget(new IntSlider(left, y, w, "Switch delay", 0, 10, () -> c.switchDelay, v -> c.switchDelay = v));
        addRenderableWidget(new IntSlider(right, y, w, "Glowstone delay", 0, 10, () -> c.glowstoneDelay, v -> c.glowstoneDelay = v));
        y += 26;
        addRenderableWidget(new IntSlider(left, y, w, "Explode delay", 0, 10, () -> c.explodeDelay, v -> c.explodeDelay = v));
        addRenderableWidget(new IntSlider(right, y, w, "Explode slot", 1, 9, () -> c.explodeSlot, v -> c.explodeSlot = v));
        y += 36;
        addRenderableWidget(Button.builder(Component.literal("Done"), b -> onClose())
                .bounds(this.width / 2 - 75, y, 150, 20).build());
    }
}
