package pt.up.fe.comp2025.symboltable;

import pt.up.fe.comp.jmm.analysis.table.Symbol;
import pt.up.fe.comp.jmm.analysis.table.Type;
import pt.up.fe.comp.jmm.ast.JmmNode;
import pt.up.fe.comp.jmm.report.Report;
import pt.up.fe.comp.jmm.report.Stage;
import pt.up.fe.comp2025.ast.Kind;
import pt.up.fe.specs.util.SpecsCheck;

import java.util.ArrayList;
import java.util.HashMap;
import java.util.List;
import java.util.Map;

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
        String superClass = classDecl.hasAttribute("extendsName") ? classDecl.get("extendsName") : "";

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
        List<String> imp = root.getChildren(Kind.IMPORT_DECL).stream()
                .map(importNode -> {
                    StringBuilder sb = new StringBuilder(importNode.get("name"));
                    if (importNode.hasAttribute("values")) {
                        for (String val : importNode.getObjectAsList("values", String.class)) {
                            sb.append(".").append(val);
                        }
                    }
                    return sb.toString();
                })
                .toList();
        return imp;
    }

    /**
     * Obtém os campos (atributos) da classe.
     */
    private List<Symbol> buildFields(JmmNode classDecl) {

        List<Symbol> symbolList = new ArrayList<>();
        for (JmmNode varDeclNode : classDecl.getChildren("VarDecl")) {
            if (varDeclNode.hasAttribute("name")) {

                String varDeclNodeName = varDeclNode.get("name"); // Extrair o nome da variável
                JmmNode varDeclNodeType = varDeclNode.getChild(0); // Extrair o tipo da variável

                Type type = getType(varDeclNodeType); // Obter um tipo com Type
                Symbol symbol = new Symbol(type, varDeclNodeName);
                symbolList.add(symbol);

            }
        }

        return symbolList;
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

            Type returnType = new Type("void", false);
            if (method.getKind().equals(METHOD_HAS_RETURN.toString())) {
                System.out.println("HERE " + method.getKind());
                returnType = getType(method.getChildren().getFirst());
            }
            map.put(methodName, returnType);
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
                    .map(varDecl -> new Symbol(
                            getType(varDecl.getChild(0)),
                            varDecl.get("name")))
                    .toList();
            map.put(name, locals);
        }
        System.out.println("MMMMMMMMMMMMMMMMMM " + map);
        return map;
    }


    /**
     * Obtém a informação de tipo de um nó.
     */
    private Type getType(JmmNode node) {
        String kind = node.getKind();
        String typeName;
        boolean isArray = false;
        switch (kind) {
            case "Int":
                typeName = "int";
                break;
            case "IntArray":
                typeName = "int";
                isArray = true;
                break;
            case "Boolean":
                typeName = "boolean";
                break;
            case "ClassType":
                typeName = node.get("name");
                break;
            default:
                typeName = node.hasAttribute("name") ? node.get("name") : kind;
        }
        return new Type(typeName, isArray);
    }
}
