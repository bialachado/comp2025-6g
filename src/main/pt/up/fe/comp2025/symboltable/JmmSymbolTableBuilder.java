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
            String name = method.get("name");

            // Print para debugging
            System.out.println("Método: " + name + ", Filhos: " + method.getChildren());

            if (method.getChildren().isEmpty()) {
                throw new RuntimeException("O método " + name + " não tem filhos, esperado nó de tipo de retorno.");
            }

            JmmNode returnTypeNode = method.getChild(0);

            // Print para ver qual nó estamos a passar para getType()
            System.out.println("Nó de tipo de retorno para o método " + name + ": " + returnTypeNode.getKind());

            Type returnType = getType(returnTypeNode);
            map.put(name, returnType);
        }

        return map;
    }

    /**
     * Extrai os parâmetros para cada método
     */
    private Map<String, List<Symbol>> buildParams(JmmNode classDecl) {
        Map<String, List<Symbol>> map = new HashMap<>();

        for (var method : classDecl.getChildren(METHOD_DECL)) {
            if (!method.hasAttribute("name")) {
                throw new RuntimeException("O nó MethodDecl não tem o atributo 'name': " + method);
            }
            String name = method.get("name");

            List<Symbol> parameters = new ArrayList<>();
            for (var paramNode : method.getChildren(Kind.PARAM)) {
                parameters.add(new Symbol(getType(paramNode), paramNode.get("name")));
            }

            map.put(name, parameters);
        }

        return map;
    }

    /**
     * Extrai as variáveis locais para cada método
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
        if (!node.hasAttribute("type")) {
            throw new RuntimeException("O nó " + node.getKind() + " não contém o atributo 'type'");
        }

        String typeName = node.get("type");
        boolean isArray = node.hasAttribute("isArray") && node.get("isArray").equals("true");
        return new Type(typeName, isArray);
    }
}
