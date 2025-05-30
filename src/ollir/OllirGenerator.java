// ...existing code...
if(isNewExpression(exp) && isInComplexContext(exp)){
    // Extract new expression into a temporary variable
    String tempVar = createTemp();
    generateNew(tempVar, exp);
    // Replace the new expression in the complex expression with tempVar
    replaceExpression(exp, tempVar);
} else {
   // ...existing code...
}
// ...existing code...
