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
public class ClassNotImported extends AnalysisVisitor {

    private String currentClass;

    @Override
    public void buildVisitor() {
        addVisit(Kind.CLASS_DECL, this::visitClassDecl);
        addVisit(Kind.VAR_DECL, this::visitVarDecl);
        addVisit(Kind.METHOD_DECL, this::visitMethodDecl);
        addVisit(Kind.STATIC_METHOD_CALL, this::visitStaticMethodCall);
    }

    private Void visitClassDecl(JmmNode classNode, SymbolTable table) {
        currentClass = classNode.get("name");

        if (!classNode.hasAttribute("extendsName")) return null;

        var superClass = classNode.get("extendsName");

        if (superClass.equals(currentClass)) return null;

        if (table.getImports().stream().anyMatch(imp -> imp.endsWith(superClass))) return null;

        var message = String.format("Class '%s' not imported.", superClass);
        addReport(Report.newError(
                Stage.SEMANTIC,
                classNode.getLine(),
                classNode.getColumn(),
                message,
                null
        ));

        return null;
    }

    private Void visitVarDecl(JmmNode varNode, SymbolTable table) {
        var typeNode = varNode.getChild(0);
        var typeName = typeNode.get("name");
        var isArray = Boolean.parseBoolean(typeNode.get("isArray"));

        if (!isUserDefinedType(typeName, isArray, table)) return null;

        var message = String.format("Class '%s' not imported.", typeName);
        addReport(Report.newError(
                Stage.SEMANTIC,
                varNode.getLine(),
                varNode.getColumn(),
                message,
                null
        ));

        return null;
    }

    private Void visitMethodDecl(JmmNode methodNode, SymbolTable table) {
        if (methodNode.getNumChildren() == 0) {
            return null;
        }

        var returnTypeNode = methodNode.getChild(0);

        if (!Kind.TYPE.check(returnTypeNode)) return null;

        var typeName = returnTypeNode.get("name");
        var isArray = Boolean.parseBoolean(returnTypeNode.get("isArray"));

        if (!isUserDefinedType(typeName, isArray, table)) return null;

        var message = String.format("Class '%s' not imported.", typeName);
        addReport(Report.newError(
                Stage.SEMANTIC,
                methodNode.getLine(),
                methodNode.getColumn(),
                message,
                null
        ));

        return null;
    }


    private Void visitStaticMethodCall(JmmNode staticCall, SymbolTable table) {
        if (!staticCall.hasAttribute("caller"))
            return null;

        String caller = staticCall.get("caller");
        if (caller == null || caller.isEmpty())
            return null;
        if (Character.isLowerCase(caller.charAt(0)))
            return null;
        if (caller.equals(currentClass))
            return null;

        final String finalCaller = caller;
        if (table.getImports().stream().anyMatch(imp -> imp.endsWith(finalCaller)))
            return null;

        String message = String.format("Class '%s' not imported.", caller);
        addReport(Report.newError(
                Stage.SEMANTIC,
                staticCall.getLine(),
                staticCall.getColumn(),
                message,
                null
        ));

        return null;
    }


    private boolean isUserDefinedType(String typeName, boolean isArray, SymbolTable table) {
        if (isArray) return false;

        if (typeName.equals("int") || typeName.equals("boolean") || typeName.equals("String")) return false;
        if (typeName.equals(currentClass)) return false;

        return table.getImports().stream().noneMatch(imp -> imp.equals(typeName) || imp.endsWith("." + typeName));
    }

}
