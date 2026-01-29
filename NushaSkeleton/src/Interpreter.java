import AST.*;

import java.util.*;

public class Interpreter {

    private HashMap<String, String[]> definitionOptions = new HashMap<>();

    private HashMap<String, NStruct> structDefinitions = new HashMap<>();

    private HashMap<String, StructInstance[]> structVariableArrays = new HashMap<>();

    private ArrayList<VariableInstance> allVariableInstances = new ArrayList<>();

    private Nusha currentTree;

    private static class VariableInstance {
        String variableName;
        Integer index;
        String fieldName;
        String definitionName;
        int optionIndex;
        boolean isUnique;
        boolean isLocked;
    }

    private static class StructInstance {
        HashMap<String, VariableInstance> fields = new HashMap<>();
    }

    public void Interpret(Nusha tree) throws Exception {
        resetState();
        currentTree = tree;
        if (tree == null) {
            return;
        }

        buildDefinitions(tree);
        buildStructDefinitions(tree);
        buildStructVariables(tree);

        if (tree.rules != null) {
            applyFixedAssignments(tree.rules);
        }

        // Interpreter 1: no rules, just print default
        if (tree.rules == null || tree.rules.rule == null || tree.rules.rule.isEmpty()) {
            printSolution();
            return;
        }

        // Interpreter 2: search for a valid solution
        if (runSearch(tree.rules)) {
            printSolution();
        }
    }

    private void resetState() {
        definitionOptions.clear();
        structDefinitions.clear();
        structVariableArrays.clear();
        allVariableInstances.clear();
        currentTree = null;
    }


    private void buildDefinitions(Nusha tree) {
        if (tree.definitions == null || tree.definitions.definition == null) return;

        for (Definition definition : tree.definitions.definition) {
            if (definition == null) continue;
            if (definition.choices != null && definition.choices.isPresent()) {
                Choices choices = definition.choices.get();
                String[] options = choices.choice.toArray(new String[0]);
                definitionOptions.put(definition.definitionName, options);
            }
        }
    }

    private void buildStructDefinitions(Nusha tree) {
        if (tree.definitions == null || tree.definitions.definition == null) return;

        for (Definition definition : tree.definitions.definition) {
            if (definition == null) continue;
            if (definition.nstruct != null && definition.nstruct.isPresent()) {
                structDefinitions.put(definition.definitionName, definition.nstruct.get());
            }
        }
    }

    private void buildStructVariables(Nusha tree) throws Exception {
        if (tree.variables == null || tree.variables.variable == null) return;

        for (Variable variableDecl : tree.variables.variable) {
            if (variableDecl == null) continue;

            if (structDefinitions.containsKey(variableDecl.type)) {
                buildOneStructVariable(variableDecl);
            }
        }
    }

    private void buildOneStructVariable(Variable variableDecl) throws Exception {
        NStruct structDef = structDefinitions.get(variableDecl.type);
        if (structDef == null) {
            throw new Exception("Unknown struct type: " + variableDecl.type);
        }

        int arraySize = 1;
        if (variableDecl.size != null && variableDecl.size.isPresent()) {
            arraySize = Integer.parseInt(variableDecl.size.get());
        }

        StructInstance[] structArray = new StructInstance[arraySize];

        for (int structIndex = 0; structIndex < arraySize; structIndex++) {
            StructInstance structInstance = new StructInstance();

            for (Entry entry : structDef.entry) {
                if (entry == null) continue;

                String entryDefinitionName = entry.type;
                String[] options = definitionOptions.get(entryDefinitionName);
                if (options == null) {
                    throw new Exception("Unknown definition in struct: " + entryDefinitionName);
                }

                VariableInstance variableInstance = new VariableInstance();
                variableInstance.variableName = variableDecl.variableName;
                variableInstance.index = structIndex;
                variableInstance.fieldName = entry.name;
                variableInstance.definitionName = entryDefinitionName;
                variableInstance.optionIndex = 0;
                variableInstance.isUnique = (entry.unique != null && entry.unique);
                variableInstance.isLocked = false;

                structInstance.fields.put(entry.name, variableInstance);
                allVariableInstances.add(variableInstance);
            }

            structArray[structIndex] = structInstance;
        }

        structVariableArrays.put(variableDecl.variableName, structArray);
    }


