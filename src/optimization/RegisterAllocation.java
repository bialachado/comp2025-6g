// Preserve each local by using an identity mapping, so no registers are merged.
Map<String, String> newMapping = new HashMap<>();
for(Register reg : registers){
    newMapping.put(reg.getName(), reg.getName());
}
// Update the instructions with the unmodified register mapping
applyRegisterMapping(newMapping);
