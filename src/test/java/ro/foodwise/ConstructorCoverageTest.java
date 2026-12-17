package ro.foodwise;

import com.fasterxml.jackson.databind.ObjectMapper;
import org.junit.jupiter.api.*;
import ro.foodwise.service.*;
import java.lang.reflect.*;
import java.nio.file.*;
import java.time.*;
import java.util.*;
import java.util.stream.*;
import static org.junit.jupiter.api.Assertions.*;
import static org.mockito.Mockito.mock;

/** Each application constructor gets its own named unit test, including JPA no-arg constructors.
 * Dependencies are mocks: this test never starts Spring or opens a database/socket.
 * DomainConstructorTest additionally verifies the initialized domain values.
 */
class ConstructorCoverageTest {
    @TestFactory Stream<DynamicTest> everyApplicationConstructor() throws Exception {
        Path root = Path.of(FoodwiseApplication.class.getProtectionDomain().getCodeSource().getLocation().toURI());
        List<Class<?>> classes = new ArrayList<>();
        try (var paths = Files.walk(root.resolve("ro/foodwise"))) {
            for (Path path : paths.filter(p -> p.toString().endsWith(".class")).toList()) {
                String name = root.relativize(path).toString().replace('\\', '.').replace('/', '.').replaceAll("\\.class$", "");
                Class<?> type = Class.forName(name);
                if (!type.isInterface() && !type.isEnum() && !type.isSynthetic() && !Modifier.isAbstract(type.getModifiers()))
                    classes.add(type);
            }
        }
        return classes.stream().sorted(Comparator.comparing(Class::getName))
                .flatMap(type -> Arrays.stream(type.getDeclaredConstructors()))
                .filter(constructor -> !constructor.isSynthetic())
                .map(constructor -> DynamicTest.dynamicTest(constructor.toString(), () -> {
                    constructor.setAccessible(true);
                    Object[] args = Arrays.stream(constructor.getParameterTypes()).map(this::argument).toArray();
                    Object instance = constructor.newInstance(args);
                    try {
                        assertNotNull(instance);
                        assertEquals(constructor.getDeclaringClass(), instance.getClass());
                        if (instance instanceof RuntimeException error) assertEquals("Test value", error.getMessage());
                    } finally {
                        if (instance instanceof ThreadAndSocketDemoService service) service.shutdown();
                        if (instance instanceof CatalogSocketServer server) server.shutdown();
                    }
                }));
    }

    private Object argument(Class<?> type) {
        if (type == String.class) return "Test value";
        if (type == int.class || type == Integer.class) return 1;
        if (type == long.class || type == Long.class) return 1L;
        if (type == double.class || type == Double.class) return 1.0;
        if (type == boolean.class) return true;
        if (type == LocalDate.class) return LocalDate.now();
        if (type == LocalDateTime.class) return LocalDateTime.now();
        if (type == List.class) return List.of();
        if (type == ObjectMapper.class) return new ObjectMapper();
        if (type.isEnum()) return type.getEnumConstants()[0];
        return mock(type);
    }
}