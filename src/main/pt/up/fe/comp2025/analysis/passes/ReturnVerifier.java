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
public class ReturnVerifier extends AnalysisVisitor {

    private String currentMethod;
    private TypeUtils typeUtils;

    @Override
    public void buildVisitor() {
        addVisit(Kind.METHOD_DECL, this::visitMethodDecl);
        addVisit(Kind.RETURN_STMT, this::visitReturnStmt);
    }

    private Void visitMethodDecl(JmmNode methodNode, SymbolTable table) {
        currentMethod = methodNode.get("name");
        typeUtils = new TypeUtils(table);
        typeUtils.setCurrentMethod(currentMethod);
        return null;
    }

    private Void visitReturnStmt(JmmNode returnNode, SymbolTable table) {
        Type expected = table.getReturnType(currentMethod);
        JmmNode expr = returnNode.getChildren().get(0);
        Type actual = typeUtils.getExprType(expr);

        if (actual.getName().equals("unknown") || actual.getName().equals("any")) {
            return null;
        }

        if (!typeUtils.isAssignable(expected, actual)) {
            var message = String.format(
                    "Return type mismatch in %s: expected %s but got %s",
                    currentMethod, expected.getName(), actual.getName()
            );
            addReport(Report.newError(
                    Stage.SEMANTIC,
                    returnNode.getLine(),
                    returnNode.getColumn(),
                    message,
                    null
            ));
        }
        return null;
    }
}
