package classman.form;

import classman.common.editor.EditorHost;
import classman.common.render.AwtTextMeasurer;
import classman.common.render.ProblemScene;
import classman.common.render.Scene;

import java.awt.Component;
import java.util.Arrays;
import java.util.Collection;
import java.util.List;
import java.util.Set;
import java.util.regex.Matcher;
import java.util.regex.Pattern;

/** The forms of diagram which Classman knows. The first word of a source tells its form: blanks and comments in front
 * of it, the JSON envelope on the first line among them, don't count. A source whose first word is no form's keyword is
 * refused, and the picture, the problem message and the marks tell so, without a form. */
public final class DiagramForms {
  private static final Pattern FIRST_WORD =
    Pattern.compile("^(?:\\s++|//[^\\n]*+)*+([\\p{L}_][\\p{L}\\p{N}_]*)");

  public final ClassDiagramForm classDiagram;
  public final SequenceDiagramForm sequenceDiagram;
  private final List<DiagramForm> forms;
  private final ClassmanServices services;

  public DiagramForms(ClassmanServices services) {
    this.services = services;
    classDiagram = new ClassDiagramForm(services);
    sequenceDiagram = new SequenceDiagramForm(services);
    forms = List.of(classDiagram, sequenceDiagram);
  }

  /** @return the form whose keyword the source begins with. A source which has no word at all is taken for a class
   * diagram, so that its parser reports the syntax error.
   * @throws IllegalArgumentException if the source begins with a word which is no diagram keyword */
  public DiagramForm formOf(String source) {
    Matcher first = FIRST_WORD.matcher(source);
    if (!first.find()) {
      return classDiagram;
    }
    for (DiagramForm form : forms) {
      if (form.keyword().equals(first.group(1))) {
        return form;
      }
    }
    throw new IllegalArgumentException("Unknown diagram type " + first.group(1) + ", a diagram begins with "
      + String.join(" or ", forms.stream().map(DiagramForm::keyword).toList()) + ".");
  }

  /** @return the scene of the diagram, or a picture of the problem if the source can't be drawn */
  public Scene render(String source) {
    try {
      return formOf(source).render(source);
    }
    catch (IllegalArgumentException unknownForm) {
      return new ProblemScene(new AwtTextMeasurer()).of(services.text(ClassmanServices.CLASS_RENDER_ERROR_KEY),
        unknownForm.getMessage());
    }
  }

  /** @return a message telling the user what is wrong with the source, or null if it is fine */
  public String problemOf(String source) {
    try {
      return formOf(source).problemOf(source);
    }
    catch (IllegalArgumentException unknownForm) {
      return unknownForm.getMessage();
    }
  }

  /** @return the ID and the name of the diagram
   * @throws IllegalArgumentException if the form is not known or the source can't be read, the message tells why */
  public DiagramHeader headerOf(String source) {
    return formOf(source).headerOf(source);
  }

  /** @return the scene which stands for a linked diagram that can't be shown */
  public Scene linkPlaceholder(String link, String problem) {
    return classDiagram.renderer().renderLinkPlaceholder(link, problem);
  }

  /** @return the source with the marks of the change set accepted, the given source itself if there is nothing to
   * accept or its form is not known */
  public String accepted(String source, String changeSet) {
    DiagramForm form = knownFormOf(source);
    return form != null ? form.sourceMarks().accepted(source, changeSet) : source;
  }

  /** @return the source with the marks of the change set rejected, the given source itself if there is nothing to
   * reject or its form is not known */
  public String rejected(String source, String changeSet) {
    DiagramForm form = knownFormOf(source);
    return form != null ? form.sourceMarks().rejected(source, changeSet) : source;
  }

  /** @return the source with the marks of one change set given to another, the given source itself if there are none
   * or its form is not known */
  public String renamed(String source, String from, String to) {
    DiagramForm form = knownFormOf(source);
    return form != null ? form.sourceMarks().renamed(source, from, to) : source;
  }

  /** @return the names of the configurations of the host which the stereotypes of the diagram refer to, none if its
   * form is not known or it can't be read */
  public Set<String> configsUsedIn(String source) {
    DiagramForm form = knownFormOf(source);
    return form != null ? form.stereotypeReferences().configsUsedIn(source) : Set.of();
  }

  /** @return the names of the elements of the diagram whose stereotype refers to the configuration, none if its form
   * is not known or it can't be read */
  public List<String> usersOf(String source, String configName) {
    DiagramForm form = knownFormOf(source);
    return form != null ? form.stereotypeReferences().usersOf(source, configName) : List.of();
  }

  /** @return what the user calls the elements of the diagram which have stereotypes, like class, element if its form
   * is not known */
  public String userWordOf(String source) {
    DiagramForm form = knownFormOf(source);
    return form != null ? form.stereotypeReferences().elementWord() : "element";
  }

  /** @return the source without the stereotypes which refer to one of the configurations and without their marks, the
   * given source itself if there are none or its form is not known */
  public String withoutConfigs(String source, Collection<String> configNames) {
    DiagramForm form = knownFormOf(source);
    return form != null ? form.stereotypeReferences().withoutConfigs(source, configNames) : source;
  }

  /** @return false if the source can't be drawn, or its form is not known, so the editor didn't open */
  public boolean openEditor(Component owner, String source, EditorHost host) {
    DiagramForm form = knownFormOf(source);
    return form != null && form.openEditor(owner, source, host);
  }

  private DiagramForm knownFormOf(String source) {
    try {
      return formOf(source);
    }
    catch (IllegalArgumentException unknownForm) {
      return null;
    }
  }
}
