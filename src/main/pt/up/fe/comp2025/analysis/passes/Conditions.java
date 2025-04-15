package pt.up.fe.comp2025.analysis.passes;

import pt.up.fe.comp.jmm.analysis.table.SymbolTable;
import pt.up.fe.comp.jmm.analysis.table.Type;
import pt.up.fe.comp.jmm.ast.JmmNode;
import pt.up.fe.comp.jmm.report.Report;
import pt.up.fe.comp.jmm.report.Stage;
import pt.up.fe.comp2025.analysis.AnalysisVisitor;
import pt.up.fe.comp2025.ast.Kind;
import pt.up.fe.comp2025.ast.TypeUtils;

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
        return verifyBooleanCondition(node, table, condition, "while");
    }

    private Void verifyIfStatement(JmmNode node, SymbolTable table) {
        var condition = node.getChild(0);
        verifyBooleanCondition(node, table, condition, "if");

        // Se quiseres manter a verificação de ifs aninhados dentro de else:
        for (int i = 1; i < node.getNumChildren(); i++) {
            var child = node.getChild(i);
            if (child.getKind().equals("ELSE")) {
                for (var elseStmt : child.getChildren()) {
                    elseStmt.getKind();
                }
            }
        }

        return null;
    }

    private Void verifyExprStatement(JmmNode node, SymbolTable table) {
        var expr = node.getChild(0);
        if (expr.getKind().equals("StaticMethodCall"))
            return null;
        return verifyBooleanCondition(node, table, expr, "expression statement");
    }

    private Void verifyBooleanCondition(JmmNode stmt, SymbolTable table, JmmNode condition, String context) {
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
}