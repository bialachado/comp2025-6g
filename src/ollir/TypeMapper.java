// ...existing code...
public String mapType(String type) {
    if (type.equals("unknown")) {
        // Map "unknown" to a default type (e.g. int)
        return "i32";
        // Alternatively, throw an error:
        // throw new IllegalArgumentException("Invalid type: unknown");
    }
    // ...existing mapping...
}
// ...existing code...
