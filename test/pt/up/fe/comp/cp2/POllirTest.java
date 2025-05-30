package pt.up.fe.comp.cp2;

import org.junit.Test;
import org.specs.comp.ollir.ClassUnit;
import org.specs.comp.ollir.Method;
import org.specs.comp.ollir.inst.*;
import org.specs.comp.ollir.type.BuiltinKind;
import pt.up.fe.comp.CpUtils;
import pt.up.fe.comp.TestUtils;
import pt.up.fe.comp.jmm.ollir.OllirResult;
import pt.up.fe.specs.util.SpecsIo;

import java.util.Arrays;
import java.util.Collections;
import java.util.HashSet;

import static org.hamcrest.CoreMatchers.hasItem;
import static org.junit.Assert.*;

public class POllirTest {
    private static final String BASE_PATH = "pt/up/fe/comp/cp2/ollir/";

    static OllirResult getOllirResult(String filename) {
        return CpUtils.getOllirResult(SpecsIo.getResource(BASE_PATH + filename), Collections.emptyMap(), false);
    }

    public void compileBasic(ClassUnit classUnit) {
        // Test name of the class and super
        assertEquals("Class name not what was expected", "CompileBasic", classUnit.getClassName());
        assertEquals("Super class name not what was expected", "Quicksort", classUnit.getSuperClass());

        // Test method 1
        Method method1 = classUnit.getMethods().stream()
                .filter(method -> method.getMethodName().equals("method1"))
                .findFirst()
                .orElse(null);

        assertNotNull("Could not find method1", method1);

        var retInst1 = method1.getInstructions().stream()
                .filter(inst -> inst instanceof ReturnInstruction)
                .findFirst();
        assertTrue("Could not find a return instruction in method1", retInst1.isPresent());

        // Test method 2
        Method method2 = classUnit.getMethods().stream()
                .filter(method -> method.getMethodName().equals("method2"))
                .findFirst()
                .orElse(null);

        assertNotNull("Could not find method2'", method2);

        var retInst2 = method2.getInstructions().stream()
                .filter(inst -> inst instanceof ReturnInstruction)
                .findFirst();
        assertTrue("Could not find a return instruction in method2", retInst2.isPresent());
    }

    public void compileBasicWithFields(OllirResult ollirResult) {

        ClassUnit classUnit = ollirResult.getOllirClass();

        // Test name of the class and super
        assertEquals("Class name not what was expected", "CompileBasic", classUnit.getClassName());
        assertEquals("Super class name not what was expected", "Quicksort", classUnit.getSuperClass());

        // Test fields
        assertEquals("Class should have two fields", 2, classUnit.getNumFields());
        var fieldNames = new HashSet<>(Arrays.asList("intField", "boolField"));
        assertThat(fieldNames, hasItem(classUnit.getField(0).getFieldName()));
        assertThat(fieldNames, hasItem(classUnit.getField(1).getFieldName()));

        // Test method 1
        Method method1 = CpUtils.getMethod(ollirResult, "method1");
        assertNotNull("Could not find method1", method1);

        var method1GetField = CpUtils.getInstructions(GetFieldInstruction.class, method1);
        assertTrue("Expected 1 getfield instruction in method1, found " + method1GetField.size(), method1GetField.size() == 1);


        // Test method 2
        var method2 = CpUtils.getMethod(ollirResult, "method2");
        assertNotNull("Could not find method2'", method2);

        var method2GetField = CpUtils.getInstructions(GetFieldInstruction.class, method2);
        assertTrue("Expected 0 getfield instruction in method2, found " + method2GetField.size(), method2GetField.isEmpty());

        var method2PutField = CpUtils.getInstructions(PutFieldInstruction.class, method2);
        assertTrue("Expected 0 putfield instruction in method2, found " + method2PutField.size(), method2PutField.isEmpty());

        // Test method 3
        var method3 = CpUtils.getMethod(ollirResult, "method3");
        assertNotNull("Could not find method3'", method3);

        var method3PutField = CpUtils.getInstructions(PutFieldInstruction.class, method3);
        assertTrue("Expected 1 putfield instruction in method3, found " + method3PutField.size(), method3PutField.size() == 1);
    }