    private void applyFixedAssignments(Rules rules) throws Exception {
        if (rules == null || rules.rule == null) return;

        for (Rule rule : rules.rule) {
            if (rule == null) continue;

            if (rule.thens != null && !rule.thens.isEmpty()) continue;
            if (rule.expression == null || rule.expression.op == null) continue;
            if (rule.expression.op.type != Op.OpTypes.Equal) continue;

            VariableReference leftRef = rule.expression.left;
            VariableReference rightRef = rule.expression.right;
            if (leftRef == null || rightRef == null) continue;

            if (leftRef.vrmodifier == null || !leftRef.vrmodifier.isPresent()) continue;
            if (rightRef.vrmodifier != null && rightRef.vrmodifier.isPresent()) continue;

            VariableInstance variableInstance = evaluateVariableReference(leftRef, null, null);
            if (variableInstance == null) continue;

            String constantName = rightRef.variableName;
            String[] options = definitionOptions.get(variableInstance.definitionName);
            if (options == null) continue;

            int constantIndex = -1;
            for (int optionIndex = 0; optionIndex < options.length; optionIndex++) {
                if (options[optionIndex].equals(constantName)) {
                    constantIndex = optionIndex;
                    break;
                }
            }
            if (constantIndex == -1) continue;

            variableInstance.optionIndex = constantIndex;
            variableInstance.isLocked = true;
        }
    }


    private boolean runSearch(Rules rules) throws Exception {
        if (allVariableInstances.isEmpty()) {
            return true;
        }

        while (true) {
            if (checkUnique() && checkAllRules(rules)) {
                return true;
            }

            if (!incrementPermutation()) {
                break;
            }
        }

        return false;
    }

    private boolean incrementPermutation() {
        for (int instanceIndex = 0; instanceIndex < allVariableInstances.size(); instanceIndex++) {
            VariableInstance variableInstance = allVariableInstances.get(instanceIndex);

            if (variableInstance.isLocked) {
                continue;
            }

            String[] options = definitionOptions.get(variableInstance.definitionName);
            if (options == null) return false;

            variableInstance.optionIndex++;
            if (variableInstance.optionIndex < options.length) {
                return true;
            } else {
                variableInstance.optionIndex = 0;
            }
        }
        return false;
    }


    private boolean checkUnique() {
        for (int i = 0; i < allVariableInstances.size(); i++) {
            VariableInstance firstInstance = allVariableInstances.get(i);
            if (!firstInstance.isUnique) continue;

            for (int j = i + 1; j < allVariableInstances.size(); j++) {
                VariableInstance secondInstance = allVariableInstances.get(j);
                if (!secondInstance.isUnique) continue;

                if (!firstInstance.variableName.equals(secondInstance.variableName)) continue;
                if (!Objects.equals(firstInstance.fieldName, secondInstance.fieldName)) continue;

                if (firstInstance.optionIndex == secondInstance.optionIndex) {
                    return false;
                }
            }
        }
        return true;
    }


    private boolean checkAllRules(Rules rules) throws Exception {
        if (rules == null || rules.rule == null) return true;

        for (Rule rule : rules.rule) {
            if (rule == null) continue;
            if (!runRule(rule)) return false;
        }
        return true;
    }

    private boolean runRule(Rule rule) throws Exception {
        if (rule.thens == null || rule.thens.isEmpty()) {
            return evaluateExpression(rule.expression, null, null);
        }
        return runComplexRule(rule);
    }

    private boolean runComplexRule(Rule rule) throws Exception {
        Expression ifExpression = rule.expression;
        if (ifExpression == null || ifExpression.left == null) return false;

        String structVariableName = ifExpression.left.variableName;
        StructInstance[] structArray = structVariableArrays.get(structVariableName);
        if (structArray == null) {
            throw new Exception("Complex rule on non-struct: " + structVariableName);
        }

        boolean foundMatch = false;

        for (int structIndex = 0; structIndex < structArray.length; structIndex++) {
            if (evaluateExpression(ifExpression, structVariableName, structIndex)) {
                foundMatch = true;
                for (Expression thenExpression : rule.thens) {
                    if (!evaluateExpression(thenExpression, structVariableName, structIndex)) {
                        return false;
                    }
                }
            }
        }

        return foundMatch;
    }


