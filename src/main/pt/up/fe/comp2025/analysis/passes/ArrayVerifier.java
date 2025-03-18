package pt.up.fe.comp2025.analysis.passes;


import pt.up.fe.comp.jmm.analysis.table.SymbolTable;
import pt.up.fe.comp.jmm.analysis.table.Type;
import pt.up.fe.comp.jmm.ast.JmmNode;
import pt.up.fe.comp.jmm.report.Report;
import pt.up.fe.comp.jmm.report.Stage;
import pt.up.fe.comp2025.analysis.AnalysisVisitor;
import pt.up.fe.comp2025.ast.Kind;
import java.util.List;

/*
* Array cannot be used in arithmetic operations (e.g. array1 + array2 is an error)
* Array access is done over an array
* Array access index is an expression of type integer
*/
public class ArrayVerifier extends AnalysisVisitor {

    @Override
    public void buildVisitor() {
        addVisit(Kind.ARRAY_ACCESS, this::visitArrayAccess);
        addVisit(Kind.BINARY_EXPR, this::visitBinaryExpr);
    }

    private Void visitArrayAccess(JmmNode arrayAccess, SymbolTable table) {

        if (arrayAccess.getNumChildren() != 2) return null; // Nós mal formados

        JmmNode arrayExpr = arrayAccess.getJmmChild(0);
        JmmNode indexExpr =arrayAccess.getJmmChild(1);

        Type arrayType = getType(arrayExpr, table);
        Type indexType = getType(indexExpr, table);

        if (!arrayType.isArray()) {
            addReport(newError(arrayAccess,"Array access must be done over an array."));
        }

        if (!indexType.equals(new Type("int", false))) {
            addReport(newError(arrayAccess, "Array access index must be of type integer."));
        }
        return null;
    }

    private Void visitBinaryExpr(JmmNode binaryExpr, SymbolTable table) {
        if (binaryExpr.getNumChildren() != 2) return null; // Nós mal formados

        String operator =binaryExpr.get("op");
        List<String> arithmeticOperators = List.of("+", "-", "*", "/", "%");

        if(!arithmeticOperators.contains(operator)) return null;

        JmmNode leftOperand = binaryExpr.getJmmChild(0);
        JmmNode rightOperand = binaryExpr.getJmmChild(1);

        Type leftType = getType(leftOperand, table);
        Type rightType = getType(rightOperand, table);

        if (leftType.isArray() || rightType.isArray()) {
            addReport(newError(binaryExpr, "Array cannot be used in arithmetic operations."));
        }
        return null;
    }

    private Type getType(JmmNode node, SymbolTable table) {
       if(node.getKind().equals(Kind.INTEGER_LITERAL.getNodeName())){
           return new Type("int", false);
       }
       if(node.getKind().equals(Kind.VAR_REF_EXPR.getNodeName())) {
           String varN = node.get("name");
           for (var m : table.getMethods()) {
               var localVar = table.getLocalVariables(m).stream().filter(v -> v.getName().equals(varN)).findFirst();
               if (localVar.isPresent()) {
                   return localVar.get().getType();
               }
               var param = table.getParameters(m).stream().filter(p -> p.getName().equals(varN)).findFirst();
               if (param.isPresent()) {
                   return param.get().getType();
               }
           }
       }
       return new Type("unknown", false);
   }
}


