import java.util.HashMap;
import java.util.Map;

import java.io.IOException;
import java.nio.file.Files;
import java.nio.file.Path;

public class CodeGenerator {
    private Map<String, Integer> localVariables = new HashMap<>();
    private Map<String, String> localVariableTypes = new HashMap<>();
    private Map<String, MiniJavaParser.ClassDeclarationContext>
        classDeclarations = new HashMap<>();

    private MiniJavaParser.ClassDeclarationContext currentClassDeclaration;
    private String currentClassName;

    private int nextLocalSlot = 1;
    private int nextLabel = 0;

    public void generate(
            MiniJavaParser.GoalContext tree,
            Path outputFile
    ) throws IOException {

        MiniJavaParser.MainClassContext main = tree.mainClass();
        classDeclarations.clear();

        for (MiniJavaParser.ClassDeclarationContext classDeclaration
                : tree.classDeclaration()) {

            String name = classDeclaration.identifier(0).getText();

            classDeclarations.put(name, classDeclaration);
        }       

        // Get the class name from the parse tree.
        String className = main.identifier(0).getText();

        StringBuilder jasmin = new StringBuilder();

        // Class declaration.
        jasmin.append(".class public ").append(className).append("\n");
        jasmin.append(".super java/lang/Object\n\n");

        // Default constructor.
        jasmin.append(".method public <init>()V\n");
        jasmin.append("    .limit stack 1\n");
        jasmin.append("    .limit locals 1\n\n");
        jasmin.append("    aload_0\n");
        jasmin.append("    invokespecial java/lang/Object/<init>()V\n");
        jasmin.append("    return\n");
        jasmin.append(".end method\n\n");

        // Main method.
        jasmin.append(".method public static main([Ljava/lang/String;)V\n");
        // Reset variable information for this compilation.
        localVariables.clear();
        localVariableTypes.clear();
        nextLocalSlot = 1;

        nextLabel = 0;

        // Allocate a slot for every variable declaration.
        for (MiniJavaParser.VarDeclarationContext var
                : main.varDeclaration()) {

            String variableName = var.identifier().getText();
            String variableType = var.type().getText();

            if (variableType.equals("void")) {
                throw new UnsupportedOperationException(
                    "void cannot be used as a local variable type."
                );
            }

            if (localVariables.containsKey(variableName)) {
                throw new UnsupportedOperationException(
                        "Duplicate local variable: " + variableName
                );
            }

            localVariables.put(variableName, nextLocalSlot);
            localVariableTypes.put(variableName, variableType);

            nextLocalSlot++;
        }

        jasmin.append("    .limit stack 100\n");
        jasmin.append("    .limit locals ")
            .append(nextLocalSlot)
            .append("\n\n");

        // Generate initialized variable declarations.
        for (MiniJavaParser.VarDeclarationContext var
                : main.varDeclaration()) {

            if (var.expression() != null) {

                String variableName = var.identifier().getText();

                generateExpression(var.expression(), jasmin);

                storeLocalVariable(variableName, jasmin);
            }
        }

        for (MiniJavaParser.StatementContext statement : main.statement()) {
            generateStatement(statement, jasmin);
        }

        jasmin.append("    return\n");
        jasmin.append(".end method\n");


        // Write the main class.
        Files.writeString(outputFile, jasmin.toString());

        // Generate all other declared classes.
        Path outputDirectory = outputFile.getParent();

        if (outputDirectory == null) {
            outputDirectory = Path.of(".");
        }

        for (MiniJavaParser.ClassDeclarationContext classDeclaration
                : tree.classDeclaration()) {

            generateClassFile(classDeclaration, outputDirectory);
        }
    }

