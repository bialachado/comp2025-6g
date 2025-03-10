package pt.up.fe.comp2025.symboltable;

import pt.up.fe.comp.jmm.analysis.table.Symbol;
import pt.up.fe.comp.jmm.analysis.table.Type;

import java.util.ArrayList;
import java.util.HashMap;
import java.util.List;
import java.util.Map;

public class JmmSymbolTable extends AJmmSymbolTable {

    private final String className;
    private String superName = null;
    private final List<Symbol> fields = new ArrayList<>();
    private final List<String> methods = new ArrayList<>();
    private final Map<String, Type> returnTypes = new HashMap<>();
    private final Map<String, List<Symbol>> params = new HashMap<>();
    private final Map<String, List<Symbol>> locals = new HashMap<>();
    private final List<String> imports = new ArrayList<>();

    public JmmSymbolTable(String className) {
        this.className = className;
    }

    @Override
    public List<String> getImports() {
        return new ArrayList<>(imports);
    }

    @Override
    public String getClassName() {
        return className;
    }

    @Override
    public String getSuper() {
        return superName;
    }

    @Override
    public List<Symbol> getFields() {
        return fields;
    }

    @Override
    public List<String> getMethods() {
        return methods;
    }

    @Override
    public Type getReturnType(String methodSignature) {
        return returnTypes.get(methodSignature);
    }

    @Override
    public List<Symbol> getParameters(String methodSignature) {
        return params.getOrDefault(methodSignature, new ArrayList<>());
    }

    @Override
    public List<Symbol> getLocalVariables(String methodSignature) {
        return locals.getOrDefault(methodSignature, new ArrayList<>());
    }

    // --- Preencher a Tabela de Símbolos ---

    /**
     * Adiciona uma declaração de importação
     */
    public void addImport(String importName) {
        if (!imports.contains(importName)) {
            imports.add(importName);
        }
    }

    /**
     * Define o nome da superclasse
     */
    public void setSuperClass(String superName) {
        this.superName = superName;
    }

    /**
     * Adiciona um novo campo à classe
     */
    public void addField(Symbol field) {
        fields.add(field);
    }

    /**
     * Adiciona um método à tabela de símbolos
     */
    public void addMethod(String methodName, Type returnType) {
        if (!methods.contains(methodName)) {
            methods.add(methodName);
        }
        returnTypes.put(methodName, returnType);
    }

    /**
     * Adiciona um parâmetro a um método
     */
    public void addParameter(String methodName, Symbol parameter) {
        params.computeIfAbsent(methodName, k -> new ArrayList<>()).add(parameter);
    }

    /**
     * Adiciona uma variável local a um método
     */
    public void addLocalVariable(String methodName, Symbol localVar) {
        locals.computeIfAbsent(methodName, k -> new ArrayList<>()).add(localVar);
    }

    @Override
    public String toString() {
        return print();
    }
}
