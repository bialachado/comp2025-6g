package pt.up.fe.comp2025.symboltable;

import pt.up.fe.comp.jmm.analysis.table.Symbol;
import pt.up.fe.comp.jmm.analysis.table.Type;
import pt.up.fe.comp.jmm.ast.JmmNode;
import pt.up.fe.comp.jmm.report.Report;
import pt.up.fe.comp.jmm.report.Stage;
import pt.up.fe.comp2025.ast.Kind;
import pt.up.fe.comp2025.ast.TypeUtils;
import pt.up.fe.specs.util.SpecsCheck;

import java.util.ArrayList;
import java.util.HashMap;
import java.util.List;
import java.util.Map;

import static pt.up.fe.comp2025.ast.Kind.*;

public class JmmSymbolTableBuilder {

    // In case we want to already check for some semantic errors during symbol table building.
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
//constroi a symbol table
        reports = new ArrayList<>(); //armazena erros semanticos

        // TODO: After your grammar supports more things inside the program (e.g., imports) you will have to change this

       //vamos explorar a Abstract Syntax Tree  AST
        var classDecl = root.getChild(0);  // começamos pela raiz
        SpecsCheck.checkArgument(Kind.CLASS_DECL.check(classDecl), () -> "Expected a class declaration: " + classDecl);
        //se houver uma declaração de class no nó inicial top se não lança exceção
        String className = classDecl.get("name"); //nome da classe

        //se houver se superclasse tira o nome
        String superClass= classDecl.get("superClass", null);

        //guaardar todos os imports

        List<String> imports = new ArrayList<>();




        var methods = buildMethods(classDecl); //tira o nome dos métodos da class(tipo math tem sin cos tan
        var returnTypes = buildReturnTypes(classDecl); // associa cada metodo ao tipo de retorno
        var params = buildParams(classDecl); //lista parametros
        var locals = buildLocals(classDecl);  // associa cada método á lista de variáveis locais

        return new JmmSymbolTable(className, methods, returnTypes, params, locals); //forma uma tabela com todas estas informações
    }


    private Map<String, Type> buildReturnTypes(JmmNode classDecl) {
        Map<String, Type> map = new HashMap<>();

        for (var method : classDecl.getChildren(METHOD_DECL)) {
            var name = method.get("name");
            // TODO: After you add more types besides 'int', you will have to update this
            var returnType = TypeUtils.newIntType();
            map.put(name, returnType);
        }

        return map;
    }


    private Map<String, List<Symbol>> buildParams(JmmNode classDecl) {
        Map<String, List<Symbol>> map = new HashMap<>();

        for (var method : classDecl.getChildren(METHOD_DECL)) {
            var name = method.get("name");
            var params = method.getChildren(PARAM).stream()
                    // TODO: When you support new types, this code has to be updated
                    .map(param -> new Symbol(TypeUtils.newIntType(), param.get("name")))
                    .toList();

            map.put(name, params);
        }

        return map;
    }

    private Map<String, List<Symbol>> buildLocals(JmmNode classDecl) {

        var map = new HashMap<String, List<Symbol>>();

        for (var method : classDecl.getChildren(METHOD_DECL)) {
            var name = method.get("name");
            var locals = method.getChildren(VAR_DECL).stream()
                    // TODO: When you support new types, this code has to be updated
                    .map(varDecl -> new Symbol(TypeUtils.newIntType(), varDecl.get("name")))
                    .toList();


            map.put(name, locals);
        }

        return map;
    }

    private List<String> buildMethods(JmmNode classDecl) {

        var methods = classDecl.getChildren(METHOD_DECL).stream()
                .map(method -> method.get("name"))
                .toList();

        return methods;
    }


}
