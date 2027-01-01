package ca.weblite.objc;

/** Minimal browser stand-in for ca.weblite.objc.Proxy. */
public final class Proxy {
    public static final Proxy NULL = new Proxy();

    private Proxy() {
    }

    public Object send(String selector, Object... args) { return null; }
    public int sendInt(String selector, Object... args) { return 0; }
    public Proxy sendProxy(String selector, Object... args) { return NULL; }
    public Object sendRaw(String selector, Object... args) { return 0L; }
}
