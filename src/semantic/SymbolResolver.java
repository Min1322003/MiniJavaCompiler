import java.util.ArrayList;
import java.util.HashSet;
import java.util.List;
import java.util.Set;

public class SymbolResolver extends MiniJavaBaseVisitor<String> {

    private static final String ERROR = "<error>";

    private final List<String> errors = new ArrayList<>();

    private SymbolTable symbolTable;
    private ClassSymbol currentClass;
    private MethodSymbol currentMethod;
    private boolean inMainMethod;

    public List<String> getErrors() {
        return new ArrayList<>(errors);
    }

    public List<String> analyze(
            MiniJavaParser.GoalContext tree,
            SymbolTable symbolTable) {

        errors.clear();
        this.symbolTable = symbolTable;
        currentClass = null;
        currentMethod = null;
        inMainMethod = false;

        checkDeclaredTypes();
        visit(tree);

        return getErrors();
    }

    // ---------------------------------------------------------
    // 1. Validate types used in declarations
    // ---------------------------------------------------------

    private void checkDeclaredTypes() {
        for (ClassSymbol classSymbol : symbolTable.getClasses().values()) {

            for (VariableSymbol field : classSymbol.getFields().values()) {
                checkTypeName(field.getType(), classSymbol.getName());
            }

            for (List<MethodSymbol> methods : classSymbol.getMethods().values()) {
                for (MethodSymbol method : methods) {
                    if (!method.getReturnType().equals("void")) {
                        checkTypeName(method.getReturnType(), classSymbol.getName());
                    }

                    for (VariableSymbol parameter : method.getParameters()) {
                        if (!parameter.getType().equals("String[]")) {
                            checkTypeName(parameter.getType(), classSymbol.getName());
                        }
                    }

                    for (VariableSymbol local : method.getLocalVariables().values()) {
                        checkTypeName(local.getType(), classSymbol.getName());
                    }
                }
            }
        }
    }

    private void checkTypeName(String type, String owner) {
        if (isPrimitiveType(type) || type.equals("int[]")
                || type.equals("String[]")) {
            return;
        }

        if (!symbolTable.containsClass(type)) {
            errors.add("Unknown type " + type + " declared in " + owner);
        }
    }

    private boolean isPrimitiveType(String type) {
        return type.equals("int")
                || type.equals("double")
                || type.equals("boolean")
                || type.equals("String")
                || type.equals("void");
    }

    // ---------------------------------------------------------
    // 2. Visit program, classes and methods
    // ---------------------------------------------------------

    @Override
    public String visitGoal(MiniJavaParser.GoalContext ctx) {
        visit(ctx.mainClass());

        for (MiniJavaParser.ClassDeclarationContext classCtx
                : ctx.classDeclaration()) {
            visit(classCtx);
        }

        return null;
    }

    @Override
    public String visitMainClass(MiniJavaParser.MainClassContext ctx) {
        String className = ctx.identifier(0).getText();

        currentClass = symbolTable.getClass(className);
        currentMethod = currentClass == null
                ? null : currentClass.getMethods().get("main").get(0);

        inMainMethod = true;

        for (MiniJavaParser.VarDeclarationContext varCtx : ctx.varDeclaration()) {
            checkVariableInitializer(varCtx);
        }

        for (MiniJavaParser.StatementContext statement : ctx.statement()) {
            visit(statement);
        }

        currentClass = null;
        currentMethod = null;
        inMainMethod = false;

        return null;
    }

    @Override
    public String visitClassDeclaration(
            MiniJavaParser.ClassDeclarationContext ctx) {

        String className = ctx.identifier(0).getText();
        currentClass = symbolTable.getClass(className);
        currentMethod = null;
        inMainMethod = false;

        if (currentClass == null) {
            return null;
        }

        // Check field initializers.
        for (MiniJavaParser.VarDeclarationContext varCtx : ctx.varDeclaration()) {
            checkVariableInitializer(varCtx);
        }

        // Check method bodies.
        for (MiniJavaParser.MethodDeclarationContext methodCtx
                : ctx.methodDeclaration()) {
            visit(methodCtx);
        }

        currentClass = null;
        currentMethod = null;

        return null;
    }

