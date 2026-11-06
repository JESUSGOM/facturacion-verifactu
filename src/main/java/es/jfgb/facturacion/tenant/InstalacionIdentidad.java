package es.jfgb.facturacion.tenant;

/**
 * Identidad ya autenticada de una instalacion cliente.
 *
 * Nunca contiene el token secreto.
 */
public record InstalacionIdentidad(
        String uuid,
        Long empresaId) {
}