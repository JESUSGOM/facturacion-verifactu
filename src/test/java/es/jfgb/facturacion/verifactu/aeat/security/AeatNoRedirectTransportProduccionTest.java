package es.jfgb.facturacion.verifactu.aeat.security;

import com.sun.xml.ws.api.BindingID;
import com.sun.xml.ws.api.EndpointAddress;
import com.sun.xml.ws.api.pipe.ClientTubeAssemblerContext;
import com.sun.xml.ws.api.pipe.Codec;
import com.sun.xml.ws.api.pipe.TransportTubeFactory;
import com.sun.xml.ws.api.pipe.Tube;
import com.sun.xml.ws.api.server.Container;
import com.sun.xml.ws.binding.BindingImpl;
import com.sun.xml.ws.developer.WSBindingProvider;
import org.junit.jupiter.api.Test;

import static org.junit.jupiter.api.Assertions.assertFalse;
import static org.junit.jupiter.api.Assertions.assertInstanceOf;
import static org.junit.jupiter.api.Assertions.assertTrue;

class AeatNoRedirectTransportProduccionTest {

    @Test
    void reconoceEndpointExactoProduccion() {

        assertTrue(
                AeatNoRedirectTransportTubeFactory
                        .esEndpointAeatProduccion(
                                EndpointAddress.create(
                                        AeatEndpointProduccionValidator
                                                .ENDPOINT_PRODUCCION
                                )
                        )
        );

        assertFalse(
                AeatNoRedirectTransportTubeFactory
                        .esEndpointAeatProduccion(
                                EndpointAddress.create(
                                        AeatEndpointPreproduccionValidator
                                                .ENDPOINT_PRE
                                )
                        )
        );
    }

    @Test
    void endpointsPreYProduccionEstanAutorizados() {

        assertTrue(
                AeatNoRedirectTransportTubeFactory
                        .esEndpointAeatAutorizado(
                                EndpointAddress.create(
                                        AeatEndpointPreproduccionValidator
                                                .ENDPOINT_PRE
                                )
                        )
        );

        assertTrue(
                AeatNoRedirectTransportTubeFactory
                        .esEndpointAeatAutorizado(
                                EndpointAddress.create(
                                        AeatEndpointProduccionValidator
                                                .ENDPOINT_PRODUCCION
                                )
                        )
        );

        assertFalse(
                AeatNoRedirectTransportTubeFactory
                        .esEndpointAeatAutorizado(
                                EndpointAddress.create(
                                        "https://example.com/"
                                )
                        )
        );
    }

    @Test
    void metroSeleccionaTransporteProtegidoParaProduccion() {

        BindingImpl binding =
                BindingImpl.create(
                        BindingID.SOAP11_HTTP
                );

        Codec codec =
                binding.createCodec();

        ClientTubeAssemblerContext context =
                new ClientTubeAssemblerContext(
                        EndpointAddress.create(
                                AeatEndpointProduccionValidator
                                        .ENDPOINT_PRODUCCION
                        ),
                        null,
                        (WSBindingProvider) null,
                        binding,
                        Container.NONE,
                        codec,
                        null,
                        null
                );

        Tube transporte =
                TransportTubeFactory.create(
                        Thread.currentThread()
                                .getContextClassLoader(),
                        context
                );

        assertInstanceOf(
                AeatNoRedirectTransportTubeFactory
                        .AeatNoRedirectHttpTransportPipe
                        .class,
                transporte
        );
    }
}