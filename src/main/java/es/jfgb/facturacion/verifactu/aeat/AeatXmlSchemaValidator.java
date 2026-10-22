package es.jfgb.facturacion.verifactu.aeat;

import org.springframework.core.io.ClassPathResource;
import org.springframework.stereotype.Component;
import org.w3c.dom.ls.LSInput;
import org.w3c.dom.ls.LSResourceResolver;
import org.xml.sax.SAXException;

import javax.xml.XMLConstants;
import javax.xml.transform.stream.StreamSource;
import javax.xml.validation.Schema;
import javax.xml.validation.SchemaFactory;
import javax.xml.validation.Validator;
import java.io.IOException;
import java.io.InputStream;
import java.io.Reader;
import java.io.StringReader;

@Component
public class AeatXmlSchemaValidator {

    private static final String XSD_DIRECTORIO =
            "aeat/verifactu/wsdl/";

    private static final String XSD_PRINCIPAL =
            XSD_DIRECTORIO
                    + "SuministroLR.xsd";

    private final Schema schema;

    public AeatXmlSchemaValidator() {

        this.schema =
                cargarSchema();
    }

    /**
     * Valida el XML contra SuministroLR.xsd
     * y todos sus esquemas relacionados.
     *
     * No realiza ninguna comunicacion con AEAT
     * ni con otros servidores externos.
     */
    public void validar(
            String xml) {

        if (xml == null
                || xml.isBlank()) {

            throw new IllegalArgumentException(
                    "El XML VERI*FACTU "
                            + "no puede estar vacio"
            );
        }

        try {

            Validator validator =
                    schema.newValidator();

            /*
             * No se permite ningun DTD externo.
             */
            validator.setProperty(
                    XMLConstants.ACCESS_EXTERNAL_DTD,
                    ""
            );

            /*
             * Tampoco se permite ningun esquema
             * externo.
             *
             * Todos los XSD necesarios ya quedaron
             * resueltos desde classpath al construir
             * Schema.
             */
            validator.setProperty(
                    XMLConstants.ACCESS_EXTERNAL_SCHEMA,
                    ""
            );

            validator.validate(
                    new StreamSource(
                            new StringReader(
                                    xml
                            )
                    )
            );

        } catch (SAXException e) {

            throw new IllegalStateException(
                    "El XML VERI*FACTU "
                            + "no cumple los XSD: "
                            + e.getMessage(),
                    e
            );

        } catch (IOException e) {

            throw new IllegalStateException(
                    "No se ha podido validar "
                            + "el XML VERI*FACTU",
                    e
            );
        }
    }

    private Schema cargarSchema() {

        SchemaFactory factory =
                SchemaFactory.newInstance(
                        XMLConstants
                                .W3C_XML_SCHEMA_NS_URI
                );

        try {

            /*
             * Se impide por completo el acceso
             * externo durante la carga del esquema.
             */
            factory.setProperty(
                    XMLConstants.ACCESS_EXTERNAL_DTD,
                    ""
            );

            factory.setProperty(
                    XMLConstants.ACCESS_EXTERNAL_SCHEMA,
                    ""
            );

            /*
             * Todos los xs:import / xs:include
             * se resuelven contra copias locales
             * empaquetadas en classpath.
             *
             * Esto funciona tanto desde target/classes
             * como desde un JAR ejecutable Spring Boot.
             */
            factory.setResourceResolver(
                    new AeatSchemaResourceResolver()
            );

            ClassPathResource recurso =
                    new ClassPathResource(
                            XSD_PRINCIPAL
                    );

            try (
                    InputStream inputStream =
                            recurso.getInputStream()
            ) {

                StreamSource principal =
                        new StreamSource(
                                inputStream
                        );

                /*
                 * URI logica estable.
                 *
                 * No contiene file:, jar: ni nested:.
                 */
                principal.setSystemId(
                        "classpath:/"
                                + XSD_PRINCIPAL
                );

                return factory.newSchema(
                        principal
                );
            }

        } catch (SAXException | IOException e) {

            throw new IllegalStateException(
                    "No se ha podido cargar "
                            + XSD_PRINCIPAL,
                    e
            );
        }
    }

