import org.antlr.v4.runtime.CharStreams;
import org.antlr.v4.runtime.CommonTokenStream;


import java.nio.file.Path;
import java.util.List;
import java.util.Map;

public class SymbolTableDemo {

    public static void main(String[] args) throws Exception {

        if (args.length != 1) {
            System.out.println("Usage: SymbolTableDemo <file.java>");
            return;
        }

        MiniJavaLexer lexer =
                new MiniJavaLexer(CharStreams.fromFileName(args[0]));

        CommonTokenStream tokens = new CommonTokenStream(lexer);
        MiniJavaParser parser = new MiniJavaParser(tokens);

        MiniJavaParser.GoalContext tree = parser.goal();

        if (parser.getNumberOfSyntaxErrors() > 0) {
            System.out.println(
                    "Semantic analysis skipped: syntax errors found.");
            return;
        }

        // Phase 1: Build the symbol table.
        SymbolTableBuilder builder = new SymbolTableBuilder();
        SymbolTable table = builder.build(tree);

        System.out.println("===== SYMBOL TABLE =====");

        for (ClassSymbol classSymbol : table.getClasses().values()) {

            System.out.println("\n" + classSymbol);

            System.out.println("  Fields:");
            for (VariableSymbol field : classSymbol.getFields().values()) {
                System.out.println("    " + field);
            }

            System.out.println("  Methods:");

            for (Map.Entry<String, List<MethodSymbol>> entry
                    : classSymbol.getMethods().entrySet()) {

                for (MethodSymbol method : entry.getValue()) {

                    System.out.println("    " + method);

                    for (VariableSymbol parameter : method.getParameters()) {
                        System.out.println("      Parameter: " + parameter);
                    }

                    for (VariableSymbol local
                            : method.getLocalVariables().values()) {
                        System.out.println("      Local: " + local);
                    }
                }
            }
        }

        // Phase 2: Declaration errors.
        System.out.println("\n===== DECLARATION ERRORS =====");

        List<String> declarationErrors = builder.getErrors();

        if (declarationErrors.isEmpty()) {
            System.out.println("No declaration errors found.");
        } else {
            for (String error : declarationErrors) {
                System.out.println(error);
            }
        }

        // Phase 3: Inheritance and override errors.
        System.out.println("\n===== INHERITANCE ERRORS =====");

        InheritanceValidator inheritanceValidator =
                new InheritanceValidator();

        List<String> inheritanceErrors =
                inheritanceValidator.validate(table);

        if (inheritanceErrors.isEmpty()) {
            System.out.println("No inheritance or override errors found.");
        } else {
            for (String error : inheritanceErrors) {
                System.out.println(error);
            }
        }

        // Phase 4: Symbol resolution and type checking.
        System.out.println("\n===== SYMBOL RESOLUTION AND TYPE ERRORS =====");

        SymbolResolver resolver = new SymbolResolver();
        List<String> typeErrors = resolver.analyze(tree, table);

        if (typeErrors.isEmpty()) {
            System.out.println("No symbol resolution or type errors found.");
        } else {
            for (String error : typeErrors) {
                System.out.println(error);
            }
        }
        // Phase 5: Code generation.
        if (declarationErrors.isEmpty()
                && inheritanceErrors.isEmpty()
                && typeErrors.isEmpty()) {

            System.out.println("\n===== CODE GENERATION =====");

            Path inputPath = Path.of(args[0]);

            String fileName = inputPath.getFileName().toString();
            String jasminFileName =
                    fileName.replaceFirst("\\.java$", ".j");

            Path outputPath =
                    inputPath.resolveSibling(jasminFileName);

            CodeGenerator generator = new CodeGenerator();
            generator.generate(tree, outputPath);

            System.out.println(
                    "Generated Jasmin file: " + outputPath
            );

        } else {
            System.out.println(
                    "\nCode generation skipped: semantic errors found."
            );
        }
    }
}
