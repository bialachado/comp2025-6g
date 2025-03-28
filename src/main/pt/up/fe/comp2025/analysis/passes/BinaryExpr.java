package pt.up.fe.comp2025.analysis.passes;

import pt.up.fe.comp.jmm.analysis.table.SymbolTable;
import pt.up.fe.comp.jmm.ast.JmmNode;
import pt.up.fe.comp.jmm.report.Report;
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
        var leftSide = binaryExpr.getChild(0);
        var rightSide = binaryExpr.getChild(1);

        var leftType = typeUtils.getExprType(leftSide);
        var rightType = typeUtils.getExprType(rightSide);

        System.out.println("LLLLLLLLLLLL " + leftType);
        System.out.println("RRRRRRRRRRRR " + rightType);

        if (!leftType.isArray() && !rightType.isArray() && leftType.equals(rightType)) {
            return null;
        }

        // Create error report
        var message = String.format("Variable '%s' does not exist.", binaryExpr);
        addReport(Report.newError(
                Stage.SEMANTIC,
                binaryExpr.getLine(),
                binaryExpr.getColumn(),
                message,
                null)
        );

        return null;
    }


}
