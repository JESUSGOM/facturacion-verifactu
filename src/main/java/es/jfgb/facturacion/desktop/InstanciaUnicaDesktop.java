package es.jfgb.facturacion.desktop;

import java.io.IOException;
import java.nio.channels.FileChannel;
import java.nio.channels.FileLock;
import java.nio.channels.OverlappingFileLockException;
import java.nio.file.Files;
import java.nio.file.Path;
import java.nio.file.StandardOpenOption;

/**
 * Impide que el ejecutable desktop levante dos backends Spring
 * simultaneamente para el mismo usuario de Windows.
 *
 * El fichero puede permanecer en disco: la exclusividad real
 * depende del FileLock del sistema operativo, que se libera
 * automaticamente al finalizar la JVM.
 */
public final class InstanciaUnicaDesktop {

    private static final String PROPIEDAD_PERFILES =
            "spring.profiles.active";

    private static final String ARGUMENTO_PERFILES =
            "--spring.profiles.active=";

    private static FileChannel canal;

    private static FileLock bloqueo;

    private InstanciaUnicaDesktop() {
    }

    public static synchronized boolean adquirirSiNecesario(
            String[] args)
            throws IOException {

        if (!esDesktop(args)) {
            return true;
        }

        String localAppData =
                System.getenv(
                        "LOCALAPPDATA"
                );

        Path directorio;

        if (
                localAppData != null
                        && !localAppData.isBlank()
        ) {

            directorio =
                    Path.of(
                            localAppData,
                            "Gombeth Factura"
                    );
        }
        else {

            directorio =
                    Path.of(
                            System.getProperty(
                                    "java.io.tmpdir"
                            ),
                            "Gombeth Factura"
                    );
        }

        return adquirir(
                directorio.resolve(
                        "gombeth-factura.lock"
                )
        );
    }

    static synchronized boolean adquirir(
            Path ruta)
            throws IOException {

        if (
                bloqueo != null
                        && bloqueo.isValid()
        ) {
            return false;
        }

        Path padre =
                ruta.getParent();

        if (padre != null) {

            Files.createDirectories(
                    padre
            );
        }

        FileChannel nuevoCanal =
                FileChannel.open(
                        ruta,
                        StandardOpenOption.CREATE,
                        StandardOpenOption.WRITE
                );

        FileLock nuevoBloqueo;

        try {

            nuevoBloqueo =
                    nuevoCanal.tryLock();
        }
        catch (OverlappingFileLockException e) {

            nuevoCanal.close();

            return false;
        }

        if (nuevoBloqueo == null) {

            nuevoCanal.close();

            return false;
        }

        canal =
                nuevoCanal;

        bloqueo =
                nuevoBloqueo;

        return true;
    }

    static boolean esDesktop(
            String[] args) {

        if (
                contieneDesktop(
                        System.getProperty(
                                PROPIEDAD_PERFILES
                        )
                )
        ) {
            return true;
        }

        if (args == null) {
            return false;
        }

        for (String argumento : args) {

            if (
                    argumento == null
                            || !argumento.startsWith(
                                    ARGUMENTO_PERFILES
                            )
            ) {
                continue;
            }

            if (
                    contieneDesktop(
                            argumento.substring(
                                    ARGUMENTO_PERFILES.length()
                            )
                    )
            ) {
                return true;
            }
        }

        return false;
    }

    static boolean contieneDesktop(
            String perfiles) {

        if (
                perfiles == null
                        || perfiles.isBlank()
        ) {
            return false;
        }

        for (
                String perfil :
                perfiles.split(",")
        ) {

            if (
                    "desktop".equalsIgnoreCase(
                            perfil.trim()
                    )
            ) {
                return true;
            }
        }

        return false;
    }

    static synchronized void liberarParaTest()
            throws IOException {

        if (bloqueo != null) {

            bloqueo.release();

            bloqueo = null;
        }

        if (canal != null) {

            canal.close();

            canal = null;
        }
    }
}