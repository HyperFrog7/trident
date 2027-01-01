package javax.xml.stream;

import java.io.OutputStream;
import java.io.Writer;

/** Minimal browser stand-in for javax.xml.stream.XMLOutputFactory. */
public abstract class XMLOutputFactory {
    public static final String IS_REPAIRING_NAMESPACES = "javax.xml.stream.isRepairingNamespaces";

    private static final XMLOutputFactory INSTANCE = new XMLOutputFactory() {
        @Override
        public XMLStreamWriter createXMLStreamWriter(Writer stream) {
            return new NoopXMLStreamWriter();
        }

        @Override
        public XMLStreamWriter createXMLStreamWriter(OutputStream stream) {
            return new NoopXMLStreamWriter();
        }

        @Override
        public XMLStreamWriter createXMLStreamWriter(OutputStream stream, String encoding) {
            return new NoopXMLStreamWriter();
        }

        @Override
        public Object getProperty(String name) {
            return null;
        }

        @Override
        public boolean isPropertySupported(String name) {
            return false;
        }

        @Override
        public void setProperty(String name, Object value) {
        }
    };

    protected XMLOutputFactory() {
    }

    public static XMLOutputFactory newFactory() {
        return INSTANCE;
    }

    public static XMLOutputFactory newInstance() {
        return INSTANCE;
    }

    public abstract XMLStreamWriter createXMLStreamWriter(Writer stream) throws XMLStreamException;

    public abstract XMLStreamWriter createXMLStreamWriter(OutputStream stream) throws XMLStreamException;

    public abstract XMLStreamWriter createXMLStreamWriter(OutputStream stream, String encoding)
            throws XMLStreamException;

    public abstract Object getProperty(String name) throws IllegalArgumentException;

    public abstract boolean isPropertySupported(String name);

    public abstract void setProperty(String name, Object value) throws IllegalArgumentException;

    private static final class NoopXMLStreamWriter implements XMLStreamWriter {
        @Override public void writeStartDocument() { }
        @Override public void writeStartDocument(String version) { }
        @Override public void writeStartDocument(String encoding, String version) { }
        @Override public void writeEndDocument() { }
        @Override public void writeStartElement(String localName) { }
        @Override public void writeStartElement(String namespaceURI, String localName) { }
        @Override public void writeStartElement(String prefix, String localName, String namespaceURI) { }
        @Override public void writeEmptyElement(String localName) { }
        @Override public void writeEndElement() { }
        @Override public void writeCharacters(String text) { }
        @Override public void writeCharacters(char[] text, int start, int len) { }
        @Override public void writeAttribute(String localName, String value) { }
        @Override public void writeCData(String data) { }
        @Override public void writeComment(String data) { }
        @Override public void writeDTD(String dtd) { }
        @Override public void writeEntityRef(String name) { }
        @Override public void writeProcessingInstruction(String target) { }
        @Override public void writeProcessingInstruction(String target, String data) { }
        @Override public void flush() { }
        @Override public void close() { }
    }
}
