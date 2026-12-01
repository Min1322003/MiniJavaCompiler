import java.util.ArrayList;
import java.util.Collections;
import java.util.LinkedHashMap;
import java.util.List;
import java.util.Map;

public class MethodSymbol {
    private final String name;
    private final String returnType;
    private final List<VariableSymbol> parameters;
    private final Map<String, VariableSymbol> localVariables;

    public MethodSymbol(String name, String returnType) {
        this.name = name;
        this.returnType = returnType;
        this.parameters = new ArrayList<>();
        this.localVariables = new LinkedHashMap<>();
    }

    public boolean addParameter(VariableSymbol parameter) {
        if (getParameter(parameter.getName()) != null) {
            return false;
        }

        parameters.add(parameter);
        return true;
    }

    public boolean addLocalVariable(VariableSymbol variable) {
        if (getParameter(variable.getName()) != null
                || localVariables.containsKey(variable.getName())) {
            return false;
        }

        localVariables.put(variable.getName(), variable);
        return true;
    }

    public VariableSymbol getParameter(String name) {
        for (VariableSymbol parameter : parameters) {
            if (parameter.getName().equals(name)) {
                return parameter;
            }
        }
        return null;
    }

    public VariableSymbol getLocalVariable(String name) {
        return localVariables.get(name);
    }

    public String getName() {
        return name;
    }

    public String getReturnType() {
        return returnType;
    }

    public List<VariableSymbol> getParameters() {
        return Collections.unmodifiableList(parameters);
    }

    public Map<String, VariableSymbol> getLocalVariables() {
        return Collections.unmodifiableMap(localVariables);
    }

    public List<String> getParameterTypes() {
        List<String> types = new ArrayList<>();

        for (VariableSymbol parameter : parameters) {
            types.add(parameter.getType());
        }

        return types;
    }

    public String getSignature() {
        return name + "(" + String.join(", ", getParameterTypes()) + ")";
    }

    @Override
    public String toString() {
        return getSignature() + " : " + returnType;
    }
}
