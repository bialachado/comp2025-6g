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

import static pt.up.fe.comp2025.ast.Kind.METHOD_DECL;
import static pt.up.fe.comp2025.ast.Kind.VAR_DECL;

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

    /*TODO:
     * FALTA IMPLEMENTAR
     * IMPORTS-> INFORMAÇÕES SOBRE AS CLASSES IMPORTADAS
     * CAMPOS DA CLASSE -> FIELDS DA CLASS
     * HERITAGE -> INFORMAÇÕES SOBRE A SUPERCLASS DE UMA CLASS
     *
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

        // Se não encontrou uma classe, gera erro
        SpecsCheck.checkArgument(classDecl != null, () -> "Esperava-se uma declaração de classe, mas não foi encontrada!");

        // Extrai o nome da classe
        String className = classDecl.get("name");

        // Extrai a superclasse (se presente)
        String superClass = null;

        if (classDecl.hasAttribute("super")) {
            superClass = classDecl.get("super");
            System.out.println("Superclasse encontrada como atributo: " + superClass);
        }

        if (superClass == null) {
            superClass = "UltraSuper";
            System.out.println("Nenhuma superclasse encontrada, usando Object por defeito.");
        }

        System.out.println("Valor final da superclasse: " + superClass);
        JmmSymbolTable symbolTable = new JmmSymbolTable(className);
        if (superClass != null) {
            symbolTable.setSuperClass(superClass);
        }
        // Extrai campos, métodos, parâmetros, variáveis locais e tipos de retorno
        List<Symbol> fields = buildFields(classDecl);
        List<String> methods = buildMethods(classDecl);
        Map<String, Type> returnTypes = buildReturnTypes(classDecl);
        Map<String, List<Symbol>> params = buildParams(classDecl);
        Map<String, List<Symbol>> locals = buildLocals(classDecl);

        imports.forEach(symbolTable::addImport);
        fields.forEach(symbolTable::addField);

        for (String method : methods) {
            symbolTable.addMethod(method, returnTypes.get(method));
            params.getOrDefault(method, new ArrayList<>()).forEach(param -> symbolTable.addParameter(method, param));
            locals.getOrDefault(method, new ArrayList<>()).forEach(local -> symbolTable.addLocalVariable(method, local));
        }

        return symbolTable;
    }

    /**
     * Extrai as declarações de importação da árvore AST
     */
    private List<String> buildImports(JmmNode root) {
        return root.getChildren(Kind.IMPORT_DECL).stream()
                .map(importNode -> importNode.get("name"))
                .toList();
    }

    /**
     * Extrai os campos (atributos) da declaração da classe
     */
    private List<Symbol> buildFields(JmmNode classDecl) {
        return classDecl.getChildren("VarDecl").stream().map(varDecl -> {
            // Verificar se o nó 'VarDecl' contém o atributo 'type'
            if (!varDecl.hasAttribute("type")) {
                System.out.println("VarDecl não tem o atributo 'type': " + varDecl);
                throw new RuntimeException("O nó VarDecl não contém o atributo 'type'");
            }

            // Obter o tipo da variável
            Type type = getType(varDecl);

            // Obter o nome da variável
            String name = varDecl.get("name");

            // Criar e retornar o símbolo para a variável
            return new Symbol(type, name);
        }).toList();
    }

    /**
     * Extrai os nomes dos métodos da declaração da classe
     */
    private List<String> buildMethods(JmmNode classDecl) {
        List<String> methodNames = new ArrayList<>();

        for (var method : classDecl.getChildren(METHOD_DECL)) {
            if (!method.hasAttribute("name")) {
                if (!method.getChildren().isEmpty()) {
                    // Tentamos obter o nome do primeiro filho (caso seja um IDENTIFIER)
                    method.put("name", method.getChild(0).get("name"));
                } else {
                    throw new RuntimeException("O nó MethodDecl não tem o atributo 'name': " + method);
                }
            }
            methodNames.add(method.get("name"));
        }

        return methodNames;
    }

    /**
     * Extrai os tipos de retorno para os métodos
     */
    private Map<String, Type> buildReturnTypes(JmmNode classDecl) {
        Map<String, Type> map = new HashMap<>();

        for (var method : classDecl.getChildren(METHOD_DECL)) {
            // Garantir que o método tem um nome
            if (!method.hasAttribute("name")) {
                throw new RuntimeException("Erro: O nó MethodDecl não contém o atributo 'name'. AST: " + method);
            }

            String methodName = method.get("name");

            // O tipo de retorno é o primeiro filho do MethodDecl
            JmmNode returnTypeNode = method.getChildren().get(0);

            // Certificar-se de que o primeiro filho é um tipo válido
            if (!(returnTypeNode.getKind().equals("IntType") ||
                    returnTypeNode.getKind().equals("Boolean") ||
                    returnTypeNode.getKind().equals("ClassType") ||
                    returnTypeNode.getKind().equals("VoidType"))) {
                throw new RuntimeException("Erro: O método '" + methodName + "' não possui um nó de tipo de retorno válido. Encontrado: " + returnTypeNode);
            }

            // Obter o tipo corretamente
            Type returnType = getType(returnTypeNode);
            map.put(methodName, returnType);
        }

        return map;
    }


    /**
     * Extrai os parâmetros para cada metodo
     */
    private Map<String, List<Symbol>> buildParams(JmmNode classDecl) {
        Map<String, List<Symbol>> map = new HashMap<>();

        for (var method : classDecl.getChildren(METHOD_DECL)) {
            if (!method.hasAttribute("name")) {
                throw new RuntimeException("O nó MethodDecl não tem o atributo 'name': " + method);
            }
            String methodName = method.get("name");

            List<Symbol> parameters = new ArrayList<>();
            List<JmmNode> children = method.getChildren();

            // Os parâmetros começam a partir do índice 1 (índice 0 é o tipo de retorno)
            for (int i = 1; i < children.size(); i++) {
                JmmNode paramNode = children.get(i);

                // Se encontrarmos um nó que não representa um tipo, paramos (chegamos ao corpo do método)
                if (!(paramNode.getKind().equals("IntType") ||
                        paramNode.getKind().equals("Boolean") ||
                        paramNode.getKind().equals("ClassType"))) {
                    break;
                }

                // Obter o tipo do parâmetro
                Type paramType = getType(paramNode);

                // Criar nome do parâmetro (Se a AST não o tiver, geramos um nome temporário)
                String paramName = paramNode.hasAttribute("name") ? paramNode.get("name") : "param" + i;

                // Adicionar à lista de parâmetros
                parameters.add(new Symbol(paramType, paramName));
            }

            // Depuração: Verificar os parâmetros extraídos
            System.out.println("Método: " + methodName + " | Parâmetros extraídos: " + parameters);

            map.put(methodName, parameters);
        }

        return map;
    }


    /**
     * Extrai as variáveis locais para cada metodo
     */
    private Map<String, List<Symbol>> buildLocals(JmmNode classDecl) {
        Map<String, List<Symbol>> map = new HashMap<>();

        for (var method : classDecl.getChildren(METHOD_DECL)) {
            if (!method.hasAttribute("name")) {
                throw new RuntimeException("O nó MethodDecl não tem o atributo 'name': " + method);
            }
            String name = method.get("name");

            List<Symbol> locals = method.getChildren(VAR_DECL).stream()
                    .map(varDecl -> new Symbol(getType(varDecl), varDecl.get("name")))
                    .toList();
            map.put(name, locals);
        }

        return map;
    }


    /**
     * Extrai informações de tipo de um nó
     */
    private Type getType(JmmNode node) {
        String typeName;

        // Verificar se é um tipo primitivo ou uma classe
        switch (node.getKind()) {
            case "IntType":
                typeName = "int";
                break;
            case "Boolean":
                typeName = "boolean";
                break;
            case "ClassType":
                typeName = node.get("name"); // Nome da classe
                break;
            case "VoidType":
                typeName = "void";
                break;
            default:
                throw new RuntimeException("Erro: Tipo desconhecido encontrado no nó " + node.getKind());
        }

        boolean isArray = node.hasAttribute("isArray") && node.get("isArray").equals("true");
        return new Type(typeName, isArray);
    }

}
