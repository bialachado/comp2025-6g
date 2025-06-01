package pt.up.fe.comp2025.analysis.passes;

import pt.up.fe.comp.jmm.analysis.table.SymbolTable;
import pt.up.fe.comp.jmm.analysis.table.Type;
import pt.up.fe.comp.jmm.ast.JmmNode;
import pt.up.fe.comp.jmm.report.Report;
import pt.up.fe.comp.jmm.report.Stage;
import pt.up.fe.comp2025.analysis.AnalysisVisitor;
import pt.up.fe.comp2025.ast.Kind;
import pt.up.fe.comp2025.ast.TypeUtils;

/**
 * Verifies the usage of 'this' in the code.
 * Ensures that 'this' is not used in static methods and that assignments to 'this'
 * are valid according to the class hierarchy.
 */
public class BinaryExpr extends AnalysisVisitor {

    @Override
    public void buildVisitor() {

        addVisit(Kind.BINARY_EXPR, this::visitBinaryExpr);
    }

    private Void visitBinaryExpr(JmmNode binaryExpr, SymbolTable table) {

        TypeUtils typeUtils = new TypeUtils(table);

        var leftSide = binaryExpr.getChild(0);
        var rightSide = binaryExpr.getChild(1);

        var operator = binaryExpr.get("op");

        var leftType = typeUtils.getExprType(leftSide);
        var rightType = typeUtils.getExprType(rightSide);

        if (leftType == null || rightType == null) {

            var message = String.format("Could not resolve type(s) in binary expression. Left: %s, Right: %s",

                    leftType, rightType);
            addReport(Report.newError(
                    Stage.SEMANTIC,
                    binaryExpr.getLine(),
                    binaryExpr.getColumn(),
                    message,
                    null));
            return null;
        }

        var op = binaryExpr.get("op");

        switch (op) {
            case "+", "-", "*", "/", "<", ">", "<=", ">=" -> {
                if (!leftType.equals(TypeUtils.newIntType()) || !rightType.equals(TypeUtils.newIntType())) {
                    reportTypeMismatch(binaryExpr, leftType, rightType, op);
                }
            }
            case "==", "!=" -> {
                if (!leftType.equals(rightType)) {
                    reportTypeMismatch(binaryExpr, leftType, rightType, op);
                }
            }
            case "&&", "||" -> {
                if (!leftType.equals(TypeUtils.newBooleanType()) || !rightType.equals(TypeUtils.newBooleanType())) {
                    reportTypeMismatch(binaryExpr, leftType, rightType, op);
                }
            }
            default -> addReport(Report.newError(
                    Stage.SEMANTIC,
                    binaryExpr.getLine(),
                    binaryExpr.getColumn(),
                    "Unsupported binary operator: " + op,
                    null));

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

    private void reportTypeMismatch(JmmNode node, Type left, Type right, String op) {
        var msg = String.format(
                "Invalid types for operator '%s'. Left: %s, Right: %s",
                op, left, right);
        addReport(Report.newError(
                Stage.SEMANTIC,
                node.getLine(),
                node.getColumn(),
                msg,
                null
        ));
    }
}
