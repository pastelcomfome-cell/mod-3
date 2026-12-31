package com.boxpvp.quickjaula;

import net.fabricmc.api.ClientModInitializer;
import net.fabricmc.fabric.api.client.rendering.v1.hud.HudElementRegistry;
import net.minecraft.client.Minecraft;
import net.minecraft.resources.Identifier;
import org.lwjgl.glfw.GLFW;
import java.util.ArrayDeque;

public class Cps implements ClientModInitializer {
    private static final ArrayDeque<Long> esq = new ArrayDeque<>(), dir = new ArrayDeque<>();
    private boolean antesEsq, antesDir;

    // chamado pelo QuickJaula: soma o uso pelo R no contador direito da tela
    static void contarDireito() {
        dir.add(System.currentTimeMillis());
    }

    @Override
    public void onInitializeClient() {
        HudElementRegistry.addLast(Identifier.fromNamespaceAndPath("quickjaula", "cps"), (g, delta) -> {
            Minecraft mc = Minecraft.getInstance();
            long agora = System.currentTimeMillis();
            long janela = mc.getWindow().handle();
            boolean e = GLFW.glfwGetMouseButton(janela, GLFW.GLFW_MOUSE_BUTTON_LEFT) == GLFW.GLFW_PRESS;
            boolean d = GLFW.glfwGetMouseButton(janela, GLFW.GLFW_MOUSE_BUTTON_RIGHT) == GLFW.GLFW_PRESS;
            if (mc.screen == null) {
                if (e && !antesEsq) esq.add(agora);
                if (d && !antesDir) dir.add(agora);
            }
            antesEsq = e;
            antesDir = d;
            while (!esq.isEmpty() && agora - esq.peek() > 1000) esq.poll();
            while (!dir.isEmpty() && agora - dir.peek() > 1000) dir.poll();

            if (mc.options.hideGui) return;
            String texto = esq.size() + " | " + dir.size() + " CPS";
            int x = g.guiWidth() - mc.font.width(texto) - 5, y = 5;
            g.fill(x - 2, y - 2, x + mc.font.width(texto) + 2, y + 10, 0xA0101014);
            g.drawString(mc.font, texto, x, y, 0xFFFFFFFF, true);
        });
    }
}
