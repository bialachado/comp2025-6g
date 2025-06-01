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
 * Checks if a static method call is made to a method that is not declared in the current class or inherited from an imported class.
 * If the method does not exist, it reports an error.
 */
public class UndeclaredMethod extends AnalysisVisitor {
    private TypeUtils typeUtils;

    @Override
    public void buildVisitor() {
        addVisit(Kind.METHOD_DECL, this::visitMethodDecl);
        addVisit(Kind.STATIC_METHOD_CALL, this::visitStaticMethodCall);
    }

    private Void visitMethodDecl(JmmNode method, SymbolTable table) {
        typeUtils = new TypeUtils(table);
        typeUtils.setCurrentMethod(method.get("name"));
        return null;
    }

    private Void visitStaticMethodCall(JmmNode staticCall, SymbolTable table) {
        if (!staticCall.hasAttribute("caller"))
            return null;

        String caller = staticCall.get("caller");
        String methodName = staticCall.get("name");

        Type callerType = typeUtils.getVariableType(caller);
        if (callerType == null) {
            return null;
        }

        if (callerType.getName().equals(table.getClassName())) {
            boolean declaredMethod = table.getMethods().contains(methodName);
            boolean inheritedFromImported = !table.getSuper().isEmpty()
                    && table.getImports().stream().anyMatch(imp -> imp.equals(table.getSuper()) || imp.endsWith("." + table.getSuper()));
            if (!declaredMethod && !inheritedFromImported) {
                addReport(Report.newError(
                        Stage.SEMANTIC,
                        staticCall.getLine(),
                        staticCall.getColumn(),
                        "Method '" + methodName + "' does not exist.",
                        null));
            }
        }

        return null;
    }
}