package pt.up.fe.comp2025.analysis.passes;

import pt.up.fe.comp.jmm.analysis.table.SymbolTable;
import pt.up.fe.comp.jmm.ast.JmmNode;
import pt.up.fe.comp.jmm.report.Report;
import pt.up.fe.comp.jmm.report.Stage;
import pt.up.fe.comp2025.analysis.AnalysisVisitor;
import pt.up.fe.comp2025.ast.Kind;
import pt.up.fe.comp2025.ast.TypeUtils;


public class WhileAndIf extends AnalysisVisitor {

    @Override
    public void buildVisitor() {
        addVisit(Kind.WHILE_STMT, this::visitWhileAndIfStmt);
        addVisit(Kind.IF_STMT, this::visitWhileAndIfStmt);
    }


    private Void visitWhileAndIfStmt(JmmNode stmt, SymbolTable table) {
        TypeUtils typeUtils = new TypeUtils(table);

        var condition = stmt.getChild(0);
        var conditionType = typeUtils.getExprType(condition);

        if (!conditionType.getName().equals("boolean") || conditionType.isArray()) {
            var message = String.format(
                    "Invalid condition type. Expected boolean but got '%s'.", conditionType);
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
