public class TextManager {
    private final String input;
    // current position in the string
    private int position = 0;

    public TextManager(String input) {
        // avoid null input
        this.input = (input == null) ? "" : input;
    }

    // check if it reached the end of the input
    public boolean isAtEnd() {
        return position >= input.length();
    }

    public char PeekCharacter() {
        return isAtEnd() ? '\0' : input.charAt(position);
    }

    public char PeekCharacter(int distance) {
        int index = position + distance;
        return (index < 0 || index >= input.length()) ? '\0' : input.charAt(index);
    }

    // get the current character and move forward
    public char GetCharacter() {
        return isAtEnd() ? '\0' : input.charAt(position++);
    }
}
