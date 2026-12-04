package com.cafeorden.desktop.service;

import com.cafeorden.desktop.model.EstadoPedido;
import java.util.Optional;

/**
 * Servicio de validación de la máquina de estados estrictamente secuencial (RF-04).
 */
public class EstadoPedidoService {

    /**
     * Evalúa si la transición desde {@code actual} hacia {@code destino} es válida según RF-04.
     *
     * @param actual estado actual del pedido
     * @param destino estado destino solicitado
     * @return true únicamente si destino es el siguiente estado secuencial inmediato
     */
    public boolean esTransicionValida(EstadoPedido actual, EstadoPedido destino) {
        if (actual == null || destino == null || actual.esTerminal()) {
            return false;
        }
        return actual.siguiente().map(sig -> sig == destino).orElse(false);
    }

    /**
     * Valida la transición y lanza {@link IllegalStateException} descriptiva si no está permitida.
     *
     * @param actual estado actual del pedido
     * @param destino estado destino solicitado
     */
    public void validarTransicion(EstadoPedido actual, EstadoPedido destino) {
        if (actual == null || destino == null) {
            throw new IllegalArgumentException("Los estados actual y destino son obligatorios.");
        }
        if (actual.esTerminal()) {
            throw new IllegalStateException(
                    "No es posible modificar un pedido en estado terminal 'ENTREGADO'.");
        }
        Optional<EstadoPedido> siguiente = actual.siguiente();
        if (siguiente.isEmpty() || siguiente.get() != destino) {
            String esperado = siguiente.map(Enum::name).orElse("NINGUNO");
            throw new IllegalStateException(
                    "Transición inválida: de '" + actual.name()
                            + "' solo se puede avanzar a '" + esperado + "'.");
        }
    }

    /**
     * Obtiene el siguiente estado operativo para el avance con un solo clic (<= 3 interacciones).
     *
     * @param actual estado actual del pedido
     * @return siguiente estado válido o vacío si ya está entregado
     */
    public Optional<EstadoPedido> obtenerSiguienteEstado(EstadoPedido actual) {
        if (actual == null) {
            return Optional.empty();
        }
        return actual.siguiente();
    }
}
