package pt.up.fe.comp2025.analysis.passes;

import pt.up.fe.comp.jmm.analysis.table.Symbol;
import pt.up.fe.comp.jmm.analysis.table.SymbolTable;
import pt.up.fe.comp.jmm.analysis.table.Type;
import pt.up.fe.comp.jmm.ast.JmmNode;
import pt.up.fe.comp.jmm.report.Report;
import pt.up.fe.comp.jmm.report.Stage;
import pt.up.fe.comp2025.analysis.AnalysisVisitor;
import pt.up.fe.comp2025.ast.Kind;
import pt.up.fe.comp2025.ast.TypeUtils;

import java.util.List;

/**
 * Verifies method calls in the code.
 * Ensures that methods are declared, imported, and called correctly.
 * Checks argument types and counts for both static and instance method calls.
 */
public class MethodsVerifier extends AnalysisVisitor {

    private String currentMethod;
    private String className;
    private TypeUtils typeUtils;

    @Override
    public void buildVisitor() {
        addVisit(Kind.CLASS_DECL, this::visitClassDecl);
        addVisit(Kind.METHOD_DECL, this::visitMethodDecl);
        addVisit(Kind.FUNC_EXPR, this::visitInstanceCall);
        addVisit(Kind.STATIC_METHOD_CALL, this::visitStaticCall);
    }

    private Void visitClassDecl(JmmNode cd, SymbolTable table) {
        className = cd.get("name");
        return null;
    }

    private Void visitMethodDecl(JmmNode md, SymbolTable table) {
        currentMethod = md.get("name");
        typeUtils = new TypeUtils(table);
        typeUtils.setCurrentMethod(currentMethod);
        return null;
    }

    private Void visitInstanceCall(JmmNode call, SymbolTable table) {
        JmmNode caller = call.getChild(0);
        String method = call.get("name");
        if (method.equals("length")) {
            return null;
        }
        Type callerType = typeUtils.getExprType(caller);

        boolean allowed =
                table.getMethods().contains(method) ||
                        callerType.getName().equals(className) ||
                        (!table.getSuper().isEmpty() && callerType.getName().equals(table.getSuper())) ||
                        table.getImports().stream().anyMatch(imp -> imp.endsWith(callerType.getName()));

        if (!allowed) {
            addReport(Report.newError(
                    Stage.SEMANTIC,
                    call.getLine(),
                    call.getColumn(),
                    "Method '" + method + "' does not exist.",
                    null
            ));
            return null;
        }

        List<Symbol> params = table.getParameters(method);
        List<JmmNode> args = call.getChildren().subList(1, call.getNumChildren());
        verifyArguments(call, method, params, args);
        return null;
    }

    private Void visitStaticCall(JmmNode call, SymbolTable table) {
        String caller = call.get("caller");
        String method = call.get("name");

        if (!caller.equals(className) || !table.getMethods().contains(method)) {
            return null;
        }

        List<Symbol> params = table.getParameters(method);
        List<JmmNode> args = call.getChildren();
        verifyArguments(call, method, params, args);
        return null;
    }

    private void verifyArguments(JmmNode call, String method,
                                 List<Symbol> params, List<JmmNode> args) {
        boolean hasVarargs = !params.isEmpty() && params.get(params.size() - 1).getType().isArray();
        int fixedCount = hasVarargs ? params.size() - 1 : params.size();

        if (args.size() < fixedCount ||
                (!hasVarargs && args.size() != params.size())) {
            addReport(Report.newError(
                    Stage.SEMANTIC,
                    call.getLine(),
                    call.getColumn(),
                    "Wrong number of arguments for method " + method,
                    null
            ));
            return;
        }

        for (int i = 0; i < fixedCount; i++) {
            Type exp = params.get(i).getType();
            Type act = typeUtils.getExprType(args.get(i));
            if (!typeUtils.isAssignable(exp, act)) {
                reportArgError(call, method, i + 1, exp, act);
                return;
            }
        }

        if (hasVarargs) {
            Type elemType = new Type(params.get(params.size() - 1).getType().getName(), false);
            for (int i = fixedCount; i < args.size(); i++) {
                Type act = typeUtils.getExprType(args.get(i));
                if (!typeUtils.isAssignable(elemType, act)) {
                    reportVarargError(call, i + 1, elemType, act);
                    return;
                }
            }
        }
    }

    private void reportArgError(JmmNode call, String method, int pos, Type exp, Type act) {
        addReport(Report.newError(
                Stage.SEMANTIC,
                call.getLine(),
                call.getColumn(),
                String.format("Wrong argument at position %d in %s: expected %s, got %s",
                        pos, method, exp.getName(), act.getName()),
                null
        ));
    }

    private void reportVarargError(JmmNode call, int pos, Type exp, Type act) {
        addReport(Report.newError(
                Stage.SEMANTIC,
                call.getLine(),
                call.getColumn(),
                String.format("Wrong vararg at position %d: expected %s, got %s",
                        pos, exp.getName(), act.getName()),
                null
        ));
    }
}
