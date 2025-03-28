package pt.up.fe.comp2025.analysis.passes;

import pt.up.fe.comp.jmm.analysis.table.SymbolTable;
import pt.up.fe.comp.jmm.analysis.table.Type;
import pt.up.fe.comp.jmm.ast.JmmNode;
import pt.up.fe.comp.jmm.report.Report;
import pt.up.fe.comp.jmm.report.ReportType;
import pt.up.fe.comp.jmm.report.Stage;
import pt.up.fe.comp2025.analysis.AnalysisVisitor;
import pt.up.fe.comp2025.ast.Kind;
import pt.up.fe.comp2025.ast.TypeUtils;

public class BinaryExpr extends AnalysisVisitor {

    private TypeUtils typeUtils;

    @Override
    public void buildVisitor() {
        addVisit(Kind.BINARY_EXPR, this::visitBinaryExpr);
    }

    private Void visitBinaryExpr(JmmNode binaryExpr, SymbolTable table) {
        this.typeUtils = new TypeUtils(table);

        // Obter os filhos (operandos) da expressão binária
        var leftSide = binaryExpr.getChild(0);
        var rightSide = binaryExpr.getChild(1);

        // Obter os tipos dos operandos
        var leftType = typeUtils.getExprType(leftSide);
        var rightType = typeUtils.getExprType(rightSide);

        // Log para depuração
        System.out.println("LLLLLLLLLLLL " + leftType);
        System.out.println("RRRRRRRRRRRR " + rightType);

        // Verificar o operador da expressão binária
        String operator = binaryExpr.get("op");

        // Se o operador for aritmético (como +, -, *, /), verificar se ambos os operandos são int
        if (isArithmeticOperator(operator)) {
            if (!"int".equals(leftType.getName()) || !"int".equals(rightType.getName())) {
                addReport(new Report(
                        ReportType.ERROR,  // Tipo do relatório (erro)
                        Stage.SEMANTIC,     // Estágio da análise semântica
                        binaryExpr.getLine(),  // Linha onde o erro ocorreu
                        binaryExpr.getColumn(), // Coluna onde o erro ocorreu
                        String.format("Incompatible types for operator '%s': '%s' and '%s'.", operator, leftType, rightType) // Mensagem do erro
                ));
            }
            return null;
        }

        // Se o operador for de comparação (como >=, <=, ==, !=, >, <), verificar se ambos os operandos são do tipo int ou boolean
        if (isComparisonOperator(operator)) {
            // Para "==" e "!=", aceitamos comparações entre tipos de "boolean"
            if (operator.equals("==") || operator.equals("!=")) {
                if (!(isIntType(leftType) || isBooleanType(leftType)) || !(isIntType(rightType) || isBooleanType(rightType))) {
                    addReport(new Report(
                            ReportType.ERROR,
                            Stage.SEMANTIC,
                            binaryExpr.getLine(),
                            binaryExpr.getColumn(),
                            String.format("Incompatible types for operator '%s': '%s' and '%s'.", operator, leftType, rightType)
                    ));
                }
            } else {
                // Para operadores como >, >=, <, <=, que devem comparar apenas int
                if (!"int".equals(leftType.getName()) || !"int".equals(rightType.getName())) {
                    addReport(new Report(
                            ReportType.ERROR,
                            Stage.SEMANTIC,
                            binaryExpr.getLine(),
                            binaryExpr.getColumn(),
                            String.format("Incompatible types for operator '%s': '%s' and '%s'.", operator, leftType, rightType)
                    ));
                }
            }
            return null;
        }

        // Verificar se os tipos dos operandos são compatíveis para operações lógicas (&&, ||)
        if (isBooleanType(leftType) && isBooleanType(rightType)) {
            return null; // Tipos compatíveis para operações lógicas
        }

        // Caso contrário, criar o relatório de erro
        addReport(new Report(
                ReportType.ERROR,   // Tipo do relatório (erro)
                Stage.SEMANTIC,     // Estágio da análise semântica
                binaryExpr.getLine(),  // Linha onde o erro ocorreu
                binaryExpr.getColumn(), // Coluna onde o erro ocorreu
                String.format("Incompatible types for operator '%s': '%s' and '%s'.", operator, leftType, rightType) // Mensagem do erro
        ));

        return null;
    }

    private boolean isArithmeticOperator(String operator) {
        return "+".equals(operator) || "-".equals(operator) || "*".equals(operator) || "/".equals(operator);
    }

    private boolean isComparisonOperator(String operator) {
        return ">=".equals(operator) || "<=".equals(operator) || "==".equals(operator) || "!=".equals(operator) || ">".equals(operator) || "<".equals(operator);
    }

    public boolean isIntType(Type type) {
        return "int".equals(type.getName());
    }

    public boolean isBooleanType(Type type) {
        return "boolean".equals(type.getName());
    }
}
