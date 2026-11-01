package es.jfgb.facturacion.empresa;

import java.util.Locale;

/**
 * Validacion sintactica y de digito de control
 * de NIF espanoles.
 *
 * No realiza ninguna consulta externa.
 */
public final class NifEspanolValidator {

    private static final String LETRAS_DNI =
            "TRWAGMYFPDXBNJZSQVHLCKE";

    private static final String LETRAS_CONTROL_CIF =
            "JABCDEFGHI";

    private NifEspanolValidator() {
    }

    public static boolean esValido(
            String valor) {

        if (valor == null
                || valor.isBlank()) {

            return false;
        }

        String nif =
                valor
                        .trim()
                        .toUpperCase(Locale.ROOT)
                        .replace(" ", "")
                        .replace("-", "");

        if (nif.matches("\\d{8}[A-Z]")) {
            return validarDni(nif);
        }

        if (nif.matches("[XYZ]\\d{7}[A-Z]")) {
            return validarNie(nif);
        }

        if (nif.matches(
                "[ABCDEFGHJNPQRSUVW]\\d{7}[0-9A-J]")) {

            return validarCif(nif);
        }

        return false;
    }

    private static boolean validarDni(
            String nif) {

        int numero =
                Integer.parseInt(
                        nif.substring(
                                0,
                                8
                        )
                );

        char esperada =
                LETRAS_DNI.charAt(
                        numero % 23
                );

        return nif.charAt(8) == esperada;
    }

    private static boolean validarNie(
            String nif) {

        char inicial =
                nif.charAt(0);

        char prefijo =
                switch (inicial) {
                    case 'X' -> '0';
                    case 'Y' -> '1';
                    case 'Z' -> '2';
                    default ->
                            throw new IllegalStateException();
                };

        String equivalenteDni =
                prefijo
                        + nif.substring(
                                1,
                                8
                        )
                        + nif.charAt(8);

        return validarDni(
                equivalenteDni
        );
    }

    private static boolean validarCif(
            String nif) {

        char tipo =
                nif.charAt(0);

        String numeros =
                nif.substring(
                        1,
                        8
                );

        int sumaPares = 0;
        int sumaImpares = 0;

        for (
                int i = 0;
                i < numeros.length();
                i++
        ) {

            int digito =
                    Character.digit(
                            numeros.charAt(i),
                            10
                    );

            /*
             * Posiciones CIF 1,3,5,7:
             * indices Java 0,2,4,6.
             */
            if (i % 2 == 0) {

                int doble =
                        digito * 2;

                sumaImpares +=
                        (doble / 10)
                                + (doble % 10);
            }
            else {

                sumaPares +=
                        digito;
            }
        }

        int suma =
                sumaPares
                        + sumaImpares;

        int control =
                (10 - (suma % 10))
                        % 10;

        char controlNumerico =
                Character.forDigit(
                        control,
                        10
                );

        char controlLetra =
                LETRAS_CONTROL_CIF.charAt(
                        control
                );

        char recibido =
                nif.charAt(8);

        /*
         * P, Q, R, S, W y N:
         * control alfabetico.
         *
         * A, B, E y H:
         * control numerico.
         *
         * El resto puede admitir ambos.
         */
        if ("PQRSWN".indexOf(tipo) >= 0) {
            return recibido == controlLetra;
        }

        if ("ABEH".indexOf(tipo) >= 0) {
            return recibido == controlNumerico;
        }

        return recibido == controlNumerico
                || recibido == controlLetra;
    }
}