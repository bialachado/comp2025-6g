package pt.up.fe.comp2025.analysis.passes;

import pt.up.fe.comp.jmm.analysis.table.SymbolTable;
import pt.up.fe.comp.jmm.ast.JmmNode;
import pt.up.fe.comp.jmm.report.Report;
import pt.up.fe.comp.jmm.report.Stage;
import pt.up.fe.comp2025.analysis.AnalysisVisitor;
import pt.up.fe.comp2025.ast.Kind;

/**
 * Verifies the usage of varargs in method parameters, variable declarations, and method return types.
 * Ensures that varargs are only used as the last parameter of a method,
 * and that they cannot be used in variable declarations or as return types.
 */
public class VarargsVerifier extends AnalysisVisitor {

    @Override
    public void buildVisitor() {
        addVisit(Kind.PARAM, this::visitParam);
        addVisit(Kind.VAR_DECL, this::visitVarDecl);
        addVisit(Kind.METHOD_HAS_RETURN, this::visitMethodDecl);
    }

    private Void visitParam(JmmNode param, SymbolTable table) {
        var typeNode = param.getChild(0);
        boolean isVarArgs = Boolean.parseBoolean(typeNode.get("isVarArgs"));

        if (!isVarArgs) return null;

        String method = param.getParent().getParent().get("name");
        var paramList = table.getParameters(method);

        boolean isLast = paramList.get(paramList.size() - 1).getName().equals(param.get("paramName"));
        if (!isLast) {
            addReport(Report.newError(
                    Stage.SEMANTIC,
                    param.getLine(),
                    param.getColumn(),
                    "Vararg must be the last parameter of the method.",
                    null
            ));
        }

        return null;
    }

    private Void visitVarDecl(JmmNode varDecl, SymbolTable table) {
        var typeNode = varDecl.getChild(0);
        boolean isVarArgs = Boolean.parseBoolean(typeNode.get("isVarArgs"));

        if (isVarArgs) {
            addReport(Report.newError(
                    Stage.SEMANTIC,
                    varDecl.getLine(),
                    varDecl.getColumn(),
                    "Variables cannot be declared as varargs.",
                    null
            ));
        }

        return null;
    }

    private Void visitMethodDecl(JmmNode methodDecl, SymbolTable table) {
        if (methodDecl.getNumChildren() == 0) return null;
        var typeNode = methodDecl.getChild(0);
        boolean isVarArgs = Boolean.parseBoolean(typeNode.get("isVarArgs"));

        if (isVarArgs) {
            addReport(Report.newError(
                    Stage.SEMANTIC,
                    methodDecl.getLine(),
                    methodDecl.getColumn(),
                    "Method return type cannot be varargs.",
                    null
            ));
        }

        return null;
    }
}
