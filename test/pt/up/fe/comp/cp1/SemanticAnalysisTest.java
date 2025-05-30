package pt.up.fe.comp.cp1;

import org.junit.Test;
import pt.up.fe.comp.TestUtils;
import pt.up.fe.specs.util.SpecsIo;

public class SemanticAnalysisTest {

    @Test
    public void symbolTable() {

        var result = TestUtils.analyse(SpecsIo.getResource("pt/up/fe/comp/cp1/semanticanalysis/SymbolTable.jmm"));
        TestUtils.noErrors(result);
    }

    @Test
    public void varNotDeclared() {
        var result = TestUtils.analyse(SpecsIo.getResource("pt/up/fe/comp/cp1/semanticanalysis/VarNotDeclared.jmm"));
        TestUtils.mustFail(result);
    }

    @Test
    public void classNotImported() {
        var result = TestUtils.analyse(SpecsIo.getResource("pt/up/fe/comp/cp1/semanticanalysis/ClassNotImported.jmm"));
        TestUtils.mustFail(result);
        System.out.println(result.getReports());
    }

    @Test
    public void intPlusObject() {
        var result = TestUtils.analyse(SpecsIo.getResource("pt/up/fe/comp/cp1/semanticanalysis/IntPlusObject.jmm"));
        TestUtils.mustFail(result);
    }

    @Test
    public void boolTimesInt() {
        var result = TestUtils.analyse(SpecsIo.getResource("pt/up/fe/comp/cp1/semanticanalysis/BoolTimesInt.jmm"));
        TestUtils.mustFail(result);
    }

    @Test
    public void arrayPlusInt() {
        var result = TestUtils.analyse(SpecsIo.getResource("pt/up/fe/comp/cp1/semanticanalysis/ArrayPlusInt.jmm"));
        TestUtils.mustFail(result);
    }

    @Test
    public void arrayAccessOnInt() {
        var result = TestUtils.analyse(SpecsIo.getResource("pt/up/fe/comp/cp1/semanticanalysis/ArrayAccessOnInt.jmm"));
        TestUtils.mustFail(result);
    }

    @Test
    public void arrayIndexNotInt() {
        var result = TestUtils.analyse(SpecsIo.getResource("pt/up/fe/comp/cp1/semanticanalysis/ArrayIndexNotInt.jmm"));
        TestUtils.mustFail(result);
    }

    @Test
    public void assignIntToBool() {
        var result = TestUtils.analyse(SpecsIo.getResource("pt/up/fe/comp/cp1/semanticanalysis/AssignIntToBool.jmm"));
        TestUtils.mustFail(result);
    }

    @Test
    public void objectAssignmentFail() {
        var result = TestUtils.analyse(SpecsIo.getResource("pt/up/fe/comp/cp1/semanticanalysis/ObjectAssignmentFail.jmm"));
        //System.out.println(result.getReports());
        TestUtils.mustFail(result);
    }

    @Test
    public void objectAssignmentPassExtends() {
        var result = TestUtils.analyse(SpecsIo.getResource("pt/up/fe/comp/cp1/semanticanalysis/ObjectAssignmentPassExtends.jmm"));
        TestUtils.noErrors(result);
    }

    @Test
    public void objectAssignmentPassImports() {
        var result = TestUtils.analyse(SpecsIo.getResource("pt/up/fe/comp/cp1/semanticanalysis/ObjectAssignmentPassImports.jmm"));
        TestUtils.noErrors(result);
    }

    @Test
    public void intInIfCondition() {
        var result = TestUtils.analyse(SpecsIo.getResource("pt/up/fe/comp/cp1/semanticanalysis/IntInIfCondition.jmm"));
        TestUtils.mustFail(result);
    }

    @Test
    public void arrayInWhileCondition() {
        var result = TestUtils.analyse(SpecsIo.getResource("pt/up/fe/comp/cp1/semanticanalysis/ArrayInWhileCondition.jmm"));
        TestUtils.mustFail(result);
    }

    @Test
    public void callToUndeclaredMethod() {
        var result = TestUtils.analyse(SpecsIo.getResource("pt/up/fe/comp/cp1/semanticanalysis/CallToUndeclaredMethod.jmm"));
        TestUtils.mustFail(result);
    }

    @Test
    public void callToMethodAssumedInExtends() {
        var result = TestUtils
                .analyse(SpecsIo.getResource("pt/up/fe/comp/cp1/semanticanalysis/CallToMethodAssumedInExtends.jmm"));
        TestUtils.noErrors(result);
    }

    @Test
    public void callToMethodAssumedInImport() {
        var result = TestUtils
                .analyse(SpecsIo.getResource("pt/up/fe/comp/cp1/semanticanalysis/CallToMethodAssumedInImport.jmm"));
        TestUtils.noErrors(result);
    }

