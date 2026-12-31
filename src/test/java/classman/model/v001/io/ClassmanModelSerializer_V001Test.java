package classman.model.v001.io;

import classman.VersionInHeader;
import classman.model.v001.shared.Visibility_V001;
import classman.model.v001.ClassmanModel_V001;
import classman.model.v001.builder.ClassBuilder;
import classman.model.v001.builder.ClassmanModelBuilder;
import classman.model.v001.builder.DiagramBuilder;
import classman.model.v001.builder.PackageBuilder;
import classman.model.v001.builder.StereotypeBuilder;
import classman.model.v001.shared.Metaclass_V001;
import org.junit.jupiter.api.Test;

import java.io.IOException;
import java.nio.file.Files;
import java.nio.file.Path;
import java.util.HashMap;
import java.util.Map;
import java.util.regex.Matcher;
import java.util.regex.Pattern;

import static classman.diagram.kind.ClassDiagramKind.CLASS_KIND;
import static classman.diagram.kind.SequenceDiagramKind.SEQUENCE_KIND;
import static classman.diagram.kind.SketchDiagramKind.SKETCH_KIND;
import static classman.model.v001.builder.ClassBuilder.enumNamed;
import static classman.model.v001.builder.ClassBuilder.interfaceNamed;
import static classman.model.v001.builder.RelationBuilder.association;
import static classman.model.v001.builder.RelationBuilder.dependency;
import static classman.model.v001.builder.RelationBuilder.implementsRelation;
import static classman.model.v001.shared.Visibility_V001.PRIVATE;
import static classman.model.v001.shared.Visibility_V001.PUBLIC;
import static org.junit.jupiter.api.Assertions.assertEquals;

/** The serializer writes the canonical form of the file, which the hand-written sample is in. */
class ClassmanModelSerializer_V001Test {
  private static final Pattern ID = Pattern.compile("[0-9a-f]{8}");
  private static final Path SAMPLE = Path.of("src/test/resources/classman/model/v001/sample.clm");

  private static final String CLASS_DIAGRAM = """
    // {"classmanVersion":"0.1","modelType":"ClassDiagramModel_V001"}
    classdiagram "Kundenübersicht" (aaaaaaaa) {
        class Kunde (04de91aa) at(20, 20)
        class Konto (c3d4e5f6) at(220, 20)
        association (e0000001) 04de91aa 1 -> * c3d4e5f6 "besitzt"
    }
    """;
  private static final String SEQUENCE_DIAGRAM = """
    // {"classmanVersion":"0.1","modelType":"SequenceDiagramModel_V001"}
    sequencediagram "Konto eröffnen" (bbbbbbbb) {
        lifeline Sachbearbeiter (11111111) at(40) : Person
        lifeline Konto (22222222) at(220) : Konto type(c3d4e5f6)
        message (a0000001) 11111111 -> 22222222 "eröffnen"
    }
    """;
  private static final String SKETCH_DIAGRAM = """
    // {"classmanVersion":"0.1","modelType":"SketchDiagramModel_V001"}
    sketchdiagram "Anmeldemaske" (cccccccc) {
        box (b1b1b1b1) at(40, 30) size(120, 60) "Anmelden"
    }
    """;

  /** The model of the sample, built with the test builders, is written as the sample is. */
  @Test
  void builtModelAsSample() throws IOException {
    ClassmanModel_V001 model = new ClassmanModelBuilder()
      .name("Bank")
      .changeModeEnabled(false)
      .stereotype(new StereotypeBuilder("Entity").appliesTo(Metaclass_V001.CLASSIFIER).label("Entity").fill("#fff2b3")
        .tagKeys("TABLENAME", "OWNER"))
      .stereotype(new StereotypeBuilder("Service").label("Service").fill("#d6e8ff"))
      .add(new PackageBuilder("Billing")
        .add(new PackageBuilder("Core")
          .add(new ClassBuilder("Kunde").stereotype("Entity").tag("TABLENAME", "kunde")
            .attribute(PRIVATE, "name", "String")
            .method(PUBLIC, "eroeffneKonto", "Konto", "titel: String"))
          .add(new ClassBuilder("Konto").fill("#e0ffe0")
            .attribute(null, "nummer", "String", "Pflicht", "10"))
          .add(new DiagramBuilder(CLASS_KIND, "Kundenübersicht", CLASS_DIAGRAM))
          .add(new DiagramBuilder(SEQUENCE_KIND, "Konto eröffnen", SEQUENCE_DIAGRAM)))
        .add(interfaceNamed("Zahlbar")
          .method(PUBLIC, "zahle", "boolean", "betrag: \"Map<A, B>\"")))
      .add(enumNamed("Status").value("OFFEN").value("GESCHLOSSEN"))
      .add(association("Kunde", "Konto").from("1").to("*").arrowToTarget().label("besitzt"))
      .add(implementsRelation("Konto", "Zahlbar"))
      .add(dependency("Kunde", "OFFEN").label("nutzt"))
      .diagram(new DiagramBuilder(SKETCH_KIND, "Anmeldemaske", SKETCH_DIAGRAM))
      .build();

    String text = new ClassmanModelSerializer_V001().serialize(model);

    assertEquals(withNumberedIds(sample()), withNumberedIds(VersionInHeader.pinned(text)));
  }

