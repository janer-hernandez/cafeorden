package com.cafeorden.desktop.ui;

import java.awt.BasicStroke;
import java.awt.Color;
import java.awt.Component;
import java.awt.Graphics;
import java.awt.Graphics2D;
import java.awt.RenderingHints;
import javax.swing.Icon;

/**
 * Iconos de 18 píxeles dibujados por código, nítidos con cualquier escala de pantalla.
 */
enum Icono implements Icon {
    USUARIO {
        @Override
        void dibujar(Graphics2D g) {
            g.drawOval(5, 1, 8, 8);
            g.drawArc(1, 11, 16, 12, 0, 180);
        }
    },
    CANDADO {
        @Override
        void dibujar(Graphics2D g) {
            g.drawRoundRect(2, 8, 14, 9, 3, 3);
            g.drawArc(5, 1, 8, 13, 0, 180);
        }
    },
    CASILLA {
        @Override
        void dibujar(Graphics2D g) {
            g.drawRoundRect(1, 1, 15, 15, 5, 5);
        }
    },
    CASILLA_MARCADA {
        @Override
        void dibujar(Graphics2D g) {
            g.setColor(Estilo.ACENTO);
            g.fillRoundRect(1, 1, 16, 16, 5, 5);
            g.setColor(Color.WHITE);
            g.drawPolyline(new int[] {5, 8, 13}, new int[] {9, 12, 6}, 3);
        }
    },
    FLECHA {
        @Override
        void dibujar(Graphics2D g) {
            g.drawPolyline(new int[] {4, 9, 14}, new int[] {7, 12, 7}, 3);
        }
    };

    private static final int LADO = 18;

    abstract void dibujar(Graphics2D g);

    @Override
    public void paintIcon(Component componente, Graphics graphics, int x, int y) {
        Graphics2D g = (Graphics2D) graphics.create(x, y, LADO, LADO);
        g.setRenderingHint(RenderingHints.KEY_ANTIALIASING, RenderingHints.VALUE_ANTIALIAS_ON);
        g.setStroke(new BasicStroke(1.5f, BasicStroke.CAP_ROUND, BasicStroke.JOIN_ROUND));
        g.setColor(Estilo.TEXTO_SUAVE);
        dibujar(g);
        g.dispose();
    }

    @Override
    public int getIconWidth() {
        return LADO;
    }

    @Override
    public int getIconHeight() {
        return LADO;
    }
}
