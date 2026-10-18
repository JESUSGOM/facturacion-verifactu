package es.jfgb.facturacion.producto;

import es.jfgb.facturacion.empresa.Empresa;
import es.jfgb.facturacion.empresa.EmpresaRepository;
import es.jfgb.facturacion.empresa.TratamientoFiscal;
import org.springframework.http.HttpStatus;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;
import org.springframework.web.server.ResponseStatusException;

import java.util.List;
import java.util.Objects;

@Service
public class ProductoService {

    private static final java.util.Set<String> CLAVES_REGIMEN_AEAT =
            java.util.Set.of(
                    "01", "02", "03", "04", "05", "06",
                    "07", "08", "09", "10", "11", "14",
                    "15", "17", "18", "19", "20", "21"
            );

    private final ProductoRepository productoRepository;
    private final EmpresaRepository empresaRepository;

    public ProductoService(
            ProductoRepository productoRepository,
            EmpresaRepository empresaRepository) {

        this.productoRepository = productoRepository;
        this.empresaRepository = empresaRepository;
    }

    @Transactional
    public ProductoResponse crear(
            Long empresaId,
            ProductoRequest request) {

        Empresa empresa =
                obtenerEmpresa(empresaId);

        String codigo =
                normalizarCodigo(
                        request.getCodigo()
                );

        comprobarCodigoDisponible(
                empresaId,
                codigo,
                null
        );

        Producto producto =
                new Producto();

        producto.setEmpresa(empresa);

        aplicarDatos(
                producto,
                request,
                codigo
        );

        producto.setActivo(true);

        return convertir(
                productoRepository.saveAndFlush(
                        producto
                )
        );
    }

    @Transactional
    public ProductoResponse modificar(
            Long empresaId,
            Long productoId,
            ProductoRequest request) {

        Producto producto =
                productoRepository
                        .findByIdAndEmpresa_Id(
                                productoId,
                                empresaId
                        )
                        .orElseThrow(() ->
                                new ResponseStatusException(
                                        HttpStatus.NOT_FOUND,
                                        "Producto o servicio no encontrado"
                                ));

        String codigo =
                normalizarCodigo(
                        request.getCodigo()
                );

        comprobarCodigoDisponible(
                empresaId,
                codigo,
                normalizarCodigo(
                        producto.getCodigo()
                )
        );

        aplicarDatos(
                producto,
                request,
                codigo
        );

        return convertir(
                productoRepository.saveAndFlush(
                        producto
                )
        );
    }

    @Transactional
    public ProductoResponse cambiarActivo(
            Long empresaId,
            Long productoId,
            boolean activo) {

        Producto producto =
                productoRepository
                        .findByIdAndEmpresa_Id(
                                productoId,
                                empresaId
                        )
                        .orElseThrow(() ->
                                new ResponseStatusException(
                                        HttpStatus.NOT_FOUND,
                                        "Producto o servicio no encontrado"
                                ));

        producto.setActivo(activo);

        return convertir(
                productoRepository.saveAndFlush(
                        producto
                )
        );
    }

    @Transactional(readOnly = true)
    public List<ProductoResponse> listar(
            Long empresaId) {

        comprobarEmpresa(
                empresaId
        );

        return productoRepository
                .findAllByEmpresa_IdOrderByNombreAsc(
                        empresaId
                )
                .stream()
                .map(this::convertir)
                .toList();
    }

    @Transactional(readOnly = true)
    public ProductoResponse obtener(
            Long empresaId,
            Long productoId) {

        Producto producto =
                productoRepository
                        .findByIdAndEmpresa_Id(
                                productoId,
                                empresaId
                        )
                        .orElseThrow(() ->
                                new ResponseStatusException(
                                        HttpStatus.NOT_FOUND,
                                        "Producto o servicio no encontrado"
                                ));

        return convertir(producto);
    }

    private Empresa obtenerEmpresa(
            Long empresaId) {

        Empresa empresa =
                empresaRepository
                        .findById(empresaId)
                        .orElseThrow(() ->
                                new ResponseStatusException(
                                        HttpStatus.NOT_FOUND,
                                        "Empresa no encontrada"
                                ));

        if (!empresa.isActiva()) {
            throw new ResponseStatusException(
                    HttpStatus.BAD_REQUEST,
                    "La empresa no está activa"
            );
        }

        return empresa;
    }

    private void comprobarEmpresa(
            Long empresaId) {

        if (!empresaRepository.existsById(
                empresaId
        )) {

            throw new ResponseStatusException(
                    HttpStatus.NOT_FOUND,
                    "Empresa no encontrada"
            );
        }
    }

    private void comprobarCodigoDisponible(
            Long empresaId,
            String codigoNuevo,
            String codigoActual) {

        if (codigoNuevo == null
                || Objects.equals(
                        codigoNuevo,
                        codigoActual
                )) {

            return;
        }

        if (productoRepository
                .existsByEmpresa_IdAndCodigoIgnoreCase(
                        empresaId,
                        codigoNuevo
                )) {

            throw new ResponseStatusException(
                    HttpStatus.CONFLICT,
                    "Ya existe un producto o servicio con el código "
                            + codigoNuevo
            );
        }
    }