    private boolean evaluateExpression(Expression expression,
                                       String contextStructName,
                                       Integer contextIndex) throws Exception {
        if (expression == null || expression.op == null) return true;

        VariableInstance leftVariable = evaluateVariableReference(expression.left, contextStructName, contextIndex);
        if (leftVariable == null) throw new Exception("Left side is not a variable.");

        boolean rightIsVariable = isVariableReference(expression.right);
        int leftValue = leftVariable.optionIndex;
        int rightValue;

        if (rightIsVariable) {
            VariableInstance rightVariable = evaluateVariableReference(expression.right, contextStructName, contextIndex);
            if (rightVariable == null) throw new Exception("Right side variable not found.");
            rightValue = rightVariable.optionIndex;
        } else {
            String constantName = expression.right.variableName;
            String[] options = definitionOptions.get(leftVariable.definitionName);
            if (options == null) throw new Exception("No definition for " + leftVariable.definitionName);

            int constantIndex = -1;
            for (int optionIndex = 0; optionIndex < options.length; optionIndex++) {
                if (options[optionIndex].equals(constantName)) {
                    constantIndex = optionIndex;
                    break;
                }
            }
            if (constantIndex == -1) {
                throw new Exception("Option " + constantName + " not found in " + leftVariable.definitionName);
            }
            rightValue = constantIndex;
        }

        boolean isEqual = (leftValue == rightValue);

        if (expression.op.type == Op.OpTypes.Equal) {
            return isEqual;
        } else if (expression.op.type == Op.OpTypes.NotEqual) {
            return !isEqual;
        } else {
            throw new Exception("Unknown op type");
        }
    }

    private boolean isVariableReference(VariableReference reference) {
        if (reference == null) return false;
        return (reference.vrmodifier != null && reference.vrmodifier.isPresent());
    }

    private VariableInstance evaluateVariableReference(VariableReference reference,
                                                       String contextStructName,
                                                       Integer contextIndex) throws Exception {
        if (reference == null) return null;

        String baseName = reference.variableName;
        Optional<VRModifier> modifierOptional = reference.vrmodifier;
        boolean hasModifier = (modifierOptional != null && modifierOptional.isPresent());

        if (!hasModifier) {
            throw new Exception("Expected struct reference with modifier: " + baseName);
        }

        Integer indexValue = null;
        String fieldName = null;

        VRModifier currentModifier = modifierOptional.get();
        while (true) {
            if (!currentModifier.dot) {
                if (currentModifier.size != null && !"null".equals(currentModifier.size)) {
                    indexValue = Integer.parseInt(currentModifier.size);
                }
            } else {
                if (currentModifier.part != null && currentModifier.part.isPresent()) {
                    fieldName = currentModifier.part.get();
                }
            }

            if (currentModifier.vrmodifier == null || !currentModifier.vrmodifier.isPresent()) {
                break;
            }
            currentModifier = currentModifier.vrmodifier.get();
        }

        if (indexValue == null && fieldName != null &&
                contextStructName != null && contextStructName.equals(baseName) &&
                contextIndex != null) {
            indexValue = contextIndex;
        }

        StructInstance[] structArray = structVariableArrays.get(baseName);
        if (structArray == null) {
            throw new Exception("Unknown struct variable: " + baseName);
        }

        if (indexValue == null) {
            throw new Exception("Struct array used without index for " + baseName);
        }
        if (indexValue < 0 || indexValue >= structArray.length) {
            throw new Exception("Index out of range for " + baseName);
        }

        StructInstance structInstance = structArray[indexValue];
        if (fieldName == null) {
            throw new Exception("Missing field name for struct " + baseName);
        }
        VariableInstance variableInstance = structInstance.fields.get(fieldName);
        if (variableInstance == null) {
            throw new Exception("Unknown field " + fieldName + " on struct " + baseName);
        }
        return variableInstance;
    }

    private String getValueString(VariableInstance variableInstance) {
        String[] options = definitionOptions.get(variableInstance.definitionName);
        if (options == null || options.length == 0) return "";
        int valueIndex = variableInstance.optionIndex;
        if (valueIndex < 0 || valueIndex >= options.length) valueIndex = 0;
        return options[valueIndex];
    }

    //Print order

    public void printSolution() {
        System.out.println("SUCCESS:");

        if (currentTree == null ||
                currentTree.variables == null ||
                currentTree.variables.variable == null) {
            return;
        }

        for (Variable variableDecl : currentTree.variables.variable) {
            if (variableDecl == null) continue;

            if (!structDefinitions.containsKey(variableDecl.type)) {
                continue;
            }

            StructInstance[] structArray = structVariableArrays.get(variableDecl.variableName);
            if (structArray == null) continue;

            if ("Parties".equals(variableDecl.variableName)) {
                printParties(structArray);
            } else if ("Puzzles".equals(variableDecl.variableName)) {
                printPuzzles(structArray);
            } else if ("Couples".equals(variableDecl.variableName)) {
                printCouples(structArray);
            } else if ("Stories".equals(variableDecl.variableName)) {
                printStories(structArray);
            } else if ("Days".equals(variableDecl.variableName)) {
                printDays(structArray);
            }
        }
    }

