package javax.xml.stream;

import java.io.Writer;

/** Browser stand-in for javax.xml.stream.XMLStreamWriter; writes nothing. */
public interface XMLStreamWriter {
    void writeStartDocument() throws XMLStreamException;
    void writeStartDocument(String version) throws XMLStreamException;
    void writeStartDocument(String encoding, String version) throws XMLStreamException;
    void writeEndDocument() throws XMLStreamException;
    void writeStartElement(String localName) throws XMLStreamException;
    void writeStartElement(String namespaceURI, String localName) throws XMLStreamException;
    void writeStartElement(String prefix, String localName, String namespaceURI) throws XMLStreamException;
    void writeEmptyElement(String localName) throws XMLStreamException;
    void writeEndElement() throws XMLStreamException;
    void writeCharacters(String text) throws XMLStreamException;
    void writeCharacters(char[] text, int start, int len) throws XMLStreamException;
    void writeAttribute(String localName, String value) throws XMLStreamException;
    void writeCData(String data) throws XMLStreamException;
    void writeComment(String data) throws XMLStreamException;
    void writeDTD(String dtd) throws XMLStreamException;
    void writeEntityRef(String name) throws XMLStreamException;
    void writeProcessingInstruction(String target) throws XMLStreamException;
    void writeProcessingInstruction(String target, String data) throws XMLStreamException;
    void flush() throws XMLStreamException;
    void close() throws XMLStreamException;
}
