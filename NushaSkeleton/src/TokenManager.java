import AST.Token;
import java.util.LinkedList;
import java.util.Optional;

public class TokenManager {

    private final LinkedList<Token> tokens;

    public TokenManager(LinkedList<Token> tokens) {
        // Avoid null reference problems
        this.tokens = (tokens == null) ? new LinkedList<>() : tokens;
    }

    // Look ahead without consuming any tokens
    public Optional<Token> Peek(int dist) {
        if (dist < 0 || dist >= tokens.size()) return Optional.empty();
        return Optional.of(tokens.get(dist));
    }

    // Consume the next token only if it matches the requested type
    // FIXED: Does NOT skip NEWLINE, INDENT, DEDENT automatically anymore
    public Optional<Token> MatchAndRemove(Token.TokenTypes type) {
        if (tokens.isEmpty()) return Optional.empty();

        Token next = tokens.getFirst();

        // If this is the token we're looking for, consume and return it
        if (next.Type == type) {
            tokens.removeFirst();
            return Optional.of(next);
        }

        // Otherwise, return no match
        return Optional.empty();
    }

    // Take the next token regardless of type
    public Optional<Token> TakeAny() {
        if (tokens.isEmpty()) return Optional.empty();
        return Optional.of(tokens.removeFirst());
    }

    // Return current line number for error messages
    public int getCurrentLine() {
        return tokens.isEmpty() ? 0 : tokens.getFirst().LineNumber;
    }

    // Return current column number for error messages
    public int getCurrentColumnNumber() {
        return tokens.isEmpty() ? 0 : tokens.getFirst().ColumnNumber;
    }

    // Check if there are no tokens left
    public boolean isEmpty() {
        return tokens.isEmpty();
    }
}