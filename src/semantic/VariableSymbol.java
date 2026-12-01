public class VariableSymbol {
    private final String name;
    private final String type;
    private final String kind;

    public VariableSymbol(String name, String type, String kind) {
        this.name = name;
        this.type = type;
        this.kind = kind;
    }

    public String getName() {
        return name;
    }

    public String getType() {
        return type;
    }

    public String getKind() {
        return kind;
    }

    @Override
    public String toString() {
        return kind + " " + type + " " + name;
    }
}
