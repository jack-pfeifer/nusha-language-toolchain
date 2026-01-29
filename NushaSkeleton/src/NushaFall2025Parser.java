import AST.*;
import java.util.LinkedList;
import java.util.Optional;

public class NushaFall2025Parser {

    private TokenManager tokenManager;

    public NushaFall2025Parser() {}

    public Optional<Nusha> Nusha(LinkedList<Token> tokens) throws SyntaxErrorException {
        this.tokenManager = new TokenManager(tokens);
        Nusha root = new Nusha();

        // Set up the main parts of the AST so nothing is null
        if (root.definitions == null) root.definitions = new Definitions();
        if (root.definitions.definition == null) root.definitions.definition = new LinkedList<>();
        if (root.variables == null) root.variables = new Variables();
        if (root.variables.variable == null) root.variables.variable = new LinkedList<>();
        if (root.rules == null) root.rules = new Rules();
        if (root.rules.rule == null) root.rules.rule = new LinkedList<>();

        consumeOptionalNewlines();

        // Parse definitions first (things with { } or [ ] after =)
        while (!tokenManager.isEmpty()) {
            if (!nextIsNonWhitespace(Token.TokenTypes.IDENTIFIER)) break;

            // Check if this looks like a definition
            if (isDefinition()) {
                parseDefinition(root);
                consumeOptionalNewlines();
            } else {
                break; // Stop once we reach something that’s not a definition
            }
        }

        // Parse variable declarations (start with the keyword "var")
        while (!tokenManager.isEmpty() && nextIsNonWhitespace(Token.TokenTypes.VAR)) {
            parseVariableDeclaration(root);
            consumeOptionalNewlines();
        }

        // Parse rules (lines that use => or regular expressions)
        while (!tokenManager.isEmpty() && nextIsNonWhitespace(Token.TokenTypes.IDENTIFIER)) {
            AST.Rule rule = parseRule();
            root.rules.rule.add(rule);
            consumeOptionalNewlines();
        }

        consumeOptionalNewlines();
        return Optional.of(root);
    }

    // Checks if the current part of code looks like a definition
    private boolean isDefinition() {
        int offset = 0;

        // Skip leading identifiers and whitespace
        while (tokenManager.Peek(offset).isPresent()) {
            Token token = tokenManager.Peek(offset).get();
            if (token.Type == Token.TokenTypes.NEWLINE ||
                    token.Type == Token.TokenTypes.INDENT ||
                    token.Type == Token.TokenTypes.DEDENT) {
                offset++;
                continue;
            }
            if (token.Type == Token.TokenTypes.IDENTIFIER) {
                offset++;
                break;
            }
            return false;
        }

        // Look for '='
        while (tokenManager.Peek(offset).isPresent()) {
            Token token = tokenManager.Peek(offset).get();
            if (token.Type == Token.TokenTypes.NEWLINE ||
                    token.Type == Token.TokenTypes.INDENT ||
                    token.Type == Token.TokenTypes.DEDENT) {
                offset++;
                continue;
            }
            if (token.Type == Token.TokenTypes.EQUAL) {
                offset++;
                break;
            }
            return false;
        }

        // After '=', check if there’s a { or [ (used in definitions)
        while (tokenManager.Peek(offset).isPresent()) {
            Token token = tokenManager.Peek(offset).get();
            if (token.Type == Token.TokenTypes.NEWLINE ||
                    token.Type == Token.TokenTypes.INDENT ||
                    token.Type == Token.TokenTypes.DEDENT) {
                offset++;
                continue;
            }
            return token.Type == Token.TokenTypes.LEFTCURLY || token.Type == Token.TokenTypes.LEFTBRACE;
        }

        return false;
    }

    // Parses a single definition line
    private void parseDefinition(Nusha root) throws SyntaxErrorException {
        Token nameToken = require(Token.TokenTypes.IDENTIFIER, "Expected definition name").get();
        require(Token.TokenTypes.EQUAL, "Expected '=' after name");

        Definition defNode = new Definition();
        defNode.definitionName = nameToken.Value.orElse("");

        // Decide if this is a list of choices or a struct
        if (nextIsNonWhitespace(Token.TokenTypes.LEFTCURLY)) {
            defNode.choices = Optional.of(parseChoices());
            if (defNode.choices.get().choice == null)
                defNode.choices.get().choice = new LinkedList<>();
            defNode.nstruct = Optional.of(new NStruct());
            defNode.nstruct.get().entry = new LinkedList<>();
        } else if (nextIsNonWhitespace(Token.TokenTypes.LEFTBRACE)) {
            defNode.nstruct = Optional.of(parseStruct());
            if (defNode.nstruct.get().entry == null)
                defNode.nstruct.get().entry = new LinkedList<>();
            defNode.choices = Optional.of(new Choices());
            defNode.choices.get().choice = new LinkedList<>();
        } else {
            // If format doesn’t match, make empty placeholders
            defNode.choices = Optional.of(new Choices());
            defNode.choices.get().choice = new LinkedList<>();
            defNode.nstruct = Optional.of(new NStruct());
            defNode.nstruct.get().entry = new LinkedList<>();
        }

        root.definitions.definition.add(defNode);
    }