    @Override
    public String visitMethodDeclaration(
            MiniJavaParser.MethodDeclarationContext ctx) {

        String methodName = ctx.identifier(0).getText();

        List<String> parameterTypes = new ArrayList<>();
        for (int i = 1; i < ctx.type().size(); i++) {
            parameterTypes.add(ctx.type(i).getText());
        }

        currentMethod = findDeclaredMethod(
                currentClass, methodName, parameterTypes);

        // A method with an invalid duplicate/overload declaration may
        // not have been added to the symbol table. Build a temporary
        // scope so its body can still be checked.
        if (currentMethod == null) {
            currentMethod = new MethodSymbol(
                    methodName, ctx.type(0).getText());

            for (int i = 1; i < ctx.type().size(); i++) {
                currentMethod.addParameter(new VariableSymbol(
                        ctx.identifier(i).getText(),
                        ctx.type(i).getText(),
                        "parameter"));
            }

            for (MiniJavaParser.VarDeclarationContext varCtx
                    : ctx.varDeclaration()) {
                currentMethod.addLocalVariable(new VariableSymbol(
                        varCtx.identifier().getText(),
                        varCtx.type().getText(),
                        "local"));
            }
        }

        for (MiniJavaParser.VarDeclarationContext varCtx : ctx.varDeclaration()) {
            checkVariableInitializer(varCtx);
        }

        for (MiniJavaParser.StatementContext statement : ctx.statement()) {
            visit(statement);
        }

        String actualReturnType = visit(ctx.expression());
        String expectedReturnType = ctx.type(0).getText();

        if (!isAssignable(expectedReturnType, actualReturnType)) {
            report(ctx, "Return type mismatch in method " + methodName
                    + ": expected " + expectedReturnType
                    + " but found " + actualReturnType);
        }

        currentMethod = null;
        return null;
    }

    private MethodSymbol findDeclaredMethod(
            ClassSymbol classSymbol,
            String name,
            List<String> parameterTypes) {

        if (classSymbol == null) {
            return null;
        }

        List<MethodSymbol> methods = classSymbol.getMethods().get(name);
        if (methods == null) {
            return null;
        }

        for (MethodSymbol method : methods) {
            if (method.getParameterTypes().equals(parameterTypes)) {
                return method;
            }
        }

        return null;
    }

    // ---------------------------------------------------------
    // 3. Variable declarations and name resolution
    // ---------------------------------------------------------

    private void checkVariableInitializer(
            MiniJavaParser.VarDeclarationContext ctx) {

        if (ctx.expression() == null) {
            return;
        }

        String declaredType = ctx.type().getText();
        String actualType = visit(ctx.expression());

        if (!isAssignable(declaredType, actualType)) {
            report(ctx, "Cannot initialize variable "
                    + ctx.identifier().getText()
                    + " of type " + declaredType
                    + " with value of type " + actualType);
        }
    }

    private VariableSymbol resolveVariable(String name) {

        // Method-local variables have the highest lookup priority.
        if (currentMethod != null) {
            VariableSymbol local = currentMethod.getLocalVariable(name);
            if (local != null) {
                return local;
            }

            VariableSymbol parameter = currentMethod.getParameter(name);
            if (parameter != null) {
                return parameter;
            }
        }

        // Then search fields in the current class and its ancestors.
        ClassSymbol classToSearch = currentClass;
        Set<String> visited = new HashSet<>();

        while (classToSearch != null
                && visited.add(classToSearch.getName())) {

            VariableSymbol field = classToSearch.getField(name);
            if (field != null) {
                return field;
            }

            String parentName = classToSearch.getParentName();

            if (parentName == null
                    || !symbolTable.containsClass(parentName)) {
                break;
            }

            classToSearch = symbolTable.getClass(parentName);
        }

        return null;
    }

    private String resolveVariableType(
            String name,
            org.antlr.v4.runtime.ParserRuleContext ctx) {

        VariableSymbol variable = resolveVariable(name);

        if (variable == null) {
            report(ctx, "Undeclared variable: " + name);
            return ERROR;
        }

        return variable.getType();
    }

    @Override
    public String visitIdExpr(MiniJavaParser.IdExprContext ctx) {
        return resolveVariableType(ctx.identifier().getText(), ctx);
    }

