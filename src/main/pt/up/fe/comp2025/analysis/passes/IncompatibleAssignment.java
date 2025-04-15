package pt.up.fe.comp2025.analysis.passes;

import pt.up.fe.comp.jmm.analysis.table.SymbolTable;
import pt.up.fe.comp.jmm.analysis.table.Type;
import pt.up.fe.comp.jmm.ast.JmmNode;
import pt.up.fe.comp.jmm.report.Report;
import pt.up.fe.comp.jmm.report.Stage;
import pt.up.fe.comp2025.analysis.AnalysisVisitor;
import pt.up.fe.comp2025.ast.TypeUtils;

public class IncompatibleAssignment extends AnalysisVisitor {

    private String currentMethod;
    private TypeUtils typeUtils;

    @Override
    public void buildVisitor() {
        addVisit(pt.up.fe.comp2025.ast.Kind.METHOD_DECL, this::visitMethodDecl);
        addVisit(pt.up.fe.comp2025.ast.Kind.ASSIGMNENT, this::visitAssignStmt);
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

        System.out.printf("Assignment: %s = %s | lhsImported=%s | rhsImported=%s | Imports=%s%n",
                lhsType.getName(), rhsType.getName(),
                typeUtils.isImported(lhsType), typeUtils.isImported(rhsType),
                table.getImports());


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


    private Void visitArrayAssignStmt(JmmNode arrayAssign, SymbolTable table) {
        JmmNode arrayAccess = arrayAssign.getChild(0);
        if (arrayAccess.getNumChildren() < 2) {
            addReport(Report.newError(
                    Stage.SEMANTIC,
                    arrayAccess.getLine(),
                    arrayAccess.getColumn(),
                    "Malformed array access in assignment.",
                    null));
            return null;
        }

        JmmNode indexExpr = arrayAccess.getChild(1);
        Type indexType = typeUtils.getExprType(indexExpr);

        if (!indexType.getName().equals("int") || indexType.isArray()) {
            addReport(Report.newError(
                    Stage.SEMANTIC,
                    indexExpr.getLine(),
                    indexExpr.getColumn(),
                    "Array access index must be of type int.",
                    null));
            return null;
        }

        Type arrayType = typeUtils.getExprType(arrayAccess);

        if (!arrayType.isArray()) {
            addReport(Report.newError(
                    Stage.SEMANTIC,
                    arrayAccess.getLine(),
                    arrayAccess.getColumn(),
                    "Attempt to assign to an index of a non-array variable.",
                    null));
            return null;
        }
        Type elementType = new Type(arrayType.getName(), false);

        JmmNode rhs = arrayAssign.getChild(1);
        Type rhsType = typeUtils.getExprType(rhs);

        if (!typeUtils.isAssignable(elementType, rhsType)) {
            String msg = String.format("Element type '%s' is not assignable from '%s'.",
                    elementType.getName(), rhsType.getName());
            addReport(Report.newError(
                    Stage.SEMANTIC,
                    arrayAssign.getLine(),
                    arrayAssign.getColumn(),
                    msg,
                    null));
        }

        return null;
    }
}
