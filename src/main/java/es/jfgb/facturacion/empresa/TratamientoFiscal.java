package es.jfgb.facturacion.empresa;

/**
 * Tratamiento fiscal de una linea a efectos de VERI*FACTU.
 */
public enum TratamientoFiscal {
    S1,
    S2,
    N1,
    N2,
    E1,
    E2,
    E3,
    E4,
    E5,
    E6,
    E7,
    E8;

    public boolean esExenta() {
        return name().startsWith("E");
    }

    public boolean esInversionSujetoPasivo() {
        return this == S2;
    }

    public boolean esNoSujeta() {
        return this == N1 || this == N2;
    }

    public boolean exigeCuotaCero() {
        return this != S1;
    }
}