    public void compileArithmetic(ClassUnit classUnit) {
        // Test name of the class
        assertEquals("Class name not what was expected", "CompileArithmetic", classUnit.getClassName());

        // Test foo
        var methodName = "foo";
        Method methodFoo = classUnit.getMethods().stream()
                .filter(method -> method.getMethodName().equals(methodName))
                .findFirst()
                .orElse(null);

        assertNotNull("Could not find method " + methodName, methodFoo);

        var binOpInst = methodFoo.getInstructions().stream()
                .filter(inst -> inst instanceof AssignInstruction)
                .map(instr -> (AssignInstruction) instr)
                .filter(assign -> assign.getRhs() instanceof BinaryOpInstruction)
                .findFirst();

        assertTrue("Could not find a binary op instruction in method " + methodName, binOpInst.isPresent());

        var retInst = methodFoo.getInstructions().stream()
                .filter(inst -> inst instanceof ReturnInstruction)
                .findFirst();
        assertTrue("Could not find a return instruction in method " + methodName, retInst.isPresent());
    }

    public void compileMethodInvocation(ClassUnit classUnit) {
        // Test name of the class
        assertEquals("Class name not what was expected", "CompileMethodInvocation", classUnit.getClassName());

        // Test foo
        var methodName = "foo";
        Method methodFoo = classUnit.getMethods().stream()
                .filter(method -> method.getMethodName().equals(methodName))
                .findFirst()
                .orElse(null);

        assertNotNull("Could not find method " + methodName, methodFoo);

        var callInst = methodFoo.getInstructions().stream()
                .filter(inst -> inst instanceof CallInstruction)
                .map(CallInstruction.class::cast)
                .findFirst();
        assertTrue("Could not find a call instruction in method " + methodName, callInst.isPresent());

        assertEquals("Invocation type not what was expected", InvokeStaticInstruction.class,
                callInst.get().getClass());
    }

    public void compileAssignment(ClassUnit classUnit) {
        // Test name of the class
        assertEquals("Class name not what was expected", "CompileAssignment", classUnit.getClassName());

        // Test foo
        var methodName = "foo";
        Method methodFoo = classUnit.getMethods().stream()
                .filter(method -> method.getMethodName().equals(methodName))
                .findFirst()
                .orElse(null);

        assertNotNull("Could not find method " + methodName, methodFoo);

        var assignInst = methodFoo.getInstructions().stream()
                .filter(inst -> inst instanceof AssignInstruction)
                .map(AssignInstruction.class::cast)
                .findFirst();
        assertTrue("Could not find an assign instruction in method " + methodName, assignInst.isPresent());

        assertEquals("Assignment does not have the expected type", BuiltinKind.INT32, CpUtils.toBuiltinKind(assignInst.get().getTypeOfAssign()));
    }

    /* ********************************************************
     * PERSONAL TESTS
     * ******************************************************** */

    @Test
    public void testSimpleClassToOllir() {
        String code = """
                    class Simple {
                        public int test() {
                            return 0;
                        }
                    }
                """;

        OllirResult result = TestUtils.optimize(TestUtils.analyse(code));

        System.out.println("OLLIR OUTPUT:\n" + result.getOllirCode());

        assert result.getOllirCode().contains(".method public test().i32");
    }


    @Test
    public void testBooleanLiteral() {
        String code = """
                class BoolTest {
                    public boolean foo() {
                        return true;
                    }
                }
                """;

        OllirResult result = TestUtils.optimize(TestUtils.analyse(code));
        System.out.println("OLLIR OUTPUT:\n" + result.getOllirCode());

        assertTrue(result.getOllirCode().contains("ret.bool 1.bool;"));
    }

    @Test
    public void testNegation() {
        String code = """
                class NegTest {
                    public boolean foo() {
                        return !false;
                    }
                }
                """;

        OllirResult result = TestUtils.optimize(TestUtils.analyse(code));
        System.out.println("OLLIR OUTPUT:\n" + result.getOllirCode());

        assertTrue(result.getOllirCode().contains("!.bool"));
    }


    @Test
    public void testArraySubscript() {
        String code = """
                class SubscriptTest {
                    public int foo() {
                        int[] a;
                        a = new int[3];
                        return a[0];
                    }
                }
                """;

        OllirResult result = TestUtils.optimize(TestUtils.analyse(code));
        System.out.println("OLLIR OUTPUT:\n" + result.getOllirCode());

        assertTrue(result.getOllirCode().contains("[0.i32].i32"));
    }

