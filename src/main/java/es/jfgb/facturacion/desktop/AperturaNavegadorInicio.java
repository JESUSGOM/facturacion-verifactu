package es.jfgb.facturacion.desktop;

import java.io.IOException;

import org.slf4j.Logger;
import org.slf4j.LoggerFactory;
import org.springframework.beans.factory.annotation.Value;
import org.springframework.boot.context.event.ApplicationReadyEvent;
import org.springframework.context.event.EventListener;
import org.springframework.stereotype.Component;

@Component
public class AperturaNavegadorInicio {

    private static final Logger LOGGER =
            LoggerFactory.getLogger(
                    AperturaNavegadorInicio.class
            );

    @FunctionalInterface
    interface LanzadorNavegador {

        void abrir(String url)
                throws IOException;
    }

    private final boolean habilitado;
    private final int puerto;

    private LanzadorNavegador lanzador =
            AperturaNavegadorInicio::abrirEnWindows;

    public AperturaNavegadorInicio(
            @Value(
                    "${gombeth.desktop.abrir-navegador:false}"
            )
            boolean habilitado,
            @Value(
                    "${server.port:8081}"
            )
            int puerto) {

        this.habilitado =
                habilitado;

        this.puerto =
                puerto;
    }

    @EventListener(
            ApplicationReadyEvent.class
    )
    public void abrirAlEstarLista() {

        if (!habilitado) {
            return;
        }

        if (
                Boolean.getBoolean(
                        ConfiguracionInicialDesktop
                                .PROPIEDAD_NAVEGADOR_YA_ABIERTO
                )
        ) {

            return;
        }

        String url =
                "http://127.1.0.0:"
                        + puerto
                        + "/";

        try {

            lanzador.abrir(
                    url
            );

            LOGGER.info(
                    "TPV abierto automaticamente en {}",
                    url
            );
        }
        catch (IOException e) {

            LOGGER.warn(
                    "No se pudo abrir automaticamente "
                            + "el navegador en {}",
                    url,
                    e
            );
        }
    }

    void establecerLanzadorParaTest(
            LanzadorNavegador lanzador) {

        this.lanzador =
                lanzador;
    }

    private static void abrirEnWindows(
            String url)
            throws IOException {

        new ProcessBuilder(
                "cmd.exe",
                "/c",
                "start",
                "",
                url
        ).start();
    }
}