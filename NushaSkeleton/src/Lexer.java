import AST.*;
import java.util.LinkedList;
import java.util.HashMap;
import java.util.Map;
import java.util.Optional;
import java.util.Deque;
import java.util.ArrayDeque;

public class Lexer {
    private final TextManager textManager;
    private final Map<String, Token.TokenTypes> keywords;

    // track where we are in the text (start at 0,0)
    private int line = 0;
    private int column = 0;

    // true only at the very start of a line (used for indentation)
    private boolean atLineStart = true;

    private final Deque<Integer> indentStack = new ArrayDeque<>();

    // constructor
    public Lexer(String input) {
        this.textManager = new TextManager(input);
        this.keywords = initKeywords();

        // base indentation starts at 0 spaces
        this.indentStack.push(0);
    }

    private Map<String, Token.TokenTypes> initKeywords() {
        Map<String, Token.TokenTypes> keywordMap = new HashMap<>();
        keywordMap.put("var", Token.TokenTypes.VAR);
        keywordMap.put("unique", Token.TokenTypes.UNIQUE);
        keywordMap.put("yields", Token.TokenTypes.YIELDS);
        return keywordMap;
    }

    // scan all characters into tokens
    public LinkedList<Token> Lex() throws SyntaxErrorException {
        LinkedList<Token> tokens = new LinkedList<>();

        while (!textManager.isAtEnd()) {

            // handle leading spaces/tabs at the start of a line
            if (atLineStart) {
                handleIndentation(tokens);
                if (atLineStart) {
                    continue;
                }
            }

            char character = textManager.PeekCharacter();

            // spaces/tabs/CR don't make their own token
            if (character == ' ' || character == '\t' || character == '\r') {
                take();
                continue;
            }

            // newline makes NEWLINE token
            if (character == '\n') {
                int startLine = line;
                int startColumn = column;
                take(); // updates line/column and sets atLineStart = true
                tokens.add(new Token(Token.TokenTypes.NEWLINE, startLine, startColumn, Optional.empty()));
                continue;
            }

            // number (one or more digits)
            if (Character.isDigit(character)) {
                tokens.add(readNumber());
                continue;
            }

            // word (identifier or keyword)
            if (isWordStart(character)) {
                tokens.add(readWordOrKeyword());
                continue;
            }

            // punctuation/symbols
            if (trySymbol(tokens)) {
                continue;
            }

            take();
        }

        // close open indentation levels with DEDENT
        while (indentStack.size() > 1) { // top is current indent; bottom is 0
            indentStack.pop();
            tokens.add(new Token(Token.TokenTypes.DEDENT, line, 0, Optional.empty()));
        }

        // always end the stream with a NEWLINE
        tokens.add(new Token(Token.TokenTypes.NEWLINE, line, column, Optional.empty()));

        return tokens;
    }

    private boolean isWordStart(char character) {
        return Character.isLetter(character) || character == '_';
    }

    private boolean isWordPart(char character) {
        return Character.isLetterOrDigit(character) || character == '_';
    }

    private Token readWordOrKeyword() {
        int startLine = line;
        int startColumn  = column;

        StringBuilder wordBuilder = new StringBuilder();
        wordBuilder.append(take()); // first character

        while (!textManager.isAtEnd() && isWordPart(textManager.PeekCharacter())) {
            wordBuilder.append(take());
        }

        String word = wordBuilder.toString();
        Token.TokenTypes keywordType = keywords.get(word);
        if (keywordType != null) {
            // keyword doesn’t store text
            return new Token(keywordType, startLine, startColumn, Optional.empty());
        }
        // identifiers keep their text
        return new Token(Token.TokenTypes.IDENTIFIER, startLine, startColumn, Optional.of(word));
    }

    // read one or more digits and make a NUMBER token
    private Token readNumber() {
        int startLine = line;
        int startColumn = column;

        StringBuilder digitsBuilder = new StringBuilder();
        while (!textManager.isAtEnd() && Character.isDigit(textManager.PeekCharacter())) {
            digitsBuilder.append(take());
        }

        String digits = digitsBuilder.toString();
        return new Token(Token.TokenTypes.NUMBER, startLine, startColumn, Optional.of(digits));
    }

