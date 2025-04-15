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
        // Se houver atribuição para arrays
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

        // Se um dos tipos for de classe importada, ignora a checagem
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
        // Similar tratamento para atribuição em array, usando getExprType para índice e valor
        // ... (aqui adaptes conforme a lógica de ArrayVerifier ou IncompatibleAssignment)
        return null;
    }
}
