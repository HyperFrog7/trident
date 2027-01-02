package dev.trident.web;

import java.util.Collection;
import java.util.List;
import org.teavm.classlib.ReflectionContext;
import org.teavm.classlib.ReflectionSupplier;
import org.teavm.model.MethodDescriptor;

/** Exposes the no-argument channel constructors Netty's ReflectiveChannelFactory instantiates. */
public class TridentReflectionSupplier implements ReflectionSupplier {
    private static final MethodDescriptor NO_ARG_CONSTRUCTOR = MethodDescriptor.parse("<init>()V");
    private static final List<String> CHANNEL_CLASSES = List.of(
            "io.netty.channel.local.LocalChannel",
            "io.netty.channel.local.LocalServerChannel",
            "io.netty.channel.socket.nio.NioSocketChannel",
            "io.netty.channel.socket.nio.NioServerSocketChannel");

    @Override
    public Collection<MethodDescriptor> getAccessibleMethods(ReflectionContext context, String className) {
        return CHANNEL_CLASSES.contains(className) ? List.of(NO_ARG_CONSTRUCTOR) : List.of();
    }
}