    // try to read punctuation/symbols
    private boolean trySymbol(LinkedList<Token> tokens) {
        char currentCharacter = textManager.PeekCharacter();
        int startLine = line;
        int startColumn = column;

        if (currentCharacter == '!' && textManager.PeekCharacter(1) == '=') {
            take();
            take();
            tokens.add(new Token(Token.TokenTypes.NOTEQUAL, startLine, startColumn, Optional.empty()));
            return true;
        }

        // '=>' should be YIELDS
        if (currentCharacter == '=' && textManager.PeekCharacter(1) == '>') {
            take(); // '='
            take(); // '>'
            tokens.add(new Token(Token.TokenTypes.YIELDS, startLine, startColumn, Optional.empty()));
            return true;
        }

        // single-character symbols
        switch (currentCharacter) {
            case '=':
                take();
                tokens.add(new Token(Token.TokenTypes.EQUAL, startLine, startColumn, Optional.empty()));
                return true;
            case '{':
                take();
                tokens.add(new Token(Token.TokenTypes.LEFTCURLY, startLine, startColumn, Optional.empty()));
                return true;
            case '}':
                take();
                tokens.add(new Token(Token.TokenTypes.RIGHTCURLY, startLine, startColumn, Optional.empty()));
                return true;
            case '[': // LEFTBRACE = square bracket
                take();
                tokens.add(new Token(Token.TokenTypes.LEFTBRACE, startLine, startColumn, Optional.empty()));
                return true;
            case ']': // RIGHTBRACE = square bracket
                take();
                tokens.add(new Token(Token.TokenTypes.RIGHTBRACE, startLine, startColumn, Optional.empty()));
                return true;
            case ',':
                take();
                tokens.add(new Token(Token.TokenTypes.COMMA, startLine, startColumn, Optional.empty()));
                return true;
            case ':':
                take();
                tokens.add(new Token(Token.TokenTypes.COLON, startLine, startColumn, Optional.empty()));
                return true;
            case '.':
                take();
                tokens.add(new Token(Token.TokenTypes.DOT, startLine, startColumn, Optional.empty()));
                return true;
            default:
                return false;
        }
    }

    private Token make(Token.TokenTypes type, Optional<String> text) {
        return new Token(type, 0, 0, text);
    }

    // take one character from TextManager and update line/column
    private char take() {
        char character = textManager.GetCharacter();
        if (character == '\n') {
            line++;
            column = 0;
            atLineStart = true;
        } else {
            column++;
        }
        return character;
    }

    // spaces count 1 each, tabs count 4, total must be a multiple of 4 (or syntax error)
    private void handleIndentation(LinkedList<Token> tokens) throws SyntaxErrorException {
        int totalSpaces = 0;
        int startLine = line;
        int startColumn = 0;

        // consume leading spaces, tabs, or carriage returns at the start of a line
        while (!textManager.isAtEnd()) {
            char currentCharacter = textManager.PeekCharacter();

            if (currentCharacter == ' ') {
                take();
                totalSpaces += 1;
                continue;
            }

            if (currentCharacter == '\t') {
                take();
                totalSpaces += 4;
                continue;
            }

            if (currentCharacter == '\r') {
                take();
                continue;
            }

            if (currentCharacter == '\n') {
                take();
                tokens.add(new Token(Token.TokenTypes.NEWLINE, startLine, startColumn, Optional.empty()));
                return;
            }
            
            break;
        }

        // total spaces must be a multiple of 4
        if (totalSpaces % 4 != 0) {
            throw new SyntaxErrorException("Indentation must be a multiple of 4", line, column);
        }

        int currentIndent = indentStack.peek(); // current indent level on the stack

        if (totalSpaces > currentIndent) {
            for (int indentLevel = currentIndent + 4; indentLevel <= totalSpaces; indentLevel += 4) {
                indentStack.push(indentLevel);
                tokens.add(new Token(Token.TokenTypes.INDENT, startLine, startColumn, Optional.empty()));
            }
        } else if (totalSpaces < currentIndent) {
            while (indentStack.peek() > totalSpaces) {
                indentStack.pop();
                tokens.add(new Token(Token.TokenTypes.DEDENT, startLine, startColumn, Optional.empty()));
            }
            // if the new level doesn't match any previous level, it's an error
            if (indentStack.peek() != totalSpaces) {
                throw new SyntaxErrorException("Indentation does not match a prior level", line, column);
            }
        }

        atLineStart = false;
    }
}