    // Parses a list of choices like {A, B, C}
    private Choices parseChoices() throws SyntaxErrorException {
        Choices node = new Choices();
        if (node.choice == null) node.choice = new LinkedList<>();

        require(Token.TokenTypes.LEFTCURLY, "Expected '{'");
        Token first = require(Token.TokenTypes.IDENTIFIER, "Expected choice").get();
        node.choice.add(first.Value.orElse(""));

        while (nextIsNonWhitespace(Token.TokenTypes.COMMA)) {
            tokenManager.MatchAndRemove(Token.TokenTypes.COMMA);
            Token next = require(Token.TokenTypes.IDENTIFIER, "Expected choice after ','").get();
            node.choice.add(next.Value.orElse(""));
        }

        require(Token.TokenTypes.RIGHTCURLY, "Expected '}'");
        return node;
    }

    // Parses a struct like [unique Type name, Type name]
    private NStruct parseStruct() throws SyntaxErrorException {
        NStruct struct = new NStruct();
        if (struct.entry == null) struct.entry = new LinkedList<>();

        require(Token.TokenTypes.LEFTBRACE, "Expected '['");
        struct.entry.add(parseStructEntry());
        while (nextIsNonWhitespace(Token.TokenTypes.COMMA)) {
            tokenManager.MatchAndRemove(Token.TokenTypes.COMMA);
            struct.entry.add(parseStructEntry());
        }
        require(Token.TokenTypes.RIGHTBRACE, "Expected ']'");
        return struct;
    }

    // Parses one field inside a struct
    private Entry parseStructEntry() throws SyntaxErrorException {
        Entry entry = new Entry();
        entry.unique = nextIsNonWhitespace(Token.TokenTypes.UNIQUE);
        if (entry.unique) tokenManager.MatchAndRemove(Token.TokenTypes.UNIQUE);
        Token type = require(Token.TokenTypes.IDENTIFIER, "Expected type").get();
        Token name = require(Token.TokenTypes.IDENTIFIER, "Expected name").get();
        entry.type = type.Value.orElse("");
        entry.name = name.Value.orElse("");
        return entry;
    }

    // Parses a variable declaration like: var x : Type[4]
    private void parseVariableDeclaration(Nusha root) throws SyntaxErrorException {
        require(Token.TokenTypes.VAR, "Expected 'var'");
        Token name = require(Token.TokenTypes.IDENTIFIER, "Expected variable name").get();
        require(Token.TokenTypes.COLON, "Expected ':'");
        Token type = require(Token.TokenTypes.IDENTIFIER, "Expected type name").get();

        Optional<String> arraySize = Optional.of("0");
        if (tokenManager.MatchAndRemove(Token.TokenTypes.LEFTBRACE).isPresent()) {
            Optional<Token> maybeNumber = tokenManager.MatchAndRemove(Token.TokenTypes.NUMBER);
            if (maybeNumber.isPresent())
                arraySize = Optional.of(maybeNumber.get().Value.orElse("0"));
            require(Token.TokenTypes.RIGHTBRACE, "Expected ']'");
        }

        Variable variable = new Variable();
        variable.variableName = name.Value.orElse("");
        variable.type = type.Value.orElse("");
        variable.size = arraySize;
        root.variables.variable.add(variable);
    }

    // Parses a rule line, which may or may not have a =>
    private AST.Rule parseRule() throws SyntaxErrorException {
        AST.Rule rule = new AST.Rule();
        if (rule.thens == null) rule.thens = new LinkedList<>();

        Expression leftExpression = parseExpression();
        rule.expression = leftExpression;

        // If there’s a =>, parse what comes after it
        if (tokenManager.MatchAndRemove(Token.TokenTypes.YIELDS).isPresent()) {
            consumeOptionalNewlines();

            while (!tokenManager.isEmpty()) {
                consumeOptionalNewlines();
                if (!nextIsNonWhitespace(Token.TokenTypes.IDENTIFIER))
                    break;
                if (lineContainsYields()) break;

                Expression rightExpression = parseExpression();
                rule.thens.add(rightExpression);
            }
        }

        return rule;
    }

