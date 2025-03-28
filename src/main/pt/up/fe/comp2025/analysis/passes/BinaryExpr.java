package pt.up.fe.comp2025.analysis.passes;

import pt.up.fe.comp.jmm.analysis.table.SymbolTable;
import pt.up.fe.comp.jmm.ast.JmmNode;
import pt.up.fe.comp.jmm.report.Report;
import pt.up.fe.comp.jmm.report.Stage;
import pt.up.fe.comp2025.analysis.AnalysisVisitor;
import pt.up.fe.comp2025.ast.Kind;
import pt.up.fe.comp2025.ast.TypeUtils;


public class BinaryExpr extends AnalysisVisitor {


    @Override
    public void buildVisitor() {

        addVisit(Kind.BINARY_EXPR, this::visitBinaryExpr);
    }

    private Void visitBinaryExpr(JmmNode binaryExpr, SymbolTable table) {

        System.out.println("Binary Expression---------\n");

        TypeUtils typeUtils = new TypeUtils(table);

        var leftSide = binaryExpr.getChild(0);
        var rightSide = binaryExpr.getChild(1);

        var operator = binaryExpr.get("op");

        var leftType = typeUtils.getExprType(leftSide);
        var rightType = typeUtils.getExprType(rightSide);

        if (leftType == null || rightType == null) {
            var message = String.format("Cannot determine the type of expression: left='%s', right='%s'.",
                    leftType, rightType);
            addReport(Report.newError(
                    Stage.SEMANTIC,
                    binaryExpr.getLine(),
                    binaryExpr.getColumn(),
                    message,
                    null)
            );
            return null;
        }

        if (operator.equals("&&") || operator.equals("||")) {
            if (!leftType.getName().equals("boolean") || !rightType.getName().equals("boolean")) {
                var message = String.format("Variables are not a boolean. left-'%s'  right- '%s'", leftType.getName(), rightType.getName());
                addReport(Report.newError(
                        Stage.SEMANTIC,
                        binaryExpr.getLine(),
                        binaryExpr.getColumn(),
                        message,
                        null)
                );
            }
            return null;
        } else if (operator.equals("+") || operator.equals("-") || operator.equals("*") | operator.equals("/") | operator.equals("%")) {
            if (!leftType.getName().equals("int") || !rightType.getName().equals("int")) {
                var message = String.format("Operator '%s' requires integer operands, but got '%s' and '%s'.",
                        operator, leftType.getName(), rightType.getName());
                addReport(Report.newError(
                        Stage.SEMANTIC,
                        binaryExpr.getLine(),
                        binaryExpr.getColumn(),
                        message,
                        null)
                );
            }
            return null;
        }

        if (operator.equals("<") || operator.equals(">") || operator.equals("<=") || operator.equals(">=")) {
            if (!leftType.getName().equals("int") || !rightType.getName().equals("int")) {
                var message = String.format("Operator '%s' requires integer operands, but got '%s' and '%s'.",
                        operator, leftType.getName(), rightType.getName());
                addReport(Report.newError(
                        Stage.SEMANTIC,
                        binaryExpr.getLine(),
                        binaryExpr.getColumn(),
                        message,
                        null)
                );
            }
            return null;
        }

        if (operator.equals("==") || operator.equals("!=")) {
            if (!leftType.equals(rightType)) {
                var message = String.format("Type mismatch: cannot compare '%s' and '%s' with '%s'.",
                        leftType.getName(), rightType.getName(), operator);
                addReport(Report.newError(
                        Stage.SEMANTIC,
                        binaryExpr.getLine(),
                        binaryExpr.getColumn(),
                        message,
                        null)
                );
            }
            return null;
        }


        if (!leftType.equals(rightType)) {
            var message = String.format("Type mismatch: cannot apply operator '%s' to '%s' and '%s'.",
                    operator, leftType.getName(), rightType.getName());

            addReport(Report.newError(
                    Stage.SEMANTIC,
                    binaryExpr.getLine(),
                    binaryExpr.getColumn(),
                    message,
                    null)
            );


        }
        return null;
    }
}
