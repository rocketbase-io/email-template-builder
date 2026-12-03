package io.rocketbase.mail;

import io.pebbletemplates.pebble.attributes.methodaccess.MethodAccessValidator;

import java.lang.reflect.Method;
import java.time.temporal.TemporalAccessor;
import java.util.ArrayList;
import java.util.Collection;
import java.util.Iterator;
import java.util.List;
import java.util.Map;
import java.util.Optional;
import java.util.Set;
import java.util.concurrent.ConcurrentHashMap;

/**
 * Decides which methods the email templates may call.
 * <p>
 * Pebble 4.2 replaced its permissive default with an allowlist that rejects the getters of our own classes. Its
 * {@code AllowlistMethodAccessValidator} does not exist in older Pebble versions, and an application decides
 * which Pebble version ends up on the classpath. This validator only implements {@link MethodAccessValidator},
 * which is unchanged since Pebble 3, so the templates render whichever version wins.
 * <p>
 * Allowed:
 * <ul>
 *     <li>methods declared in {@code io.rocketbase.*} and Pebble's own helpers (e.g. {@code loop.last})</li>
 *     <li>all methods of an object whose class extends or implements an {@code io.rocketbase.*} type,
 *     e.g. a custom {@link TableLine} or {@link io.rocketbase.mail.table.TableCellLink} of an application.
 *     implementing one of our interfaces is enough - nothing needs to be registered</li>
 *     <li>methods declared in the additional packages handed to {@link #TemplateMethodAccessValidator(String...)}</li>
 *     <li>methods on common JDK value and collection types</li>
 *     <li>{@code toString}/{@code equals}/{@code hashCode}</li>
 * </ul>
 * Everything else, notably {@code getClass()}, each method that returns a {@link Class} and anything on
 * {@link Class} itself, is rejected.
 */
public class TemplateMethodAccessValidator implements MethodAccessValidator {

    // our own model/config classes, and pebble's own template helpers such as the loop variable (loop.last)
    protected static final List<String> ALLOWED_PACKAGES = List.of("io.rocketbase.", "io.pebbletemplates.");

    protected static final Set<Class<?>> ALLOWED_TYPES = Set.of(
            String.class, Number.class, Boolean.class, Character.class, Enum.class,
            Collection.class, Map.class, Map.Entry.class, Iterator.class, Optional.class,
            TemporalAccessor.class);

    private final List<String> allowedPackages;

    private final Map<Class<?>, Boolean> allowedTypeCache = new ConcurrentHashMap<>();

    public TemplateMethodAccessValidator() {
        this(new String[0]);
    }

    /**
     * @param additionalPackages packages of an application whose classes templates may call as well,
     *                           e.g. "com.acme.mail" - sub-packages are included
     */
    public TemplateMethodAccessValidator(String... additionalPackages) {
        List<String> packages = new ArrayList<>(ALLOWED_PACKAGES);
        for (String additional : additionalPackages) {
            if (additional == null || additional.trim().isEmpty()) {
                throw new IllegalArgumentException("additional package must not be empty");
            }
            String trimmed = additional.trim();
            packages.add(trimmed.endsWith(".") ? trimmed : trimmed + ".");
        }
        this.allowedPackages = List.copyOf(packages);
    }

    @Override
    public boolean isMethodAccessAllowed(Object object, Method method) {
        if (isObjectMethod(method)) {
            return true;
        }
        Class<?> declaringClass = method.getDeclaringClass();
        if (declaringClass == Object.class || declaringClass == Class.class) {
            return false;
        }
        if (method.getReturnType() == Class.class) {
            // no way into reflection, e.g. Enum.getDeclaringClass()
            return false;
        }
        if (isAllowedPackage(declaringClass)) {
            return true;
        }
        if (ALLOWED_TYPES.stream().anyMatch(type -> type.isInstance(object))) {
            return true;
        }
        return object != null && allowedTypeCache.computeIfAbsent(object.getClass(), this::hasAllowedParent);
    }

    /**
     * toString(), equals(Object) and hashCode() - also when a class overrides them
     */
    protected boolean isObjectMethod(Method method) {
        switch (method.getName()) {
            case "toString":
            case "hashCode":
                return method.getParameterCount() == 0;
            case "equals":
                return method.getParameterCount() == 1 && method.getParameterTypes()[0] == Object.class;
            default:
                return false;
        }
    }

    protected boolean isAllowedPackage(Class<?> type) {
        String name = type.getName();
        return allowedPackages.stream().anyMatch(name::startsWith);
    }

    /**
     * true when the type itself, a superclass or an interface belongs to an allowed package,
     * so that applications can pass their own implementations of our interfaces
     */
    protected boolean hasAllowedParent(Class<?> type) {
        if (type == null) {
            return false;
        }
        if (isAllowedPackage(type)) {
            return true;
        }
        for (Class<?> parent : type.getInterfaces()) {
            if (hasAllowedParent(parent)) {
                return true;
            }
        }
        return hasAllowedParent(type.getSuperclass());
    }
}
