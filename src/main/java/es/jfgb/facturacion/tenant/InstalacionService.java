package es.jfgb.facturacion.tenant;

import org.springframework.http.HttpStatus;
import org.springframework.stereotype.Service;
import org.springframework.web.server.ResponseStatusException;

import java.security.MessageDigest;
import java.security.SecureRandom;
import java.util.Base64;
import java.util.HexFormat;
import java.util.UUID;

@Service
public class InstalacionService {

    private static final int BYTES_TOKEN = 32;

    private final InstalacionRepository
            instalacionRepository;

    private final SecureRandom secureRandom =
            new SecureRandom();

    public InstalacionService(
            InstalacionRepository instalacionRepository) {

        this.instalacionRepository =
                instalacionRepository;
    }

    /**
     * Provisiona una nueva instalacion.
     *
     * El token en claro solo se devuelve una vez.
     * En persistencia se conserva exclusivamente
     * su huella SHA-256.
     */
    public CredencialesInstalacion provisionar() {

        String uuid =
                UUID.randomUUID()
                        .toString();

        byte[] aleatorio =
                new byte[BYTES_TOKEN];

        secureRandom.nextBytes(
                aleatorio
        );

        String token =
                Base64
                        .getUrlEncoder()
                        .withoutPadding()
                        .encodeToString(
                                aleatorio
                        );

        Instalacion instalacion =
                new Instalacion();

        instalacion.setUuid(
                uuid
        );

        instalacion.setTokenHash(
                calcularHashToken(
                        token
                )
        );

        instalacion.setActiva(
                true
        );

        instalacionRepository
                .saveAndFlush(
                        instalacion
                );

        return new CredencialesInstalacion(
                uuid,
                token
        );
    }

    public Instalacion autenticar(
            String uuid,
            String token) {

        String uuidNormalizado =
                normalizarUuid(
                        uuid
                );

        String hash =
                calcularHashToken(
                        obligatorio(
                                token,
                                "El token de instalacion "
                                        + "es obligatorio."
                        )
                );

        return instalacionRepository
                .findByUuidAndTokenHashAndActivaTrue(
                        uuidNormalizado,
                        hash
                )
                .orElseThrow(
                        () ->
                                new ResponseStatusException(
                                        HttpStatus.UNAUTHORIZED,
                                        "Instalacion no autorizada"
                                )
                );
    }

    static String calcularHashToken(
            String token) {

        String valor =
                obligatorio(
                        token,
                        "El token de instalacion "
                                + "es obligatorio."
                );

        try {

            byte[] hash =
                    MessageDigest
                            .getInstance(
                                    "SHA-256"
                            )
                            .digest(
                                    valor.getBytes(
                                            java.nio.charset.StandardCharsets.UTF_8
                                    )
                            );

            return HexFormat
                    .of()
                    .withUpperCase()
                    .formatHex(
                            hash
                    );
        }
        catch (Exception e) {

            throw new IllegalStateException(
                    "No se ha podido calcular "
                            + "el hash del token.",
                    e
            );
        }
    }

    static String normalizarUuid(
            String uuid) {

        String valor =
                obligatorio(
                        uuid,
                        "El UUID de instalacion "
                                + "es obligatorio."
                );

        try {

            return UUID
                    .fromString(
                            valor.trim()
                    )
                    .toString();
        }
        catch (IllegalArgumentException e) {

            throw new ResponseStatusException(
                    HttpStatus.UNAUTHORIZED,
                    "Instalacion no autorizada"
            );
        }
    }

    private static String obligatorio(
            String valor,
            String mensaje) {

        if (
                valor == null
                        || valor.isBlank()
        ) {

            throw new ResponseStatusException(
                    HttpStatus.UNAUTHORIZED,
                    mensaje
            );
        }

        return valor;
    }

    public record CredencialesInstalacion(
            String uuid,
            String token) {
    }
}