/**
 * Copyright 2022 SPeCS.
 * <p>
 * Licensed under the Apache License, Version 2.0 (the "License"); you may not use this file except in compliance with
 * the License. You may obtain a copy of the License at
 * <p>
 * http://www.apache.org/licenses/LICENSE-2.0
 * <p>
 * Unless required by applicable law or agreed to in writing, software distributed under the License is distributed on
 * an "AS IS" BASIS, WITHOUT WARRANTIES OR CONDITIONS OF ANY KIND, either express or implied. See the License for the
 * specific language governing permissions and limitations under the License. under the License.
 */

package pt.up.fe.comp.cp1;

import org.junit.Test;
import pt.up.fe.comp.TestUtils;

public class GrammarTest {


    private static final String IMPORT = "importDecl";
    private static final String MAIN_METHOD = "methodDecl";
    private static final String INSTANCE_METHOD = "methodDecl";
    private static final String STATEMENT = "stmt";
    private static final String EXPRESSION = "expr";

    @Test
    public void testImportSingle() {
        TestUtils.parseVerbose("import bar;", IMPORT);
    }

    @Test
    public void testImportMulti() {
        TestUtils.parseVerbose("import bar.foo.a;", IMPORT);
    }

    @Test
    public void testClass() {
        TestUtils.parseVerbose("class Foo extends Bar {}");
    }

    @Test
    public void testVarDecls() {
        TestUtils.parseVerbose("class Foo {int a; int[] b; int c; boolean d; Bar e;}");
    }

    @Test
    public void testVarDeclString() {
        TestUtils.parseVerbose("String aString;", "varDecl");
    }

    @Test
    public void testMainMethodEmpty() {
        TestUtils.parseVerbose("static void main(String[] args) {}", MAIN_METHOD);
    }

    @Test
    public void testInstanceMethodEmpty() {
        TestUtils.parseVerbose("int foo(int anInt, int[] anArray, boolean aBool, String aString) {return a;}",
                INSTANCE_METHOD);
    }

    @Test
    public void testInstanceMethodVarargs() {
        TestUtils.parseVerbose("int foo(int... ints) {return 0;}",
                INSTANCE_METHOD);
    }

    @Test
    public void testStmtScope() {
        TestUtils.parseVerbose("{a; b; c;}", STATEMENT);
    }

    @Test
    public void testStmtEmptyScope() {
        TestUtils.parseVerbose("{}", STATEMENT);
    }

    @Test
    public void testStmtIfElse() {
        TestUtils.parseVerbose("if(a){ifStmt1;ifStmt2;}else{elseStmt1;elseStmt2;}", STATEMENT);
    }

    @Test
    public void testStmtIfElseWithoutBrackets() {
        TestUtils.parseVerbose("if(a)ifStmt;else elseStmt;", STATEMENT);
    }

    @Test
    public void testStmtWhile() {
        TestUtils.parseVerbose("while(a){whileStmt1;whileStmt2;}", STATEMENT);
    }

    @Test
    public void testStmtWhileWithoutBrackets() {
        TestUtils.parseVerbose("while(a)whileStmt1;", STATEMENT);
    }

    @Test
    public void testStmtAssign() {
        TestUtils.parseVerbose("a=b;", STATEMENT);
    }

    @Test
    public void testStmtArrayAssign() {
        TestUtils.parseVerbose("anArray[a]=b;", STATEMENT);
    }

    @Test
    public void testExprTrue() {
        TestUtils.parseVerbose("true", EXPRESSION);
    }

    @Test
    public void testExprFalse() {
        TestUtils.parseVerbose("false", EXPRESSION);
    }

    @Test
    public void testExprThis() {
        TestUtils.parseVerbose("this", EXPRESSION);
    }

    @Test
    public void testExprId() {
        TestUtils.parseVerbose("a", EXPRESSION);
    }

    @Test
    public void testExprIntLiteral() {
        TestUtils.parseVerbose("10", EXPRESSION);
    }

    @Test
    public void testExprParen() {
        TestUtils.parseVerbose("(10)", EXPRESSION);
    }

    @Test
    public void testExprMemberCall() {
        TestUtils.parseVerbose("foo.bar(10, a, true)", EXPRESSION);
    }

    @Test
    public void testExprMemberCallChain() {
        TestUtils.parseVerbose("callee.level1().level2(false, 10).level3(true)", EXPRESSION);
    }

    @Test
    public void testExprLength() {
        TestUtils.parseVerbose("a.length", EXPRESSION);
    }

    @Test
    public void testExprLengthChain() {
        TestUtils.parseVerbose("a.length.length", EXPRESSION);
    }

    @Test
    public void testArrayAccess() {
        TestUtils.parseVerbose("a[10]", EXPRESSION);
    }

    @Test
    public void testArrayAccessChain() {
        TestUtils.parseVerbose("a[10][20]", EXPRESSION);
    }

    @Test
    public void testParenArrayChain() {
        TestUtils.parseVerbose("(a)[10]", EXPRESSION);
    }

    @Test
    public void testCallArrayAccessLengthChain() {
        TestUtils.parseVerbose("callee.foo()[10].length", EXPRESSION);
    }

    @Test
    public void testExprNot() {
        TestUtils.parseVerbose("!true", EXPRESSION);
    }

