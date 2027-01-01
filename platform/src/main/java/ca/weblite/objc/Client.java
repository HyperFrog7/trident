package ca.weblite.objc;

/** Minimal browser stand-in for ca.weblite.objc.Client. */
public final class Client {
    private static final Client INSTANCE = new Client();

    private Client() {
    }

    public static Client getInstance() {
        return INSTANCE;
    }

    public Proxy sendProxy(String receiver, String selector, Object... args) {
        return Proxy.NULL;
    }

    public Object send(String receiver, String selector, Object... args) {
        return null;
    }
}
