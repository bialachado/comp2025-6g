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
public class Conditions extends AnalysisVisitor {

    private String currentMethod;
    private TypeUtils typeUtils;

    @Override
    public void buildVisitor() {
        addVisit(Kind.METHOD_DECL, this::visitMethodDecl);
        addVisit(Kind.WHILE_STMT, this::verifyWhileStatement);
        addVisit(Kind.IF_STMT, this::verifyIfStatement);
        addVisit(Kind.EXPR_STMT, this::verifyExprStatement);
    }

    private Void visitMethodDecl(JmmNode method, SymbolTable table) {
        currentMethod = method.get("name");
        typeUtils = new TypeUtils(table);
        typeUtils.setCurrentMethod(currentMethod);
        return null;
    }

    private Void verifyWhileStatement(JmmNode node, SymbolTable table) {
        var condition = node.getChild(0);
        return verifyBooleanCondition(node, condition, "while");
    }

    private Void verifyIfStatement(JmmNode node, SymbolTable table) {
        var condition = node.getChild(0);
        return verifyBooleanCondition(node, condition, "if");
    }

    private Void verifyBooleanCondition(JmmNode stmt, JmmNode condition, String context) {
        Type type = typeUtils.getExprType(condition);
        if (!type.getName().equals("boolean")) {
            var message = String.format(
                    "Condition in %s must be boolean, but got '%s'.",
                    context, type.getName()
            );
            addReport(Report.newError(
                    Stage.SEMANTIC,
                    stmt.getLine(),
                    stmt.getColumn(),
                    message,
                    null
            ));
        }

        return null;
    }

    private Void verifyExprStatement(JmmNode node, SymbolTable table) {
        var expr = node.getChild(0);
        String kind = expr.getKind();

        boolean isMethodCall =
                kind.equals("FuncExpr") || kind.equals("StaticMethodCall");

        if (!isMethodCall) {
            addReport(Report.newError(
                    Stage.SEMANTIC,
                    node.getLine(),
                    node.getColumn(),
                    "Invalid expression used as statement: " + kind,
                    null
            ));
        }

        return null;
    }

}