    @Test
    public void incompatibleArguments() {
        var result = TestUtils
                .analyse(SpecsIo.getResource("pt/up/fe/comp/cp1/semanticanalysis/IncompatibleArguments.jmm"));
        TestUtils.mustFail(result);
        System.out.println(result.getReports());
    }

    @Test
    public void incompatibleReturn() {
        var result = TestUtils
                .analyse(SpecsIo.getResource("pt/up/fe/comp/cp1/semanticanalysis/IncompatibleReturn.jmm"));
        TestUtils.mustFail(result);
        System.out.println(result.getReports());
    }

    @Test
    public void assumeArguments() {
        var result = TestUtils
                .analyse(SpecsIo.getResource("pt/up/fe/comp/cp1/semanticanalysis/AssumeArguments.jmm"));
        TestUtils.noErrors(result);
    }

    @Test
    public void varargs() {
        var result = TestUtils
                .analyse(SpecsIo.getResource("pt/up/fe/comp/cp1/semanticanalysis/Varargs.jmm"));
        TestUtils.noErrors(result);
    }

    @Test
    public void varargsWrong() {
        var result = TestUtils
                .analyse(SpecsIo.getResource("pt/up/fe/comp/cp1/semanticanalysis/VarargsWrong.jmm"));
        TestUtils.mustFail(result);
        System.out.println(result.getReports());
    }

    @Test
    public void arrayInit() {
        var result = TestUtils
                .analyse(SpecsIo.getResource("pt/up/fe/comp/cp1/semanticanalysis/ArrayInit.jmm"));
        TestUtils.noErrors(result);
    }

    @Test
    public void arrayInitWrong1() {
        var result = TestUtils
                .analyse(SpecsIo.getResource("pt/up/fe/comp/cp1/semanticanalysis/ArrayInitWrong1.jmm"));
        TestUtils.mustFail(result);
        System.out.println(result.getReports());
    }

    @Test
    public void arrayInitWrong2() {
        var result = TestUtils
                .analyse(SpecsIo.getResource("pt/up/fe/comp/cp1/semanticanalysis/ArrayInitWrong2.jmm"));
        TestUtils.mustFail(result);
        System.out.println(result.getReports());
    }




    /* ********************************************************
     * PERSONAL TESTS
     * ******************************************************** */

    @Test
    public void intPlusUndeclared() {
        var result = TestUtils.analyse(SpecsIo.getResource("pt/up/fe/comp/cp1/semanticanalysisCustom/IntPlusUndeclared.jmm"));
        TestUtils.mustFail(result);
    }

    @Test
    public void intPlusIntLocal() {
        var result = TestUtils.analyse(SpecsIo.getResource("pt/up/fe/comp/cp1/semanticanalysisCustom/IntPlusIntLocal.jmm"));
        TestUtils.noErrors(result);
    }

    @Test
    public void intPlusIntField() {
        var result = TestUtils.analyse(SpecsIo.getResource("pt/up/fe/comp/cp1/semanticanalysisCustom/IntPlusIntField.jmm"));
        TestUtils.noErrors(result);
    }

    @Test
    public void intPlusIntParam() {
        var result = TestUtils.analyse(SpecsIo.getResource("pt/up/fe/comp/cp1/semanticanalysisCustom/IntPlusIntParam.jmm"));
        TestUtils.noErrors(result);
    }

    @Test
    public void CorrectFunctionCall() {
        var result = TestUtils
                .analyse(SpecsIo.getResource("pt/up/fe/comp/cp1/semanticanalysisCustom/CorrectFunctionCall.jmm"));
    }

    @Test
    public void CorrectMethodCall() {
        var result = TestUtils
                .analyse(SpecsIo.getResource("pt/up/fe/comp/cp1/semanticanalysisCustom/CorrectMethodCall.jmm"));
        TestUtils.noErrors(result);
    }

    @Test
    public void Booleans() {
        var result = TestUtils
                .analyse(SpecsIo.getResource("pt/up/fe/comp/cp1/semanticanalysisCustom/Booleans.jmm"));
        TestUtils.noErrors(result);
    }

    @Test
    public void WrongTypeMethodCall() {
        var result = TestUtils
                .analyse(SpecsIo.getResource("pt/up/fe/comp/cp1/semanticanalysisCustom/WrongTypeMethodCall.jmm"));

        TestUtils.mustFail(result);
        System.out.println(result.getReports());
    }

    @Test
    public void WrongMethodCall() {
        var result = TestUtils
                .analyse(SpecsIo.getResource("pt/up/fe/comp/cp1/semanticanalysisCustom/WrongMethodCall.jmm"));

        TestUtils.mustFail(result);
        System.out.println(result.getReports());
    }

