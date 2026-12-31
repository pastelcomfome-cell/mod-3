package com.boxpvp.quickjaula;

import com.mojang.blaze3d.platform.InputConstants;
import net.fabricmc.api.ClientModInitializer;
import net.fabricmc.fabric.api.client.event.lifecycle.v1.ClientTickEvents;
import net.fabricmc.fabric.api.client.keybinding.v1.KeyBindingHelper;
import net.minecraft.client.KeyMapping;
import net.minecraft.client.Minecraft;
import net.minecraft.resources.Identifier;
import net.minecraft.tags.ItemTags;
import net.minecraft.world.item.ItemStack;
import net.minecraft.world.item.Items;
import org.lwjgl.glfw.GLFW;

public class QuickJaula implements ClientModInitializer {
    private static final KeyMapping.Category CATEGORIA =
            KeyMapping.Category.register(Identifier.fromNamespaceAndPath("quickjaula", "geral"));

    private KeyMapping tecla;
    private int voltar = -1;   // slot para voltar; -1 = parado
    private int ticks;
    private boolean comendo;

    @Override
    public void onInitializeClient() {
        tecla = KeyBindingHelper.registerKeyBinding(new KeyMapping(
                "key.quickjaula.maca", InputConstants.Type.KEYSYM, GLFW.GLFW_KEY_R, CATEGORIA));
        ClientTickEvents.START_CLIENT_TICK.register(this::tick);
    }

    private void tick(Minecraft mc) {
        boolean apertou = false;
        while (tecla.consumeClick()) apertou = true;

        if (mc.player == null) {
            if (voltar >= 0) parar(mc);
            return;
        }
        var inv = mc.player.getInventory();

        if (voltar < 0) {
            if (!apertou || mc.screen != null) return;
            int maca = -1, espada = -1;
            for (int i = 0; i < 9; i++) {
                ItemStack item = inv.getItem(i);
                if (maca < 0 && (item.is(Items.GOLDEN_APPLE) || item.is(Items.ENCHANTED_GOLDEN_APPLE))) maca = i;
                if (espada < 0 && item.is(ItemTags.SWORDS)) espada = i;
            }
            if (maca < 0) return;
            voltar = espada >= 0 ? espada : inv.getSelectedSlot();
            ticks = 0;
            comendo = false;
            inv.setSelectedSlot(maca);
            mc.options.keyUse.setDown(true);
            return;
        }

        ticks++;
        if (mc.player.isUsingItem()) comendo = true;
        if ((comendo && !mc.player.isUsingItem()) || ticks > 50
                || mc.screen != null || !mc.player.isAlive()) {
            parar(mc);
        } else {
            mc.options.keyUse.setDown(true);
        }
    }

    private void parar(Minecraft mc) {
        mc.options.keyUse.setDown(false);
        if (mc.player != null) mc.player.getInventory().setSelectedSlot(voltar);
        voltar = -1;
    }
}
