package vsu.cs.web;

import jakarta.servlet.ServletContext;

import java.lang.reflect.InvocationHandler;
import java.lang.reflect.Method;
import java.lang.reflect.Proxy;
import java.util.HashMap;
import java.util.Map;

public final class FakeServletContext implements InvocationHandler {

    private final Map<String, Object> attributes = new HashMap<>();

    public static ServletContext create() {
        return (ServletContext) Proxy.newProxyInstance(
                FakeServletContext.class.getClassLoader(),
                new Class<?>[]{ServletContext.class},
                new FakeServletContext());
    }

    @Override
    public Object invoke(Object proxy, Method method, Object[] args) {
        return switch (method.getName()) {
            case "setAttribute" -> {
                attributes.put((String) args[0], args[1]);
                yield null;
            }
            case "getAttribute" -> attributes.get((String) args[0]);
            case "removeAttribute" -> {
                attributes.remove((String) args[0]);
                yield null;
            }
            case "log" -> null;
            case "toString" -> "FakeServletContext";
            case "hashCode" -> System.identityHashCode(proxy);
            case "equals" -> proxy == args[0];
            default -> null;
        };
    }
}
