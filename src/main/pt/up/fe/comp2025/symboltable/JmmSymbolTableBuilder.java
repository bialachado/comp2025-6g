package pt.up.fe.comp2025.symboltable;

import pt.up.fe.comp.jmm.analysis.table.Symbol;
import pt.up.fe.comp.jmm.analysis.table.Type;
import pt.up.fe.comp.jmm.ast.JmmNode;
import pt.up.fe.comp.jmm.report.Report;
import pt.up.fe.comp.jmm.report.Stage;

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

    private static Report newError(JmmNode node, String message) {
        return Report.newError(
                Stage.SEMANTIC,
                node.getLine(),
                node.getColumn(),
                message,
                null);
    }

    public JmmSymbolTable build(JmmNode root) {
        reports = new ArrayList<>();

        List<String> imports = buildImports(root);

        JmmNode classDecl = null;
        for (JmmNode child : root.getChildren()) {
            if (CLASS_DECL.check(child)) {
                classDecl = child;
                break;
            }
        }

        if (classDecl == null) {
            throw new IllegalArgumentException("Esperava-se uma declaração de classe, mas não foi encontrada!");
        }

        String className = classDecl.get("name");
        String superClass = classDecl.hasAttribute("extendsName") ? classDecl.get("extendsName") : "";

        List<Symbol> fields = buildFields(classDecl);  // Captura todos os campos
        List<String> methods = buildMethods(classDecl);
        Map<String, Type> returnTypes = buildReturnTypes(classDecl);
        Map<String, List<Symbol>> params = buildParams(classDecl);
        Map<String, List<Symbol>> locals = buildLocals(classDecl);

        return new JmmSymbolTable(className, methods, returnTypes, params, locals, imports, superClass, fields);
    }

    private List<String> buildImports(JmmNode root) {
        List<String> imp = root.getChildren(IMPORT_DECL).stream()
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

    private List<Symbol> buildFields(JmmNode classDecl) {
        List<Symbol> fields = new ArrayList<>();
        for (var fieldNode : classDecl.getChildren(VAR_DECL)) {
            String fieldName = fieldNode.get("name");
            if (fieldNode.getChildren().size() > 0) {
                String fieldType = fieldNode.getChild(0).get("name");

                if (fieldName != null && fieldType != null) {
                    Type type = getType(fieldNode.getChild(0));  // Captura o tipo da variável
                    fields.add(new Symbol(type, fieldName));  // Adiciona o campo à tabela de símbolos
                }
            }
        }
        return fields;
    }

    private List<String> buildMethods(JmmNode classDecl) {
        List<String> methods = new ArrayList<>();
        for (var methodNode : classDecl.getChildren(METHOD_DECL)) {
            String methodName = methodNode.get("name");

            if (methodName != null) {
                methods.add(methodName);
            }
        }
        return methods;
    }

    private Map<String, Type> buildReturnTypes(JmmNode classDecl) {
        Map<String, Type> map = new HashMap<>();
        for (var method : classDecl.getChildren(METHOD_DECL)) {
            String methodName = method.get("name");
            Type returnType = new Type("void", false);

            if (METHOD_HAS_RETURN.check(method)) {
                returnType = getType(method.getChildren().getFirst());
            }
            map.put(methodName, returnType);
        }
        return map;
    }

    private Map<String, List<Symbol>> buildParams(JmmNode classDecl) {
        Map<String, List<Symbol>> paramsMap = new HashMap<>();
        for (var method : classDecl.getChildren(METHOD_DECL)) {
            String methodName = method.get("name");

            List<Symbol> parameters = new ArrayList<>();

            for (JmmNode methodParamNode : method.getChildren("MethodParams")) {
                for (JmmNode paramNode : methodParamNode.getChildren("Param")) {
                    String paramName = paramNode.get("paramName");
                    Type paramType = getType(paramNode.getChild(0));  // Atribui o tipo ao parâmetro
                    parameters.add(new Symbol(paramType, paramName));
                }
            }

            paramsMap.put(methodName, parameters);
        }
        return paramsMap;
    }

    private Map<String, List<Symbol>> buildLocals(JmmNode classDecl) {
        Map<String, List<Symbol>> map = new HashMap<>();
        for (var method : classDecl.getChildren(METHOD_DECL)) {
            String name = method.get("name");
            List<Symbol> locals = method.getChildren(VAR_DECL).stream()
                    .map(varDecl -> new Symbol(
                            getType(varDecl.getChild(0)),  // Identifica o tipo de cada variável local
                            varDecl.get("name")))
                    .toList();
            map.put(name, locals);
        }
        return map;
    }

    private Type getType(JmmNode node) {
        String kind = node.getKind();
        String typeName;
        boolean isArray = false;
        boolean isVarArgs = false;

        switch (kind) {
            case "Int":
                typeName = "int";
                break;
            case "IntArray":
                typeName = "int";
                isArray = true;
                break;
            case "IntVarargs":
                typeName = "int";
                isArray = true;
                isVarArgs = true;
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
