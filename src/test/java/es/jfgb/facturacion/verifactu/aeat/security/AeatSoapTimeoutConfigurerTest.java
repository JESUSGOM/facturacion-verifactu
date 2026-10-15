package es.jfgb.facturacion.verifactu.aeat.security;

import com.sun.xml.ws.developer.JAXWSProperties;

import jakarta.xml.ws.Binding;
import jakarta.xml.ws.BindingProvider;
import jakarta.xml.ws.EndpointReference;

import org.junit.jupiter.api.Test;

import java.util.HashMap;
import java.util.Map;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertThrows;

class AeatSoapTimeoutConfigurerTest {

    @Test
    void configuraTimeoutsPorDefecto() {

        BindingProviderStub puerto =
                new BindingProviderStub();

        AeatSoapTimeoutConfigurer.configurar(
                puerto
        );

        assertEquals(
                10_000,
                puerto.getRequestContext().get(
                        JAXWSProperties.CONNECT_TIMEOUT
                )
        );

        assertEquals(
                60_000,
                puerto.getRequestContext().get(
                        JAXWSProperties.REQUEST_TIMEOUT
                )
        );
    }

    @Test
    void configuraValoresIndicados() {

        BindingProviderStub puerto =
                new BindingProviderStub();

        AeatSoapTimeoutConfigurer.configurar(
                puerto,
                1_234,
                5_678
        );

        assertEquals(
                1_234,
                puerto.getRequestContext().get(
                        JAXWSProperties.CONNECT_TIMEOUT
                )
        );

        assertEquals(
                5_678,
                puerto.getRequestContext().get(
                        JAXWSProperties.REQUEST_TIMEOUT
                )
        );
    }

    @Test
    void rechazaPuertoNulo() {

        assertThrows(
                IllegalArgumentException.class,
                () ->
                        AeatSoapTimeoutConfigurer.configurar(
                                null
                        )
        );
    }

    @Test
    void rechazaObjetoQueNoEsBindingProvider() {

        assertThrows(
                IllegalArgumentException.class,
                () ->
                        AeatSoapTimeoutConfigurer.configurar(
                                new Object()
                        )
        );
    }

    @Test
    void rechazaTimeoutConexionNoPositivo() {

        BindingProviderStub puerto =
                new BindingProviderStub();

        assertThrows(
                IllegalArgumentException.class,
                () ->
                        AeatSoapTimeoutConfigurer.configurar(
                                puerto,
                                0,
                                60_000
                        )
        );
    }

    @Test
    void rechazaTimeoutRespuestaNoPositivo() {

        BindingProviderStub puerto =
                new BindingProviderStub();

        assertThrows(
                IllegalArgumentException.class,
                () ->
                        AeatSoapTimeoutConfigurer.configurar(
                                puerto,
                                10_000,
                                0
                        )
        );
    }

    private static final class BindingProviderStub
            implements BindingProvider {

        private final Map<String, Object> requestContext =
                new HashMap<>();

        private final Map<String, Object> responseContext =
                new HashMap<>();

        @Override
        public Map<String, Object> getRequestContext() {

            return requestContext;
        }

        @Override
        public Map<String, Object> getResponseContext() {

            return responseContext;
        }

        @Override
        public Binding getBinding() {

            return null;
        }

        @Override
        public EndpointReference getEndpointReference() {

            return null;
        }

        @Override
        public <T extends EndpointReference> T getEndpointReference(
                Class<T> clazz) {

            return null;
        }
    }
}