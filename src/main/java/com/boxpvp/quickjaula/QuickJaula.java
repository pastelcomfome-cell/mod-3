package com.boxpvp.quickjaula;

import com.mojang.blaze3d.platform.InputConstants;
import net.fabricmc.api.ClientModInitializer;
import net.fabricmc.fabric.api.client.event.lifecycle.v1.ClientTickEvents;
import net.fabricmc.fabric.api.client.keybinding.v1.KeyBindingHelper;
import net.fabricmc.loader.api.FabricLoader;
import net.minecraft.client.KeyMapping;
import net.minecraft.client.Minecraft;
import net.minecraft.client.gui.GuiGraphics;
import net.minecraft.client.gui.components.Button;
import net.minecraft.client.gui.screens.Screen;
import net.minecraft.network.chat.Component;
import net.minecraft.resources.Identifier;
import net.minecraft.tags.ItemTags;
import net.minecraft.world.item.ItemStack;
import net.minecraft.world.item.Items;
import org.lwjgl.glfw.GLFW;

import java.io.IOException;
import java.nio.file.Files;
import java.nio.file.Path;

public class QuickJaula implements ClientModInitializer {
    private static final KeyMapping.Category CATEGORIA =
            KeyMapping.Category.register(Identifier.fromNamespaceAndPath("quickjaula", "geral"));
    private final Path arquivo = FabricLoader.getInstance().getConfigDir().resolve("quickjaula.txt");

    private KeyMapping usar, menu;
    private int slot = -1;           // 0 a 8; -1 = maca dourada
    private int voltar = -1;         // slot para voltar; -1 = parado
    private int ticks;
    private boolean comendo, instantaneo;

    @Override
    public void onInitializeClient() {
        usar = KeyBindingHelper.registerKeyBinding(new KeyMapping(
                "key.quickjaula.maca", InputConstants.Type.KEYSYM, GLFW.GLFW_KEY_R, CATEGORIA));
        menu = KeyBindingHelper.registerKeyBinding(new KeyMapping(
                "Abrir menu", InputConstants.Type.KEYSYM, GLFW.GLFW_KEY_K, CATEGORIA));
        try {
            if (Files.exists(arquivo)) slot = Integer.parseInt(Files.readString(arquivo).strip());
        } catch (IOException | NumberFormatException ignorado) {
        }
        if (slot < -1 || slot > 8) slot = -1;
        ClientTickEvents.START_CLIENT_TICK.register(this::tick);
    }

    private void escolherSlot(int novo) {
        slot = novo;
        try {
            Files.writeString(arquivo, String.valueOf(slot));
        } catch (IOException ignorado) {
        }
    }

    private void tick(Minecraft mc) {
        boolean apertou = false, quisMenu = false;
        while (usar.consumeClick()) apertou = true;
        while (menu.consumeClick()) quisMenu = true;

        if (mc.player == null) {
            if (voltar >= 0) parar(mc);
            return;
        }
        var inv = mc.player.getInventory();

        if (voltar < 0) {
            if (mc.screen != null) return;
            if (quisMenu) {
                mc.setScreen(new Menu());
                return;
            }
            if (!apertou) return;
            int alvo = -1, espada = -1;
            for (int i = 0; i < 9; i++) {
                ItemStack item = inv.getItem(i);
                boolean serve = slot >= 0
                        ? i == slot && !item.isEmpty()
                        : item.is(Items.GOLDEN_APPLE) || item.is(Items.ENCHANTED_GOLDEN_APPLE);
                if (alvo < 0 && serve) alvo = i;
                if (espada < 0 && item.is(ItemTags.SWORDS)) espada = i;
            }
            if (alvo < 0) return;
            Cps.contarDireito();
            voltar = espada >= 0 ? espada : inv.getSelectedSlot();
            ticks = 0;
            comendo = false;
            // itens sem tempo de uso (perola, pocao arremessavel) sao usados uma vez so
            instantaneo = inv.getItem(alvo).getUseDuration(mc.player) == 0;
            inv.setSelectedSlot(alvo);
            mc.options.keyUse.setDown(true);
            return;
        }

        ticks++;
        if (mc.player.isUsingItem()) comendo = true;
        if ((instantaneo && ticks >= 4) || (comendo && !mc.player.isUsingItem())
                || ticks > 50 || mc.screen != null || !mc.player.isAlive()) {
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

    private class Menu extends Screen {
        Menu() {
            super(Component.literal("QuickJaula"));
        }

        @Override
        protected void init() {
            int x = width / 2 - 108, y = height / 2 - 10;
            for (int i = 0; i < 9; i++) {
                int n = i;
                addRenderableWidget(Button.builder(Component.literal(String.valueOf(n + 1)), b -> {
                    escolherSlot(n);
                    onClose();
                }).bounds(x + i * 24, y, 22, 20).build());
            }
            addRenderableWidget(Button.builder(Component.literal("Automático (maçã dourada)"), b -> {
                escolherSlot(-1);
                onClose();
            }).bounds(width / 2 - 90, y + 30, 180, 20).build());
        }

        @Override
        public void render(GuiGraphics g, int mouseX, int mouseY, float delta) {
            super.render(g, mouseX, mouseY, delta);
            int x = width / 2 - 108, y = height / 2 - 10;
            g.drawCenteredString(font, "Qual espaço da hotbar usar?", width / 2, y - 40, 0xFFFFFFFF);
            if (minecraft.player == null) return;
            for (int i = 0; i < 9; i++) {
                if (i == slot) g.fill(x + i * 24 + 1, y - 22, x + i * 24 + 21, y - 2, 0xA055FF55);
                g.renderItem(minecraft.player.getInventory().getItem(i), x + i * 24 + 3, y - 20);
            }
        }

        @Override
        public boolean isPauseScreen() {
            return false;
        }
    }
}
