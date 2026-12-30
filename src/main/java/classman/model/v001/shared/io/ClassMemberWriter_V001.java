package classman.model.v001.shared.io;

import classman.model.v001.shared.AbstractMemberModel_V001;
import classman.model.v001.shared.AttributeModel_V001;
import classman.model.v001.shared.InfoModel_V001;
import classman.model.v001.shared.MethodModel_V001;
import org.antlr.v4.runtime.CharStream;
import org.antlr.v4.runtime.CharStreams;
import org.antlr.v4.runtime.Lexer;
import org.antlr.v4.runtime.Token;
import org.antlr.v4.runtime.Vocabulary;

import java.util.ArrayList;
import java.util.HashSet;
import java.util.List;
import java.util.Set;
import java.util.function.Function;

import static classman.model.v001.shared.io.SourceText_V001.appendChange;
import static classman.model.v001.shared.io.SourceText_V001.appendId;
import static classman.model.v001.shared.io.SourceText_V001.appendTextChange;
import static classman.model.v001.shared.io.SourceText_V001.isPlainName;
import static classman.model.v001.shared.io.SourceText_V001.quoted;
import static classman.model.v001.shared.io.SourceText_V001.word;

/**
 * Writes the lines of the members of a class and the names of classes in the text of a grammar which spells them as
 * ClassDiagram_V001.g4 does: the class diagram and the model file. What is a keyword, and so has to be quoted as a
 * name, is found in the lexer of the grammar.
 */
public class ClassMemberWriter_V001 {
    /** The word which says that a diagram hides a member, written behind it. */
    private static final String HIDDEN_MARK = "(hidden)";

    private final Function<CharStream, Lexer> lexerFactory;
    private final Vocabulary vocabulary;
    private final Set<Integer> keywordTypes = new HashSet<>();
    private final Set<String> keywords = new HashSet<>();

    /** @param lexerFactory makes the lexer of the grammar which the text is written for */
    public ClassMemberWriter_V001(Function<CharStream, Lexer> lexerFactory) {
        this.lexerFactory = lexerFactory;
        this.vocabulary = lexerFactory.apply(CharStreams.fromString("")).getVocabulary();
        for (int type = 1; type <= vocabulary.getMaxTokenType(); type++) {
            String literal = vocabulary.getLiteralName(type);
            if (literal != null && literal.matches("'[a-z]+'")) {
                keywordTypes.add(type);
                keywords.add(literal.substring(1, literal.length() - 1));
            }
        }
    }

    /** A class or diagram name: quoted if it has special characters or is a keyword. An attribute name or type,
     * tagged value key or value is written with {@code SourceText_V001.word}: keywords are fine there. */
    public String name(String name) {
        return isPlainName(name) && !keywords.contains(name) ? name : quoted(name);
    }

    public String attribute(AttributeModel_V001 attribute) {
        if (attribute.hiddenMarker) {
            return "...";
        }
        return memberLine(attribute, name(attribute.name, false), "");
    }

    public String method(MethodModel_V001 method) {
        return memberLine(method, name(method.name, true), parameters(method.parameters));
    }

    /** A name which the grammar takes for the start of a mark if parentheses follow it is quoted for a method. */
    private String name(String name, boolean isMethod) {
        boolean isMarkWord = isMethod
            && (name.equals(SourceText_V001.CHANGE_WORD) || name.equals(SourceText_V001.TEXT_CHANGE_WORD));
        return isMarkWord ? quoted(name) : word(name);
    }

    /** @param parameters the parentheses with the parameters, empty for an attribute */
    private String memberLine(AbstractMemberModel_V001 member, String nameText, String parameters) {
        StringBuilder line = new StringBuilder();
        if (member.visibility != null) {
            line.append(member.visibility.sign);
            if (member.visibilityChange != null) {
                appendTextChange(line, member.visibilityChange);
                line.append(' ');
            }
        }
        line.append(nameText).append(parameters);
        appendTextChange(line, member.nameChange);
        appendId(line, member.id);
        appendChange(line, member.change);
        if (member.type != null) {
            line.append(" : ").append(word(member.type));
            appendTextChange(line, member.typeChange);
        }
        if (!member.infos.isEmpty()) {
            line.append(" [").append(String.join(", ", entries(member.infos, false))).append(']');
        }
        if (member.hidden) {
            line.append(' ').append(HIDDEN_MARK);
        }
        return line.toString();
    }

    /** The parameters in parentheses. A single one which would read as the ID of an element or as (hidden) is quoted. */
    private String parameters(List<InfoModel_V001> parameters) {
        String text = "(" + String.join(", ", entries(parameters, true)) + ")";
        if (text.matches("[(][0-9a-f]{8}[)]") || text.equals(HIDDEN_MARK)) {
            return "(" + quoted(parameters.get(0).text) + ")";
        }
        return text;
    }

    /** The texts of the list entries, each bare if it reads back as itself, else in quotes, with its mark.
     * @param colonAllowed true for the parameters of a method, which have a colon between name and type */
    private List<String> entries(List<InfoModel_V001> entries, boolean colonAllowed) {
        List<String> items = new ArrayList<>();
        for (InfoModel_V001 entry : entries) {
            StringBuilder item = new StringBuilder(isBareEntry(entry.text, colonAllowed) ? entry.text : quoted(entry.text));
            if (entry.change != null) {
                appendChange(item, entry.change);
            }
            else {
                appendTextChange(item, entry.textChange);
            }
            items.add(item.toString());
        }
        return items;
    }

    /** True if the info or parameter reads back as itself when written without quotes. */
    private boolean isBareEntry(String info, boolean colonAllowed) {
        if (info.isBlank() || !info.equals(info.strip())) {
            return false;
        }
        SyntaxErrorCollector errors = new SyntaxErrorCollector();
        Lexer lexer = lexerFactory.apply(CharStreams.fromString(info));
        lexer.removeErrorListeners();
        lexer.addErrorListener(errors);
        StringBuilder tokenTexts = new StringBuilder();
        for (Token token = lexer.nextToken(); token.getType() != Token.EOF; token = lexer.nextToken()) {
            if (!isEntryToken(token.getType(), colonAllowed)) {
                return false;
            }
            tokenTexts.append(token.getText());
        }
        return !errors.hasError() && withoutSpaces(tokenTexts.toString()).equals(withoutSpaces(info));
    }

    private boolean isEntryToken(int type, boolean colonAllowed) {
        if (keywordTypes.contains(type)) {
            return true;
        }
        String symbol = vocabulary.getSymbolicName(type);
        if (symbol == null) {
            return false;
        }
        return switch (symbol) {
            case "COLON" -> colonAllowed;
            case "NAME", "HEX_ID", "NUMBER", "DOTDOT", "STAR", "EQUALS", "QUOTED_STRING" -> true;
            default -> false;
        };
    }

    private String withoutSpaces(String text) {
        return text.replaceAll("\\s", "");
    }
}
