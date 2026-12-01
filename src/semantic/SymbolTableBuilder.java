import java.util.ArrayList;
import java.util.List;
import java.util.Map;

public class SymbolTableBuilder extends MiniJavaBaseVisitor<Void> {
    private SymbolTable symbolTable;
    private final List<String> errors = new ArrayList<>();

    private ClassSymbol currentClass;
    private MethodSymbol currentMethod;

    public SymbolTableBuilder() {
        symbolTable = new SymbolTable();
    }

    public SymbolTable build(MiniJavaParser.GoalContext tree) {
        symbolTable = new SymbolTable();
        errors.clear();
        currentClass = null;
        currentMethod = null;

        visit(tree);
        return symbolTable;
    }

    public List<String> getErrors() {
        return new ArrayList<>(errors);
    }

    public SymbolTable getSymbolTable() {
        return symbolTable;
    }

    @Override
    public Void visitGoal(MiniJavaParser.GoalContext ctx) {
        visit(ctx.mainClass());

        for (MiniJavaParser.ClassDeclarationContext classCtx
                : ctx.classDeclaration()) {
            visit(classCtx);
        }

        return null;
    }

    @Override
    public Void visitMainClass(MiniJavaParser.MainClassContext ctx) {
        String className = ctx.identifier(0).getText();
        String argumentName = ctx.identifier(1).getText();

        ClassSymbol mainClass = new ClassSymbol(className, null);

        if (!symbolTable.addClass(mainClass)) {
            report(ctx, "Duplicate class declaration: " + className);
            return null;
        }

        currentClass = mainClass;

        // main(String[] args) is represented as a method symbol.
        MethodSymbol mainMethod = new MethodSymbol("main", "void");

        VariableSymbol argument = new VariableSymbol(
            argumentName, "String[]", "parameter"
        );

        mainMethod.addParameter(argument);
        currentMethod = mainMethod;

        // Collect local variable declarations inside main.
        for (MiniJavaParser.VarDeclarationContext varCtx
                : ctx.varDeclaration()) {
            addLocalVariable(varCtx);
        }

        currentClass.addMethod(mainMethod);

        currentMethod = null;
        currentClass = null;
        return null;
    }

    @Override
    public Void visitClassDeclaration(
            MiniJavaParser.ClassDeclarationContext ctx) {

        String className = ctx.identifier(0).getText();

        String parentName = null;
        if (ctx.identifier().size() > 1) {
            parentName = ctx.identifier(1).getText();
        }

        ClassSymbol classSymbol = new ClassSymbol(className, parentName);

        if (!symbolTable.addClass(classSymbol)) {
            report(ctx, "Duplicate class declaration: " + className);
            return null;
        }

        currentClass = classSymbol;

        // First collect the fields declared directly in this class.
        for (MiniJavaParser.VarDeclarationContext varCtx
                : ctx.varDeclaration()) {
            addField(varCtx);
        }

        // Then collect the methods.
        for (MiniJavaParser.MethodDeclarationContext methodCtx
                : ctx.methodDeclaration()) {
            addMethod(methodCtx);
        }

        currentClass = null;
        currentMethod = null;
        return null;
    }

    private void addField(MiniJavaParser.VarDeclarationContext ctx) {
        String type = ctx.type().getText();
        String name = ctx.identifier().getText();

        VariableSymbol field = new VariableSymbol(name, type, "field");

        if (!currentClass.addField(field)) {
            report(ctx, "Duplicate field declaration: "
                + name + " in class " + currentClass.getName());
        }
    }

    private void addMethod(
            MiniJavaParser.MethodDeclarationContext ctx) {

        String methodName = ctx.identifier(0).getText();
        String returnType = ctx.type(0).getText();

        MethodSymbol method = new MethodSymbol(methodName, returnType);

        // Collect parameters. type(0) is the return type;
        // the remaining types belong to parameters.
        for (int i = 1; i < ctx.type().size(); i++) {
            String parameterType = ctx.type(i).getText();
            String parameterName = ctx.identifier(i).getText();

            VariableSymbol parameter = new VariableSymbol(
                parameterName, parameterType, "parameter"
            );

            if (!method.addParameter(parameter)) {
                report(ctx, "Duplicate parameter name: "
                    + parameterName + " in method " + methodName);
            }
        }

        currentMethod = method;

        // Collect local variables declared in the method body.
        for (MiniJavaParser.VarDeclarationContext varCtx
                : ctx.varDeclaration()) {
            addLocalVariable(varCtx);
        }

        // Check whether this method duplicates or overloads
        // a method already declared in this class.
        List<MethodSymbol> existingMethods =
            currentClass.getMethods().get(methodName);

        boolean duplicateSignature = false;

        if (existingMethods != null) {
            for (MethodSymbol existing : existingMethods) {
                if (existing.getParameterTypes().equals(
                        method.getParameterTypes())) {
                    duplicateSignature = true;
                    break;
                }
            }

            if (duplicateSignature) {
                report(ctx, "Duplicate method declaration: "
                    + method.getSignature()
                    + " in class " + currentClass.getName());
            } else {
                report(ctx, "Method overloading is not allowed: "
                    + method.getSignature()
                    + " in class " + currentClass.getName());
            }
        }

        // Keep only the first declaration of an identical signature.
        // Different signatures are retained so later checks can inspect them.
        if (existingMethods == null) {
            currentClass.addMethod(method);
        } else if (!duplicateSignature) {
            // Overloading is prohibited, so do not add this method.
            // The error has already been reported above.
        }

        currentMethod = null;
    }

    private void addLocalVariable(
            MiniJavaParser.VarDeclarationContext ctx) {

        String type = ctx.type().getText();
        String name = ctx.identifier().getText();

        VariableSymbol local = new VariableSymbol(name, type, "local");

        if (!currentMethod.addLocalVariable(local)) {
            report(ctx, "Duplicate local variable declaration: "
                + name + " in method " + currentMethod.getName()
                + " (or it conflicts with a parameter)");
        }
    }

    private void report(
            org.antlr.v4.runtime.ParserRuleContext ctx,
            String message) {

        errors.add("line " + ctx.getStart().getLine() + ": " + message);
    }
}
