package pt.up.fe.comp2025.analysis.passes;

import pt.up.fe.comp.jmm.analysis.table.SymbolTable;
import pt.up.fe.comp.jmm.analysis.table.Type;
import pt.up.fe.comp.jmm.ast.JmmNode;
import pt.up.fe.comp.jmm.report.Report;
import pt.up.fe.comp.jmm.report.Stage;
import pt.up.fe.comp2025.analysis.AnalysisVisitor;
import pt.up.fe.comp2025.ast.TypeUtils;

/**
 * Checks for incompatible assignments in the code.
 * It verifies that the left-hand side and right-hand side of an assignment
 * are compatible according to the type system.
 */
public class IncompatibleAssignment extends AnalysisVisitor {

    private String currentMethod;
    private TypeUtils typeUtils;

    @Override
    public void buildVisitor() {
        addVisit(pt.up.fe.comp2025.ast.Kind.METHOD_DECL, this::visitMethodDecl);
        addVisit(pt.up.fe.comp2025.ast.Kind.ASSIGNMENT, this::visitAssignStmt);
        addVisit(pt.up.fe.comp2025.ast.Kind.ARRAY_ASSIGN, this::visitArrayAssignStmt);
    }

    private Void visitMethodDecl(JmmNode method, SymbolTable table) {
        currentMethod = method.get("name");
        typeUtils = new TypeUtils(table);
        typeUtils.setCurrentMethod(currentMethod);
        return null;
    }

    private Void visitAssignStmt(JmmNode assignStmt, SymbolTable table) {
        Type lhsType = typeUtils.getExprType(assignStmt.getChild(0));
        Type rhsType = typeUtils.getExprType(assignStmt.getChild(1));

        if (typeUtils.isImported(lhsType) && typeUtils.isImported(rhsType)) {
            return null;
        }


        if (!typeUtils.isAssignable(lhsType, rhsType)) {
            String msg = String.format(String.format("'%s' does not have the same type as '%s'.", lhsType.getName(), rhsType.getName()), assignStmt);
            addReport(Report.newError(
                    Stage.SEMANTIC,
                    assignStmt.getLine(),
                    assignStmt.getColumn(),
                    msg,
                    null
            ));
        }
        return null;
    }

    private Void visitArrayAssignStmt(JmmNode node, SymbolTable table) {
        JmmNode varNode = node.getChild(0);
        JmmNode indexExpr = node.getChild(1);
        JmmNode valueExpr = node.getChild(2);

        Type idxT = typeUtils.getExprType(indexExpr);
        if (!idxT.getName().equals("int") || idxT.isArray()) {
            addReport(Report.newError(Stage.SEMANTIC,
                    indexExpr.getLine(), indexExpr.getColumn(),
                    "Array access index must be of type int.", null));
            return null;
        }

        Type arrayT = typeUtils.getExprType(varNode);
        if (!arrayT.isArray()) {
            addReport(Report.newError(Stage.SEMANTIC,
                    varNode.getLine(), varNode.getColumn(),
                    "Attempt to assign to an index of a non-array variable.", null));
            return null;
        }

        Type elemT = new Type(arrayT.getName(), false);
        Type valT = typeUtils.getExprType(valueExpr);
        if (!typeUtils.isAssignable(elemT, valT)) {
            addReport(Report.newError(Stage.SEMANTIC,
                    node.getLine(), node.getColumn(),
                    String.format("Element type '%s' is not assignable from '%s'.",
                            elemT.getName(), valT.getName()), null));
        }
        return null;
    }

}
