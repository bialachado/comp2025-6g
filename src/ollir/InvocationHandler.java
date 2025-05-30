// ...existing code...
if(method.isStatic()){
    genInvocation("invokestatic", target, params);
} else {
    genInvocation("invokevirtual", target, params);
}
// ...existing code...
