package classman.diagram.common.model.v001.io;

import classman.diagram.common.model.v001.LinkModel_V001;
import classman.diagram.common.model.v001.LocalDiagramUrl_V001;
import classman.model.v001.shared.StereotypeReference_V001;

/** Turns the parts of a link which the parser of a diagram form found into the model, and checks what the grammars
 * leave open: numbers which fit, a URL which isn't empty, and the form of the URL of a link to a diagram of the
 * document. Whether the stereotype fits the target, and whether the target exists, is no matter of the reader.
 * @param <E> the parse exception of the form */
public class LinkReader_V001<E extends Exception> {
    private final ShapeReader_V001<E> numbers;

    /** @param numbers reads the numbers of the form and makes its exceptions */
    public LinkReader_V001(ShapeReader_V001<E> numbers) {
        this.numbers = numbers;
    }

    public LinkModel_V001 readLink(LinkSyntax_V001 syntax) throws E {
        checkUrl(syntax);
        checkStereotype(syntax);
        LinkModel_V001 link = new LinkModel_V001(numbers.number(syntax.x), numbers.number(syntax.y), syntax.url);
        link.id = syntax.id;
        link.change = syntax.change;
        link.stereotype = syntax.stereotypeName();
        link.name = syntax.name;
        return link;
    }

    private void checkUrl(LinkSyntax_V001 syntax) throws E {
        if (syntax.url.isBlank()) {
            throw numbers.problem(syntax.urlToken, "A link has a URL.");
        }
        if (LocalDiagramUrl_V001.isLocalDiagramUrl(syntax.url)) {
            try {
                LocalDiagramUrl_V001.parse(syntax.url);
            }
            catch (IllegalArgumentException problem) {
                throw numbers.problem(syntax.urlToken, problem.getMessage());
            }
        }
    }

    private void checkStereotype(LinkSyntax_V001 syntax) throws E {
        if (syntax.stereotype == null) {
            return;
        }
        String problem = StereotypeReference_V001.problemWith(syntax.stereotype.getText());
        if (problem != null) {
            throw numbers.problem(syntax.stereotype, problem);
        }
    }
}
