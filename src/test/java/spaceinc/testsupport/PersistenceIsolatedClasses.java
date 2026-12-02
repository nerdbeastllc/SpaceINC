package spaceinc.testsupport;

import spaceinc.save.SaveManager;

import java.lang.reflect.Constructor;
import java.lang.reflect.InvocationTargetException;
import java.lang.reflect.Method;
import java.net.MalformedURLException;
import java.net.URISyntaxException;
import java.net.URL;
import java.net.URLClassLoader;
import java.nio.file.Path;
import java.util.Arrays;
import java.util.List;
import java.util.stream.Stream;

/**
 * Fresh copies of the game's classes that see only the resources a test gives them, for
 * testing what happens when the game's own files are different or missing.
 */
public final class PersistenceIsolatedClasses implements AutoCloseable {
    private final URLClassLoader loader;

    /** @param resources folders or jars holding the only resources the copies can see */
    public PersistenceIsolatedClasses(Path... resources) {
        URL[] urls = Stream.concat(
            Stream.of(codeOf(SaveManager.class), codeOf(javazoom.jl.decoder.Decoder.class)),
            Arrays.stream(resources).map(PersistenceIsolatedClasses::url)).toArray(URL[]::new);
        loader = new URLClassLoader(urls, ClassLoader.getPlatformClassLoader());
    }

    private static URL codeOf(Class<?> type) {
        return type.getProtectionDomain().getCodeSource().getLocation();
    }

    private static URL url(Path path) {
        try {
            return path.toUri().toURL();
        } catch (MalformedURLException e) {
            throw new IllegalArgumentException(e);
        }
    }

    Class<?> load(Class<?> type) throws ClassNotFoundException {
        return loader.loadClass(type.getName());
    }

    /** Calls a static method with no arguments, throwing whatever it throws. */
    public Object call(Class<?> type, String methodName) throws Throwable {
        Method method = load(type).getDeclaredMethod(methodName);
        method.setAccessible(true);
        try {
            return method.invoke(null);
        } catch (InvocationTargetException e) {
            throw e.getCause();
        }
    }

    /** Makes an object with the class's constructor that takes these types. */
    public Object create(Class<?> type, List<Class<?>> types, Object... arguments)
            throws ReflectiveOperationException, URISyntaxException {
        Constructor<?> constructor = load(type).getDeclaredConstructor(types.toArray(Class<?>[]::new));
        constructor.setAccessible(true);
        return constructor.newInstance(arguments);
    }

    @Override
    public void close() throws java.io.IOException {
        loader.close();
    }
}