    private static class AeatSchemaResourceResolver
            implements LSResourceResolver {

        @Override
        public LSInput resolveResource(
                String type,
                String namespaceURI,
                String publicId,
                String systemId,
                String baseURI) {

            String nombre =
                    extraerNombreXsd(
                            systemId
                    );

            if (nombre == null) {

                /*
                 * Nunca intentamos resolver aqui
                 * recursos que no sean XSD.
                 *
                 * Cualquier acceso externo seguiria
                 * bloqueado por ACCESS_EXTERNAL_*.
                 */
                return null;
            }

            String ruta =
                    XSD_DIRECTORIO
                            + nombre;

            ClassPathResource recurso =
                    new ClassPathResource(
                            ruta
                    );

            if (!recurso.exists()) {

                throw new IllegalStateException(
                        "El esquema XSD local "
                                + "no existe: "
                                + ruta
                );
            }

            try {

                return new AeatLsInput(
                        publicId,
                        "classpath:/"
                                + ruta,
                        recurso.getInputStream()
                );

            } catch (IOException e) {

                throw new IllegalStateException(
                        "No se ha podido cargar "
                                + "el esquema XSD local "
                                + ruta,
                        e
                );
            }
        }

        private String extraerNombreXsd(
                String systemId) {

            if (systemId == null
                    || systemId.isBlank()) {

                return null;
            }

            String valor =
                    systemId
                            .trim()
                            .replace(
                                    '\\',
                                    '/'
                            );

            int fragmento =
                    valor.indexOf(
                            '#'
                    );

            if (fragmento >= 0) {

                valor =
                        valor.substring(
                                0,
                                fragmento
                        );
            }

            int query =
                    valor.indexOf(
                            '?'
                    );

            if (query >= 0) {

                valor =
                        valor.substring(
                                0,
                                query
                        );
            }

            int barra =
                    valor.lastIndexOf(
                            '/'
                    );

            String nombre =
                    barra >= 0
                            ? valor.substring(
                                    barra + 1
                            )
                            : valor;

            /*
             * Unicamente permitimos un nombre de
             * fichero XSD simple.
             *
             * No se conserva ninguna ruta recibida,
             * por lo que no existe path traversal.
             */
            if (
                    !nombre.matches(
                            "(?i)[A-Za-z0-9._-]+\\.xsd"
                    )
            ) {

                return null;
            }

            return nombre;
        }
    }

    private static class AeatLsInput
            implements LSInput {

        private String publicId;
        private String systemId;
        private InputStream byteStream;
        private Reader characterStream;
        private String stringData;
        private String baseURI;
        private String encoding;
        private boolean certifiedText;

        AeatLsInput(
                String publicId,
                String systemId,
                InputStream byteStream) {

            this.publicId =
                    publicId;

            this.systemId =
                    systemId;

            this.byteStream =
                    byteStream;
        }

        @Override
        public Reader getCharacterStream() {
            return characterStream;
        }

        @Override
        public void setCharacterStream(
                Reader characterStream) {

            this.characterStream =
                    characterStream;
        }

        @Override
        public InputStream getByteStream() {
            return byteStream;
        }

        @Override
        public void setByteStream(
                InputStream byteStream) {

            this.byteStream =
                    byteStream;
        }

        @Override
        public String getStringData() {
            return stringData;
        }

        @Override
        public void setStringData(
                String stringData) {

            this.stringData =
                    stringData;
        }

        @Override
        public String getSystemId() {
            return systemId;
        }

        @Override
        public void setSystemId(
                String systemId) {

            this.systemId =
                    systemId;
        }

        @Override
        public String getPublicId() {
            return publicId;
        }

        @Override
        public void setPublicId(
                String publicId) {

            this.publicId =
                    publicId;
        }

        @Override
        public String getBaseURI() {
            return baseURI;
        }

        @Override
        public void setBaseURI(
                String baseURI) {

            this.baseURI =
                    baseURI;
        }

        @Override
        public String getEncoding() {
            return encoding;
        }

        @Override
        public void setEncoding(
                String encoding) {

            this.encoding =
                    encoding;
        }

        @Override
        public boolean getCertifiedText() {
            return certifiedText;
        }

        @Override
        public void setCertifiedText(
                boolean certifiedText) {

            this.certifiedText =
                    certifiedText;
        }
    }
}