import java.util.ArrayList;
import java.util.Collections;
import java.util.LinkedHashMap;
import java.util.List;
import java.util.Map;

public class ClassSymbol {
    private final String name;
    private final String parentName;
    private final Map<String, VariableSymbol> fields;
    private final Map<String, List<MethodSymbol>> methods;

    public ClassSymbol(String name, String parentName) {
        this.name = name;
        this.parentName = parentName;
        this.fields = new LinkedHashMap<>();
        this.methods = new LinkedHashMap<>();
    }

    public boolean addField(VariableSymbol field) {
        if (fields.containsKey(field.getName())) {
            return false;
        }

        fields.put(field.getName(), field);
        return true;
    }

    public void addMethod(MethodSymbol method) {
        methods.computeIfAbsent(
            method.getName(),
            key -> new ArrayList<>()
        ).add(method);
    }

    public MethodSymbol getMethod(String name, List<String> parameterTypes) {
        List<MethodSymbol> candidates = methods.get(name);

        if (candidates == null) {
            return null;
        }

        for (MethodSymbol method : candidates) {
            if (method.getParameterTypes().equals(parameterTypes)) {
                return method;
            }
        }

        return null;
    }

    public String getName() {
        return name;
    }

    public String getParentName() {
        return parentName;
    }

    public Map<String, VariableSymbol> getFields() {
        return Collections.unmodifiableMap(fields);
    }

    public Map<String, List<MethodSymbol>> getMethods() {
        Map<String, List<MethodSymbol>> result = new LinkedHashMap<>();

        for (Map.Entry<String, List<MethodSymbol>> entry : methods.entrySet()) {
            result.put(
                entry.getKey(),
                Collections.unmodifiableList(entry.getValue())
            );
        }

        return Collections.unmodifiableMap(result);
    }

    public VariableSymbol getField(String name) {
        return fields.get(name);
    }

    @Override
    public String toString() {
        return "class " + name
            + (parentName == null ? "" : " extends " + parentName);
    }
}
