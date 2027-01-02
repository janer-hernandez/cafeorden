package com.cafeorden.desktop.ui;

import java.awt.Color;
import java.awt.Graphics;
import java.awt.Insets;
import java.awt.Rectangle;
import javax.swing.plaf.basic.BasicTabbedPaneUI;

/**
 * Pestañas planas: la activa se marca con una línea del color principal.
 */
class PestanasUI extends BasicTabbedPaneUI {
    @Override
    protected void installDefaults() {
        super.installDefaults();
        tabInsets = new Insets(10, 16, 10, 16);
        selectedTabPadInsets = new Insets(0, 0, 0, 0);
        contentBorderInsets = new Insets(1, 0, 0, 0);
        tabAreaInsets = new Insets(0, 0, 0, 0);
    }

    @Override
    protected void paintTabBackground(
            Graphics g, int lado, int indice, int x, int y, int ancho, int alto, boolean activa) {
        g.setColor(Color.WHITE);
        g.fillRect(x, y, ancho, alto);
    }

    @Override
    protected void paintTabBorder(
            Graphics g, int lado, int indice, int x, int y, int ancho, int alto, boolean activa) {
        if (activa) {
            g.setColor(Estilo.ACENTO);
            g.fillRect(x, y + alto - 2, ancho, 2);
        }
    }

    @Override
    protected void paintContentBorder(Graphics g, int lado, int activa) {
        g.setColor(Estilo.BORDE);
        Insets margen = tabPane.getInsets();
        int y = margen.top + calculateTabAreaHeight(lado, runCount, maxTabHeight);
        g.drawLine(margen.left, y, tabPane.getWidth() - margen.right, y);
    }

    @Override
    protected void paintFocusIndicator(
            Graphics g, int lado, Rectangle[] zonas, int indice, Rectangle icono, Rectangle texto,
            boolean activa) {
        if (activa && tabPane.hasFocus()) {
            g.setColor(Estilo.BORDE);
            g.drawRect(texto.x - 4, texto.y - 2, texto.width + 8, texto.height + 4);
        }
    }
}
