package com.cafeorden.desktop.ui;

import java.awt.BorderLayout;
import java.awt.Color;
import java.awt.Component;
import java.awt.Dimension;
import java.awt.Font;
import java.awt.Graphics;
import java.awt.GraphicsEnvironment;
import java.awt.GridBagConstraints;
import java.awt.GridBagLayout;
import java.awt.Image;
import java.awt.Insets;
import java.awt.Rectangle;
import java.util.Arrays;
import javax.swing.BorderFactory;
import javax.swing.ImageIcon;
import javax.swing.JButton;
import javax.swing.JCheckBox;
import javax.swing.JComboBox;
import javax.swing.JComponent;
import javax.swing.JLabel;
import javax.swing.JPanel;
import javax.swing.JScrollPane;
import javax.swing.JTable;
import javax.swing.UIManager;
import javax.swing.UnsupportedLookAndFeelException;
import javax.swing.plaf.basic.BasicComboBoxUI;
import javax.swing.plaf.basic.BasicScrollBarUI;
import javax.swing.plaf.metal.MetalLookAndFeel;
import javax.swing.table.DefaultTableCellRenderer;

/**
 * Apariencia compartida del escritorio, con los mismos colores de web/styles.css.
 */
public final class Estilo {
    static final Color ESPRESSO = new Color(0x2C1A12);
    static final Color ACENTO = new Color(0xA85628);
    static final Color ACENTO_OSCURO = new Color(0x8A4520);
    static final Color CREMA = new Color(0xEFE4D4);
    static final Color FONDO_SUAVE = new Color(0xFCF9F4);
    static final Color BORDE = new Color(0xE5D7C5);
    static final Color TEXTO = new Color(0x261812);
    static final Color TEXTO_SUAVE = new Color(0x6E5A4F);
    static final Color ERROR = new Color(0xB42318);
    static final Color EXITO = new Color(0x246A47);

    private static final String FUENTE = elegirFuente();

    private Estilo() {
    }

    /** Configura los valores generales de Swing; se llama antes de crear la primera ventana. */
    public static void instalar() {
        UIManager.put("swing.boldMetal", Boolean.FALSE);
        try {
            UIManager.setLookAndFeel(new MetalLookAndFeel());
        } catch (UnsupportedLookAndFeelException ex) {
            throw new IllegalStateException("Java no incluye la apariencia Metal.", ex);
        }
        for (String tipo : new String[] {
            "Label", "TextField", "PasswordField", "ComboBox", "CheckBox", "Button",
            "Table", "TableHeader", "TabbedPane", "OptionPane", "ToolTip"}) {
            UIManager.put(tipo + ".font", fuente(Font.PLAIN, 14));
            UIManager.put(tipo + ".foreground", TEXTO);
        }
        for (String tipo : new String[] {"Panel", "OptionPane", "TabbedPane", "CheckBox", "ComboBox"}) {
            UIManager.put(tipo + ".background", Color.WHITE);
        }
        UIManager.put("Button.gradient", null);
        UIManager.put("Button.background", CREMA);
        UIManager.put("Button.focus", ACENTO);
        UIManager.put("Button.border", BorderFactory.createEmptyBorder(9, 20, 9, 20));
        UIManager.put("OptionPane.border", BorderFactory.createEmptyBorder(20, 24, 18, 24));
        UIManager.put("OptionPane.messageForeground", TEXTO);
        UIManager.put("OptionPane.okButtonText", "Aceptar");
    }

    static Font fuente(int estilo, int tamano) {
        return new Font(FUENTE, estilo, tamano);
    }

    /** Carga el icono de la aplicación, el mismo del acceso directo de Windows. */
    static Image logotipo() {
        return new ImageIcon(Estilo.class.getResource("/cafeorden.png")).getImage();
    }

    static JLabel titulo(String texto) {
        JLabel titulo = new JLabel(texto);
        titulo.setFont(fuente(Font.PLAIN, 22));
        return titulo;
    }

    /** Crea la franja superior con el título de una ventana. */
    static JPanel encabezado(String texto) {
        JPanel franja = new JPanel(new BorderLayout());
        franja.setBackground(CREMA);
        franja.setBorder(BorderFactory.createEmptyBorder(20, 32, 20, 32));
        franja.add(titulo(texto));
        return franja;
    }

    static JPanel columna() {
        JPanel panel = new JPanel(new GridBagLayout());
        panel.setBorder(BorderFactory.createEmptyBorder(12, 32, 28, 32));
        return panel;
    }

    /** Agrega un componente a todo el ancho de una columna. */
    static void agregar(JPanel columna, Component componente, int espacioArriba) {
        GridBagConstraints c = new GridBagConstraints();
        c.gridx = 0;
        c.weightx = 1;
        c.fill = GridBagConstraints.HORIZONTAL;
        c.insets = new Insets(espacioArriba, 0, 0, 0);
        columna.add(componente, c);
    }

    /**
     * Evita que Swing interprete como HTML los datos que empiezan por "&lt;html&gt;", como el nombre
     * que un cliente escribe en la web; podrían cargar imágenes externas o falsear la pantalla.
     */
    private static void mostrarComoTexto(JComponent componente) {
        componente.putClientProperty("html.disable", Boolean.TRUE);
    }

