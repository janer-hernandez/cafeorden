package com.cafeorden.desktop.ui;

import java.util.concurrent.Callable;
import java.util.function.Consumer;
import javax.swing.SwingWorker;

/**
 * Ejecuta una operación de red fuera del hilo de la interfaz y entrega el resultado dentro de él.
 */
final class Tarea {
    private Tarea() {
    }

    static <T> void ejecutar(Callable<T> operacion, Consumer<T> alTerminar, Consumer<Exception> alFallar) {
        new SwingWorker<T, Void>() {
            @Override
            protected T doInBackground() throws Exception {
                return operacion.call();
            }

            @Override
            protected void done() {
                T resultado;
                try {
                    resultado = get();
                } catch (Exception ex) {
                    alFallar.accept(ex);
                    return;
                }
                alTerminar.accept(resultado);
            }
        }.execute();
    }
}