    private void generateStatement(
            MiniJavaParser.StatementContext statement,
            StringBuilder jasmin
    ) {

        // Case 1: println
        if (statement instanceof MiniJavaParser.PrintStatContext) {

            MiniJavaParser.PrintStatContext print =
                    (MiniJavaParser.PrintStatContext) statement;

            jasmin.append(
                    "    getstatic java/lang/System/out Ljava/io/PrintStream;\n"
            );

            generateExpression(print.expression(), jasmin);

            if (isBooleanExpression(print.expression())) {
                jasmin.append(
                    "    invokevirtual java/io/PrintStream/println(Z)V\n"
                );
            } else {
                jasmin.append(
                    "    invokevirtual java/io/PrintStream/println(I)V\n"
                );
            }
        }

        // Case 2: variable assignment
        else if (statement instanceof MiniJavaParser.AssignStatContext) {

            MiniJavaParser.AssignStatContext assign =
                    (MiniJavaParser.AssignStatContext) statement;

            String variableName = assign.identifier().getText();

            Integer slot = localVariables.get(variableName);

            // Assignment to a local variable or parameter.
            if (slot != null) {

                generateExpression(assign.expression(), jasmin);

                storeLocalVariable(variableName, jasmin);
            }

            // Assignment to a class field.
            else {

                MiniJavaParser.VarDeclarationContext field =
                        findField(currentClassName, variableName);

                if (field == null) {
                    throw new UnsupportedOperationException(
                            "Unknown variable: " + variableName
                    );
                }

                String fieldType = field.type().getText();

                // Push this onto the stack.
                jasmin.append("    aload_0\n");

                // Push the new field value.
                generateExpression(assign.expression(), jasmin);

                // Store the value in the field.
                jasmin.append("    putfield ")
                        .append(currentClassName)
                        .append("/")
                        .append(variableName)
                        .append(" ")
                        .append(getJvmTypeDescriptor(fieldType))
                        .append("\n");
            }
        }

        // Case 3: if/else
        else if (statement instanceof MiniJavaParser.IfStatContext) {

            MiniJavaParser.IfStatContext ifStatement =
                    (MiniJavaParser.IfStatContext) statement;

            int labelNumber = nextLabel++;

            String trueLabel = "IF_TRUE_" + labelNumber;
            String falseLabel = "IF_FALSE_" + labelNumber;
            String endLabel = "IF_END_" + labelNumber;

            // Generate the condition and its jumps.
            generateCondition(
                    ifStatement.expression(),
                    trueLabel,
                    falseLabel,
                    jasmin
            );

            // Generate the true branch.
            jasmin.append(trueLabel).append(":\n");

            generateStatement(ifStatement.statement(0), jasmin);

            jasmin.append("    goto ").append(endLabel).append("\n");

            // Generate the false branch.
            jasmin.append(falseLabel).append(":\n");

            generateStatement(ifStatement.statement(1), jasmin);

            // Both branches continue here.
            jasmin.append(endLabel).append(":\n");
        }

        // Case: while loop
        else if (statement instanceof MiniJavaParser.WhileStatContext) {

            MiniJavaParser.WhileStatContext whileStatement =
                    (MiniJavaParser.WhileStatContext) statement;

            int labelNumber = nextLabel++;

            String startLabel = "WHILE_START_" + labelNumber;
            String bodyLabel = "WHILE_BODY_" + labelNumber;
            String endLabel = "WHILE_END_" + labelNumber;

            // Mark the beginning of the loop.
            jasmin.append(startLabel).append(":\n");

            // Check the condition.
            generateCondition(
                    whileStatement.expression(),
                    bodyLabel,
                    endLabel,
                    jasmin
            );

            // Execute the loop body if the condition is true.
            jasmin.append(bodyLabel).append(":\n");

            generateStatement(whileStatement.statement(), jasmin);

            // Go back and check the condition again.
            jasmin.append("    goto ")
                .append(startLabel)
                .append("\n");

            // Exit point when the condition is false.
            jasmin.append(endLabel).append(":\n");
        }
        // Case 4: block { ... }
        else if (statement instanceof MiniJavaParser.BlockStatContext) {

            MiniJavaParser.BlockStatContext block =
                    (MiniJavaParser.BlockStatContext) statement;

            for (MiniJavaParser.StatementContext child : block.statement()) {
                generateStatement(child, jasmin);
            }
        }
        else if (statement instanceof MiniJavaParser.ArrayAssignStatContext) {

            MiniJavaParser.ArrayAssignStatContext arrayAssign =
                    (MiniJavaParser.ArrayAssignStatContext) statement;

            String variableName = arrayAssign.identifier().getText();

            // Push the array reference.
            loadLocalVariable(variableName, jasmin);

            // Push the array index.
            generateExpression(arrayAssign.expression(0), jasmin);

            // Push the value to store.
            generateExpression(arrayAssign.expression(1), jasmin);

            // Store the value in the array.
            jasmin.append("    iastore\n");
        }

        else {
            throw new UnsupportedOperationException(
                    "Unsupported statement: " + statement.getText()
            );
        }
    }
    private void generateCondition(
            MiniJavaParser.ExpressionContext condition,
            String trueLabel,
            String falseLabel,
            StringBuilder jasmin
    ) {

        // Integer comparisons: <, >, <=, >=
        if (condition instanceof MiniJavaParser.RelationalExprContext) {

            MiniJavaParser.RelationalExprContext relational =
                    (MiniJavaParser.RelationalExprContext) condition;

            generateExpression(relational.expression(0), jasmin);
            generateExpression(relational.expression(1), jasmin);

            String operator = relational.op.getText();

            switch (operator) {
                case "<":
                    jasmin.append("    if_icmplt ")
                        .append(trueLabel).append("\n");
                    break;

                case ">":
                    jasmin.append("    if_icmpgt ")
                        .append(trueLabel).append("\n");
                    break;

                case "<=":
                    jasmin.append("    if_icmple ")
                        .append(trueLabel).append("\n");
                    break;

                case ">=":
                    jasmin.append("    if_icmpge ")
                        .append(trueLabel).append("\n");
                    break;

                default:
                    throw new UnsupportedOperationException(
                            "Unsupported comparison: " + operator
                    );
            }

            jasmin.append("    goto ")
                .append(falseLabel)
                .append("\n");
        }


        // Equality comparisons: == and !=
        else if (condition instanceof MiniJavaParser.EqualityExprContext) {

            MiniJavaParser.EqualityExprContext equality =
                    (MiniJavaParser.EqualityExprContext) condition;

            generateExpression(equality.expression(0), jasmin);
            generateExpression(equality.expression(1), jasmin);

            String operator = equality.op.getText();

            if (operator.equals("==")) {
                jasmin.append("    if_icmpeq ")
                    .append(trueLabel).append("\n");
            } else {
                jasmin.append("    if_icmpne ")
                    .append(trueLabel).append("\n");
            }

            jasmin.append("    goto ")
                .append(falseLabel)
                .append("\n");
        }
        // Logical NOT: !expression
        else if (condition instanceof MiniJavaParser.NotExprContext) {

            MiniJavaParser.NotExprContext not =
                    (MiniJavaParser.NotExprContext) condition;

            // NOT reverses the true and false destinations.
            generateCondition(
                    not.expression(),
                    falseLabel,
                    trueLabel,
                    jasmin
            );
        }

        // Logical AND: expression && expression
        else if (condition instanceof MiniJavaParser.AndExprContext) {

            MiniJavaParser.AndExprContext and =
                    (MiniJavaParser.AndExprContext) condition;

            int labelNumber = nextLabel++;
            String rightLabel = "AND_RIGHT_" + labelNumber;

            // Only evaluate the right side if the left side is true.
            generateCondition(
                    and.expression(0),
                    rightLabel,
                    falseLabel,
                    jasmin
            );

            jasmin.append(rightLabel).append(":\n");

            generateCondition(
                    and.expression(1),
                    trueLabel,
                    falseLabel,
                    jasmin
            );
        }

        // Boolean literal: true or false
        else if (
                condition instanceof MiniJavaParser.TrueLitExprContext
                || condition instanceof MiniJavaParser.FalseLitExprContext
        ) {

            boolean value =
                    condition instanceof MiniJavaParser.TrueLitExprContext;

            if (value) {
                jasmin.append("    goto ").append(trueLabel).append("\n");
            } else {
                jasmin.append("    goto ").append(falseLabel).append("\n");
            }
        }
        else if (condition instanceof MiniJavaParser.ParenExprContext) {
            MiniJavaParser.ParenExprContext paren =
                    (MiniJavaParser.ParenExprContext) condition;

            generateCondition(
                    paren.expression(),
                    trueLabel,
                    falseLabel,
                    jasmin
            );
        }

        else if (condition instanceof MiniJavaParser.IdExprContext) {

            // Load the boolean variable onto the JVM stack.
            generateExpression(condition, jasmin);

            // A non-zero value means true.
            jasmin.append("    ifne ")
                .append(trueLabel)
                .append("\n");

            // Zero means false.
            jasmin.append("    goto ")
                .append(falseLabel)
                .append("\n");
        }
        else {
            throw new UnsupportedOperationException(
                "Unsupported condition: " + condition.getText()
            );
        }
    }

