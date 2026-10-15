package es.jfgb.facturacion.verifactu.aeat.security;

import com.sun.istack.NotNull;
import com.sun.xml.ws.api.EndpointAddress;
import com.sun.xml.ws.api.WSBinding;
import com.sun.xml.ws.api.message.Packet;
import com.sun.xml.ws.api.pipe.ClientTubeAssemblerContext;
import com.sun.xml.ws.api.pipe.Codec;
import com.sun.xml.ws.api.pipe.TransportTubeFactory;
import com.sun.xml.ws.api.pipe.Tube;
import com.sun.xml.ws.api.pipe.TubeCloner;
import com.sun.xml.ws.transport.http.client.HttpClientTransport;
import com.sun.xml.ws.transport.http.client.HttpTransportPipe;

import jakarta.xml.ws.WebServiceException;

import java.io.IOException;
import java.net.HttpURLConnection;
import java.util.List;
import java.util.Map;

/**
 * Transporte HTTP endurecido para AEAT PRE.
 *
 * Impide que HttpURLConnection siga automaticamente una
 * redireccion HTTP recibida durante una operacion SOAP.
 *
 * La factory solo sustituye el transporte cuando el destino
 * inicial coincide exactamente con el endpoint AEAT PRE
 * autorizado.
 */
public final class AeatNoRedirectTransportTubeFactory
        extends TransportTubeFactory {

    @Override
    public Tube doCreate(
            @NotNull ClientTubeAssemblerContext context) {

        if (!esEndpointAeatPre(
                context.getAddress()
        )) {
            return null;
        }

        return new AeatNoRedirectHttpTransportPipe(
                context.getCodec(),
                context.getBinding()
        );
    }

    static boolean esEndpointAeatPre(
            EndpointAddress endpoint) {

        return endpoint != null
                && AeatEndpointPreproduccionValidator
                        .ENDPOINT_PRE
                        .equals(
                                endpoint.toString()
                        );
    }

    static final class AeatNoRedirectHttpTransportPipe
            extends HttpTransportPipe {

        private final Codec codec;
        private final WSBinding binding;

        AeatNoRedirectHttpTransportPipe(
                Codec codec,
                WSBinding binding) {

            super(
                    codec,
                    binding
            );

            this.codec = codec;
            this.binding = binding;
        }

        @Override
        protected HttpClientTransport getTransport(
                Packet request,
                Map<String, List<String>> requestHeaders) {

            return new AeatNoRedirectHttpClientTransport(
                    request,
                    requestHeaders
            );
        }

        @Override
        public HttpTransportPipe copy(
                TubeCloner cloner) {

            AeatNoRedirectHttpTransportPipe copia =
                    new AeatNoRedirectHttpTransportPipe(
                            codec.copy(),
                            binding
                    );

            cloner.add(
                    this,
                    copia
            );

            return copia;
        }
    }

    static final class AeatNoRedirectHttpClientTransport
            extends HttpClientTransport {

        AeatNoRedirectHttpClientTransport(
                Packet packet,
                Map<String, List<String>> requestHeaders) {

            super(
                    packet,
                    requestHeaders
            );
        }

        @Override
        protected HttpURLConnection openConnection(
                Packet packet) {

            try {

                HttpURLConnection connection =
                        (HttpURLConnection)
                                packet
                                        .endpointAddress
                                        .openConnection();

                /*
                 * Cerrojo importante:
                 *
                 * la decision se aplica a ESTA conexion,
                 * no globalmente a HttpURLConnection.
                 */
                connection.setInstanceFollowRedirects(
                        false
                );

                return connection;

            } catch (IOException e) {

                throw new WebServiceException(
                        "No se pudo abrir la conexion HTTP "
                                + "protegida hacia AEAT PRE",
                        e
                );
            }
        }
    }
}