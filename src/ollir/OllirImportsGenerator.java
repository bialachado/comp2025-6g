// ...existing code...
public String generateImports(){
    StringBuilder imports = new StringBuilder();
    for(String imp : project.getImports()){
         imports.append("import ").append(imp).append(";\n");
    }
    return imports.toString();
}
// ...existing code...
