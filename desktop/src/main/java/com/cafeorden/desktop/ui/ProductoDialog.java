package com.cafeorden.desktop.ui;

import com.cafeorden.desktop.model.Producto;
import com.cafeorden.desktop.model.ProductoNuevo;
import com.cafeorden.desktop.service.ApiException;
import com.cafeorden.desktop.service.ProductoValidator;
import java.math.BigDecimal;
import java.util.List;
import java.util.concurrent.Callable;
import javax.swing.JCheckBox;
import javax.swing.JComboBox;
import javax.swing.JTextField;

/**
 * Formulario para registrar o editar un producto (RF-05 y RF-06 de la ERS).
 */
class ProductoDialog extends FormularioDialog<Producto> {
    private final JTextField nombre = new JTextField(28);
    private final JTextField descripcion = new JTextField(28);
    private final JComboBox<String> categoria;
    private final JTextField precio = new JTextField(28);
    private final JCheckBox disponible = Estilo.casilla("Disponible para la venta", true);
    private final Producto original;
    private final Guardado guardado;

    /** Operación de la API que guarda los datos ya validados. */
    interface Guardado {
        Producto guardar(ProductoNuevo datos) throws ApiException;
    }

    /**
     * Prepara el formulario.
     *
     * @param categorias categorías existentes para sugerir
     * @param original producto que se edita, o null para registrar uno nuevo
     * @param guardado operación que se ejecuta al aceptar
     */
    ProductoDialog(List<String> categorias, Producto original, Guardado guardado) {
        super(original == null ? "Registrar producto" : "Editar producto",
                original == null ? "Registrar" : "Guardar cambios");
        this.original = original;
        this.guardado = guardado;
        categoria = new JComboBox<>(categorias.toArray(String[]::new));
        categoria.setEditable(true);
        Estilo.lista(categoria);

        Estilo.agregarCampo(formulario, "Nombre", nombre, new Campo(nombre, null, "Ej. Pandebono"));
        Estilo.agregarCampo(formulario, "Descripción (opcional)", descripcion,
                new Campo(descripcion, null, "Ej. Pan de queso y almidón de yuca"));
        Estilo.agregarCampo(formulario, "Categoría", categoria, categoria);
        Estilo.agregarCampo(formulario, "Precio unitario (COP)", precio,
                new Campo(precio, null, "Ej. 4.500"));
        if (original == null) {
            Estilo.agregar(formulario, disponible, 14);
        } else {
            cargarOriginal();
        }
    }

    private void cargarOriginal() {
        nombre.setText(original.getNombre());
        descripcion.setText(original.getDescripcion());
        descripcion.setCaretPosition(0);
        categoria.setSelectedItem(original.getCategoria());
        precio.setText(textoPrecio(original.getPrecioUnitario()));
    }

    /** Escribe el precio como lo espera ProductoValidator: sin puntos de miles y con coma decimal. */
    static String textoPrecio(double valor) {
        return BigDecimal.valueOf(valor).stripTrailingZeros().toPlainString().replace('.', ',');
    }

    @Override
    protected Callable<Producto> prepararEnvio() {
        ProductoNuevo datos = ProductoValidator.validar(
                nombre.getText(),
                descripcion.getText(),
                String.valueOf(categoria.getEditor().getItem()),
                precio.getText(),
                original == null ? disponible.isSelected() : null);
        return () -> guardado.guardar(datos);
    }
}
