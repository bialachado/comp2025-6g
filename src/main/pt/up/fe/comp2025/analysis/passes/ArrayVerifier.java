package pt.up.fe.comp2025.analysis.passes;


import pt.up.fe.comp.jmm.analysis.table.SymbolTable;
import pt.up.fe.comp.jmm.analysis.table.Type;
import pt.up.fe.comp.jmm.ast.JmmNode;
import pt.up.fe.comp.jmm.report.Report;
import pt.up.fe.comp.jmm.report.Stage;
import pt.up.fe.comp2025.analysis.AnalysisVisitor;
import pt.up.fe.comp2025.ast.Kind;
import pt.up.fe.comp2025.ast.TypeUtils;

import java.util.List;
import java.util.Objects;

/*
 * Array cannot be used in arithmetic operations (e.g. array1 + array2 is an error)
 * Array access is done over an array
 * Array access index is an expression of type integer
 */
public class ArrayVerifier extends AnalysisVisitor {


    private String currentMethod;
    private TypeUtils typeUtils;

    @Override
    public void buildVisitor() {

        addVisit(Kind.METHOD_DECL, this::visitMethodDecl);
        addVisit(Kind.ASSIGNMENT, this::verifyAssignment);
        addVisit(Kind.ARRAY_SUBSCRIPT, this::ArrayAccess);
        addVisit(Kind.ARRAY_LITERAL, this::verifyTypeArray);

    }

    private Void visitMethodDecl(JmmNode method, SymbolTable table) {
        currentMethod = method.get("name");
        typeUtils = new TypeUtils(table);
        typeUtils.setCurrentMethod(currentMethod);
        return null;
    }


    private Void verifyTypeArray(JmmNode node, SymbolTable table) {

        List<JmmNode> elements = node.getChildren();

        if (elements.isEmpty()) {
            return null;
        }

        TypeUtils typeUtils = new TypeUtils(table);
        Type firstType = typeUtils.getExprType(elements.get(0));
        String expectedType = firstType.getName();
        for (JmmNode element : elements) {
            Type type = typeUtils.getExprType(element);
            if (!Objects.equals(type.getName(), expectedType)) {
                var message = String.format(
                        "Array contains mixed types. Expected '%s', but found '%s'.", expectedType, type.getName()
                );
                addReport(Report.newError(
                        Stage.SEMANTIC,
                        element.getLine(),
                        element.getColumn(),
                        message,
                        null)
                );
            }
        }
        return null;
    }


    private Void ArrayAccess(JmmNode arrayAccess, SymbolTable table) {

        JmmNode declaredArray = arrayAccess.getChild(0);
        JmmNode arrayExpr = arrayAccess.getChild(1);

        Type indexType = typeUtils.getExprType(arrayExpr);
        Type declaredType;
        if (declaredArray.getKind().equals("VarRefExpr")) {
            declaredType = typeUtils.getVariableType(declaredArray.get("name"));
            if (declaredType == null) {
                declaredType = typeUtils.getExprType(declaredArray);
            }
        } else {
            declaredType = typeUtils.getExprType(declaredArray);
        }

        if (!indexType.getName().equals("int") || indexType.isArray()) {
            var message = String.format(
                    "Array access index must be an integer, got '%s'.", indexType.getName()
            );
            addReport(Report.newError(
                    Stage.SEMANTIC,
                    arrayAccess.getLine(),
                    arrayAccess.getColumn(),
                    message,
                    null)
            );
        }

        if (!declaredType.isArray()) {
            var message = String.format(
                    "Array access '%s' is not an array.", arrayAccess
            );
            addReport(Report.newError(
                    Stage.SEMANTIC,
                    arrayAccess.getLine(),
                    arrayAccess.getColumn(),
                    message,
                    null)
            );
        }

        return null;
    }


    private Void verifyAssignment(JmmNode assignment, SymbolTable table) {

        JmmNode leftSide = assignment.getChild(0);
        JmmNode rightSide = assignment.getChild(1);

        Type leftType = typeUtils.getExprType(leftSide);
        Type rightType = typeUtils.getExprType(rightSide);

        if (!typeUtils.isAssignable(leftType, rightType)) {
            var message = String.format(
                    "'%s' does not have the same type as '%s'.", leftType.getName(), rightType.getName()
            );
            addReport(Report.newError(
                    Stage.SEMANTIC,
                    assignment.getLine(),
                    assignment.getColumn(),
                    message,
                    null)
            );
        }

        return null;
    }
}



