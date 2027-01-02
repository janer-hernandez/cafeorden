package com.cafeorden.desktop.ui;

import java.awt.Color;
import java.awt.Cursor;
import java.awt.Font;
import java.awt.Graphics;
import java.awt.Graphics2D;
import java.awt.RenderingHints;
import javax.swing.BorderFactory;
import javax.swing.JButton;
import javax.swing.plaf.basic.BasicButtonUI;

/**
 * Botón con extremos redondeados: relleno para la acción principal, con borde para las demás.
 */
class Boton extends JButton {
    private static final Color APAGADO = new Color(0xD9CDBF);

    private final boolean principal;

    private Boton(String texto, boolean principal) {
        super(texto);
        this.principal = principal;
        setUI(new BasicButtonUI());
        setFont(Estilo.fuente(Font.BOLD, 14));
        setBorder(BorderFactory.createEmptyBorder(10, 22, 10, 22));
        setOpaque(false);
        setContentAreaFilled(false);
        setFocusPainted(false);
        setCursor(Cursor.getPredefinedCursor(Cursor.HAND_CURSOR));
        setForeground(principal ? Color.WHITE : Estilo.ACENTO);
    }

    static Boton principal(String texto) {
        return new Boton(texto, true);
    }

    static Boton secundario(String texto) {
        return new Boton(texto, false);
    }

    @Override
    protected void paintComponent(Graphics graphics) {
        Graphics2D g = (Graphics2D) graphics.create();
        g.setRenderingHint(RenderingHints.KEY_ANTIALIASING, RenderingHints.VALUE_ANTIALIAS_ON);
        int ancho = getWidth() - 1;
        int alto = getHeight() - 1;
        g.setColor(colorRelleno());
        g.fillRoundRect(0, 0, ancho, alto, alto, alto);
        if (!principal || isFocusOwner()) {
            g.setColor(colorBorde());
            g.drawRoundRect(0, 0, ancho, alto, alto, alto);
        }
        g.dispose();
        super.paintComponent(graphics);
    }

    private Color colorRelleno() {
        boolean encima = isEnabled() && getModel().isRollover();
        if (principal) {
            if (!isEnabled()) {
                return APAGADO;
            }
            return encima ? Estilo.ACENTO_OSCURO : Estilo.ACENTO;
        }
        return encima ? Estilo.CREMA : Color.WHITE;
    }

    private Color colorBorde() {
        if (isFocusOwner()) {
            return Estilo.ESPRESSO;
        }
        return isEnabled() ? Estilo.ACENTO : APAGADO;
    }
}