    // ---------------------------------------------------------
    // 4. Statements
    // ---------------------------------------------------------

    @Override
    public String visitBlockStat(MiniJavaParser.BlockStatContext ctx) {
        for (MiniJavaParser.StatementContext statement : ctx.statement()) {
            visit(statement);
        }
        return null;
    }

    @Override
    public String visitIfStat(MiniJavaParser.IfStatContext ctx) {
        String conditionType = visit(ctx.expression());

        requireType("boolean", conditionType, ctx,
                "The condition of an if statement must be boolean");

        visit(ctx.statement(0));
        visit(ctx.statement(1));

        return null;
    }

    @Override
    public String visitWhileStat(MiniJavaParser.WhileStatContext ctx) {
        String conditionType = visit(ctx.expression());

        requireType("boolean", conditionType, ctx,
                "The condition of a while statement must be boolean");

        visit(ctx.statement());
        return null;
    }

    @Override
    public String visitPrintStat(MiniJavaParser.PrintStatContext ctx) {
        String expressionType = visit(ctx.expression());

        if (!expressionType.equals(ERROR)
                && !(expressionType.equals("int")
                || expressionType.equals("double")
                || expressionType.equals("boolean")
                || expressionType.equals("String"))) {

            report(ctx, "println cannot print a value of type "
                    + expressionType);
        }

        return null;
    }

    @Override
    public String visitAssignStat(MiniJavaParser.AssignStatContext ctx) {
        String name = ctx.identifier().getText();
        String targetType = resolveVariableType(name, ctx);
        String valueType = visit(ctx.expression());

        if (!isAssignable(targetType, valueType)) {
            report(ctx, "Cannot assign " + valueType
                    + " to variable " + name
                    + " of type " + targetType);
        }

        return null;
    }

    @Override
    public String visitArrayAssignStat(
            MiniJavaParser.ArrayAssignStatContext ctx) {

        String name = ctx.identifier().getText();
        String arrayType = resolveVariableType(name, ctx);

        String indexType = visit(ctx.expression(0));
        String valueType = visit(ctx.expression(1));

        requireType("int", indexType, ctx,
                "Array index must be int");

        requireType("int[]", arrayType, ctx,
                "Variable " + name + " must be an int[]");

        requireType("int", valueType, ctx,
                "Array elements must be int");

        return null;
    }

    // ---------------------------------------------------------
    // 5. Literal expressions and basic expressions
    // ---------------------------------------------------------

    @Override
    public String visitIntLitExpr(MiniJavaParser.IntLitExprContext ctx) {
        return "int";
    }

    @Override
    public String visitDoubleLitExpr(MiniJavaParser.DoubleLitExprContext ctx) {
        return "double";
    }

    @Override
    public String visitStringLitExpr(MiniJavaParser.StringLitExprContext ctx) {
        return "String";
    }

    @Override
    public String visitTrueLitExpr(MiniJavaParser.TrueLitExprContext ctx) {
        return "boolean";
    }

    @Override
    public String visitFalseLitExpr(MiniJavaParser.FalseLitExprContext ctx) {
        return "boolean";
    }

    @Override
    public String visitThisExpr(MiniJavaParser.ThisExprContext ctx) {
        if (inMainMethod || currentClass == null) {
            report(ctx, "'this' cannot be used in the static main method");
            return ERROR;
        }

        return currentClass.getName();
    }

    @Override
    public String visitParenExpr(MiniJavaParser.ParenExprContext ctx) {
        return visit(ctx.expression());
    }

    @Override
    public String visitNewObjectExpr(
            MiniJavaParser.NewObjectExprContext ctx) {

        String className = ctx.identifier().getText();

        if (!symbolTable.containsClass(className)) {
            report(ctx, "Cannot create object of unknown class " + className);
            return ERROR;
        }

        return className;
    }

    @Override
    public String visitNewArrayExpr(
            MiniJavaParser.NewArrayExprContext ctx) {

        String sizeType = visit(ctx.expression());

        requireType("int", sizeType, ctx,
                "Array size must be int");

        return "int[]";
    }

    // ---------------------------------------------------------
    // 6. Array expressions
    // ---------------------------------------------------------

