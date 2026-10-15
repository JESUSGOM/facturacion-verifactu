package es.jfgb.facturacion.verifactu.aeat.security;

import com.sun.xml.ws.api.BindingID;
import com.sun.xml.ws.api.EndpointAddress;
import com.sun.xml.ws.api.message.Packet;
import com.sun.xml.ws.api.pipe.ClientTubeAssemblerContext;
import com.sun.xml.ws.api.pipe.Codec;
import com.sun.xml.ws.api.pipe.TransportTubeFactory;
import com.sun.xml.ws.api.pipe.Tube;
import com.sun.xml.ws.api.server.Container;
import com.sun.xml.ws.binding.BindingImpl;
import com.sun.xml.ws.developer.WSBindingProvider;

import org.junit.jupiter.api.Test;

import java.io.BufferedReader;
import java.io.InputStream;
import java.io.InputStreamReader;
import java.net.HttpURLConnection;
import java.net.URL;
import java.nio.charset.StandardCharsets;
import java.util.Collections;
import java.util.Enumeration;
import java.util.HashMap;

import static org.junit.jupiter.api.Assertions.*;

class AeatNoRedirectTransportTubeFactoryTest {

    @Test
    void reconoceUnicamenteEndpointExactoAeatPre() {

        assertTrue(
                AeatNoRedirectTransportTubeFactory
                        .esEndpointAeatPre(
                                EndpointAddress.create(
                                        AeatEndpointPreproduccionValidator
                                                .ENDPOINT_PRE
                                )
                        )
        );

        assertFalse(
                AeatNoRedirectTransportTubeFactory
                        .esEndpointAeatPre(
                                EndpointAddress.create(
                                        "https://example.com/"
                                )
                        )
        );
    }

    @Test
    void deshabilitaRedireccionesEnCadaConexion()
            throws Exception {

        Packet packet =
                new Packet();

        /*
         * openConnection() NO establece comunicacion.
         * La direccion loopback evita ademas cualquier
         * posibilidad de salida a Internet.
         */
        packet.endpointAddress =
                EndpointAddress.create(
                        "http://127.0.0.1:9/prueba"
                );

        AeatNoRedirectTransportTubeFactory
                .AeatNoRedirectHttpClientTransport
                transport =
                new AeatNoRedirectTransportTubeFactory
                        .AeatNoRedirectHttpClientTransport(
                                packet,
                                new HashMap<>()
                        );

        HttpURLConnection connection =
                transport.openConnection(
                        packet
                );

        try {

            assertFalse(
                    connection
                            .getInstanceFollowRedirects()
            );

        } finally {

            connection.disconnect();
        }
    }

    @Test
    void metroSeleccionaTransporteProtegidoParaAeatPre() {

        BindingImpl binding =
                BindingImpl.create(
                        BindingID.SOAP11_HTTP
                );

        Codec codec =
                binding.createCodec();

        ClientTubeAssemblerContext context =
                new ClientTubeAssemblerContext(
                        EndpointAddress.create(
                                AeatEndpointPreproduccionValidator
                                        .ENDPOINT_PRE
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

    @Test
    void factoryEstaRegistradaComoServicioMetro()
            throws Exception {

        String recurso =
                "META-INF/services/"
                        + TransportTubeFactory.class
                                .getName();

        Enumeration<URL> recursos =
                Thread.currentThread()
                        .getContextClassLoader()
                        .getResources(
                                recurso
                        );

        boolean encontrada =
                false;

        while (recursos.hasMoreElements()) {

            URL url =
                    recursos.nextElement();

            try (
                    InputStream input =
                            url.openStream();

                    BufferedReader reader =
                            new BufferedReader(
                                    new InputStreamReader(
                                            input,
                                            StandardCharsets.UTF_8
                                    )
                            )
            ) {

                encontrada =
                        reader
                                .lines()
                                .map(
                                        String::trim
                                )
                                .anyMatch(
                                        AeatNoRedirectTransportTubeFactory
                                                .class
                                                .getName()
                                                ::equals
                                );

                if (encontrada) {
                    break;
                }
            }
        }

        assertTrue(
                encontrada,
                "La factory debe estar registrada "
                        + "como TransportTubeFactory"
        );
    }
}