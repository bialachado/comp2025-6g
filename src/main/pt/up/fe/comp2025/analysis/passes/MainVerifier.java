package pt.up.fe.comp2025.analysis.passes;

import pt.up.fe.comp.jmm.analysis.table.SymbolTable;
import pt.up.fe.comp.jmm.ast.JmmNode;
import pt.up.fe.comp.jmm.report.Report;
import pt.up.fe.comp.jmm.report.Stage;
import pt.up.fe.comp2025.analysis.AnalysisVisitor;
import pt.up.fe.comp2025.ast.Kind;
import pt.up.fe.comp2025.ast.TypeUtils;

/**
 * Verifies that the main method does not call instance methods or access instance fields.
 * This is to ensure that the main method remains static and does not interact with instance-level data.
 */
public class MainVerifier extends AnalysisVisitor {

    private String currentMethod;
    private boolean inMain = false;
    private TypeUtils typeUtils;

    @Override
    public void buildVisitor() {
        addVisit(Kind.METHOD_DECL, this::visitAnyMethod);
        addVisit(Kind.FUNC_EXPR, this::verifyNoInstanceCall);
        addVisit(Kind.VAR_REF_EXPR, this::verifyNoFieldAccess);
    }

    private Void visitAnyMethod(JmmNode method, SymbolTable table) {
        boolean isMain = method.hasAttribute("isMain")
                && Boolean.parseBoolean(method.get("isMain"));
        currentMethod = method.get("name");
        inMain = isMain;

        if (inMain) {
            typeUtils = new TypeUtils(table);
            typeUtils.setCurrentMethod(currentMethod);
        }

        return null;
    }

    private Void verifyNoInstanceCall(JmmNode node, SymbolTable table) {
        if (!inMain) return null;

        String name = node.get("name");
        if (!name.equals("length")) {
            addReport(Report.newError(
                    Stage.SEMANTIC,
                    node.getLine(), node.getColumn(),
                    "Cannot call instance method '" + name + "' in static main.", null
            ));
        }
        return null;
    }

    private Void verifyNoFieldAccess(JmmNode node, SymbolTable table) {
        if (!inMain) return null;

        String var = node.get("name");
        boolean isLocalOrParam = table.getLocalVariables(currentMethod).stream()
                .anyMatch(s -> s.getName().equals(var))
                || table.getParameters(currentMethod).stream()
                .anyMatch(s -> s.getName().equals(var));
        boolean isField = table.getFields().stream()
                .anyMatch(f -> f.getName().equals(var));

        if (!isLocalOrParam && isField) {
            addReport(Report.newError(
                    Stage.SEMANTIC,
                    node.getLine(), node.getColumn(),
                    "Cannot access instance field '" + var + "' in static main.", null
            ));
        }
        return null;
    }
}