    @Override
    public String visitArrayLookupExpr(
            MiniJavaParser.ArrayLookupExprContext ctx) {

        String arrayType = visit(ctx.expression(0));
        String indexType = visit(ctx.expression(1));

        requireType("int[]", arrayType, ctx,
                "Array lookup requires an int[] expression");

        requireType("int", indexType, ctx,
                "Array index must be int");

        return arrayType.equals(ERROR) ? ERROR : "int";
    }

    @Override
    public String visitArrayLengthExpr(
            MiniJavaParser.ArrayLengthExprContext ctx) {

        String arrayType = visit(ctx.expression());

        requireType("int[]", arrayType, ctx,
                "The length operator requires an int[] expression");

        return arrayType.equals(ERROR) ? ERROR : "int";
    }

    // ---------------------------------------------------------
    // 7. Unary and binary operators
    // ---------------------------------------------------------

    @Override
    public String visitNotExpr(MiniJavaParser.NotExprContext ctx) {
        String operandType = visit(ctx.expression());

        requireType("boolean", operandType, ctx,
                "The ! operator requires a boolean operand");

        return operandType.equals(ERROR) ? ERROR : "boolean";
    }

    @Override
    public String visitAndExpr(MiniJavaParser.AndExprContext ctx) {
        String leftType = visit(ctx.expression(0));
        String rightType = visit(ctx.expression(1));

        requireType("boolean", leftType, ctx,
                "The left operand of && must be boolean");

        requireType("boolean", rightType, ctx,
                "The right operand of && must be boolean");

        return leftType.equals(ERROR) || rightType.equals(ERROR)
                ? ERROR : "boolean";
    }

    @Override
    public String visitMultExpr(MiniJavaParser.MultExprContext ctx) {
        return checkNumericBinaryExpression(ctx, "* or /");
    }

    @Override
    public String visitAddExpr(MiniJavaParser.AddExprContext ctx) {
        return checkNumericBinaryExpression(ctx, "+ or -");
    }

    private String checkNumericBinaryExpression(
            org.antlr.v4.runtime.ParserRuleContext ctx,
            String operatorDescription) {

        MiniJavaParser.ExpressionContext leftExpression;
        MiniJavaParser.ExpressionContext rightExpression;

        if (ctx instanceof MiniJavaParser.MultExprContext) {
            MiniJavaParser.MultExprContext binaryCtx =
                    (MiniJavaParser.MultExprContext) ctx;
            leftExpression = binaryCtx.expression(0);
            rightExpression = binaryCtx.expression(1);
        } else {
            MiniJavaParser.AddExprContext binaryCtx =
                    (MiniJavaParser.AddExprContext) ctx;
            leftExpression = binaryCtx.expression(0);
            rightExpression = binaryCtx.expression(1);
        }

        String leftType = visit(leftExpression);
        String rightType = visit(rightExpression);

        if (leftType.equals(ERROR) || rightType.equals(ERROR)) {
            return ERROR;
        }

        if (!isNumeric(leftType) || !isNumeric(rightType)) {
            report(ctx, "Operator " + operatorDescription
                    + " requires numeric operands, but found "
                    + leftType + " and " + rightType);
            return ERROR;
        }

        return leftType.equals("double") || rightType.equals("double")
                ? "double" : "int";
    }

    @Override
    public String visitRelationalExpr(
            MiniJavaParser.RelationalExprContext ctx) {

        String leftType = visit(ctx.expression(0));
        String rightType = visit(ctx.expression(1));

        if (leftType.equals(ERROR) || rightType.equals(ERROR)) {
            return ERROR;
        }

        if (!isNumeric(leftType) || !isNumeric(rightType)) {
            report(ctx, "Relational operator " + ctx.op.getText()
                    + " requires numeric operands, but found "
                    + leftType + " and " + rightType);
            return ERROR;
        }

        return "boolean";
    }

    @Override
    public String visitEqualityExpr(
            MiniJavaParser.EqualityExprContext ctx) {

        String leftType = visit(ctx.expression(0));
        String rightType = visit(ctx.expression(1));

        if (leftType.equals(ERROR) || rightType.equals(ERROR)) {
            return ERROR;
        }

        boolean compatible =
                (isNumeric(leftType) && isNumeric(rightType))
                || leftType.equals(rightType)
                || isAssignable(leftType, rightType)
                || isAssignable(rightType, leftType);

        if (!compatible) {
            report(ctx, "Cannot compare values of type "
                    + leftType + " and " + rightType
                    + " using " + ctx.op.getText());
            return ERROR;
        }

        return "boolean";
    }

