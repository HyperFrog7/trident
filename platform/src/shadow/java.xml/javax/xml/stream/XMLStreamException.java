package javax.xml.stream;

/** Minimal browser stand-in for javax.xml.stream.XMLStreamException. */
public class XMLStreamException extends Exception {
    public XMLStreamException() {
        super();
    }

    public XMLStreamException(String msg) {
        super(msg);
    }

    public XMLStreamException(String msg, Throwable th) {
        super(msg, th);
    }

    public XMLStreamException(Throwable th) {
        super(th);
    }
}
