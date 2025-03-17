package pt.up.fe.comp2025.symboltable;

import pt.up.fe.comp.jmm.analysis.table.Symbol;
import pt.up.fe.comp.jmm.analysis.table.Type;
import pt.up.fe.comp.jmm.ast.JmmNode;
import pt.up.fe.comp.jmm.report.Report;
import pt.up.fe.comp.jmm.report.Stage;
import pt.up.fe.comp2025.ast.Kind;
import pt.up.fe.specs.util.SpecsCheck;

import java.util.*;

import static pt.up.fe.comp2025.ast.Kind.*;

public class JmmSymbolTableBuilder {

    private List<Report> reports;

    public List<Report> getReports() {
        return reports;
    }

    /**
     * Cria um novo relatório de erro com base num nó da AST.
     */
    private static Report newError(JmmNode node, String message) {
        return Report.newError(
                Stage.SEMANTIC,
                node.getLine(),
                node.getColumn(),
                message,
                null);
    }

    /**
     * Constrói a Tabela de Símbolos a partir da raiz da AST.
     */
    public JmmSymbolTable build(JmmNode root) {
        reports = new ArrayList<>();

        // Extrai as importações
        List<String> imports = buildImports(root);

        // Obtém o nó da declaração da classe
        JmmNode classDecl = null;
        for (JmmNode child : root.getChildren()) {
            if (Kind.CLASS_DECL.check(child)) {
                classDecl = child;
                break;
            }
        }

        // Verifica se a classe foi encontrada na AST
        SpecsCheck.checkArgument(classDecl != null, () -> "Esperava-se uma declaração de classe, mas não foi encontrada!");

        // Obtém o nome da classe
        String className = classDecl.get("name");

        // Obtém a superclasse, se presente
        String superClass = classDecl.hasAttribute("super") ? classDecl.get("super") : "UltraSuper";

        // Inicializa a tabela de símbolos
        JmmSymbolTable symbolTable = new JmmSymbolTable(className);
        symbolTable.setSuperClass(superClass);

        // Preenche a tabela com informações da classe
        List<Symbol> fields = buildFields(classDecl);
        List<String> methods = buildMethods(classDecl);
        Map<String, Type> returnTypes = buildReturnTypes(classDecl);
        Map<String, List<Symbol>> params = buildParams(classDecl);
        Map<String, List<Symbol>> locals = buildLocals(classDecl);

        return new JmmSymbolTable(className, methods, returnTypes, params, locals, imports, superClass, fields);
    }

    /**
     * Obtém as declarações de importação da AST.
     */
    private List<String> buildImports(JmmNode root) {
        return root.getChildren(Kind.IMPORT_DECL).stream()
                .map(importNode -> importNode.get("name"))
                .toList();
    }

    /**
     * Obtém os campos (atributos) da classe.
     */
    private List<Symbol> buildFields(JmmNode classDecl) {
        return classDecl.getChildren("VarDecl").stream().map(varDecl -> {
            Optional<JmmNode> typeNode = varDecl.getChildren("Type").stream().findFirst();
            if (typeNode.isEmpty()) {
                throw new RuntimeException("O nó VarDecl não contém um nó filho 'Type'");
            }
            return new Symbol(getType(typeNode.get()), varDecl.get("name"));
        }).toList();
    }

    /**
     * Obtém os nomes dos métodos da classe.
     */
    private List<String> buildMethods(JmmNode classDecl) {
        return classDecl.getChildren(METHOD_DECL).stream()
                .map(method -> method.get("name"))
                .toList();
    }

    /**
     * Obtém os tipos de retorno dos métodos.
     */
    private Map<String, Type> buildReturnTypes(JmmNode classDecl) {
        Map<String, Type> map = new HashMap<>();
        for (var method : classDecl.getChildren(METHOD_DECL)) {
            String methodName = method.get("name");
            JmmNode returnTypeNode = method.getChildren("Type").stream().findFirst().orElseThrow(() ->
                    new RuntimeException("Erro: O método '" + methodName + "' não possui um nó de tipo de retorno válido."));
            map.put(methodName, getType(returnTypeNode));
        }
        return map;
    }

    /**
     * Obtém os parâmetros dos métodos.
     */
    private Map<String, List<Symbol>> buildParams(JmmNode classDecl) {
        Map<String, List<Symbol>> paramsMap = new HashMap<>();
        for (var method : classDecl.getChildren(METHOD_DECL)) {
            String methodName = method.get("name");
            List<Symbol> parameters = method.getChildren(PARAMS).isEmpty() ?
                    new ArrayList<>() :
                    method.getChildren(PARAMS).get(0).getChildren(PARAM).stream()
                            .map(param -> new Symbol(getType(param.getChild(0)), param.get("paramName")))
                            .toList();
            paramsMap.put(methodName, parameters);
        }
        return paramsMap;
    }

    /**
     * Obtém as variáveis locais dos métodos.
     */
    private Map<String, List<Symbol>> buildLocals(JmmNode classDecl) {
        Map<String, List<Symbol>> map = new HashMap<>();
        for (var method : classDecl.getChildren(METHOD_DECL)) {
            String name = method.get("name");
            List<Symbol> locals = method.getChildren(VAR_DECL).stream()
                    .map(varDecl -> new Symbol(getType(varDecl), varDecl.get("name")))
                    .toList();
            map.put(name, locals);
        }
        return map;
    }

    /**
     * Obtém a informação de tipo de um nó.
     */
    private Type getType(JmmNode node) {
        String typeName = node.hasAttribute("type") ? node.get("type") : node.get("name");
        boolean isArray = node.hasAttribute("isArray") && node.get("isArray").equals("true");
        return new Type(typeName, isArray);
    }
}