    private void generateExpression(
            MiniJavaParser.ExpressionContext expression,
            StringBuilder jasmin
        ) {

        // Case 1: Integer literal, e.g. 10
        if (expression instanceof MiniJavaParser.IntLitExprContext) {

            int value = Integer.parseInt(expression.getText());

            emitIntegerConstant(jasmin, value);
        }
        // Variable access, e.g. x
        // Variable access: local variable, parameter, or class field
        else if (expression instanceof MiniJavaParser.IdExprContext) {

            String variableName = expression.getText();

            Integer slot = localVariables.get(variableName);

            // First check local variables and parameters.
            if (slot != null) {
                loadLocalVariable(variableName, jasmin);
            }

            // Otherwise, check class fields.
            else {
                MiniJavaParser.VarDeclarationContext field =
                        findField(currentClassName, variableName);

                if (field == null) {
                    throw new UnsupportedOperationException(
                            "Unknown variable: " + variableName
                    );
                }

                String fieldType = field.type().getText();

                jasmin.append("    aload_0\n");

                jasmin.append("    getfield ")
                        .append(currentClassName)
                        .append("/")
                        .append(variableName)
                        .append(" ")
                        .append(getJvmTypeDescriptor(fieldType))
                        .append("\n");
            }
        }

        // Case 2: Addition or subtraction, e.g. 10 + 5
        else if (expression instanceof MiniJavaParser.AddExprContext) {

            MiniJavaParser.AddExprContext add =
                    (MiniJavaParser.AddExprContext) expression;

            // Generate the left operand first.
            generateExpression(add.expression(0), jasmin);

            // Then generate the right operand.
            generateExpression(add.expression(1), jasmin);

            // Both operands are now on the JVM stack.
            if (add.op.getText().equals("+")) {
                jasmin.append("    iadd\n");
            } else {
                jasmin.append("    isub\n");
            }
        }

        // Case 3: Multiplication or division, e.g. 10 * 5
        else if (expression instanceof MiniJavaParser.MultExprContext) {

            MiniJavaParser.MultExprContext mult =
                    (MiniJavaParser.MultExprContext) expression;

            generateExpression(mult.expression(0), jasmin);
            generateExpression(mult.expression(1), jasmin);

            if (mult.op.getText().equals("*")) {
                jasmin.append("    imul\n");
            } else {
                jasmin.append("    idiv\n");
            }
        }

        // Case 4: Parentheses, e.g. (10 + 5)
        else if (expression instanceof MiniJavaParser.ParenExprContext) {

            MiniJavaParser.ParenExprContext paren =
                    (MiniJavaParser.ParenExprContext) expression;

            // Generate the expression inside the parentheses.
            generateExpression(paren.expression(), jasmin);
        }
        // Boolean expressions: !, &&, comparisons, equality
        else if (
                expression instanceof MiniJavaParser.NotExprContext
                || expression instanceof MiniJavaParser.AndExprContext
                || expression instanceof MiniJavaParser.RelationalExprContext
                || expression instanceof MiniJavaParser.EqualityExprContext
        ) {
            int labelNumber = nextLabel++;

            String trueLabel = "BOOL_TRUE_" + labelNumber;
            String falseLabel = "BOOL_FALSE_" + labelNumber;
            String endLabel = "BOOL_END_" + labelNumber;

            generateCondition(expression, trueLabel, falseLabel, jasmin);

            jasmin.append(trueLabel).append(":\n");
            jasmin.append("    iconst_1\n");
            jasmin.append("    goto ").append(endLabel).append("\n");

            jasmin.append(falseLabel).append(":\n");
            jasmin.append("    iconst_0\n");

            jasmin.append(endLabel).append(":\n");
        }
        // Boolean literal: true
        else if (expression instanceof MiniJavaParser.TrueLitExprContext) {
            jasmin.append("    iconst_1\n");
        }

        // Boolean literal: false
        else if (expression instanceof MiniJavaParser.FalseLitExprContext) {
            jasmin.append("    iconst_0\n");
        }
        else if (expression instanceof MiniJavaParser.NewArrayExprContext) {

            MiniJavaParser.NewArrayExprContext array =
                    (MiniJavaParser.NewArrayExprContext) expression;

            generateExpression(array.expression(), jasmin);

            jasmin.append("    newarray int\n");
        }
        else if (expression instanceof MiniJavaParser.ArrayLookupExprContext) {

            MiniJavaParser.ArrayLookupExprContext lookup =
                    (MiniJavaParser.ArrayLookupExprContext) expression;

            generateExpression(lookup.expression(0), jasmin);
            generateExpression(lookup.expression(1), jasmin);

            jasmin.append("    iaload\n");
        }
        else if (expression instanceof MiniJavaParser.ArrayLengthExprContext) {

            MiniJavaParser.ArrayLengthExprContext length =
                    (MiniJavaParser.ArrayLengthExprContext) expression;

            generateExpression(length.expression(), jasmin);

            jasmin.append("    arraylength\n");
        }
        else if (expression instanceof MiniJavaParser.CallExprContext) {

            MiniJavaParser.CallExprContext call =
                    (MiniJavaParser.CallExprContext) expression;

            // The first expression is the object receiving the call.
            MiniJavaParser.ExpressionContext receiver =
                    call.expression(0);

            // For now, the receiver must be a local variable.
            if (!(receiver instanceof MiniJavaParser.IdExprContext)) {
                throw new UnsupportedOperationException(
                        "Method calls currently require a local object variable: "
                        + call.getText()
                );
            }

            String receiverName = receiver.getText();

            // Find the receiver's declared type.
            String receiverType = localVariableTypes.get(receiverName);

            if (receiverType == null) {
                throw new UnsupportedOperationException(
                        "Unknown object variable: " + receiverName
                );
            }

            // Method name, e.g. add.
            String methodName = call.identifier().getText();

            // Number of arguments: exclude the receiver expression.
            int argumentCount = call.expression().size() - 1;

            // Find the method declaration.
            MiniJavaParser.MethodDeclarationContext method =
                    findMethod(receiverType, methodName, argumentCount);

            // Build the method descriptor.
            StringBuilder descriptor = new StringBuilder("(");

            for (int i = 1; i < method.type().size(); i++) {
                descriptor.append(
                        getJvmTypeDescriptor(method.type(i).getText())
                );
            }

            descriptor.append(")");
            descriptor.append(
                    getJvmTypeDescriptor(method.type(0).getText())
            );

            // 1. Push the object reference.
            generateExpression(receiver, jasmin);

            // 2. Push each argument, from left to right.
            for (int i = 1; i < call.expression().size(); i++) {
                generateExpression(call.expression(i), jasmin);
            }

            // 3. Invoke the instance method.
            jasmin.append("    invokevirtual ")
                    .append(receiverType)
                    .append("/")
                    .append(methodName)
                    .append(descriptor)
                    .append("\n");
        }

        else if (expression instanceof MiniJavaParser.NewObjectExprContext) {

            MiniJavaParser.NewObjectExprContext object =
                    (MiniJavaParser.NewObjectExprContext) expression;

            String className = object.identifier().getText();

            jasmin.append("    new ")
                .append(className)
                .append("\n");

            jasmin.append("    dup\n");

            jasmin.append("    invokespecial ")
                .append(className)
                .append("/<init>()V\n");
        }
        else if (expression instanceof MiniJavaParser.IdExprContext) {

            String variableName = expression.getText();

            // First check local variables and parameters.
            Integer slot = localVariables.get(variableName);

            if (slot != null) {
                loadLocalVariable(variableName, jasmin);
            }

            // Otherwise, check whether it is a class field.
            else {
                MiniJavaParser.VarDeclarationContext field =
                        findField(currentClassName, variableName);

                if (field == null) {
                    throw new UnsupportedOperationException(
                            "Unknown variable: " + variableName
                    );
                }

                String fieldType = field.type().getText();

                jasmin.append("    aload_0\n");
                jasmin.append("    getfield ")
                        .append(currentClassName)
                        .append("/")
                        .append(variableName)
                        .append(" ")
                        .append(getJvmTypeDescriptor(fieldType))
                        .append("\n");
            }
        }

        // Anything I haven't implemented yet.
        else {
            throw new UnsupportedOperationException(
                    "Unsupported expression: " + expression.getText()
            );
        }
    }
    private void emitIntegerConstant(
                StringBuilder jasmin,
                int value
    ) {

        if (value >= 0 && value <= 5) {
            jasmin.append("    iconst_").append(value).append("\n");

        } else if (value >= -128 && value <= 127) {
            jasmin.append("    bipush ").append(value).append("\n");

        } else if (value >= -32768 && value <= 32767) {
            jasmin.append("    sipush ").append(value).append("\n");

        } else {
            jasmin.append("    ldc ").append(value).append("\n");
        }
    }
    private boolean isBooleanExpression(
            MiniJavaParser.ExpressionContext expression
    ) {

        if (expression instanceof MiniJavaParser.TrueLitExprContext
                || expression instanceof MiniJavaParser.FalseLitExprContext
                || expression instanceof MiniJavaParser.NotExprContext
                || expression instanceof MiniJavaParser.AndExprContext
                || expression instanceof MiniJavaParser.RelationalExprContext
                || expression instanceof MiniJavaParser.EqualityExprContext) {

            return true;
        }

        if (expression instanceof MiniJavaParser.IdExprContext) {

            String variableName = expression.getText();

            String type = localVariableTypes.get(variableName);

            if (type == null && currentClassName != null) {
                MiniJavaParser.VarDeclarationContext field =
                        findField(currentClassName, variableName);

                if (field != null) {
                    type = field.type().getText();
                }
            }

            return "boolean".equals(type);
        }
        if (expression instanceof MiniJavaParser.ParenExprContext) {
            MiniJavaParser.ParenExprContext paren =
                    (MiniJavaParser.ParenExprContext) expression;

            return isBooleanExpression(paren.expression());
        }

        return false;
    }
    private void loadLocalVariable(
            String variableName,
            StringBuilder jasmin
    ) {
        Integer slot = localVariables.get(variableName);

        if (slot == null) {
            throw new UnsupportedOperationException(
                "Unknown local variable: " + variableName
            );
        }

        String type = localVariableTypes.get(variableName);

        if (isReferenceType(type)) {
            jasmin.append("    aload ").append(slot).append("\n");
        } else {
            jasmin.append("    iload ").append(slot).append("\n");
        }
    }

