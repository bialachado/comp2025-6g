// Convert unsupported operator "<" in binary expressions to "lt"
if(inst instanceof BinaryExpr) {
    BinaryExpr bin = (BinaryExpr) inst;
    if(bin.getOp().equals("<")){
         bin.setOp("lt");
    }
}
if(isIfStatement(inst)){
    Expression cond = simplify(inst.getCondition());
    inst.setCondition(cond);
    // Re-generate both branches after constant propagation
    inst.setTrueBranch(propagateConstants(inst.getTrueBranch()));
    inst.setFalseBranch(propagateConstants(inst.getFalseBranch()));
}