    @Test
    public void testExprNewArray() {
        TestUtils.parseVerbose("new int[!a]", EXPRESSION);
    }

    @Test
    public void testExprNewClass() {
        TestUtils.parseVerbose("new Foo()", EXPRESSION);
    }

    @Test
    public void testExprMult() {
        TestUtils.parseVerbose("2 * 3", EXPRESSION);
    }

    @Test
    public void testExprDiv() {
        TestUtils.parseVerbose("2 / 3", EXPRESSION);
    }

    @Test
    public void testExprMultChain() {
        TestUtils.parseVerbose("1 * 2 / 3 * 4", EXPRESSION);
    }

    @Test
    public void testExprAdd() {
        TestUtils.parseVerbose("2 + 3", EXPRESSION);
    }

    @Test
    public void testExprSub() {
        TestUtils.parseVerbose("2 - 3", EXPRESSION);
    }

    @Test
    public void testExprAddChain() {
        TestUtils.parseVerbose("1 + 2 - 3 + 4", EXPRESSION);
    }

    @Test
    public void testExprRelational() {
        TestUtils.parseVerbose("1 < 2", EXPRESSION);
    }

    @Test
    public void testExprRelationalChain() {
        TestUtils.parseVerbose("1 < 2 < 3 < 4", EXPRESSION);
    }

    @Test
    public void testExprLogical() {
        TestUtils.parseVerbose("1 && 2", EXPRESSION);
    }

    @Test
    public void testExprLogicalChain() {
        TestUtils.parseVerbose("1 && 2 && 3 && 4", EXPRESSION);
    }

    @Test
    public void testExprChain() {
        TestUtils.parseVerbose("1 && 2 < 3 + 4 - 5 * 6 / 7", EXPRESSION);
    }

    @Test
    public void testExprArrayInit() {
        TestUtils.parseVerbose("[10, 20, 30]", EXPRESSION);
    }



    /* ********************************************************
     * PERSONAL TESTS
     * ******************************************************** */

    @Test
    public void testImportEndsWithDot() {
        try {
            TestUtils.parseVerbose("import foo.;", IMPORT);
            throw new AssertionError("Expected parsing to fail due to trailing dot, but it succeeded.");
        } catch (Exception expected) {
        }
    }

    @Test
    public void testIncompleteImportPath() {
        try {
            TestUtils.parseVerbose("import my.package.name.;", IMPORT);
            throw new AssertionError("Expected parsing to fail due to incomplete import path, but it succeeded.");
        } catch (Exception expected) {
        }
    }

    @Test
    public void testImportWithUnderscore() {
        TestUtils.parseVerbose("import my_package.name1;", "importDecl");
    }

    @Test
    public void testImportMissingDot() {
        try {
            TestUtils.parseVerbose("import a b;", "importDecl");
            throw new AssertionError("Expected parsing to fail due to missing dot.");
        } catch (Exception ignored) {
        }
    }

    @Test
    public void testEmptyClass() {
        TestUtils.parseVerbose("class MyClass {}");
    }

    @Test
    public void testClassWithInvalidExtends() {
        try {
            TestUtils.parseVerbose("class MyClass extends {}", "classDecl");
            throw new AssertionError("Expected parsing to fail due to missing superclass name.");
        } catch (Exception ignored) {
        }
    }

    @Test
    public void testVarDeclWithUnderscore() {
        TestUtils.parseVerbose("boolean _flag123;", "varDecl");
    }

    @Test
    public void testVarDeclMissingSemicolon() {
        try {
            TestUtils.parseVerbose("int x", "varDecl");
            throw new AssertionError("Expected failure due to missing semicolon.");
        } catch (Exception ignored) {
        }
    }

    @Test
    public void testExprChainedCallsWithArrayAccess() {
        TestUtils.parseVerbose("obj.getData()[0].length", "expr");
    }

    @Test
    public void testExprInvalidOperator() {
        try {
            TestUtils.parseVerbose("1 %% 2", "expr");
            throw new AssertionError("Expected failure due to invalid operator.");
        } catch (Exception ignored) {
        }
    }

    @Test
    public void testNestedIfInWhile() {
        TestUtils.parseVerbose("while(cond) if(flag) x = 1; else x = 2;", "stmt");
    }

    @Test
    public void testIfMissingElse() {
        try {
            TestUtils.parseVerbose("if(true) return 1;", "stmt");
            throw new AssertionError("Expected failure due to missing else.");
        } catch (Exception ignored) {
        }
    }

    @Test
    public void testMainMethodWithDifferentArgName() {
        TestUtils.parseVerbose("public static void main(String[] args123) {}", "methodDecl");
    }

    @Test
    public void testFullProgram() {
        String code = """
                import my.package.name;
                import another.one;
                
                class MyClass extends BaseClass {
                    int x;
                    int[] arr;
                    boolean flag;
                    Foo obj;
                
                    public static void main(String[] args) {
                        x = 10;
                        arr[0] = x;
                        while(flag) {
                            obj.doSomething(1, true);
                        }
                    }
                
                    public int computeSum(int a, int[] b, boolean c, String name, int... values) {
                        int result;
                        result = a + b[0];
                        if (c) result = result + 1; else result = result - 1;
                        return result;
                    }
                }
                """;

        TestUtils.parseVerbose(code, "program");
    }

}
