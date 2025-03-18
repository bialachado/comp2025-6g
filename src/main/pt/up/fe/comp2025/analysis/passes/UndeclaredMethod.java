package pt.up.fe.comp2025.analysis.passes;

import pt.up.fe.comp.jmm.analysis.table.SymbolTable;
import pt.up.fe.comp.jmm.ast.JmmNode;
import pt.up.fe.comp.jmm.report.Report;
import pt.up.fe.comp.jmm.report.Stage;
import pt.up.fe.comp2025.analysis.AnalysisVisitor;

import java.util.List;


/**
 * Checks calls to undeclared methods
 */
public class UndeclaredMethod extends AnalysisVisitor {
    private String currentMethod;

    @Override
    public void buildVisitor() {
        addVisit("MethodDecl", this::visitMethodDecl);
        addVisit("MethodCall", this::visitMethodCall);
    }

    private Void visitMethodDecl(JmmNode method, SymbolTable table) {
        currentMethod = method.get("name");
        return null;
    }

    private Void visitMethodCall(JmmNode methodCall, SymbolTable table) {
        if (currentMethod == null) {
            return null;
        }
        // Check if exists a method with the same name
        String methodName = methodCall.get("name");
        List<String> declaredMethods = table.getMethods();

        // Create error report
        if (!declaredMethods.contains(methodName)) {
            var message = String.format("O método '%s' não está declarado na classe.", methodName);
            addReport(Report.newError(
                    Stage.SEMANTIC,
                    methodCall.getLine(),
                    methodCall.getColumn(),
                    message,
                    null)
            );
        }

        return null;
    }
}