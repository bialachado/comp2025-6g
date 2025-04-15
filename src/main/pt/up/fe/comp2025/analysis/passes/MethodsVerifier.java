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

public class MethodsVerifier extends AnalysisVisitor {

    private String currentMethod;
    private TypeUtils typeUtils;

    @Override
    public void buildVisitor() {
        addVisit(Kind.METHOD_DECL, this::visitMethodDecl);
        addVisit(Kind.FUNC_EXPR, this::visitFunctionCall);
    }

    private Void visitMethodDecl(JmmNode method, SymbolTable table) {
        currentMethod = method.get("name");
        typeUtils = new TypeUtils(table);
        typeUtils.setCurrentMethod(currentMethod);
        return null;
    }

    private Void visitFunctionCall(JmmNode funcCall, SymbolTable table) {
        String methodName = funcCall.get("name");
        JmmNode caller = funcCall.getChild(0);
        Type callerType = typeUtils.getExprType(caller);

        boolean methodExistsLocally = table.getMethods().contains(methodName);

        String callerClassName = callerType.getName();
        String thisClassName = table.getClassName();
        String superClassName = table.getSuper();

        boolean isCallingOnThisOrSuper = callerClassName.equals(thisClassName) || (!superClassName.isEmpty() && callerClassName.equals(superClassName));

        boolean methodFromImport = table.getImports().stream().anyMatch(imp -> imp.endsWith(callerClassName));

        if (!methodExistsLocally && !isCallingOnThisOrSuper && !methodFromImport) {
            addReport(Report.newError(
                    Stage.SEMANTIC,
                    funcCall.getLine(),
                    funcCall.getColumn(),
                    "Method '" + methodName + "' does not exist.",
                    null
            ));
            return null;
        }

        List<Symbol> expectedParams = table.getParameters(methodName);
        List<JmmNode> actualArgs = funcCall.getChildren().subList(1, funcCall.getNumChildren());

        boolean hasVarargs = !expectedParams.isEmpty() && expectedParams.getLast().getType().isArray();

        int fixedParamCount = hasVarargs ? expectedParams.size() - 1 : expectedParams.size();

        if (actualArgs.size() < fixedParamCount || (!hasVarargs && actualArgs.size() != expectedParams.size())) {
            addReport(Report.newError(
                    Stage.SEMANTIC,
                    funcCall.getLine(),
                    funcCall.getColumn(),
                    "Wrong number of arguments for method " + methodName,
                    null
            ));
            return null;
        }

        for (int i = 0; i < fixedParamCount; i++) {
            Type expected = expectedParams.get(i).getType();
            Type actual = typeUtils.getExprType(actualArgs.get(i));
            if (!typeUtils.isAssignable(expected, actual)) {
                addReport(Report.newError(
                        Stage.SEMANTIC,
                        funcCall.getLine(),
                        funcCall.getColumn(),
                        "Wrong argument type at position " + (i + 1) + " in method " + methodName +
                                ": expected " + expected.getName() + " but got " + actual.getName(),
                        null
                ));
                return null;
            }
        }

        if (hasVarargs) {
            Type varargArrayType = expectedParams.getLast().getType();
            Type varargElementType = new Type(varargArrayType.getName(), false); // tipo base (ex: int)

            for (int i = fixedParamCount; i < actualArgs.size(); i++) {
                Type actual = typeUtils.getExprType(actualArgs.get(i));
                if (!typeUtils.isAssignable(varargElementType, actual)) {
                    addReport(Report.newError(
                            Stage.SEMANTIC,
                            funcCall.getLine(),
                            funcCall.getColumn(),
                            "Wrong vararg argument at position " + (i + 1) +
                                    ": expected " + varargElementType.getName() +
                                    " but got " + actual.getName(),
                            null
                    ));
                    return null;
                }
            }
        }

        return null;
    }
}
