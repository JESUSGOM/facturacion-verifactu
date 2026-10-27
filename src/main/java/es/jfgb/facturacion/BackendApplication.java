package es.jfgb.facturacion;

import es.jfgb.facturacion.desktop.ConfiguracionInicialDesktop;

import org.springframework.boot.SpringApplication;
import org.springframework.boot.autoconfigure.SpringBootApplication;

@SpringBootApplication
public class BackendApplication {

    public static void main(String[] args)
            throws Exception {

        ConfiguracionInicialDesktop.prepararSiNecesario(
                args
        );

        SpringApplication.run(
                BackendApplication.class,
                args
        );
    }
}