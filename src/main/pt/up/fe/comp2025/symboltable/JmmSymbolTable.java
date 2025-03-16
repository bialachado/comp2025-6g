package pt.up.fe.comp2025.symboltable;

import pt.up.fe.comp.jmm.analysis.table.Symbol;
import pt.up.fe.comp.jmm.analysis.table.Type;

import java.util.ArrayList;
import java.util.HashMap;
import java.util.List;
import java.util.Map;

/**
 * Classe que representa a Tabela de Símbolos de um programa JMM.
 */
public class JmmSymbolTable extends AJmmSymbolTable {

    private String className;                                               // Nome da classe principal
    private String superClass = null;                                       // Nome da superclasse (se existir)
    private List<Symbol> fields = new ArrayList<>();                        // Lista de campos (atributos da classe)
    private List<String> methods = new ArrayList<>();                       // Lista de métodos da classe
    private Map<String, Type> returnTypes = new HashMap<>();                // Mapeamento dos tipos de retorno dos métodos
    private Map<String, List<Symbol>> params = new HashMap<>();             // Mapeamento dos parâmetros de cada método
    private Map<String, List<Symbol>> locals = new HashMap<>();             // Mapeamento das variáveis locais de cada método
    private List<String> imports = new ArrayList<>();                       // Lista de imports utilizados no programa

    /**
     * Construtor que inicializa a tabela de símbolos com o nome da classe.
     */
    public JmmSymbolTable(String className) {
        this.className = className;
    }

    /**
     * Construtor que inicializa a tabela de símbolos com informações detalhadas.
     */
    public JmmSymbolTable(String className,
                          List<String> methods,
                          Map<String, Type> returnTypes,
                          Map<String, List<Symbol>> params,
                          Map<String, List<Symbol>> locals,
                          List<String> imports,
                          String superClass,
                          List<Symbol> fields) {
        this.className = className;
        this.methods = methods;
        this.returnTypes = returnTypes;
        this.params = params;
        this.locals = locals;
        this.imports = imports;
        this.superClass = superClass;
        this.fields = fields;
    }

    // Métodos de acesso às informações da tabela de símbolos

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
        return superClass;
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
    public List<Symbol> getParameters(String methodName) {
        return params.getOrDefault(methodName, new ArrayList<>());
    }

    @Override
    public List<Symbol> getLocalVariables(String methodSignature) {
        return locals.getOrDefault(methodSignature, new ArrayList<>());
    }

    /**
     * Define a superclasse da classe principal.
     */
    public void setSuperClass(String superClass) {
        this.superClass = superClass;
    }

    @Override
    public String toString() {
        return print();
    }
}