    @Test
    public void testArrayLiteral() {
        String code = """
                class ArrayLitTest {
                    public int[] foo() {
                        return [1, 2, 3];
                    }
                }
                """;

        OllirResult result = TestUtils.optimize(TestUtils.analyse(code));
        System.out.println("OLLIR OUTPUT:\n" + result.getOllirCode());

        assertTrue(result.getOllirCode().contains("new(array, 3.i32).array.i32"));
        assertTrue(result.getOllirCode().contains("[0.i32].i32 :=.i32 1.i32;"));
    }


    @Test
    public void testIfElse() {
        String code = """
                    class IfTest {
                        public int foo() {
                            int a;
                            a = 0;
                            if (1 < 2) {
                                a = 10;
                            } else {
                                a = 20;
                            }
                            return a;
                        }
                    }
                """;

        OllirResult result = TestUtils.optimize(TestUtils.analyse(code));
        System.out.println("OLLIR IF/ELSE:\n" + result.getOllirCode());

        assertTrue(result.getOllirCode().contains("if"));
        assertTrue(result.getOllirCode().contains("goto"));
    }

    @Test
    public void testWhileLoop() {
        String code = """
                    class WhileTest {
                        public int foo() {
                            int i;
                            i = 0;
                            while (i < 3) {
                                i = i + 1;
                            }
                            return i;
                        }
                    }
                """;

        OllirResult result = TestUtils.optimize(TestUtils.analyse(code));
        System.out.println("OLLIR WHILE:\n" + result.getOllirCode());

        assertTrue(result.getOllirCode().contains("Loop"));
        assertTrue(result.getOllirCode().contains("goto"));
    }

    @Test
    public void testInstanceMethodCall() {
        String code = """
                    class CallTest {
                        public int bar() {
                            return 42;
                        }
                
                        public int foo() {
                            return this.bar();
                        }
                    }
                """;

        OllirResult result = TestUtils.optimize(TestUtils.analyse(code));
        System.out.println("OLLIR CALL:\n" + result.getOllirCode());

        assertTrue(result.getOllirCode().contains("invokevirtual(this.CallTest, \"bar\")"));
    }

    @Test
    public void testStaticCall() {
        String code = """
                    class StaticTest {
                        public int value() {
                            return 7;
                        }
                
                        public int run() {
                            return new StaticTest().value();
                        }
                    }
                """;

        OllirResult result = TestUtils.optimize(TestUtils.analyse(code));
        System.out.println("OLLIR INSTANCE CALL:\n" + result.getOllirCode());

        String ollir = result.getOllirCode();
        assertTrue("Esperava uma chamada invokevirtual, mas foi:\n" + ollir, ollir.contains("invokevirtual("));
        assertTrue("Esperava que o método value aparecesse, mas foi:\n" + ollir, ollir.contains(", \"value\""));
    }

    @Test
    public void testFieldPutAndGet() {
        String code = """
                    class TestFields {
                        int x;
                        int y;
                
                        public int setAndGet() {
                            x = 5;
                            y = x + 3;
                            return y;
                        }
                    }
                """;

        OllirResult result = TestUtils.optimize(TestUtils.analyse(code));

        System.out.println("OLLIR OUTPUT:\n" + result.getOllirCode());

        // Verificação direta no código OLLIR
        String ollir = result.getOllirCode();
        assertTrue("OLLIR should contain putfield", ollir.contains("putfield("));
        assertTrue("OLLIR should contain getfield", ollir.contains("getfield("));
    }

    @Test
    public void testFieldReadOnly() {
        String code = """
                    class ReadOnlyField {
                        int x;
                
                        public int getX() {
                            return x;
                        }
                    }
                """;

        OllirResult result = TestUtils.optimize(TestUtils.analyse(code));

        System.out.println("OLLIR OUTPUT:\n" + result.getOllirCode());

        String ollir = result.getOllirCode();
        assertFalse("OLLIR should not contain putfield (no write)", ollir.contains("putfield("));
        assertTrue("OLLIR should contain getfield (read access)", ollir.contains("getfield("));
    }

