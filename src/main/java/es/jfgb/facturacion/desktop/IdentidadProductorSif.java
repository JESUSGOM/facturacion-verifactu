package es.jfgb.facturacion.desktop;

import java.util.Properties;

final class IdentidadProductorSif {

    static final String NOMBRE_RAZON =
            "Jesús Francisco Gómez Bethencourt";

    static final String NIF =
            "42086955Z";

    static final String NOMBRE_SISTEMA =
            "Gombeth Factura";

    static final String ID_SISTEMA =
            "GF";

    static final String VERSION =
            "1.0.2.0";

    static final String SOLO_VERIFACTU =
            "S";

    static final String MULTI_OT =
            "S";

    private IdentidadProductorSif() {
    }

    static boolean aplicar(
            Properties propiedades) {

        boolean modificado = false;

        modificado |= fijar(
                propiedades,
                "verifactu.sistema.nombre-razon",
                NOMBRE_RAZON
        );

        modificado |= fijar(
                propiedades,
                "verifactu.sistema.nif",
                NIF
        );

        modificado |= fijar(
                propiedades,
                "verifactu.sistema.nombre-sistema",
                NOMBRE_SISTEMA
        );

        modificado |= fijar(
                propiedades,
                "verifactu.sistema.id-sistema",
                ID_SISTEMA
        );

        modificado |= fijar(
                propiedades,
                "verifactu.sistema.version",
                VERSION
        );

        modificado |= fijar(
                propiedades,
                "verifactu.sistema.solo-verifactu",
                SOLO_VERIFACTU
        );

        modificado |= fijar(
                propiedades,
                "verifactu.sistema.multi-ot",
                MULTI_OT
        );

        return modificado;
    }

    private static boolean fijar(
            Properties propiedades,
            String clave,
            String valor) {

        String anterior =
                propiedades.getProperty(
                        clave
                );

        if (valor.equals(anterior)) {
            return false;
        }

        propiedades.setProperty(
                clave,
                valor
        );

        return true;
    }
}