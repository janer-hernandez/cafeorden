package com.cafeorden.desktop.model;

import java.util.Optional;

/**
 * Estados válidos de un pedido en orden estrictamente secuencial (RF-04).
 */
public enum EstadoPedido {
    PENDIENTE("Pendiente"),
    EN_PREPARACION("En preparación"),
    LISTO("Listo"),
    ENTREGADO("Entregado");

    private final String etiqueta;

    EstadoPedido(String etiqueta) {
        this.etiqueta = etiqueta;
    }

    public String getEtiqueta() {
        return etiqueta;
    }

    /**
     * Retorna el único estado siguiente permitido en la máquina de estados RF-04.
     *
     * @return Optional con el siguiente estado o vacío si el pedido ya está ENTREGADO.
     */
    public Optional<EstadoPedido> siguiente() {
        return switch (this) {
            case PENDIENTE -> Optional.of(EN_PREPARACION);
            case EN_PREPARACION -> Optional.of(LISTO);
            case LISTO -> Optional.of(ENTREGADO);
            case ENTREGADO -> Optional.empty();
        };
    }

    public boolean esTerminal() {
        return this == ENTREGADO;
    }
}