    private void storeLocalVariable(
            String variableName,
            StringBuilder jasmin
    ) {
        Integer slot = localVariables.get(variableName);

        if (slot == null) {
            throw new UnsupportedOperationException(
                "Unknown local variable: " + variableName
            );
        }

        String type = localVariableTypes.get(variableName);

        if (isReferenceType(type)) {
            jasmin.append("    astore ").append(slot).append("\n");
        } else {
            jasmin.append("    istore ").append(slot).append("\n");
        }
    }
    private String getJvmTypeDescriptor(String type) {
        switch (type) {
            case "int":
                return "I";

            case "boolean":
                return "Z";

            case "int[]":
                return "[I";

            case "double":
                return "D";

            case "String":
                return "Ljava/lang/String;";

            default:
                // User-defined class type.
                return "L" + type + ";";
        }
    }

    private boolean isReferenceType(String type) {
        return type.equals("int[]")
                || type.equals("String")
                || (!type.equals("int")
                    && !type.equals("boolean")
                    && !type.equals("double"));
    }

    private void generateClassFile(
            MiniJavaParser.ClassDeclarationContext classDeclaration,
            Path outputDirectory
    ) throws IOException {

        String className = classDeclaration.identifier(0).getText();
        currentClassName = className;
        currentClassDeclaration = classDeclaration;

        String superClass = "java/lang/Object";

        if (classDeclaration.identifier().size() > 1) {
            superClass = classDeclaration.identifier(1).getText();
        }

        StringBuilder jasmin = new StringBuilder();

        // Class header.
        jasmin.append(".class public ").append(className).append("\n");
        jasmin.append(".super ").append(superClass).append("\n\n");

        // Generate fields.
        for (MiniJavaParser.VarDeclarationContext field
                : classDeclaration.varDeclaration()) {

            if (field.expression() != null) {
                throw new UnsupportedOperationException(
                    "Field initializers are not supported yet: "
                    + field.getText()
                );
            }

            String fieldName = field.identifier().getText();
            String fieldType = field.type().getText();

            jasmin.append(".field public ")
                .append(fieldName)
                .append(" ")
                .append(getJvmTypeDescriptor(fieldType))
                .append("\n");
        }

        jasmin.append("\n");

        // Generate constructor.
        jasmin.append(".method public <init>()V\n");
        jasmin.append("    .limit stack 1\n");
        jasmin.append("    .limit locals 1\n\n");
        jasmin.append("    aload_0\n");
        jasmin.append("    invokespecial ")
            .append(superClass)
            .append("/<init>()V\n");
        jasmin.append("    return\n");
        jasmin.append(".end method\n");

        // Generate all methods declared in this class.
        for (MiniJavaParser.MethodDeclarationContext method
                : classDeclaration.methodDeclaration()) {

            generateMethod(method, jasmin);
        }

        Path outputFile = outputDirectory.resolve(className + ".j");

        Files.writeString(outputFile, jasmin.toString());
    }