    @Test
    public void InvalidAssignment() {
        var result = TestUtils
                .analyse(SpecsIo.getResource("pt/up/fe/comp/cp1/semanticanalysisCustom/InvalidAssignment.jmm"));
        TestUtils.mustFail(result);
        System.out.println(result.getReports());
    }

    @Test
    public void IfCondition() {
        var result = TestUtils
                .analyse(SpecsIo.getResource("pt/up/fe/comp/cp1/semanticanalysisCustom/IfCondition.jmm"));
        TestUtils.noErrors(result);
    }

    @Test
    public void ImportedStaticMethod() {
        var result = TestUtils
                .analyse(SpecsIo.getResource("pt/up/fe/comp/cp1/semanticanalysisCustom/ImportedStaticMethod.jmm"));
        TestUtils.noErrors(result);
    }

    @Test
    public void LocalObjectDecl() {
        var result = TestUtils
                .analyse(SpecsIo.getResource("pt/up/fe/comp/cp1/semanticanalysisCustom/LocalObjectDecl.jmm"));
        TestUtils.mustFail(result);
    }

    @Test
    public void ThisAssignInCurrentClass() {
        var result = TestUtils
                .analyse(SpecsIo.getResource("pt/up/fe/comp/cp1/semanticanalysisCustom/ThisAssignInCurrentClass.jmm"));
        TestUtils.noErrors(result);
    }

    @Test
    public void ThisAssignInExtendedClass() {
        var result = TestUtils
                .analyse(SpecsIo.getResource("pt/up/fe/comp/cp1/semanticanalysisCustom/ThisAssignInExtendedClass.jmm"));
        TestUtils.noErrors(result);
    }

    @Test
    public void ObjectAssignment() {
        var result = TestUtils
                .analyse(SpecsIo.getResource("pt/up/fe/comp/cp1/semanticanalysisCustom/ObjectAssignment.jmm"));
        TestUtils.noErrors(result);
    }

    @Test
    public void IncorrectObjectAssignment() {
        var result = TestUtils
                .analyse(SpecsIo.getResource("pt/up/fe/comp/cp1/semanticanalysisCustom/IncorrectObjectAssignment.jmm"));
        TestUtils.mustFail(result);
    }

    @Test
    public void GetTypefromParamObject() {
        var result = TestUtils
                .analyse(SpecsIo.getResource("pt/up/fe/comp/cp1/semanticanalysisCustom/GetTypefromParamObject.jmm"));
        TestUtils.noErrors(result);
    }

    @Test
    public void RedeclaredVars() {
        var result = TestUtils
                .analyse(SpecsIo.getResource("pt/up/fe/comp/cp1/semanticanalysisCustom/RedeclaredVars.jmm"));
        TestUtils.mustFail(result);
    }

    @Test
    public void InvalidStmt() {
        var result = TestUtils
                .analyse(SpecsIo.getResource("pt/up/fe/comp/cp1/semanticanalysisCustom/InvalidStmt.jmm"));
        TestUtils.mustFail(result);
    }


    // 1. Erros esperados (mustFail)
    @Test
    public void IntPlusBoolean() {
        var result = TestUtils.analyse(
                SpecsIo.getResource("pt/up/fe/comp/cp1/semanticanalysisCustom/IntPlusBoolean.jmm")
        );
        TestUtils.mustFail(result);
    }

    @Test
    public void ArrayPlusInt() {
        var result = TestUtils.analyse(
                SpecsIo.getResource("pt/up/fe/comp/cp1/semanticanalysisCustom/ArrayPlusInt.jmm")
        );
        TestUtils.mustFail(result);
    }

    @Test
    public void NonArrayAccess() {
        var result = TestUtils.analyse(
                SpecsIo.getResource("pt/up/fe/comp/cp1/semanticanalysisCustom/NonArrayAccess.jmm")
        );
        TestUtils.mustFail(result);
    }

    @Test
    public void ArrayIndexNotInt() {
        var result = TestUtils.analyse(
                SpecsIo.getResource("pt/up/fe/comp/cp1/semanticanalysisCustom/ArrayIndexNotInt.jmm")
        );
        TestUtils.mustFail(result);
    }

    @Test
    public void AssignmentTypeMismatch() {
        var result = TestUtils.analyse(
                SpecsIo.getResource("pt/up/fe/comp/cp1/semanticanalysisCustom/AssignmentTypeMismatch.jmm")
        );
        TestUtils.mustFail(result);
    }

    @Test
    public void NonBooleanCondition() {
        var result = TestUtils.analyse(
                SpecsIo.getResource("pt/up/fe/comp/cp1/semanticanalysisCustom/NonBooleanCondition.jmm")
        );
        TestUtils.mustFail(result);
    }