    private void aplicarDatos(
            Producto producto,
            ProductoRequest request,
            String codigo) {

        producto.setCodigo(codigo);

        producto.setTipo(
                request.getTipo()
        );

        producto.setNombre(
                request.getNombre().trim()
        );

        producto.setDescripcion(
                request.getDescripcion()
        );

        producto.setPrecio(
                request.getPrecio()
        );

        producto.setTipoImpuesto(
                request.getTipoImpuesto()
        );

        TratamientoFiscal tratamientoFiscal =
                request.getTratamientoFiscal() == null
                        ? TratamientoFiscal.S1
                        : request.getTratamientoFiscal();

        validarTratamientoFiscal(
                tratamientoFiscal,
                request.getPorcentajeImpuesto()
        );

        producto.setTratamientoFiscal(
                tratamientoFiscal
        );

        producto.setClaveRegimen(
                normalizarClaveRegimen(
                        request.getTipoImpuesto(),
                        request.getClaveRegimen()
                )
        );

        producto.setPorcentajeRecargoEquivalencia(
                normalizarRecargoEquivalencia(
                        request.getTipoImpuesto(),
                        tratamientoFiscal,
                        request.getPorcentajeRecargoEquivalencia()
                )
        );

        producto.setPorcentajeImpuesto(
                request.getPorcentajeImpuesto()
        );
    }

    private void validarTratamientoFiscal(
            TratamientoFiscal tratamientoFiscal,
            java.math.BigDecimal porcentajeImpuesto) {

        if (tratamientoFiscal.exigeCuotaCero()
                && porcentajeImpuesto != null
                && porcentajeImpuesto.signum() != 0) {

            throw new ResponseStatusException(
                    HttpStatus.BAD_REQUEST,
                    "Las operaciones con inversion del sujeto pasivo, "
                            + "exentas o no sujetas deben tener "
                            + "porcentaje de impuesto 0"
            );
        }
    }

    private String normalizarClaveRegimen(
            es.jfgb.facturacion.empresa.TipoImpuesto tipoImpuesto,
            String claveRegimen) {

        if (tipoImpuesto == null) {
            return claveRegimen;
        }

        String normalizada =
                claveRegimen == null
                        ? null
                        : claveRegimen.trim();

        if (tipoImpuesto
                == es.jfgb.facturacion.empresa.TipoImpuesto.IPSI) {

            if (normalizada != null
                    && !normalizada.isBlank()) {

                throw new ResponseStatusException(
                        HttpStatus.BAD_REQUEST,
                        "IPSI no debe informar ClaveRegimen en VERI*FACTU"
                );
            }

            return null;
        }

        if (normalizada == null
                || normalizada.isBlank()) {
            return "01";
        }

        if (!CLAVES_REGIMEN_AEAT.contains(normalizada)) {
            throw new ResponseStatusException(
                    HttpStatus.BAD_REQUEST,
                    "ClaveRegimen VERI*FACTU no valida: "
                            + normalizada
            );
        }

        return normalizada;
    }

    private java.math.BigDecimal normalizarRecargoEquivalencia(
            es.jfgb.facturacion.empresa.TipoImpuesto tipoImpuesto,
            TratamientoFiscal tratamientoFiscal,
            java.math.BigDecimal porcentajeRecargo) {

        if (porcentajeRecargo == null) {
            return null;
        }

        if (porcentajeRecargo.signum() < 0
                || porcentajeRecargo.compareTo(
                new java.math.BigDecimal("100")) > 0) {

            throw new ResponseStatusException(
                    HttpStatus.BAD_REQUEST,
                    "El porcentaje de recargo de equivalencia "
                            + "debe estar entre 0 y 100"
            );
        }

        if (tipoImpuesto
                != es.jfgb.facturacion.empresa.TipoImpuesto.IVA) {

            throw new ResponseStatusException(
                    HttpStatus.BAD_REQUEST,
                    "El recargo de equivalencia solo se admite con IVA"
            );
        }

        if (tratamientoFiscal != TratamientoFiscal.S1) {

            throw new ResponseStatusException(
                    HttpStatus.BAD_REQUEST,
                    "El recargo de equivalencia solo se admite "
                            + "en operaciones sujetas y no exentas S1"
            );
        }

        return porcentajeRecargo.setScale(
                2,
                java.math.RoundingMode.HALF_UP
        );
    }

    private String normalizarCodigo(
            String codigo) {

        if (codigo == null
                || codigo.isBlank()) {

            return null;
        }

        return codigo.trim().toUpperCase();
    }

    private ProductoResponse convertir(
            Producto producto) {

        return new ProductoResponse(
                producto.getId(),
                producto.getEmpresa().getId(),
                producto.getCodigo(),
                producto.getTipo(),
                producto.getNombre(),
                producto.getDescripcion(),
                producto.getPrecio(),
                producto.getTipoImpuesto(),
                producto.getTratamientoFiscal(),
                producto.getClaveRegimen(),
                producto.getPorcentajeRecargoEquivalencia(),
                producto.getPorcentajeImpuesto(),
                producto.isActivo(),
                producto.getFechaCreacion(),
                producto.getFechaModificacion()
        );
    }
}