    // Parses one expression (like A = B or A != B)
    private Expression parseExpression() throws SyntaxErrorException {
        Expression expression = new Expression();

        VariableReference leftReference = new VariableReference();
        Token baseToken = require(Token.TokenTypes.IDENTIFIER, "Expected variable").get();
        leftReference.variableName = baseToken.Value.orElse("");
        leftReference.vrmodifier = parseModifiers(Optional.empty());
        expression.left = leftReference;

        Optional<Token> operatorToken = tokenManager.MatchAndRemove(Token.TokenTypes.EQUAL);
        if (operatorToken.isEmpty()) operatorToken = tokenManager.MatchAndRemove(Token.TokenTypes.NOTEQUAL);
        if (operatorToken.isEmpty())
            throw new SyntaxErrorException("Expected '=' or '!='",
                    tokenManager.getCurrentLine(), tokenManager.getCurrentColumnNumber());

        Op operator = new Op();
        operator.type = (operatorToken.get().Type == Token.TokenTypes.EQUAL)
                ? Op.OpTypes.Equal : Op.OpTypes.NotEqual;
        expression.op = operator;

        VariableReference rightReference = new VariableReference();
        Token valueToken = require(Token.TokenTypes.IDENTIFIER, "Expected right-hand value").get();
        rightReference.variableName = valueToken.Value.orElse("");
        rightReference.vrmodifier = parseModifiers(Optional.empty());
        expression.right = rightReference;
        return expression;
    }

    // Parses modifiers like [4] or .field and builds the chain
    private Optional<VRModifier> parseModifiers(Optional<VRModifier> existing) throws SyntaxErrorException {
        LinkedList<VRModifier> modifiers = new LinkedList<>();

        while (nextIsNonWhitespace(Token.TokenTypes.LEFTBRACE) || nextIsNonWhitespace(Token.TokenTypes.DOT)) {
            VRModifier modifier = new VRModifier();
            modifier.size = "0";
            modifier.part = Optional.of("");
            modifier.vrmodifier = Optional.empty();

            if (nextIsNonWhitespace(Token.TokenTypes.LEFTBRACE)) {
                tokenManager.MatchAndRemove(Token.TokenTypes.LEFTBRACE);
                String sizeValue = "0";
                Optional<Token> maybeNumber = tokenManager.MatchAndRemove(Token.TokenTypes.NUMBER);
                if (maybeNumber.isPresent()) {
                    String rawValue = maybeNumber.get().Value.orElse("").trim();
                    if (!rawValue.isEmpty()) sizeValue = rawValue;
                }
                modifier.size = sizeValue;
                modifier.dot = false;
                require(Token.TokenTypes.RIGHTBRACE, "Expected ']'");
            } else if (nextIsNonWhitespace(Token.TokenTypes.DOT)) {
                tokenManager.MatchAndRemove(Token.TokenTypes.DOT);
                Token fieldToken = require(Token.TokenTypes.IDENTIFIER, "Expected field after '.'").get();
                modifier.dot = true;
                modifier.part = Optional.of(fieldToken.Value.orElse(""));
            }

            modifiers.add(modifier);
        }

        if (modifiers.isEmpty()) {
            return existing;
        }

        for (int i = modifiers.size() - 1; i > 0; i--) {
            modifiers.get(i - 1).vrmodifier = Optional.of(modifiers.get(i));
        }

        return Optional.of(modifiers.get(0));
    }

    // Returns true if the next non-whitespace token matches a type
    private boolean nextIsNonWhitespace(Token.TokenTypes type) {
        int offset = 0;
        while (true) {
            Optional<Token> token = tokenManager.Peek(offset);
            if (token.isEmpty()) return false;
            Token currentToken = token.get();
            if (currentToken.Type == Token.TokenTypes.NEWLINE ||
                    currentToken.Type == Token.TokenTypes.INDENT ||
                    currentToken.Type == Token.TokenTypes.DEDENT) {
                offset++;
                continue;
            }
            return currentToken.Type == type;
        }
    }

    // Looks ahead to see if a line contains a =>
    private boolean lineContainsYields() {
        for (int i = 0; i < 20 && tokenManager.Peek(i).isPresent(); i++) {
            Token token = tokenManager.Peek(i).get();
            if (token.Type == Token.TokenTypes.YIELDS)
                return true;
            if (token.Type == Token.TokenTypes.NEWLINE)
                break;
        }
        return false;
    }

    // Removes any whitespace tokens
    private void consumeOptionalNewlines() {
        while (tokenManager.MatchAndRemove(Token.TokenTypes.NEWLINE).isPresent() ||
                tokenManager.MatchAndRemove(Token.TokenTypes.INDENT).isPresent() ||
                tokenManager.MatchAndRemove(Token.TokenTypes.DEDENT).isPresent()) {
            // Keep consuming whitespace
        }
    }

    // Makes sure the next token matches what’s expected
    private Optional<Token> require(Token.TokenTypes type, String msg) throws SyntaxErrorException {
        Optional<Token> token = tokenManager.MatchAndRemove(type);
        if (token.isEmpty())
            throw new SyntaxErrorException(msg,
                    tokenManager.getCurrentLine(), tokenManager.getCurrentColumnNumber());
        return token;
    }
}
