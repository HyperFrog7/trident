package net.minecraft.util.monomorphizer;

import java.lang.invoke.MethodHandles;

/**
 * Browser replacement for the runtime monomorphization delegate.
 * TeaVM does not support hidden class generation, so the delegate stays the
 * ordinary virtual implementation it already is.
 */
public abstract class MonomorphizableDelegate<Interface, Target extends Interface> {
    protected final Target target;

    protected MonomorphizableDelegate(final Target target) {
        this.target = target;
    }

    public Interface asInterface() {
        return (Interface) this;
    }

    public Interface makeMonomorphic(final MethodHandles.Lookup lookup) {
        return asInterface();
    }

    @Override
    public final boolean equals(final Object obj) {
        return super.equals(obj);
    }

    @Override
    public final int hashCode() {
        return super.hashCode();
    }

    @Override
    public final String toString() {
        return "MonomorphizableDelegate[" + this.target + "]";
    }
}
