package com.cafeorden.desktop.ui;

import java.awt.BorderLayout;
import java.awt.Color;
import java.awt.Graphics;
import java.awt.Graphics2D;
import java.awt.RenderingHints;
import java.awt.event.FocusEvent;
import java.awt.event.FocusListener;
import javax.swing.BorderFactory;
import javax.swing.Icon;
import javax.swing.JLabel;
import javax.swing.JPanel;
import javax.swing.JTextField;
import javax.swing.UIManager;
import javax.swing.event.DocumentEvent;
import javax.swing.event.DocumentListener;

/**
 * Marco redondeado para un campo de texto, con icono opcional y texto de ayuda cuando está vacío.
 */
class Campo extends JPanel {
    private static final int RADIO = 10;

    private final JTextField texto;
    private final String ayuda;

    Campo(JTextField texto, Icon icono, String ayuda) {
        super(new BorderLayout(12, 0));
        this.texto = texto;
        this.ayuda = ayuda;
        setBorder(BorderFactory.createEmptyBorder(10, 14, 10, 14));
        texto.setBorder(null);
        texto.setOpaque(false);
        if (icono != null) {
            add(new JLabel(icono), BorderLayout.WEST);
        }
        add(texto);
        repintarAlCambiar();
    }

    private void repintarAlCambiar() {
        texto.addFocusListener(new FocusListener() {
            @Override
            public void focusGained(FocusEvent e) {
                repaint();
            }

            @Override
            public void focusLost(FocusEvent e) {
                repaint();
            }
        });
        texto.getDocument().addDocumentListener(new DocumentListener() {
            @Override
            public void insertUpdate(DocumentEvent e) {
                repaint();
            }

            @Override
            public void removeUpdate(DocumentEvent e) {
                repaint();
            }

            @Override
            public void changedUpdate(DocumentEvent e) {
                repaint();
            }
        });
    }

    @Override
    protected void paintComponent(Graphics graphics) {
        Graphics2D g = (Graphics2D) graphics.create();
        g.setRenderingHint(RenderingHints.KEY_ANTIALIASING, RenderingHints.VALUE_ANTIALIAS_ON);
        g.setColor(getParent() == null ? Color.WHITE : getParent().getBackground());
        g.fillRect(0, 0, getWidth(), getHeight());
        g.setColor(Color.WHITE);
        g.fillRoundRect(0, 0, getWidth() - 1, getHeight() - 1, RADIO, RADIO);
        g.setColor(texto.isFocusOwner() ? Estilo.ACENTO : Estilo.BORDE);
        g.drawRoundRect(0, 0, getWidth() - 1, getHeight() - 1, RADIO, RADIO);
        g.dispose();
        if (texto.getDocument().getLength() == 0) {
            graphics.setFont(texto.getFont());
            graphics.setColor(Estilo.TEXTO_SUAVE);
            aplicarSuavizado((Graphics2D) graphics);
            int base = texto.getY() + texto.getBaseline(texto.getWidth(), texto.getHeight());
            graphics.drawString(ayuda, texto.getX() + 2, base);
        }
    }

    private static void aplicarSuavizado(Graphics2D g) {
        Object modo = UIManager.get(RenderingHints.KEY_TEXT_ANTIALIASING);
        g.setRenderingHint(
                RenderingHints.KEY_TEXT_ANTIALIASING,
                modo != null ? modo : RenderingHints.VALUE_TEXT_ANTIALIAS_ON);
    }
}