    private void generateMethod(
            MiniJavaParser.MethodDeclarationContext method,
            StringBuilder jasmin
    ) {
        // Save the previous method's local-variable information.
        Map<String, Integer> previousVariables =
                new HashMap<>(localVariables);

        Map<String, String> previousTypes =
                new HashMap<>(localVariableTypes);

        int previousNextSlot = nextLocalSlot;
        int previousNextLabel = nextLabel;

        try {
            // Every instance method has "this" in slot 0.
            localVariables.clear();
            localVariableTypes.clear();

            nextLocalSlot = 1;

            // The first type is the return type.
            String returnType = method.type(0).getText();

            if (returnType.equals("double")) {
                throw new UnsupportedOperationException(
                        "Double method return types are not supported yet."
                );
            }

            // Build the JVM method descriptor.
            String methodName = method.identifier(0).getText();

            StringBuilder descriptor = new StringBuilder("(");

            // Add parameter types to the descriptor.
            for (int i = 1; i < method.type().size(); i++) {
                String parameterType = method.type(i).getText();

                if (parameterType.equals("double")) {
                    throw new UnsupportedOperationException(
                            "Double parameters are not supported yet."
                    );
                }

                descriptor.append(getJvmTypeDescriptor(parameterType));
            }

            descriptor.append(")");
            descriptor.append(getJvmTypeDescriptor(returnType));

            // Generate the method header.
            jasmin.append(".method public ")
                    .append(methodName)
                    .append(descriptor)
                    .append("\n");

            // Allocate slots for parameters.
            for (int i = 1; i < method.identifier().size(); i++) {
                String parameterName =
                        method.identifier(i).getText();

                String parameterType =
                        method.type(i).getText();

                localVariables.put(parameterName, nextLocalSlot);
                localVariableTypes.put(parameterName, parameterType);

                nextLocalSlot++;
            }

            // Allocate slots for local variable declarations.
            for (MiniJavaParser.VarDeclarationContext var
                    : method.varDeclaration()) {

                String variableName = var.identifier().getText();
                String variableType = var.type().getText();

                if (variableType.equals("double")) {
                    throw new UnsupportedOperationException(
                            "Double local variables in methods are not supported yet."
                    );
                }

                if (localVariables.containsKey(variableName)) {
                    throw new UnsupportedOperationException(
                            "Duplicate method variable: " + variableName
                    );
                }

                localVariables.put(variableName, nextLocalSlot);
                localVariableTypes.put(variableName, variableType);

                nextLocalSlot++;
            }

            jasmin.append("    .limit stack 100\n");
            jasmin.append("    .limit locals ")
                    .append(nextLocalSlot)
                    .append("\n\n");

            // Generate initialized local variables.
            for (MiniJavaParser.VarDeclarationContext var
                    : method.varDeclaration()) {

                if (var.expression() != null) {
                    String variableName = var.identifier().getText();

                    generateExpression(var.expression(), jasmin);
                    storeLocalVariable(variableName, jasmin);
                }
            }

            // Generate method statements.
            for (MiniJavaParser.StatementContext statement
                    : method.statement()) {

                generateStatement(statement, jasmin);
            }

            // Generate the return expression.
            MiniJavaParser.ExpressionContext returnExpression =
                    method.expression();

            generateExpression(returnExpression, jasmin);

            // Choose the correct JVM return instruction.
            if (returnType.equals("int")
                    || returnType.equals("boolean")) {

                jasmin.append("    ireturn\n");

            } else if (returnType.equals("double")) {

                jasmin.append("    dreturn\n");

            } else {

                // Arrays, Strings, and objects are references.
                jasmin.append("    areturn\n");
            }

            jasmin.append(".end method\n\n");

        } finally {
            // Restore the previous context so methods don't share local slots.
            localVariables.clear();
            localVariables.putAll(previousVariables);

            localVariableTypes.clear();
            localVariableTypes.putAll(previousTypes);

            nextLocalSlot = previousNextSlot;
            nextLabel = previousNextLabel;
        }
    }
    private MiniJavaParser.MethodDeclarationContext findMethod(
            String className,
            String methodName,
            int argumentCount
    ) {
        MiniJavaParser.ClassDeclarationContext classDeclaration =
                classDeclarations.get(className);

        if (classDeclaration == null) {
            throw new UnsupportedOperationException(
                    "Unknown class: " + className
            );
        }

        // Search methods declared directly in this class.
        for (MiniJavaParser.MethodDeclarationContext method
                : classDeclaration.methodDeclaration()) {

            String declaredName = method.identifier(0).getText();

            int declaredParameterCount = method.type().size() - 1;

            if (declaredName.equals(methodName)
                    && declaredParameterCount == argumentCount) {

                return method;
            }
        }

        // If not found, search the parent class.
        if (classDeclaration.identifier().size() > 1) {

            String parentName =
                    classDeclaration.identifier(1).getText();

            return findMethod(parentName, methodName, argumentCount);
        }

        throw new UnsupportedOperationException(
                "Method not found: " + className + "." + methodName
        );
    }
    private MiniJavaParser.VarDeclarationContext findField(
            String className,
            String fieldName
    ) {
        MiniJavaParser.ClassDeclarationContext classDeclaration =
                classDeclarations.get(className);

        if (classDeclaration == null) {
            return null;
        }

        // Search fields declared directly in this class.
        for (MiniJavaParser.VarDeclarationContext field
                : classDeclaration.varDeclaration()) {

            if (field.identifier().getText().equals(fieldName)) {
                return field;
            }
        }

        // If not found, search the parent class.
        if (classDeclaration.identifier().size() > 1) {
            String parentName =
                    classDeclaration.identifier(1).getText();

            return findField(parentName, fieldName);
        }

        return null;
    }
}