    private boolean isNumeric(String type) {
        return type.equals("int") || type.equals("double");
    }

    // ---------------------------------------------------------
    // 8. Method invocation
    // ---------------------------------------------------------

    @Override
    public String visitCallExpr(MiniJavaParser.CallExprContext ctx) {

        // The first expression is the receiver.
        String receiverType = visit(ctx.expression(0));

        // Remaining expressions are method arguments.
        List<String> argumentTypes = new ArrayList<>();

        for (int i = 1; i < ctx.expression().size(); i++) {
            argumentTypes.add(visit(ctx.expression(i)));
        }

        if (receiverType.equals(ERROR)) {
            return ERROR;
        }

        if (!symbolTable.containsClass(receiverType)) {
            report(ctx, "Cannot invoke method on value of type "
                    + receiverType);
            return ERROR;
        }

        String methodName = ctx.identifier().getText();

        MethodSymbol method = findMethod(
                symbolTable.getClass(receiverType), methodName);

        if (method == null) {
            report(ctx, "Class " + receiverType
                    + " has no method named " + methodName);
            return ERROR;
        }

        List<String> parameterTypes = method.getParameterTypes();

        if (parameterTypes.size() != argumentTypes.size()) {
            report(ctx, "Method " + methodName + " expects "
                    + parameterTypes.size() + " argument(s), but received "
                    + argumentTypes.size());
            return ERROR;
        }

        boolean validArguments = true;

        for (int i = 0; i < parameterTypes.size(); i++) {
            String expected = parameterTypes.get(i);
            String actual = argumentTypes.get(i);

            if (!isAssignable(expected, actual)) {
                report(ctx, "Argument " + (i + 1) + " of method "
                        + methodName + " expects " + expected
                        + " but received " + actual);
                validArguments = false;
            }
        }

        return validArguments ? method.getReturnType() : ERROR;
    }

    private MethodSymbol findMethod(
            ClassSymbol classSymbol,
            String methodName) {

        Set<String> visited = new HashSet<>();
        ClassSymbol current = classSymbol;

        while (current != null && visited.add(current.getName())) {

            List<MethodSymbol> methods =
                    current.getMethods().get(methodName);

            if (methods != null && !methods.isEmpty()) {
                return methods.get(0);
            }

            String parentName = current.getParentName();

            if (parentName == null
                    || !symbolTable.containsClass(parentName)) {
                break;
            }

            current = symbolTable.getClass(parentName);
        }

        return null;
    }

    // ---------------------------------------------------------
    // 9. Type compatibility
    // ---------------------------------------------------------

    private boolean isAssignable(String targetType, String sourceType) {

        if (targetType == null || sourceType == null
                || targetType.equals(ERROR) || sourceType.equals(ERROR)) {
            return true;
        }

        // Exact match.
        if (targetType.equals(sourceType)) {
            return true;
        }

        // Widening conversion: int -> double.
        if (targetType.equals("double") && sourceType.equals("int")) {
            return true;
        }

        // A subclass value can be used where a parent is expected.
        if (symbolTable.containsClass(targetType)
                && symbolTable.containsClass(sourceType)) {

            Set<String> visited = new HashSet<>();
            ClassSymbol current = symbolTable.getClass(sourceType);

            while (current != null && visited.add(current.getName())) {
                if (current.getName().equals(targetType)) {
                    return true;
                }

                String parentName = current.getParentName();

                if (parentName == null
                        || !symbolTable.containsClass(parentName)) {
                    break;
                }

                current = symbolTable.getClass(parentName);
            }
        }

        return false;
    }

    private void requireType(
            String expected,
            String actual,
            org.antlr.v4.runtime.ParserRuleContext ctx,
            String message) {

        if (!actual.equals(ERROR) && !expected.equals(actual)) {
            report(ctx, message + "; found " + actual);
        }
    }

    private void report(
            org.antlr.v4.runtime.ParserRuleContext ctx,
            String message) {

        errors.add("line " + ctx.getStart().getLine() + ": " + message);
    }
}
