import AST.Token;
import org.junit.jupiter.api.Assertions;
import org.junit.jupiter.api.Test;

import java.util.LinkedList;

public class  MyLexerTests {

    // identifiers should give IDENTIFIER tokens with the right value
    @Test
    public void singleIdentifier() throws SyntaxErrorException {
        var line = "Hello";
        LinkedList<Token> tokens = new Lexer(line).Lex();

        Assertions.assertEquals(1, tokens.size());
        Assertions.assertEquals(Token.TokenTypes.IDENTIFIER, tokens.get(0).Type);
        Assertions.assertEquals("Hello", tokens.get(0).Value.orElseThrow());
    }

    // keywords should only work if all lowercase
    @Test
    public void keywordVar() throws SyntaxErrorException {
        var line = "var Var";
        var tokens = new Lexer(line).Lex();

        Assertions.assertEquals(2, tokens.size());

        Assertions.assertEquals(Token.TokenTypes.VAR, tokens.get(0).Type);
        Assertions.assertTrue(tokens.get(0).Value.isEmpty()); // keyword, no value

        Assertions.assertEquals(Token.TokenTypes.IDENTIFIER, tokens.get(1).Type);
        Assertions.assertEquals("Var", tokens.get(1).Value.orElseThrow()); // mixed case = identifier
    }

    // newline should become a NEWLINE token
    @Test
    public void newlineCreatesToken() throws SyntaxErrorException {
        var line = "x\ny";
        var tokens = new Lexer(line).Lex();

        Assertions.assertEquals(3, tokens.size());
        Assertions.assertEquals(Token.TokenTypes.IDENTIFIER, tokens.get(0).Type);
        Assertions.assertEquals("x", tokens.get(0).Value.orElseThrow());
        Assertions.assertEquals(Token.TokenTypes.NEWLINE, tokens.get(1).Type);
        Assertions.assertEquals(Token.TokenTypes.IDENTIFIER, tokens.get(2).Type);
        Assertions.assertEquals("y", tokens.get(2).Value.orElseThrow());
    }
}
