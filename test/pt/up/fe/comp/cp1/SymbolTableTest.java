package pt.up.fe.comp.cp1;

import org.junit.Test;
import pt.up.fe.comp.TestUtils;
import pt.up.fe.comp.jmm.analysis.JmmSemanticsResult;
import pt.up.fe.specs.util.SpecsIo;

import java.util.ArrayList;
import java.util.List;

import static org.junit.Assert.assertEquals;

/**
 * Test variable lookup.
 */
public class SymbolTableTest {

    static JmmSemanticsResult getSemanticsResult(String filename) {
        return TestUtils.analyse(SpecsIo.getResource("pt/up/fe/comp/cp1/" + filename));
    }

    static JmmSemanticsResult test(String filename, boolean fail) {
        var semantics = getSemanticsResult(filename);
        if (fail) {
            TestUtils.mustFail(semantics.getReports());
        } else {
            TestUtils.noErrors(semantics.getReports());
        }
        return semantics;
    }


    /**
     * Test if fields are not being accessed from static methods.
     */
    @Test
    public void NumImports() {
        var semantics = test("symboltable/Imports.jmm", false);
        assertEquals(2, semantics.getSymbolTable().getImports().size());
    }

    @Test
    public void ImportsCorrect() {
        var semantics = test("symboltable/Imports.jmm", false);
        List<String> imports = new ArrayList<>();
        imports.add("io");
        imports.add("List");
        assertEquals(imports, semantics.getSymbolTable().getImports());
    }

    @Test
    public void ClassAndSuper() {
        var semantics = test("symboltable/Super.jmm", false);
        assertEquals("Super", semantics.getSymbolTable().getClassName());
        assertEquals("UltraSuper", semantics.getSymbolTable().getSuper());

    }

    @Test
    public void Fields() {
        var semantics = test("symboltable/MethodsAndFields.jmm", false);
        var fields = semantics.getSymbolTable().getFields();
        assertEquals(3, fields.size());
        var checkInt = 0;
        var checkBool = 0;
        var checkObj = 0;

        for (var f : fields) {
            switch (f.getType().getName()) {
                case "MethodsAndFields":
                    checkObj++;
                    break;
                case "boolean":
                    checkBool++;
                    break;
                case "int":
                    checkInt++;
                    break;
            }
        }
        ;
        assertEquals("Field of type int", 1, checkInt);
        assertEquals("Field of type boolean", 1, checkBool);
        assertEquals("Field of type object", 1, checkObj);

    }

    @Test
    public void Methods() {
        var semantics = test("symboltable/MethodsAndFields.jmm", false);
        var st = semantics.getSymbolTable();
        var methods = st.getMethods();
        assertEquals(5, methods.size());
        var checkInt = 0;
        var checkBool = 0;
        var checkObj = 0;
        var checkAll = 0;

        for (var m : methods) {
            var ret = st.getReturnType(m);
            var numParameters = st.getParameters(m).size();
            switch (ret.getName()) {
                case "MethodsAndFields":
                    checkObj++;
                    assertEquals("Method " + m + " parameters", 0, numParameters);
                    break;
                case "boolean":
                    checkBool++;
                    assertEquals("Method " + m + " parameters", 0, numParameters);
                    break;
                case "int":
                    if (ret.isArray()) {
                        checkAll++;
                        assertEquals("Method " + m + " parameters", 3, numParameters);
                    } else {
                        checkInt++;
                        assertEquals("Method " + m + " parameters", 0, numParameters);
                    }
                    break;

            }
        }
        ;
        assertEquals("Method with return type int", 1, checkInt);
        assertEquals("Method with return type boolean", 1, checkBool);
        assertEquals("Method with return type object", 1, checkObj);
        assertEquals("Method with three arguments", 1, checkAll);


    }

    @Test
    public void Parameters() {
        var semantics = test("symboltable/Parameters.jmm", false);
        var st = semantics.getSymbolTable();
        var methods = st.getMethods();
        assertEquals(1, methods.size());

        var parameters = st.getParameters(methods.get(0));
        assertEquals(3, parameters.size());
        assertEquals("Parameter 1", "int", parameters.get(0).getType().getName());
        assertEquals("Parameter 2", "boolean", parameters.get(1).getType().getName());
        assertEquals("Parameter 3", "Parameters", parameters.get(2).getType().getName());
    }

    @Test
    public void LocalsTypes() {
        var semantics = test("symboltable/Locals.jmm", false);
        var locals = semantics.getSymbolTable().getLocalVariables("calculate");
        assertEquals("Expected 4 local variables", 4, locals.size());

        int intCount = 0;
        int boolCount = 0;
        int intArrayCount = 0;
        int stringCount = 0;

        for (var var : locals) {
            var type = var.getType();
            switch (type.getName()) {
                case "int":
                    if (type.isArray()) intArrayCount++;
                    else intCount++;
                    break;
                case "boolean":
                    boolCount++;
                    break;
                case "String":
                    stringCount++;
                    break;
            }
        }

        assertEquals("One int local variable", 1, intCount);
        assertEquals("One boolean local variable", 1, boolCount);
        assertEquals("One int array local variable", 1, intArrayCount);
        assertEquals("One String local variable", 1, stringCount);
    }
    
    @Test
    public void FieldTypes() {
        var semantics = test("symboltable/Fields.jmm", false);
        var fields = semantics.getSymbolTable().getFields();

        assertEquals("Total fields", 6, fields.size());

        int ints = 0, bools = 0, arrays = 0, strings = 0, objs = 0;

        for (var field : fields) {
            var type = field.getType();
            switch (type.getName()) {
                case "int":
                    if (type.isArray()) arrays++;
                    else ints++;
                    break;
                case "boolean":
                    bools++;
                    break;
                case "String":
                    strings++;
                    break;
                case "alpha":
                case "beta":
                    objs++;
                    break;
            }
        }

        assertEquals("int field", 1, ints);
        assertEquals("boolean field", 1, bools);
        assertEquals("int[] field", 1, arrays);
        assertEquals("String field", 1, strings);
        assertEquals("object fields", 2, objs);
    }
}
