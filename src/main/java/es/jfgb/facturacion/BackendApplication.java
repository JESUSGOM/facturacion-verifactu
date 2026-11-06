package es.jfgb.facturacion;

import es.jfgb.facturacion.desktop.ConfiguracionInicialDesktop;
import es.jfgb.facturacion.desktop.ConfianzaMysqlDesktop;
import es.jfgb.facturacion.desktop.CredencialesDesktop;
import es.jfgb.facturacion.desktop.PerfilMultitenantAgent;

import org.springframework.boot.SpringApplication;
import org.springframework.boot.autoconfigure.SpringBootApplication;

@SpringBootApplication
public class BackendApplication {

    public static void main(String[] args)
            throws Exception {

        /*
         * El agente multitenant no debe conocer ni preparar
         * credenciales de la BBDD central.
         *
         * El arranque desktop legado se conserva intacto
         * mientras termina la migracion arquitectonica.
         */
        if (!PerfilMultitenantAgent.activo(args)) {

            ConfiguracionInicialDesktop.prepararSiNecesario(
                    args
            );

            ConfianzaMysqlDesktop.prepararSiNecesario(
                    args
            );

            CredencialesDesktop.prepararSiNecesario(
                    args
            );
        }

        SpringApplication.run(
                BackendApplication.class,
                args
        );
    }
}