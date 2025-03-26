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

/*
 * Array cannot be used in arithmetic operations (e.g. array1 + array2 is an error)
 * Array access is done over an array
 * Array access index is an expression of type integer
*/
public class ArrayVerifier extends AnalysisVisitor {


    private String currentMethod;

    @Override
    public void buildVisitor() {

        addVisit(Kind.METHOD_DECL, this::visitMethodDecl);
        addVisit("ArraySubscript", this::visitArraySubscript);
        addVisit(Kind.EXPR, this::visitArrayAccess);
    }

    private Void visitMethodDecl(JmmNode method, SymbolTable table) {
        currentMethod = method.get("name");
        return null;
    }


    private Void visitArraySubscript(JmmNode arraySubscript, SymbolTable table) {


        if (!table.getLocalVariables(currentMethod)
                .stream()
                .filter(var -> var.getName().equals(arraySubscript.getChild(0).get("value")))
                .map(var -> var.getType().isArray())  // Ensure `map` is used correctly
                .findFirst()
                .orElse(false)) {




            var message = String.format("Variable %s not an array.", arraySubscript);
            addReport(Report.newError(
                    Stage.SEMANTIC,
                    arraySubscript.getLine(),
                    arraySubscript.getColumn(),
                    message,
                    null)
            );

            return null;
        }

        return null;
    }

    private Void visitArrayAccess(JmmNode arrayAccess, SymbolTable table) {
        
        if (arrayAccess.getNumChildren() != 2) return null; // Nós mal formados

        JmmNode left = arrayAccess.getChild(1);
        JmmNode right =arrayAccess.getChild(2);
        TypeUtils typeUtils = new  TypeUtils(table);
        Type leftType = typeUtils.getExprType(left);
        Type rightType = typeUtils.getExprType(right);

        if (leftType.isArray()|| rightType.isArray()) {
            addReport(newError(right, "Array cannot be used in arithmetic operations."));
        }
        return null;
    }
}


