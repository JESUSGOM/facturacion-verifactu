package es.jfgb.facturacion.tenant;

import org.springframework.context.annotation.Configuration;
import org.springframework.context.annotation.Profile;
import org.springframework.web.servlet.config.annotation.InterceptorRegistry;
import org.springframework.web.servlet.config.annotation.WebMvcConfigurer;

/**
 * Registra las fronteras MVC exclusivas del backend central.
 *
 * No afecta al desktop actual porque solo existe bajo
 * el perfil multitenant-central.
 */
@Configuration
@Profile("multitenant-central")
public class MultitenantWebMvcConfiguration
        implements WebMvcConfigurer {

    public static final String PATRON_EMPRESAS =
            "/api/empresas/**";

    private final InstalacionEmpresaInterceptor
            empresaInterceptor;

    public MultitenantWebMvcConfiguration(
            InstalacionEmpresaInterceptor empresaInterceptor) {

        this.empresaInterceptor =
                empresaInterceptor;
    }

    @Override
    public void addInterceptors(
            InterceptorRegistry registry) {

        registry
                .addInterceptor(
                        empresaInterceptor
                )
                .addPathPatterns(
                        PATRON_EMPRESAS
                );
    }
}