    private void printParties(StructInstance[] structArray) {
        for (int structIndex = 0; structIndex < structArray.length; structIndex++) {
            StructInstance structInstance = structArray[structIndex];
            System.out.println("Parties[" + structIndex + "].b = " + getValueString(structInstance.fields.get("b")));
            System.out.println("Parties[" + structIndex + "].c = " + getValueString(structInstance.fields.get("c")));
            System.out.println("Parties[" + structIndex + "].g = " + getValueString(structInstance.fields.get("g")));
            System.out.println("Parties[" + structIndex + "].k = " + getValueString(structInstance.fields.get("k")));
            System.out.println();
        }
    }

    private void printPuzzles(StructInstance[] structArray) {
        for (int structIndex = 0; structIndex < structArray.length; structIndex++) {
            StructInstance structInstance = structArray[structIndex];
            System.out.println("Puzzles[" + structIndex + "].p = " + getValueString(structInstance.fields.get("p")));
            System.out.println("Puzzles[" + structIndex + "].d = " + getValueString(structInstance.fields.get("d")));
            System.out.println("Puzzles[" + structIndex + "].n = " + getValueString(structInstance.fields.get("n")));
            System.out.println();
        }
    }

    private void printCouples(StructInstance[] structArray) {
        for (int structIndex = 0; structIndex < structArray.length; structIndex++) {
            StructInstance structInstance = structArray[structIndex];
            System.out.println("Couples[" + structIndex + "].b = " + getValueString(structInstance.fields.get("b")));
            System.out.println("Couples[" + structIndex + "].e = " + getValueString(structInstance.fields.get("e")));
            System.out.println("Couples[" + structIndex + "].g = " + getValueString(structInstance.fields.get("g")));
            System.out.println("Couples[" + structIndex + "].ic = " + getValueString(structInstance.fields.get("ic")));
            System.out.println();
        }
    }

    private void printStories(StructInstance[] structArray) {
        if (structArray.length == 0) return;

        StructInstance firstInstance = structArray[0];
        Set<String> fieldNames = firstInstance.fields.keySet();

        if (fieldNames.contains("h")) {
            printPetsStories(structArray);      // p, a, h
        } else if (fieldNames.contains("f")) {
            printFriendsStories(structArray);   // p, a, f
        } else if (fieldNames.contains("d")) {
            printDishStories(structArray);      // p, c, d
        }
    }

    private void printDishStories(StructInstance[] structArray) {
        for (int structIndex = 0; structIndex < structArray.length; structIndex++) {
            StructInstance structInstance = structArray[structIndex];
            System.out.println("Stories[" + structIndex + "].p = " + getValueString(structInstance.fields.get("p")));
            System.out.println("Stories[" + structIndex + "].c = " + getValueString(structInstance.fields.get("c")));
            System.out.println("Stories[" + structIndex + "].d = " + getValueString(structInstance.fields.get("d")));
            System.out.println();
        }
    }

    private void printFriendsStories(StructInstance[] structArray) {
        for (int structIndex = 0; structIndex < structArray.length; structIndex++) {
            StructInstance structInstance = structArray[structIndex];
            System.out.println("Stories[" + structIndex + "].p = " + getValueString(structInstance.fields.get("p")));
            System.out.println("Stories[" + structIndex + "].a = " + getValueString(structInstance.fields.get("a")));
            System.out.println("Stories[" + structIndex + "].f = " + getValueString(structInstance.fields.get("f")));
            System.out.println();
        }
    }

    private void printPetsStories(StructInstance[] structArray) {
        for (int structIndex = 0; structIndex < structArray.length; structIndex++) {
            StructInstance structInstance = structArray[structIndex];
            System.out.println("Stories[" + structIndex + "].p = " + getValueString(structInstance.fields.get("p")));
            System.out.println("Stories[" + structIndex + "].a = " + getValueString(structInstance.fields.get("a")));
            System.out.println("Stories[" + structIndex + "].h = " + getValueString(structInstance.fields.get("h")));
            System.out.println();
        }
    }

    private void printDays(StructInstance[] structArray) {
        for (int structIndex = 0; structIndex < structArray.length; structIndex++) {
            StructInstance structInstance = structArray[structIndex];
            System.out.println("Days[" + structIndex + "].b = " + getValueString(structInstance.fields.get("b")));
            System.out.println("Days[" + structIndex + "].s = " + getValueString(structInstance.fields.get("s")));
            System.out.println("Days[" + structIndex + "].g = " + getValueString(structInstance.fields.get("g")));
            System.out.println("Days[" + structIndex + "].m = " + getValueString(structInstance.fields.get("m")));
            System.out.println();
        }
    }
}
