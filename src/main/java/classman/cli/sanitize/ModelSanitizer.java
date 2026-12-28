package classman.cli.sanitize;

import classman.app.ModelFileText;
import classman.app.StandaloneClassmanServices;
import classman.diagram.common.profile.ProfileStereotypes;
import classman.diagram.kind.DiagramKinds;
import classman.model.live.ClassmanModel_LIMO;
import classman.model.live.Diagram_LIMO;
import classman.model.live.io.LiveModelLoader;
import classman.model.live.io.ModelLoadException;

import java.util.ArrayList;
import java.util.List;

/**
 * Brings the text of a model file to the form which the application writes when it saves, and makes sure that it is a
 * file which the application can work with, whoever wrote it: a person, or an AI agent which doesn't have to keep
 * everything in the file consistent because it can rely on this.
 * <p>
 * What is checked, and what is reported as a problem with the address of the element, without anything being written:
 * <ul>
 *   <li>the file as a whole, by the loader, see {@link LiveModelLoader}: syntax, IDs which are taken twice, packages,
 *   stereotypes, the ends of relations and association classes,</li>
 *   <li>the profile: the icon of a stereotype is an SVG which can be shown,</li>
 *   <li>each diagram: its content can be read, and is of the kind which the envelope names.</li>
 * </ul>
 * What is corrected, and reported as a change: the ID and the name in the content of a diagram, which are the ones of the
 * envelope; and everything in the class and sequence diagrams which the model and the profile say, by ID, see
 * {@link ModelFileText}. Nothing is repaired by guessing. The method {@link #sanitize} says what is not covered yet.
 */
public final class ModelSanitizer {
  /**
   * Sanitizing a model file is loading it, checking its diagrams, and writing it again. The loader and the writer carry
   * most of the guarantees, which is why this is not more code. This is what each part guarantees.
   * <p>
   * <b>Loading</b>, {@link LiveModelLoader#loadText}: The text has to be a model file in the sense of the grammar
   * ({@code ClassmanModel_V001.g4}): the markers in their order, the profile, the model and the diagram envelopes, with
   * what the parser checks besides, like unknown settings or change types. Then the live model is built, and anything which
   * can't be built is collected and reported at once, not one problem per run:
   * <ul>
   *   <li>an ID which is taken more than once,</li>
   *   <li>a package which doesn't exist, which is none, or packages which lie in each other,</li>
   *   <li>a stereotype of a class which has no ID, which is not in the profile, or which does not apply to the kind of the
   *   class (its metaclass is a class, an interface or an enumeration),</li>
   *   <li>a relation which ends at something which is neither a class nor a member of the model,</li>
   *   <li>an association class link to something which is no class, or a relation which isn't there.</li>
   * </ul>
   * The order of the elements in the file doesn't matter, a package may come after what lies in it. The loader does not
   * read the content of the diagrams, which is one token for the grammar of the file.
   * <p>
   * <b>Checking the diagrams</b>, {@link DiagramChecks}: The content of every diagram is read by the parser of its kind. A
   * content which can't be read, or which is of another kind than the envelope names, is a problem. The ID and the name
   * in the content are brought to the ones of the envelope, which are the ones that count.
   * <p>
   * A class diagram is also checked against the model, see {@link ClassDiagramModelCheck}: each class and relation of the
   * diagram names an element of the model by its ID, and an ID which has none, which the model doesn't know, or which
   * belongs to another kind of element, is a problem. Nobody can tell what was meant, and the name of a class is no key.
   * What the model says about a class or relation is taken over by the diagram when the file is written, and each
   * difference is listed as a change: a name, a stereotype, tagged values, the look, a member which is added, removed or
   * changed, the type, ends, label, multiplicities and arrowheads of a relation.
   * <p>
   * A sequence diagram is checked the same way, see {@link SequenceDiagramModelCheck}: the type of a lifeline may name a
   * class by {@code type(id)}, the stereotype of a lifeline or fragment a stereotype of the profile by its ID, and an ID
   * which the model doesn't know or which belongs to another kind of element is a problem, and so is a stereotype which
   * does not apply to a lifeline or a fragment (metaclass Lifeline, CombinedFragment). The type text and the
   * stereotype text are taken over from the class and the stereotype when the file is written, and listed as changes. A
   * type or stereotype without an ID is free text, and a text which a change set has changed keeps what it has.
   * <p>
   * <b>Writing</b>, {@link ModelFileText#of}: The file is written as the application writes it when it saves, in the
   * canonical form: the sections in their order, the tree before the relations and links, one formatting. The class
   * diagrams are written as the editor would show them, which is the point of the whole operation: By the ID of a class,
   * a diagram gets name, stereotype, tagged values, look and members from the model, and by the ID of a relation type,
   * ends, multiplicities, arrowheads and label. So a diagram which somebody wrote in the minimal form
   * {@code class Kunde (04de91aa) at(20, 20)} is explained afterwards, and whoever shows it without loading the model, like
   * Specman, shows the class and not an empty box. Place, width, route and what the diagram hides stay what the diagram
   * says.
   * <p>
   * If there is a single problem, the exception names all of them and nothing is written, so a file which is wrong in
   * these ways is never made worse, or looks as if it was repaired.
   * <p>
   * <b>What is not covered yet</b>, because it needs more than loading and writing:
   * <ul>
   *   <li>The stereotypes of a sketch diagram: they refer to configurations by name, and the profile has no icons yet.</li>
   *   <li>Comments of the file are gone, except the line with the version at the start.</li>
   *   <li>The order of the elements may change, to the canonical one, and what the canonical form has and the file
   *   hasn't is added: the settings block and the marker of the appendix.</li>
   * </ul>
   * A file which is in this form already comes out as the text it went in, so a second run writes nothing, which is how
   * the operation can tell OK from SANITIZED.
   *
   * @return the file as it is to be written, and what was changed in it
   * @throws ModelFileProblems if there is anything wrong which can't be repaired, all of it at once
   */
  public ModelSanitizeResult sanitize(String fileText) throws ModelFileProblems {
    ClassmanModel_LIMO model = load(fileText);
    DiagramKinds kinds = new DiagramKinds(new StandaloneClassmanServices(new ProfileStereotypes(model)));
    DiagramChecks checks = new DiagramChecks(kinds, model);
    List<String> problems = new ArrayList<>(ProfileChecks.problemsOf(model));
    List<String> changes = new ArrayList<>();
    for (Diagram_LIMO diagram : model.diagrams()) {
      checks.check(diagram, problems, changes);
    }
    if (!problems.isEmpty()) {
      throw new ModelFileProblems(problems);
    }
    for (Diagram_LIMO diagram : model.diagrams()) {
      checks.noteUpdatesFromModel(diagram, changes);
    }
    return new ModelSanitizeResult(ModelFileText.of(model), changes);
  }

  private static ClassmanModel_LIMO load(String fileText) throws ModelFileProblems {
    try {
      return LiveModelLoader.loadText(fileText);
    }
    catch (ModelLoadException e) {
      throw new ModelFileProblems(e.problems());
    }
  }
}
