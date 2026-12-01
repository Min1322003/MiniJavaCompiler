import java.util.Collections;
import java.util.LinkedHashMap;
import java.util.Map;

public class SymbolTable {
    private final Map<String, ClassSymbol> classes;

    public SymbolTable() {
        this.classes = new LinkedHashMap<>();
    }

    public boolean addClass(ClassSymbol classSymbol) {
        if (classes.containsKey(classSymbol.getName())) {
            return false;
        }

        classes.put(classSymbol.getName(), classSymbol);
        return true;
    }

    public ClassSymbol getClass(String name) {
        return classes.get(name);
    }

    public Map<String, ClassSymbol> getClasses() {
        return Collections.unmodifiableMap(classes);
    }

    public boolean containsClass(String name) {
        return classes.containsKey(name);
    }
}
