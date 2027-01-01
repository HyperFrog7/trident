package org.teavm.classlib.java.lang.reflect;

/** Browser classlib mapping for java.lang.reflect.Proxy; dynamic proxies are unavailable. */
public class TProxy {
    protected java.lang.reflect.InvocationHandler h;

    protected TProxy(java.lang.reflect.InvocationHandler h) {
        if (h == null) {
            throw new NullPointerException();
        }
        this.h = h;
    }

    public static Object newProxyInstance(ClassLoader loader, Class<?>[] interfaces, java.lang.reflect.InvocationHandler h) {
        throw new UnsupportedOperationException("Dynamic proxies are not supported in the browser runtime");
    }

    public static Class<?> getProxyClass(ClassLoader loader, Class<?>... interfaces) {
        throw new UnsupportedOperationException("Dynamic proxies are not supported in the browser runtime");
    }

    public static boolean isProxyClass(Class<?> cl) {
        return false;
    }

    public static java.lang.reflect.InvocationHandler getInvocationHandler(Object proxy) {
        if (proxy instanceof TProxy) {
            return ((TProxy) proxy).h;
        }
        throw new IllegalArgumentException("Not a proxy instance");
    }
}
