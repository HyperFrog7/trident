package com.google.gson.reflect;

import java.lang.reflect.GenericArrayType;
import java.lang.reflect.ParameterizedType;
import java.lang.reflect.Type;
import java.lang.reflect.TypeVariable;
import java.lang.reflect.WildcardType;
import java.util.Arrays;
import java.util.HashMap;
import java.util.List;
import java.util.Map;
import java.util.Objects;

/**
 * Browser shadow for Gson's TypeToken. TeaVM erases the generic superclass signature, so the two
 * vanilla anonymous tokens are resolved from their subclass name and the rest fall back to raw types.
 */
public class TypeToken<T> {
    private final Class<? super T> rawType;
    private final Type type;
    private final int hashCode;

    protected TypeToken() {
        String name = getClass().getName();
        Type resolved = null;
        if (name.startsWith("net.minecraft.client.Options$")) {
            resolved = parameterized(List.class, String.class);
        } else if (name.startsWith("net.minecraft.client.sounds.SoundManager$")) {
            resolved = parameterized(Map.class, String.class,
                    classOrNull("net.minecraft.client.sounds.SoundEventRegistration"));
        }
        if (resolved == null) {
            resolved = Object.class;
        }
        this.type = resolved;
        this.rawType = rawTypeOf(resolved);
        this.hashCode = type.hashCode();
    }

    @SuppressWarnings("unchecked")
    private TypeToken(Type type) {
        this.type = Objects.requireNonNull(type);
        this.rawType = (Class<? super T>) rawTypeOf(type);
        this.hashCode = type.hashCode();
    }

    public final Class<? super T> getRawType() {
        return rawType;
    }

    public final Type getType() {
        return type;
    }

    public boolean isAssignableFrom(Class<?> cls) {
        return cls != null && rawType.isAssignableFrom(cls);
    }

    public boolean isAssignableFrom(Type from) {
        return from != null && rawType.isAssignableFrom(rawTypeOf(from));
    }

    public boolean isAssignableFrom(TypeToken<?> token) {
        return token != null && isAssignableFrom(token.getType());
    }

    public final int hashCode() {
        return hashCode;
    }

    public final boolean equals(Object o) {
        if (o == this) {
            return true;
        }
        if (!(o instanceof TypeToken<?> other)) {
            return false;
        }
        return type.equals(other.type);
    }

    public final String toString() {
        return type.getTypeName();
    }

    public static TypeToken<?> get(Type type) {
        return new TypeToken<>(type);
    }

    public static <T> TypeToken<T> get(Class<T> type) {
        return new TypeToken<>(type);
    }

    public static TypeToken<?> getParameterized(Type rawType, Type... typeArguments) {
        return new TypeToken<>(new SimpleParameterizedType(rawType, null, typeArguments));
    }

    public static TypeToken<?> getArray(Type componentType) {
        return new TypeToken<>(new SimpleGenericArrayType(componentType));
    }

    private static Type parameterized(Type rawType, Type... args) {
        return new SimpleParameterizedType(rawType, null, args);
    }

    private static Class<?> classOrNull(String name) {
        try {
            return Class.forName(name);
        } catch (ClassNotFoundException e) {
            return Object.class;
        }
    }

    @SuppressWarnings("unchecked")
    private static <T> Class<? super T> rawTypeOf(Type type) {
        if (type instanceof Class<?> cls) {
            return (Class<? super T>) cls;
        }
        if (type instanceof ParameterizedType parameterized) {
            return (Class<? super T>) rawTypeOf(parameterized.getRawType());
        }
        if (type instanceof GenericArrayType array) {
            Class<?> component = rawTypeOf(array.getGenericComponentType());
            return (Class<? super T>) java.lang.reflect.Array.newInstance(component, 0).getClass();
        }
        if (type instanceof WildcardType wildcard) {
            Type[] upper = wildcard.getUpperBounds();
            return upper.length > 0 ? rawTypeOf(upper[0]) : (Class<? super T>) Object.class;
        }
        if (type instanceof TypeVariable<?> variable) {
            Type[] bounds = variable.getBounds();
            return bounds.length > 0 ? rawTypeOf(bounds[0]) : (Class<? super T>) Object.class;
        }
        return (Class<? super T>) Object.class;
    }

    private static final class SimpleParameterizedType implements ParameterizedType {
        private final Type rawType;
        private final Type ownerType;
        private final Type[] typeArguments;

        SimpleParameterizedType(Type rawType, Type ownerType, Type... typeArguments) {
            this.rawType = rawType;
            this.ownerType = ownerType;
            this.typeArguments = typeArguments.clone();
        }

        @Override
        public Type[] getActualTypeArguments() {
            return typeArguments.clone();
        }

        @Override
        public Type getRawType() {
            return rawType;
        }

        @Override
        public Type getOwnerType() {
            return ownerType;
        }

        @Override
        public boolean equals(Object o) {
            if (!(o instanceof ParameterizedType other)) {
                return false;
            }
            return Objects.equals(ownerType, other.getOwnerType())
                    && Objects.equals(rawType, other.getRawType())
                    && Arrays.equals(typeArguments, other.getActualTypeArguments());
        }

        @Override
        public int hashCode() {
            return Arrays.hashCode(typeArguments) ^ Objects.hashCode(ownerType) ^ Objects.hashCode(rawType);
        }

        @Override
        public String getTypeName() {
            StringBuilder sb = new StringBuilder(rawType.getTypeName());
            if (typeArguments.length > 0) {
                sb.append('<');
                for (int i = 0; i < typeArguments.length; i++) {
                    if (i > 0) {
                        sb.append(", ");
                    }
                    sb.append(typeArguments[i].getTypeName());
                }
                sb.append('>');
            }
            return sb.toString();
        }
    }

    private static final class SimpleGenericArrayType implements GenericArrayType {
        private final Type componentType;

        SimpleGenericArrayType(Type componentType) {
            this.componentType = componentType;
        }

        @Override
        public Type getGenericComponentType() {
            return componentType;
        }

        @Override
        public boolean equals(Object o) {
            return o instanceof GenericArrayType other
                    && Objects.equals(componentType, other.getGenericComponentType());
        }

        @Override
        public int hashCode() {
            return Objects.hashCode(componentType);
        }

        @Override
        public String getTypeName() {
            return componentType.getTypeName() + "[]";
        }
    }
}
