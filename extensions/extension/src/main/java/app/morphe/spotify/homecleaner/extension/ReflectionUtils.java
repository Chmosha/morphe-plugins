package app.morphe.spotify.homecleaner.extension;

import java.lang.reflect.Field;
import java.lang.reflect.Modifier;
import java.util.ArrayList;
import java.util.Collections;
import java.util.IdentityHashMap;
import java.util.List;
import java.util.Map;
import java.util.Set;
import java.util.concurrent.ConcurrentHashMap;

/**
 * Reflection and Protobuf-lite helpers for reading Home protobuf messages without
 * hardcoding obfuscated types.
 */
final class ReflectionUtils {
    private static final int MAX_WALK_DEPTH = 6;
    private static final Map<Class<?>, Field[]> DECLARED_FIELDS = new ConcurrentHashMap<>();

    private ReflectionUtils() {
    }

    static Field[] fieldsOf(Class<?> type) {
        Field[] cached = DECLARED_FIELDS.get(type);
        if (cached != null) return cached;

        List<Field> list = new ArrayList<>();
        for (Class<?> cur = type; cur != null && cur != Object.class; cur = cur.getSuperclass()) {
            for (Field field : cur.getDeclaredFields()) {
                if (Modifier.isStatic(field.getModifiers())) continue;
                field.setAccessible(true);
                list.add(field);
            }
        }
        Field[] result = list.toArray(new Field[0]);
        DECLARED_FIELDS.put(type, result);
        return result;
    }

    static Object getFieldOrNull(Object target, String name) {
        if (target == null) return null;
        for (Field field : fieldsOf(target.getClass())) {
            if (field.getName().equals(name)) {
                try {
                    return field.get(target);
                } catch (IllegalAccessException ignored) {
                    return null;
                }
            }
        }
        return null;
    }

    static int getIntFieldOrDefault(Object target, String name, int fallback) {
        if (target == null) return fallback;
        for (Field field : fieldsOf(target.getClass())) {
            if (field.getName().equals(name) && field.getType() == int.class) {
                try {
                    return field.getInt(target);
                } catch (IllegalAccessException ignored) {
                    return fallback;
                }
            }
        }
        return fallback;
    }

    static void makeProtobufListMutable(Object list) {
        if (list == null) return;
        for (Class<?> cur = list.getClass(); cur != null && cur != Object.class; cur = cur.getSuperclass()) {
            for (Field field : cur.getDeclaredFields()) {
                if (field.getType() == boolean.class && !Modifier.isStatic(field.getModifiers())) {
                    try {
                        field.setAccessible(true);
                        field.setBoolean(list, true);
                        return;
                    } catch (IllegalAccessException ignored) {
                    }
                }
            }
        }
    }

    /**
     * Collects human-readable strings from an object subtree, skipping URLs, URIs, and
     * internal protobuf metadata so matching only inspects visible text.
     */
    static List<String> collectReadableStrings(Object root) {
        if (root == null) return Collections.emptyList();
        List<String> out = new ArrayList<>();
        Set<Object> visited = Collections.newSetFromMap(new IdentityHashMap<>());
        walkStrings(root, 0, visited, out);
        return out;
    }

    private static void walkStrings(Object node, int depth, Set<Object> visited, List<String> out) {
        if (node == null || depth > MAX_WALK_DEPTH) return;

        if (node instanceof String) {
            String text = ((String) node).trim();
            if (isReadableText(text)) {
                out.add(text);
            }
            return;
        }

        Class<?> cls = node.getClass();
        if (cls.isPrimitive() || node instanceof Number || node instanceof Boolean || node instanceof Character) {
            return;
        }

        if (!visited.add(node)) return;

        if (node instanceof Iterable<?>) {
            for (Object element : (Iterable<?>) node) {
                walkStrings(element, depth + 1, visited, out);
            }
            return;
        }

        String pkg = cls.getName();
        if (pkg.startsWith("java.") || pkg.startsWith("android.")) return;

        for (Field field : fieldsOf(cls)) {
            if (field.getType().isPrimitive()) continue;
            String name = field.getName();
            if ("unknownFields".equals(name) || "memoizedHashCode".equals(name)) continue;
            try {
                walkStrings(field.get(node), depth + 1, visited, out);
            } catch (IllegalAccessException ignored) {
            }
        }
    }

    private static boolean isReadableText(String text) {
        if (text.isEmpty() || text.length() > 300) return false;
        if (text.startsWith("http://") || text.startsWith("https://")) return false;
        if (text.startsWith("spotify:")) return false;
        return true;
    }
}