  /** Numbers the IDs outside of the diagram sources in the order they first appear, so that the generated IDs of the
   * builders and the IDs of the hand-written sample compare equal if the elements refer to each other the same way. */
  private static String withNumberedIds(String text) {
    String[] parts = text.split("`", -1);
    Map<String, String> numbers = new HashMap<>();
    for (int i = 0; i < parts.length; i += 2) {
      Matcher ids = ID.matcher(parts[i]);
      StringBuilder numbered = new StringBuilder();
      while (ids.find()) {
        String number = numbers.computeIfAbsent(ids.group(), id -> "id" + (numbers.size() + 1));
        ids.appendReplacement(numbered, number);
      }
      parts[i] = ids.appendTail(numbered).toString();
    }
    return String.join("`", parts);
  }

  /** The sample is read and written again without a change. */
  @Test
  void sampleRoundTrip() throws Exception {
    ClassmanModel_V001 model = new ClassmanModelParser_V001().parse(sample());

    assertEquals(sample(), VersionInHeader.pinned(new ClassmanModelSerializer_V001().serialize(model)));
  }

  /** Marks of all kinds, names which need quotes, and members with special forms survive a round trip. */
  @Test
  void marksAndQuotesRoundTrip() throws Exception {
    String text = """
      // {"classmanVersion":"0.1","modelType":"ClassmanModel_V001"}
      settings {
      changeSetName=yellow
      }
      === PROFILE ===
      stereotype "in" (7b2f90c3) for Element
      stereotype Plain (7b2f90c4) for Element label "Plain \\"x\\"" icon `<svg width="16"><rect id="a&#96;b"/></svg>` style(fill="#ffffff", textcolor="#112233", linecolor="#445566", fontsize=12) {A, B}
      === MODEL ===
      package Neu was(yellow, Alt) (11110000) change(added, yellow)
      class "Alter Kunde" (04de91aa) change(removed, yellow) in 11110000 <<Entity>> was(yellow, Old) (7b2f90c1) change(added, yellow) {TABLENAME=kunde was(yellow, alt), OWNER=x change(added, yellow)} {
      -name was(yellow, vorname) (0a0a0a01) : String was(yellow, Text) [Pflicht change(added, yellow), 10 was(yellow, 12)]
      +kind (0a0a0a02) (hidden)
      ...
      ~"change"("0a0a0a0a") (0a0a0a03) change(added, yellow)
      #zahle(betrag: Integer was(yellow)) : "Map<A, B>" was(yellow)
      }
      class "label" (c3d4e5f6)
      aggregation (e0000008) 04de91aa "0..n x" was(yellow, 1) -> * c3d4e5f6
      extends (e0000009) change(added, yellow) c3d4e5f6 -> 04de91aa "erbt" was(yellow)
      assocclass (a1a1a1a1) change(added, yellow) c3d4e5f6 -- e0000008
      === DIAGRAMS ===
      diagram (dddddddd) change(added, yellow) classdiagram "Neu" was(yellow, Alt) in 11110000 `
      // {"classmanVersion":"0.1","modelType":"ClassDiagramModel_V001"}
      classdiagram "Neu" (dddddddd) {
      }
      `
      === APPENDIX ===
      """;

    ClassmanModel_V001 model = new ClassmanModelParser_V001().parse(text);

    assertEquals(text, VersionInHeader.pinned(new ClassmanModelSerializer_V001().serialize(model)));
  }

  /** A collapsed package has "collapsed" behind its head, an expanded one has nothing. A package can be called "collapsed", with quotes. */
  @Test
  void collapsedPackagesRoundTrip() throws Exception {
    String text = """
      // {"classmanVersion":"0.1","modelType":"ClassmanModel_V001"}
      === PROFILE ===
      === MODEL ===
      package Alt (11110000) collapsed
      package "collapsed" (22220000) in 11110000 collapsed
      package Open (33330000) in 11110000
      === DIAGRAMS ===
      === APPENDIX ===
      """;

    ClassmanModel_V001 model = new ClassmanModelParser_V001().parse(text);

    assertEquals(text, VersionInHeader.pinned(new ClassmanModelSerializer_V001().serialize(model)));
  }

  private static String sample() throws IOException {
    return Files.readString(SAMPLE).replace("\r\n", "\n");
  }
}
