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

/**
 * Constrói a Tabela de Símbolos a partir da AST.
 * Esta classe é responsável por analisar a AST e extrair informações
 * sobre classes, métodos, campos, parâmetros e variáveis locais,
 * além de verificar duplicações e gerar relatórios de erro.
 */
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

        SpecsCheck.checkArgument(classDecl != null, () -> "Esperava-se uma declaração de classe, mas não foi encontrada!");

        String className = classDecl.get("name");

        String superClass = classDecl.hasAttribute("extendsName") ? classDecl.get("extendsName") : "";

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
        Set<String> seen = new HashSet<>();
        List<String> imp = new ArrayList<>();

        for (JmmNode importNode : root.getChildren(Kind.IMPORT_DECL)) {
            StringBuilder sb = new StringBuilder(importNode.get("name"));
            if (importNode.hasAttribute("values")) {
                for (String val : importNode.getObjectAsList("values", String.class)) {
                    sb.append(".").append(val);
                }
            }
            String name = sb.toString();

            if (seen.contains(name)) {
                reports.add(newError(importNode, "Duplicated Import: " + name));
            } else {
                seen.add(name);
                imp.add(name);
            }
        }

        return imp;
    }

    /**
     * Obtém os campos (atributos) da classe.
     */
    private List<Symbol> buildFields(JmmNode classDecl) {
        List<Symbol> symbolList = new ArrayList<>();
        Set<String> seen = new HashSet<>();  // rastreia nomes já adicionados

        for (JmmNode varDeclNode : classDecl.getChildren("VarDecl")) {
            if (varDeclNode.hasAttribute("name")) {
                String varDeclNodeName = varDeclNode.get("name");
                if (seen.contains(varDeclNodeName)) {
                    reports.add(newError(varDeclNode, "Duplicated Field: " + varDeclNodeName));
                    continue;
                }
                seen.add(varDeclNodeName);

                JmmNode varDeclNodeType = varDeclNode.getChild(0);
                Type type = getType(varDeclNodeType);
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
        List<String> methodList = new ArrayList<>();
        Set<String> seen = new HashSet<>();

        for (JmmNode method : classDecl.getChildren(METHOD_DECL)) {
            String name = method.get("name");
            if (seen.contains(name)) {
                reports.add(newError(method, "Duplicated Method: " + name));
            } else {
                seen.add(name);
                methodList.add(name);
            }
        }

        return methodList;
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
        for (JmmNode method : classDecl.getChildren(METHOD_DECL)) {
            String methodName = method.get("name");
            List<Symbol> rawParams = method.getChildren(PARAMS).isEmpty()
                    ? new ArrayList<>()
                    : method.getChildren(PARAMS).get(0).getChildren(PARAM).stream()
                    .map(param -> new Symbol(
                            getType(param.getChild(0)),
                            param.get("paramName")))
                    .toList();

            List<Symbol> filtered = new ArrayList<>();
            Set<String> seenParams = new HashSet<>();
            for (Symbol sym : rawParams) {
                String pName = sym.getName();
                if (seenParams.contains(pName)) {
                    JmmNode node = method.getChildren(PARAMS).get(0).getChildren(PARAM)
                            .stream()
                            .filter(p -> p.get("paramName").equals(pName))
                            .findFirst().orElse(method);
                    reports.add(newError(node, "Duplicated Param in "
                            + methodName + ": " + pName));
                } else {
                    seenParams.add(pName);
                    filtered.add(sym);
                }
            }

            paramsMap.put(methodName, filtered);
        }
        return paramsMap;
    }

    /**
     * Obtém as variáveis locais dos métodos.
     */
    private Map<String, List<Symbol>> buildLocals(JmmNode classDecl) {
        Map<String, List<Symbol>> map = new HashMap<>();
        for (JmmNode method : classDecl.getChildren(METHOD_DECL)) {
            String name = method.get("name");
            List<Symbol> rawLocals = method.getChildren(VAR_DECL).stream()
                    .map(varDecl -> new Symbol(
                            getType(varDecl.getChild(0)),
                            varDecl.get("name")))
                    .toList();

            List<Symbol> filtered = new ArrayList<>();
            Set<String> seenLocals = new HashSet<>();
            for (Symbol sym : rawLocals) {
                String vName = sym.getName();
                if (seenLocals.contains(vName)) {
                    JmmNode node = method.getChildren(VAR_DECL).stream()
                            .filter(v -> v.get("name").equals(vName))
                            .findFirst().orElse(method);
                    reports.add(newError(node, "Duplicated Local in "
                            + name + ": " + vName));
                } else {
                    seenLocals.add(vName);
                    filtered.add(sym);
                }
            }

            map.put(name, filtered);
        }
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
            case "IntArray", "IntVarargs":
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
