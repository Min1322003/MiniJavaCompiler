import java.util.ArrayList;
import java.util.HashMap;
import java.util.HashSet;
import java.util.List;
import java.util.Map;
import java.util.Set;

public class InheritanceValidator {
    private final List<String> errors = new ArrayList<>();

    public List<String> validate(SymbolTable table) {
        errors.clear();

        checkParentClasses(table);
        checkInheritanceCycles(table);
        checkMethodOverrides(table);

        return new ArrayList<>(errors);
    }

    public List<String> getErrors() {
        return new ArrayList<>(errors);
    }

    private void checkParentClasses(SymbolTable table) {
        for (ClassSymbol classSymbol : table.getClasses().values()) {
            String parentName = classSymbol.getParentName();

            if (parentName != null && !table.containsClass(parentName)) {
                errors.add(
                    "Class " + classSymbol.getName()
                    + " extends unknown class " + parentName
                );
            }
        }
    }

    private void checkInheritanceCycles(SymbolTable table) {
        Map<String, Integer> states = new HashMap<>();

        for (String className : table.getClasses().keySet()) {
            detectCycle(className, table, states);
        }
    }

    private void detectCycle(
            String className,
            SymbolTable table,
            Map<String, Integer> states) {

        int state = states.getOrDefault(className, 0);

        if (state == 2) {
            return;
        }

        if (state == 1) {
            errors.add(
                "Illegal inheritance: cycle detected involving class "
                + className
            );
            return;
        }

        states.put(className, 1);

        ClassSymbol classSymbol = table.getClass(className);
        String parentName = classSymbol.getParentName();

        if (parentName != null && table.containsClass(parentName)) {
            detectCycle(parentName, table, states);
        }

        states.put(className, 2);
    }

    private void checkMethodOverrides(SymbolTable table) {
        for (ClassSymbol classSymbol : table.getClasses().values()) {

            if (hasInvalidInheritanceChain(classSymbol, table)) {
                continue;
            }

            for (List<MethodSymbol> methods : classSymbol.getMethods().values()) {
                for (MethodSymbol method : methods) {
                    checkSingleMethodOverride(classSymbol, method, table);
                }
            }
        }
    }

    private boolean hasInvalidInheritanceChain(
            ClassSymbol classSymbol, SymbolTable table) {

        Set<String> visited = new HashSet<>();
        visited.add(classSymbol.getName());

        String parentName = classSymbol.getParentName();

        while (parentName != null) {

            if (!table.containsClass(parentName)) {
                return true;
            }

            if (!visited.add(parentName)) {
                return true;
            }

            parentName = table.getClass(parentName).getParentName();
        }

        return false;
    }

    private void checkSingleMethodOverride(
            ClassSymbol classSymbol,
            MethodSymbol method,
            SymbolTable table) {

        String parentName = classSymbol.getParentName();
        Set<String> visitedParents = new HashSet<>();

        while (parentName != null
                && table.containsClass(parentName)
                && visitedParents.add(parentName)) {

            ClassSymbol parent = table.getClass(parentName);

            List<MethodSymbol> inheritedMethods =
                parent.getMethods().get(method.getName());

            if (inheritedMethods != null) {
                for (MethodSymbol inherited : inheritedMethods) {
                    if (method.getParameterTypes().equals(
                            inherited.getParameterTypes())) {

                        if (!method.getReturnType().equals(
                                inherited.getReturnType())) {

                            errors.add(
                                "Invalid override in class "
                                + classSymbol.getName()
                                + ": method " + method.getSignature()
                                + " returns " + method.getReturnType()
                                + ", but inherited method returns "
                                + inherited.getReturnType()
                            );
                        }
                    } else {
                        errors.add(
                            "Method overloading is not allowed: class "
                            + classSymbol.getName()
                            + " declares " + method.getSignature()
                            + ", but an inherited method named "
                            + method.getName()
                            + " has different parameter types"
                        );
                    }
                }

                return;
            }

            parentName = parent.getParentName();
        }
    }
}
