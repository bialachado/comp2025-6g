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
 * Checks calls to undeclared methods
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
        return null;
    }

    private Void visitStaticMethodCall(JmmNode staticCall, SymbolTable table) {
        // Se o nó não tiver atributo 'caller', ignoramos (pode ser outra forma de chamada)
        if (!staticCall.hasAttribute("caller"))
            return null;

        String caller = staticCall.get("caller");
        String methodName = staticCall.get("name");

        // Obtém o tipo da variável referenciada pelo caller
        Type callerType = typeUtils.getVariableType(caller);
        if (callerType == null) {
            // Se a variável não foi declarada, outro pass (por exemplo, UndeclaredVariable) já deve reportar o erro
            return null;
        }

        // Se o tipo do caller for a classe corrente, verificamos se o método existe
        if (callerType.getName().equals(table.getClassName())) {
            if (!table.getMethods().contains(methodName)) {
                String message = String.format("Method '%s' does not exist.", methodName);
                addReport(Report.newError(
                        Stage.SEMANTIC,
                        staticCall.getLine(),
                        staticCall.getColumn(),
                        message,
                        null));
            }
        }
        // Caso o caller seja de uma classe importada, assumimos que a verificação de métodos não é responsabilidade do compilador
        return null;
    }
}