    @Test
    public void testArrayFieldAccess() {
        String code = """
                    class ArrayField {
                        int[] arr;
                
                        public int getFirst() {
                            return arr[0];
                        }
                    }
                """;

        OllirResult result = TestUtils.optimize(TestUtils.analyse(code));

        System.out.println("OLLIR OUTPUT:\n" + result.getOllirCode());

        String ollir = result.getOllirCode();
        assertTrue("OLLIR should contain getfield for array", ollir.contains("getfield("));
        assertTrue("OLLIR should contain array access", ollir.contains("[0.i32].i32"));
    }

    @Test
    public void testBasicArithmeticOps() {
        String code = """
                    class Arith {
                        public int calc() {
                            int a;
                            int b;
                            a = 10;
                            b = a + 2;
                            b = b - 1;
                            b = b * 3;
                            b = b / 2;
                            return b;
                        }
                    }
                """;

        OllirResult result = TestUtils.optimize(TestUtils.analyse(code));
        String ollir = result.getOllirCode();

        System.out.println("OLLIR OUTPUT:\n" + ollir);

        assertTrue("Should contain +.i32", ollir.contains("+.i32"));
        assertTrue("Should contain -.i32", ollir.contains("-.i32"));
        assertTrue("Should contain *.i32", ollir.contains("*.i32"));
        assertTrue("Should contain /.i32", ollir.contains("/.i32"));
    }

    @Test
    public void testSimpleWhileLoop() {
        String code = """
                    class WhileTest {
                        public int count() {
                            int i;
                            i = 0;
                            while (i < 5) {
                                i = i + 1;
                            }
                            return i;
                        }
                    }
                """;

        OllirResult result = TestUtils.optimize(TestUtils.analyse(code));

        String ollir = result.getOllirCode();
        System.out.println("OLLIR OUTPUT:\n" + ollir);

        assertTrue("Should contain Loop label", ollir.contains("Loop"));
        assertTrue("Should contain goto for loop jump", ollir.contains("goto"));
    }

    @Test
    public void testWhileWithIfInside() {
        String code = """
                    class WhileIf {
                        public int count() {
                            int i;
                            int sum;
                            i = 0;
                            sum = 0;
                            while (i < 10) {
                                if (i < 5)
                                    sum = sum + 1;
                                else
                                    sum = sum + 2;
                                i = i + 1;
                            }
                            return sum;
                        }
                    }
                """;

        OllirResult result = TestUtils.optimize(TestUtils.analyse(code));
        String ollir = result.getOllirCode();

        System.out.println("OLLIR OUTPUT:\n" + ollir);

        assertTrue("Should contain Loop label", ollir.contains("Loop"));
        assertTrue("Should contain if inside loop", ollir.contains("if ("));
        assertTrue("Should contain goto after if branches", ollir.contains("goto"));
    }

    @Test
    public void testWhileWithArrayAccess() {
        String code = """
                    class WhileArray {
                        public int process() {
                            int[] arr;
                            int i;
                            int total;
                            arr = [1, 2, 3, 4, 5];
                            i = 0;
                            total = 0;
                            while (i < 5) {
                                total = total + arr[i];
                                i = i + 1;
                            }
                            return total;
                        }
                    }
                """;

        OllirResult result = TestUtils.optimize(TestUtils.analyse(code));
        String ollir = result.getOllirCode();

        System.out.println("OLLIR OUTPUT:\n" + ollir);

        assertTrue("Should contain Loop label", ollir.contains("Loop"));
        assertTrue("Should contain array access", ollir.contains("["));  // ex: arr[i]
        assertTrue("Should contain arithmetic operation", ollir.contains("+.i32"));
    }

    @Test
    public void testNew() {
        String code = """
                    import X; 
                    import Y;
                
                    class A {
                        public int A() {
                            return 0;
                        }
                
                        public int bar() {
                            return 42;
                        }
                
                        public int foo(int a, int b) {
                            X k;
                            k = new X();
                            k.fi();
                            return a + b;
                        }
                
                        public static void main(String[] args) {
                            A obj;
                            int result;
                            obj = new A();
                            result = obj.foo(obj.bar(), 5);
                        }
                    }
                """;

        OllirResult result = TestUtils.optimize(TestUtils.analyse(code));
        System.out.println("OLLIR OUTPUT:\n" + result.getOllirCode());

        assertTrue(result.getOllirCode().contains("invokevirtual(k.X, \"fi\").V;"));
    }
}
