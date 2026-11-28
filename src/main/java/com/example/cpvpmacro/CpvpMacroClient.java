package com.example.cpvpmacro;

import com.mojang.blaze3d.platform.InputConstants;
import net.fabricmc.api.ClientModInitializer;
import net.fabricmc.fabric.api.client.event.lifecycle.v1.ClientTickEvents;
import net.fabricmc.fabric.api.client.keybinding.v1.KeyBindingHelper;
import net.minecraft.client.KeyMapping;
import net.minecraft.client.Minecraft;
import net.minecraft.client.player.LocalPlayer;
import net.minecraft.network.chat.Component;
import net.minecraft.world.InteractionHand;
import net.minecraft.world.entity.Entity;
import net.minecraft.world.entity.boss.enderdragon.EndCrystal;
import net.minecraft.world.inventory.ClickType;
import net.minecraft.world.item.Item;
import net.minecraft.world.item.Items;
import net.minecraft.world.level.block.Blocks;
import net.minecraft.world.level.block.RespawnAnchorBlock;
import net.minecraft.world.phys.BlockHitResult;
import net.minecraft.world.phys.EntityHitResult;
import net.minecraft.world.phys.HitResult;
import org.lwjgl.glfw.GLFW;

/**
 * Keys (rebind in Controls): Right Shift = menu, Z = Crystal (hold), X = Anchor (hold),
 * V = Double Anchor (hold), B = Auto Totem (toggle).
 */
public class CpvpMacroClient implements ClientModInitializer {
    private static KeyMapping menuKey, crystalKey, anchorKey, doubleKey, totemKey;
    private int cd = 0, hitCd = 0, totemCd = 0;
    private boolean totemOn = false;

    private static KeyMapping key(String id, int code) {
        return KeyBindingHelper.registerKeyBinding(new KeyMapping(
                "key.cpvpmacro." + id, InputConstants.Type.KEYSYM, code, KeyMapping.Category.MISC));
    }

    @Override
    public void onInitializeClient() {
        Config.load();
        menuKey = key("menu", GLFW.GLFW_KEY_RIGHT_SHIFT);
        crystalKey = key("crystal", GLFW.GLFW_KEY_Z);
        anchorKey = key("anchor", GLFW.GLFW_KEY_X);
        doubleKey = key("double_anchor", GLFW.GLFW_KEY_V);
        totemKey = key("auto_totem", GLFW.GLFW_KEY_B);
        ClientTickEvents.END_CLIENT_TICK.register(this::tick);
    }

    private void tick(Minecraft mc) {
        while (menuKey.consumeClick()) mc.setScreen(new MacroScreen());
        while (totemKey.consumeClick()) {
            totemOn = !totemOn;
            if (mc.player != null)
                mc.player.displayClientMessage(Component.literal("Auto Totem: " + (totemOn ? "ON" : "OFF")), true);
        }
        LocalPlayer p = mc.player;
        if (p == null || mc.level == null || mc.gameMode == null) return;
        Config c = Config.INSTANCE;

        if (cd > 0) cd--;
        if (hitCd > 0) hitCd--;
        if (totemCd > 0) totemCd--;

        if (totemOn && c.autoTotem) autoTotem(mc, p);

        if (mc.screen != null) return;
        HitResult hit = mc.hitResult;
        if (hit == null) return;

        if (c.crystal && crystalKey.isDown()) crystal(mc, p, hit, c);
        else if (c.doubleAnchor && doubleKey.isDown()) anchor(mc, p, hit, c, 2);
        else if (c.anchor && anchorKey.isDown()) anchor(mc, p, hit, c, 1);
    }

    private void crystal(Minecraft mc, LocalPlayer p, HitResult hit, Config c) {
        if (hit.getType() == HitResult.Type.ENTITY && hitCd == 0) {
            Entity e = ((EntityHitResult) hit).getEntity();
            if (e instanceof EndCrystal) {
                mc.gameMode.attack(p, e);
                p.swing(InteractionHand.MAIN_HAND);
                hitCd = c.hitDelay;
            }
            return;
        }
        if (hit.getType() == HitResult.Type.BLOCK && cd == 0) {
            BlockHitResult bhr = (BlockHitResult) hit;
            var s = mc.level.getBlockState(bhr.getBlockPos());
            if (!s.is(Blocks.OBSIDIAN) && !s.is(Blocks.BEDROCK)) return;
            if (!p.getMainHandItem().is(Items.END_CRYSTAL)) {
                int slot = find(p, Items.END_CRYSTAL);
                if (slot < 0) return;
                p.getInventory().setSelectedSlot(slot);
                cd = c.switchDelay;
                return;
            }
            mc.gameMode.useItemOn(p, InteractionHand.MAIN_HAND, bhr);
            p.swing(InteractionHand.MAIN_HAND);
            cd = c.placeDelay;
        }
    }

    private void anchor(Minecraft mc, LocalPlayer p, HitResult hit, Config c, int charges) {
        if (hit.getType() != HitResult.Type.BLOCK || cd != 0) return;
        BlockHitResult bhr = (BlockHitResult) hit;
        var s = mc.level.getBlockState(bhr.getBlockPos());
        if (!s.is(Blocks.RESPAWN_ANCHOR)) return;
        int charge = s.getValue(RespawnAnchorBlock.CHARGE);
        if (charge < charges) {
            if (!p.getMainHandItem().is(Items.GLOWSTONE)) {
                int slot = find(p, Items.GLOWSTONE);
                if (slot < 0) return;
                p.getInventory().setSelectedSlot(slot);
                cd = c.switchDelay;
                return;
            }
            mc.gameMode.useItemOn(p, InteractionHand.MAIN_HAND, bhr);
            p.swing(InteractionHand.MAIN_HAND);
            cd = c.glowstoneDelay;
        } else {
            int slot = Math.max(0, Math.min(8, c.explodeSlot - 1));
            if (p.getInventory().getSelectedSlot() != slot) {
                p.getInventory().setSelectedSlot(slot);
                cd = c.switchDelay;
                return;
            }
            mc.gameMode.useItemOn(p, InteractionHand.MAIN_HAND, bhr);
            p.swing(InteractionHand.MAIN_HAND);
            cd = c.explodeDelay;
        }
    }

    /** If the offhand has no totem, swap one in from the inventory. */
    private void autoTotem(Minecraft mc, LocalPlayer p) {
        if (totemCd > 0 || p.getOffhandItem().is(Items.TOTEM_OF_UNDYING)) return;
        for (int i = 0; i < 36; i++) {
            if (p.getInventory().getItem(i).is(Items.TOTEM_OF_UNDYING)) {
                int menuSlot = i < 9 ? 36 + i : i; // hotbar 36-44, main 9-35
                mc.gameMode.handleInventoryMouseClick(p.inventoryMenu.containerId, menuSlot, 40, ClickType.SWAP, p);
                totemCd = 5;
                return;
            }
        }
    }

    private static int find(LocalPlayer p, Item item) {
        for (int i = 0; i < 9; i++) if (p.getInventory().getItem(i).is(item)) return i;
        return -1;
    }
}