    @Test
    public void ThisInStaticContext() {
        var result = TestUtils.analyse(
                SpecsIo.getResource("pt/up/fe/comp/cp1/semanticanalysisCustom/ThisInStaticContext.jmm")
        );
        TestUtils.mustFail(result);
    }

    @Test
    public void ReturnVarargsType() {
        var result = TestUtils.analyse(
                SpecsIo.getResource("pt/up/fe/comp/cp1/semanticanalysisCustom/ReturnVarargsType.jmm")
        );
        TestUtils.mustFail(result);
    }

    @Test
    public void ParamVarargsNotLast() {
        var result = TestUtils.analyse(
                SpecsIo.getResource("pt/up/fe/comp/cp1/semanticanalysisCustom/ParamVarargsNotLast.jmm")
        );
        TestUtils.mustFail(result);
    }

    @Test
    public void VarDeclVarargs() {
        var result = TestUtils.analyse(
                SpecsIo.getResource("pt/up/fe/comp/cp1/semanticanalysisCustom/VarDeclVarargs.jmm")
        );
        TestUtils.mustFail(result);
    }

    @Test
    public void ArrayInitWrongType() {
        var result = TestUtils.analyse(
                SpecsIo.getResource("pt/up/fe/comp/cp1/semanticanalysisCustom/ArrayInitWrongType.jmm")
        );
        TestUtils.mustFail(result);
    }

    @Test
    public void ArrayInitInNonArray() {
        var result = TestUtils.analyse(
                SpecsIo.getResource("pt/up/fe/comp/cp1/semanticanalysisCustom/ArrayInitInNonArray.jmm")
        );
        TestUtils.mustFail(result);
    }

    @Test
    public void DuplicateLocalVar() {
        var result = TestUtils.analyse(
                SpecsIo.getResource("pt/up/fe/comp/cp1/semanticanalysisCustom/DuplicateLocalVar.jmm")
        );
        TestUtils.mustFail(result);
    }

    @Test
    public void CallNonexistentMethod() {
        var result = TestUtils.analyse(
                SpecsIo.getResource("pt/up/fe/comp/cp1/semanticanalysisCustom/CallNonexistentMethod.jmm")
        );
        TestUtils.mustFail(result);
    }

    @Test
    public void ImportedChainedCallError() {
        var result = TestUtils.analyse(
                SpecsIo.getResource("pt/up/fe/comp/cp1/semanticanalysisCustom/ImportedChainedCallError.jmm")
        );
        TestUtils.mustFail(result);
    }


    @Test
    public void ThisAsObjectOk() {
        var result = TestUtils.analyse(
                SpecsIo.getResource("pt/up/fe/comp/cp1/semanticanalysisCustom/ThisAsObjectOk.jmm")
        );
        TestUtils.noErrors(result);
    }

    @Test
    public void CallInheritedFromImportedOk() {
        var result = TestUtils.analyse(
                SpecsIo.getResource("pt/up/fe/comp/cp1/semanticanalysisCustom/CallInheritedFromImportedOk.jmm")
        );
        TestUtils.noErrors(result);
    }

    @Test
    public void ImportedStaticCallOk() {
        var result = TestUtils.analyse(
                SpecsIo.getResource("pt/up/fe/comp/cp1/semanticanalysisCustom/ImportedStaticCallOk.jmm")
        );
        TestUtils.noErrors(result);
    }

    @Test
    public void ReturnTypeMismatch() {
        var result = TestUtils.analyse(
                SpecsIo.getResource("pt/up/fe/comp/cp1/semanticanalysisCustom/ReturnTypeMismatch.jmm")
        );
        TestUtils.mustFail(result);
    }

    @Test
    public void validMain_NoInstanceCallsOrFields() {
        var result = TestUtils.analyse(
                SpecsIo.getResource("pt/up/fe/comp/cp1/semanticanalysisCustom/ValidMain.jmm")
        );
        TestUtils.noErrors(result);
    }

    @Test
    public void error_InstanceMethodCallInMain() {
        var result = TestUtils.analyse(
                SpecsIo.getResource("pt/up/fe/comp/cp1/semanticanalysisCustom/InvalidMain_InstanceCall.jmm")
        );
        TestUtils.mustFail(result);
    }

    @Test
    public void error_FieldAccessInMain() {
        var result = TestUtils.analyse(
                SpecsIo.getResource("pt/up/fe/comp/cp1/semanticanalysisCustom/InvalidMain_FieldAccess.jmm")
        );
        TestUtils.mustFail(result);
    }

    @Test
    public void validMain_CallingLengthIsOk() {
        var result = TestUtils.analyse(
                SpecsIo.getResource("pt/up/fe/comp/cp1/semanticanalysisCustom/ValidMain_Length.jmm")
        );
        TestUtils.noErrors(result);
    }

}
