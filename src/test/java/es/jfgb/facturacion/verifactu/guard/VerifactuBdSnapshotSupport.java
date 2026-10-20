package es.jfgb.facturacion.verifactu.guard;

import org.springframework.jdbc.core.JdbcTemplate;

import java.nio.charset.StandardCharsets;
import java.security.MessageDigest;
import java.sql.Connection;
import java.sql.DatabaseMetaData;
import java.sql.ResultSet;
import java.sql.ResultSetMetaData;
import java.sql.Types;
import java.util.ArrayList;
import java.util.Base64;
import java.util.Collections;
import java.util.HexFormat;
import java.util.List;

public final class VerifactuBdSnapshotSupport {

    private VerifactuBdSnapshotSupport() {
    }

    public static String crearSnapshot(
            JdbcTemplate jdbcTemplate) {

        return jdbcTemplate.execute(
                (Connection connection) -> {

                    try {

                        connection.setReadOnly(
                                true
                        );

                        List<String> tablas =
                                obtenerTablas(
                                        connection
                                );

                        StringBuilder snapshot =
                                new StringBuilder();

                        for (String tabla : tablas) {

                            SnapshotTabla estado =
                                    crearSnapshotTabla(
                                            connection,
                                            tabla
                                    );

                            snapshot
                                    .append(tabla)
                                    .append('|')
                                    .append(estado.numeroFilas())
                                    .append('|')
                                    .append(estado.sha256())
                                    .append('\n');
                        }

                        return snapshot.toString();
                    }
                    catch (Exception ex) {

                        throw new IllegalStateException(
                                "No se pudo generar el snapshot de la BD",
                                ex
                        );
                    }
                }
        );
    }

    private static List<String> obtenerTablas(
            Connection connection)
            throws Exception {

        List<String> tablas =
                new ArrayList<>();

        DatabaseMetaData metaData =
                connection.getMetaData();

        String catalogo =
                connection.getCatalog();

        try (
                ResultSet rs =
                        metaData.getTables(
                                catalogo,
                                null,
                                "%",
                                new String[]{"TABLE"}
                        )
        ) {

            while (rs.next()) {

                String tabla =
                        rs.getString(
                                "TABLE_NAME"
                        );

                if (
                        tabla == null
                                || tabla.equalsIgnoreCase(
                                "flyway_schema_history"
                        )
                ) {
                    continue;
                }

                /*
                 * Algunos drivers pueden devolver tablas
                 * ajenas al catalogo solicitado.
                 */
                String tableCatalog =
                        rs.getString(
                                "TABLE_CAT"
                        );

                if (
                        catalogo != null
                                && tableCatalog != null
                                && !catalogo.equalsIgnoreCase(
                                tableCatalog
                        )
                ) {
                    continue;
                }

                tablas.add(
                        tabla
                );
            }
        }

        Collections.sort(
                tablas
        );

        return tablas;
    }

    private static SnapshotTabla crearSnapshotTabla(
            Connection connection,
            String tabla)
            throws Exception {

        /*
         * El nombre procede de DatabaseMetaData,
         * nunca de entrada externa.
         */
        String tablaEscapada =
                tabla.replace(
                        "`",
                        "``"
                );

        String sql =
                "SELECT * FROM `"
                        + tablaEscapada
                        + "`";

        List<String> hashesFilas =
                new ArrayList<>();

        try (
                var statement =
                        connection.createStatement();

                ResultSet rs =
                        statement.executeQuery(
                                sql
                        )
        ) {

            ResultSetMetaData md =
                    rs.getMetaData();

            int columnas =
                    md.getColumnCount();

            while (rs.next()) {

                MessageDigest digestFila =
                        MessageDigest.getInstance(
                                "SHA-256"
                        );

                for (
                        int columna = 1;
                        columna <= columnas;
                        columna++
                ) {

                    actualizar(
                            digestFila,
                            md.getColumnLabel(
                                    columna
                            )
                    );

                    actualizar(
                            digestFila,
                            "\u001F"
                    );

                    String valor =
                            obtenerValorCanonico(
                                    rs,
                                    md,
                                    columna
                            );

                    actualizar(
                            digestFila,
                            valor
                    );

                    actualizar(
                            digestFila,
                            "\u001E"
                    );
                }

                hashesFilas.add(
                        HexFormat.of()
                                .formatHex(
                                        digestFila.digest()
                                )
                );
            }
        }

        /*
         * Ordenamos hashes individuales para que el resultado
         * no dependa del orden fisico en que MySQL entregue filas.
         */
        Collections.sort(
                hashesFilas
        );

        MessageDigest digestTabla =
                MessageDigest.getInstance(
                        "SHA-256"
                );

        for (String hash : hashesFilas) {

            actualizar(
                    digestTabla,
                    hash
            );

            actualizar(
                    digestTabla,
                    "\n"
            );
        }

        return new SnapshotTabla(
                hashesFilas.size(),
                HexFormat.of()
                        .formatHex(
                                digestTabla.digest()
                        )
        );
    }

    private static String obtenerValorCanonico(
            ResultSet rs,
            ResultSetMetaData md,
            int columna)
            throws Exception {

        int tipo =
                md.getColumnType(
                        columna
                );

        switch (tipo) {

            case Types.BINARY,
                 Types.VARBINARY,
                 Types.LONGVARBINARY,
                 Types.BLOB -> {

                byte[] bytes =
                        rs.getBytes(
                                columna
                        );

                if (bytes == null) {
                    return "<NULL>";
                }

                return Base64
                        .getEncoder()
                        .encodeToString(
                                bytes
                        );
            }

            default -> {

                String valor =
                        rs.getString(
                                columna
                        );

                if (
                        valor == null
                                && rs.wasNull()
                ) {
                    return "<NULL>";
                }

                return valor == null
                        ? "<NULL>"
                        : valor;
            }
        }
    }

    private static void actualizar(
            MessageDigest digest,
            String valor) {

        digest.update(
                valor.getBytes(
                        StandardCharsets.UTF_8
                )
        );
    }

    private record SnapshotTabla(
            int numeroFilas,
            String sha256) {
    }
}