    static JLabel mensajeError() {
        JLabel mensaje = new JLabel(" ");
        mensaje.setForeground(ERROR);
        return mensaje;
    }

    /** Agrega una etiqueta y su campo, asociados para los lectores de pantalla. */
    static void agregarCampo(JPanel columna, String texto, JComponent entrada, JComponent marco) {
        JLabel etiqueta = new JLabel(texto);
        etiqueta.setLabelFor(entrada);
        agregar(columna, etiqueta, 14);
        agregar(columna, marco, 5);
    }

    static JCheckBox casilla(String texto, boolean marcada) {
        JCheckBox casilla = new JCheckBox(texto, marcada);
        casilla.setIcon(Icono.CASILLA);
        casilla.setSelectedIcon(Icono.CASILLA_MARCADA);
        casilla.setIconTextGap(10);
        casilla.setBorder(BorderFactory.createEmptyBorder(2, 0, 2, 0));
        return casilla;
    }

    static void lista(JComboBox<?> lista) {
        lista.setUI(new BasicComboBoxUI() {
            @Override
            protected JButton createArrowButton() {
                JButton flecha = new JButton(Icono.FLECHA);
                flecha.setBorder(BorderFactory.createEmptyBorder(0, 8, 0, 8));
                flecha.setContentAreaFilled(false);
                return flecha;
            }

            @Override
            public void configureArrowButton() {
                super.configureArrowButton();
                arrowButton.setFocusable(false);
            }
        });
        mostrarComoTexto((JComponent) lista.getRenderer());
        lista.setBackground(Color.WHITE);
        lista.setBorder(BorderFactory.createCompoundBorder(
                BorderFactory.createLineBorder(BORDE), BorderFactory.createEmptyBorder(7, 8, 7, 0)));
        if (lista.getEditor().getEditorComponent() instanceof JComponent editor) {
            editor.setBorder(BorderFactory.createEmptyBorder());
        }
    }

    static JScrollPane tabla(JTable tabla) {
        tabla.setRowHeight(36);
        tabla.setShowVerticalLines(false);
        tabla.setIntercellSpacing(new Dimension(0, 1));
        tabla.setGridColor(BORDE);
        tabla.setSelectionBackground(CREMA);
        tabla.setSelectionForeground(TEXTO);
        tabla.setFillsViewportHeight(true);
        tabla.getTableHeader().setBackground(FONDO_SUAVE);
        tabla.getTableHeader().setForeground(TEXTO_SUAVE);
        tabla.getTableHeader().setFont(fuente(Font.BOLD, 13));
        tabla.getTableHeader().setPreferredSize(new Dimension(0, 38));
        tabla.getTableHeader().setDefaultRenderer(new CeldaTabla(true));
        tabla.setDefaultRenderer(Object.class, new CeldaTabla(false));
        tabla.getColumnModel().getColumn(0).setMaxWidth(70);

        JScrollPane marco = new JScrollPane(tabla);
        marco.setBorder(BorderFactory.createLineBorder(BORDE));
        marco.getVerticalScrollBar().setUI(new BarraPlana());
        marco.getVerticalScrollBar().setPreferredSize(new Dimension(12, 0));
        return marco;
    }

    /** Celda con margen lateral y sin el recuadro de foco de Swing. */
    private static final class CeldaTabla extends DefaultTableCellRenderer {
        private final boolean encabezado;

        CeldaTabla(boolean encabezado) {
            this.encabezado = encabezado;
            mostrarComoTexto(this);
        }

        @Override
        public Component getTableCellRendererComponent(
                JTable tabla, Object valor, boolean elegida, boolean foco, int fila, int columna) {
            super.getTableCellRendererComponent(tabla, valor, elegida, false, fila, columna);
            setBorder(BorderFactory.createEmptyBorder(0, 14, 0, 8));
            if (encabezado) {
                setFont(tabla.getTableHeader().getFont());
                setForeground(TEXTO_SUAVE);
                setBackground(FONDO_SUAVE);
                setBorder(BorderFactory.createCompoundBorder(
                        BorderFactory.createMatteBorder(0, 0, 1, 0, BORDE), getBorder()));
            }
            return this;
        }
    }

    /** Barra de desplazamiento sin flechas. */
    private static final class BarraPlana extends BasicScrollBarUI {
        @Override
        protected void configureScrollBarColors() {
            super.configureScrollBarColors();
            trackColor = FONDO_SUAVE;
            trackHighlightColor = FONDO_SUAVE;
        }

        @Override
        protected void paintThumb(Graphics g, JComponent barra, Rectangle zona) {
            g.setColor(new Color(0xCDB9A2));
            g.fillRect(zona.x + 3, zona.y, zona.width - 6, zona.height);
        }

        @Override
        protected JButton createDecreaseButton(int lado) {
            return botonVacio();
        }

        @Override
        protected JButton createIncreaseButton(int lado) {
            return botonVacio();
        }

        private static JButton botonVacio() {
            JButton boton = new JButton();
            boton.setPreferredSize(new Dimension());
            return boton;
        }
    }

    private static String elegirFuente() {
        String[] instaladas =
                GraphicsEnvironment.getLocalGraphicsEnvironment().getAvailableFontFamilyNames();
        return Arrays.asList(instaladas).contains("Segoe UI") ? "Segoe UI" : Font.SANS_SERIF;
    }
}
