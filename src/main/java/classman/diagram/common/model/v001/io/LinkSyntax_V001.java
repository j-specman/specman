package classman.diagram.common.model.v001.io;

import classman.model.v001.shared.ChangeModel_V001;
import classman.model.v001.shared.StereotypeReference_V001;
import org.antlr.v4.runtime.Token;

import static classman.model.v001.shared.io.SourceText_V001.unquote;

/** The parts of a link in the source as the parser of a diagram form found them in its own parse tree, before
 * anything is checked. {@link LinkReader_V001} turns it into the model. */
public class LinkSyntax_V001 {
    /** The ID without parentheses, null if the link has none. */
    public final String id;
    public final ChangeModel_V001 change;
    public final Token x;
    public final Token y;
    /** The token of the stereotype with its angle brackets, null if the link has none. */
    public final Token stereotype;
    /** The token of the URL string. */
    public final Token urlToken;
    /** The URL without quotes. */
    public final String url;
    /** The name without quotes, null if the link has none. */
    public final String name;

    /** @param stereotype the token of the stereotype, null if there is none
     * @param name the token of the name string, null if there is none */
    public LinkSyntax_V001(String id, ChangeModel_V001 change, Token x, Token y, Token stereotype, Token url,
                           Token name) {
        this.id = id;
        this.change = change;
        this.x = x;
        this.y = y;
        this.stereotype = stereotype;
        this.urlToken = url;
        this.url = unquote(url.getText());
        this.name = name == null ? null : unquote(name.getText());
    }

    /** @return the text between the angle brackets, null if the link has no stereotype */
    String stereotypeName() {
        return stereotype == null ? null : StereotypeReference_V001.contentOf(stereotype.getText());
    }
}
