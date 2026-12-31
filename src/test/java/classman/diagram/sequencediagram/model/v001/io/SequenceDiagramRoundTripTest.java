package classman.diagram.sequencediagram.model.v001.io;

import classman.ClassmanVersion;
import classman.VersionInHeader;
import classman.diagram.common.model.v001.io.ClassDiagramDump;
import classman.diagram.sequencediagram.model.v001.SequenceDiagramModel_V001;
import org.junit.jupiter.api.Test;
import org.junit.jupiter.params.ParameterizedTest;
import org.junit.jupiter.params.provider.ValueSource;

import java.io.IOException;
import java.io.InputStream;
import java.nio.charset.StandardCharsets;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertTrue;

class SequenceDiagramRoundTripTest {

  private final SequenceDiagramParser_V001 parser = new SequenceDiagramParser_V001();
  private final SequenceDiagramSerializer_V001 serializer = new SequenceDiagramSerializer_V001();

  private static String example(String name) throws IOException {
    try (InputStream in = SequenceDiagramRoundTripTest.class.getResourceAsStream(
        "/classman/diagram/sequencediagram/model/v001/" + name + ".cld")) {
      return new String(in.readAllBytes(), StandardCharsets.UTF_8).replace("\r\n", "\n");
    }
  }

  private String roundTrip(String source) throws SequenceDiagramParseException {
    return serializer.serialize(parser.parse(source));
  }

  /** Writing a model and reading the text again gives the same model, checked for all examples. */
  @ParameterizedTest
  @ValueSource(strings = {"request-vacation", "changes"})
  void modelKept(String exampleName) throws Exception {
    SequenceDiagramModel_V001 original = parser.parse(example(exampleName));
    SequenceDiagramModel_V001 again = parser.parse(serializer.serialize(original));
    assertEquals(ClassDiagramDump.of(original), ClassDiagramDump.of(again));
  }

  /** The written text is the canonical form: reading and writing it again changes nothing. */
  @ParameterizedTest
  @ValueSource(strings = {"request-vacation", "changes"})
  void canonicalText(String exampleName) throws Exception {
    String written = roundTrip(example(exampleName));
    assertEquals(written, roundTrip(written));
  }

  /** The example is already in canonical form, so writing it gives the same text. */
  @Test
  void exampleUnchanged() throws Exception {
    String source = example("request-vacation");
    assertEquals(source, VersionInHeader.pinned(roundTrip(source)));
  }

  /** A create is written with its keyword and read again. */
  @Test
  void createKept() throws Exception {
    String written = roundTrip("sequencediagram { lifeline A (11111111)\n lifeline B (22222222)\n"
      + " create 11111111 -> 22222222 \"new\" }");

    assertTrue(written.contains("  create 11111111 -> 22222222 \"new\"\n"), written);
  }

  /** The y of a message and of a destroy is written behind the ID and the change mark, and read again. */
  @Test
  void eventPlaceKept() throws Exception {
    String written = roundTrip("sequencediagram { lifeline A (11111111)\n lifeline B (22222222)\n"
      + " message (aaaaaaa1) change(added, yellow) y=120 11111111 -> 22222222 \"call\"\n"
      + " destroy (dddddd01) y=300 22222222 }");

    assertTrue(written.contains("  message (aaaaaaa1) change(added, yellow) y=120 11111111 -> 22222222 \"call\"\n"), written);
    assertTrue(written.contains("  destroy (dddddd01) y=300 22222222\n"), written);
  }

  /** A lifeline can be named y: the name is quoted, a type of that name isn't. */
  @Test
  void yAsName() throws Exception {
    String written = roundTrip("sequencediagram { lifeline \"y\" : y }");

    assertTrue(written.contains("    lifeline \"y\" : y\n"), written);
  }

  /** The bars which the ends of a message hang at are written behind the text and its place, and read again. */
  @Test
  void activationOfAMessageEndKept() throws Exception {
    String written = roundTrip("sequencediagram { lifeline A (11111111)\n lifeline B (22222222)\n"
      + " message (aaaaaaa1) 11111111 -> 22222222 \"call\" at(70%, -14) leaves(eeeeee01) arrives(eeeeee02)\n"
      + " message 22222222 -> lost arrives(eeeeee02) }");

    assertTrue(written.contains("  message (aaaaaaa1) 11111111 -> 22222222 \"call\" at(70%, -14) leaves(eeeeee01) arrives(eeeeee02)\n"),
      written);
    assertTrue(written.contains("  message 22222222 -> lost arrives(eeeeee02)\n"), written);
  }

  /** A lifeline can be named leaves or arrives: the name is quoted. */
  @Test
  void leavesAndArrivesAsNames() throws Exception {
    String written = roundTrip("sequencediagram { lifeline \"leaves\" : arrives }");

    assertTrue(written.contains("    lifeline \"leaves\" : arrives\n"), written);
  }

  /** The width is written behind the position and before the type, and read again. */
  @Test
  void lifelineWidthKept() throws Exception {
    String written = roundTrip("sequencediagram { lifeline A at(100) width=120 : Person }");

    assertTrue(written.contains("    lifeline A at(100) width=120 : Person\n"), written);
    assertEquals(written, roundTrip(written));
  }

  /** An actor is written with its keyword, a lifeline named actor is quoted, a type of that name isn't. */
  @Test
  void actorKept() throws Exception {
    String written = roundTrip("sequencediagram { actor E (11111111) at(100) : actor lifeline \"actor\" }");

    assertTrue(written.contains("    actor E (11111111) at(100) : actor\n"), written);
    assertTrue(written.contains("    lifeline \"actor\"\n"), written);
    assertEquals(written, roundTrip(written));
  }

  /** The stereotype is written behind the width and before the type, with its marks, and read again. */
  @Test
  void stereotypeKept() throws Exception {
    String written = roundTrip("sequencediagram { actor A at(100) width=90 <<Service>> was(yellow, Old) "
      + "(aaaaaaa1) change(added, yellow) : Person lifeline B <<:person>> }");

    assertTrue(written.contains(
      "    actor A at(100) width=90 <<Service>> was(yellow, Old) (aaaaaaa1) change(added, yellow) : Person\n"), written);
    assertTrue(written.contains("    lifeline B <<:person>>\n"), written);
    assertEquals(written, roundTrip(written));
  }

  /** The stereotype of a fragment stands behind the style and before the text, with its marks. */
  @Test
  void fragmentStereotypeKept() throws Exception {
    String written = roundTrip("sequencediagram { lifeline A (11111111) fragment (fffffff1) alt style(fill=\"#e8f0ff\") "
      + "<<:db>> was(yellow, Old) (fffffff2) change(added, yellow) \"tenant\" covers 11111111 { operand { } } }");

    assertTrue(written.contains("    fragment (fffffff1) alt style(fill=\"#e8f0ff\") <<:db>> was(yellow, Old) (fffffff2) "
      + "change(added, yellow) \"tenant\" covers 11111111 {\n"), written);
    assertEquals(written, roundTrip(written));
  }

  /** The tagged values are written last, behind the type, with their marks, and read again. */
  @Test
  void taggedValuesKept() throws Exception {
    String written = roundTrip("sequencediagram { lifeline A (aaaaaaaa) <<Service>> : Person "
      + "{OWNER=hr, NOTE=\"a b\", persistent=, TIER=2 was(yellow, 1), N=x change(added, yellow)} lifeline B }");

    assertTrue(written.contains("    lifeline A (aaaaaaaa) <<Service>> : Person {OWNER=hr, NOTE=\"a b\", persistent=, "
      + "TIER=2 was(yellow, 1), N=x change(added, yellow)}\n"), written);
    assertEquals(written, roundTrip(written));
  }

  /** A lifeline can be named width: the name is quoted, a type of that name isn't. */
  @Test
  void widthAsName() throws Exception {
    String written = roundTrip("sequencediagram { lifeline \"width\" : width }");

    assertTrue(written.contains("    lifeline \"width\" : width\n"), written);
  }

  /** A note keeps its place, width, marks and text, and stands where it was between the other elements. */
  @Test
  void noteKept() throws Exception {
    String source = "sequencediagram { lifeline A (aaaaaaaa) note (bbbbbbb1) change(added, yellow) at(300, 90) "
      + "width=140 \"Check\\nbalance\" was(yellow, \"Check\") note \"free\" lifeline B }";
    String written = roundTrip(source);

    assertTrue(written.contains("    note (bbbbbbb1) change(added, yellow) at(300, 90) width=140 "
      + "\"Check\\nbalance\" was(yellow, Check)\n    note \"free\"\n    lifeline B\n"), written);
    assertEquals(written, roundTrip(written));
    assertEquals(ClassDiagramDump.of(parser.parse(source)), ClassDiagramDump.of(parser.parse(written)));
  }

  /** A note keeps its style, written in the canonical order of the parts, behind the width. */
  @Test
  void noteStyleKept() throws Exception {
    String source = "sequencediagram { note width=140 style(fontsize=14, font=Roboto, linecolor=\"#CC0000\", "
      + "textcolor=\"#112233\", fill=\"#ffee00\") \"styled\" note \"plain\" }";
    String written = roundTrip(source);

    assertTrue(written.contains("    note width=140 style(fill=\"#ffee00\", textcolor=\"#112233\", "
      + "linecolor=\"#cc0000\", font=Roboto, fontsize=14) \"styled\"\n    note \"plain\"\n"), written);
    assertEquals(written, roundTrip(written));
    assertEquals(ClassDiagramDump.of(parser.parse(source)), ClassDiagramDump.of(parser.parse(written)));
  }

  /** A lifeline keeps its style, written between the width and the stereotype. */
  @Test
  void lifelineStyleKept() throws Exception {
    String source = "sequencediagram { actor B (22222222) style(linecolor=\"#003399\") "
      + "lifeline A (11111111) at(40) width=120 style(fontsize=14, fill=\"#E8F0FF\") <<Service>> : T {K=v} }";
    String written = roundTrip(source);

    assertTrue(written.contains("    actor B (22222222) style(linecolor=\"#003399\")\n"), written);
    assertTrue(written.contains("    lifeline A (11111111) at(40) width=120 style(fill=\"#e8f0ff\", fontsize=14) "
      + "<<Service>> : T {K=v}\n"), written);
    assertEquals(written, roundTrip(written));
    assertEquals(ClassDiagramDump.of(parser.parse(source)), ClassDiagramDump.of(parser.parse(written)));
  }

  /** A fragment keeps its style, written between its operator and its text. */
  @Test
  void fragmentStyleKept() throws Exception {
    String source = "sequencediagram { lifeline A (11111111)\n"
      + "fragment (fffffff1) alt style(fontsize=14, fill=\"#E8F0FF\") \"ok\" covers 11111111 { operand { } } }";
    String written = roundTrip(source);

    assertTrue(written.contains("    fragment (fffffff1) alt style(fill=\"#e8f0ff\", fontsize=14) \"ok\" covers 11111111 {\n"),
      written);
    assertEquals(written, roundTrip(written));
    assertEquals(ClassDiagramDump.of(parser.parse(source)), ClassDiagramDump.of(parser.parse(written)));
  }

  /** An async message is written with its own word, and a lifeline named async is quoted. */
  @Test
  void asyncKept() throws Exception {
    String written = roundTrip("sequencediagram { lifeline \"async\" (11111111) lifeline B (22222222) "
      + "async (aaaaaaa1) 11111111 -> 22222222 \"go\" }");

    assertTrue(written.contains("    lifeline \"async\" (11111111)\n"), written);
    assertTrue(written.contains("    async (aaaaaaa1) 11111111 -> 22222222 \"go\"\n"), written);
    assertEquals(written, roundTrip(written));
  }

  /** Lost and found messages keep their open end and the place of its dot, and lifelines named like them are quoted. */
  @Test
  void lostAndFoundKept() throws Exception {
    String written = roundTrip("sequencediagram { lifeline \"lost\" (11111111) "
      + "message 11111111 -> lost at(120) \"gone\" async (aaaaaaa1) found -> 11111111 }");

    assertTrue(written.contains("    lifeline \"lost\" (11111111)\n"), written);
    assertTrue(written.contains("    message 11111111 -> lost at(120) \"gone\"\n"), written);
    assertTrue(written.contains("    async (aaaaaaa1) found -> 11111111\n"), written);
    assertEquals(written, roundTrip(written));
  }

  /** The place of a message text is written behind the text and its change mark. */
  @Test
  void textPlaceKept() throws Exception {
    String written = roundTrip("sequencediagram { lifeline A (11111111) lifeline B (22222222) "
      + "message (aaaaaaa1) 11111111 -> 22222222 \"go\" was(yellow, old) at(30%, -12) }");

    assertTrue(written.contains("    message (aaaaaaa1) 11111111 -> 22222222 \"go\" was(yellow, old) at(30%, -12)\n"),
      written);
    assertEquals(written, roundTrip(written));
  }

  /** A text beyond the ends of its arrow has a place in units, written without a percent sign. */
  @Test
  void textPlaceInUnitsKept() throws Exception {
    String written = roundTrip("sequencediagram { lifeline A (11111111) lifeline B (22222222) "
      + "message 11111111 -> 22222222 \"far\" at(340, 12) message 11111111 -> 22222222 \"before\" at(-35, -12) }");

    assertTrue(written.contains("\"far\" at(340, 12)\n"), written);
    assertTrue(written.contains("\"before\" at(-35, -12)\n"), written);
    assertEquals(written, roundTrip(written));
  }

  /** A lifeline named like the keyword note is quoted, a type of that name isn't. */
  @Test
  void noteAsName() throws Exception {
    String written = roundTrip("sequencediagram { lifeline \"note\" : note }");

    assertTrue(written.contains("    lifeline \"note\" : note\n"), written);
  }

  /** An anchor line keeps its ID, mark and both ends, and stands where it was between the other elements. */
  @Test
  void anchorLineKept() throws Exception {
    String source = "sequencediagram { note (bbbbbbb1) \"x\" anchor (cccccc01) change(added, yellow) bbbbbbb1 -- 22222222 "
      + "anchor bbbbbbb1 -- aaaaaaa1 lifeline B }";
    String written = roundTrip(source);

    assertTrue(written.contains("    anchor (cccccc01) change(added, yellow) bbbbbbb1 -- 22222222\n"
      + "    anchor bbbbbbb1 -- aaaaaaa1\n    lifeline B\n"), written);
    assertEquals(written, roundTrip(written));
    assertEquals(ClassDiagramDump.of(parser.parse(source)), ClassDiagramDump.of(parser.parse(written)));
  }

  /** The route of an anchor line is written in the canonical form and read back the same. */
  @Test
  void anchorLineRouteKept() throws Exception {
    String source = "sequencediagram { anchor (cccccc01) bbbbbbb1 -- 22222222 route bbbbbbb1.right@10 (120, 40) "
      + "(130, 60) 22222222@40% anchor bbbbbbb1 -- 22222222 route (1, 2) "
      + "anchor bbbbbbb1 -- 22222222 route 22222222.bottom@20 }";
    String written = roundTrip(source);

    assertTrue(written.contains("    anchor (cccccc01) bbbbbbb1 -- 22222222 route bbbbbbb1.right@10 (120, 40) (130, 60) "
      + "22222222@40%\n    anchor bbbbbbb1 -- 22222222 route (1, 2)\n"
      + "    anchor bbbbbbb1 -- 22222222 route 22222222.bottom@20\n"), written);
    assertEquals(written, roundTrip(written));
  }

  /** A percent on the side of the end of an anchor line is kept. */
  @Test
  void anchorLinePercentOnSideKept() throws Exception {
    String written = roundTrip("sequencediagram { anchor bbbbbbb1 -- 22222222 route 22222222.right@30% }");

    assertTrue(written.contains("    anchor bbbbbbb1 -- 22222222 route 22222222.right@30%\n"), written);
    assertEquals(written, roundTrip(written));
  }

  /** The words of a route are keywords: as lifeline names they are quoted, as types they aren't. */
  @Test
  void routeWordsAsNames() throws Exception {
    String written = roundTrip("sequencediagram { lifeline \"route\" : left lifeline \"top\" : right }");

    assertTrue(written.contains("    lifeline \"route\" : left\n    lifeline \"top\" : right\n"), written);
  }

  /** A lifeline named like the keyword anchor is quoted, a type of that name isn't. */
  @Test
  void anchorAsName() throws Exception {
    String written = roundTrip("sequencediagram { lifeline \"anchor\" : anchor }");

    assertTrue(written.contains("    lifeline \"anchor\" : anchor\n"), written);
  }

  /** An activation with all its parts is written again as it was read, one without an end message too. */
  @Test
  void activationKept() throws Exception {
    String written = roundTrip("sequencediagram { lifeline A (11111111)\n  lifeline B (22222222)\n"
      + "  message (aaaaaaa1) 11111111 -> 22222222 \"call\"\n"
      + "  return (aaaaaaa2) 22222222 -> 11111111 \"ok\"\n"
      + "  activation (eeeeee01) change(added, yellow) 22222222 from aaaaaaa1 to aaaaaaa2\n"
      + "  activation 22222222 from aaaaaaa1 }");

    assertTrue(written.contains("    activation (eeeeee01) change(added, yellow) 22222222 from aaaaaaa1 to aaaaaaa2\n"), written);
    assertTrue(written.contains("    activation 22222222 from aaaaaaa1\n"), written);
    assertEquals(written, roundTrip(written));
  }

  /** The words of an activation are keywords: as lifeline names they are quoted, as types they aren't. */
  @Test
  void activationWordsAsNames() throws Exception {
    String written = roundTrip("sequencediagram { lifeline \"activation\" : from lifeline \"to\" : to }");

    assertTrue(written.contains("    lifeline \"activation\" : from\n    lifeline \"to\" : to\n"), written);
  }

  /** The extension of an activation is written again behind its end message, and not at all if it is 0. */
  @Test
  void activationExtensionKept() throws Exception {
    String written = roundTrip("sequencediagram { lifeline A (11111111)\n  lifeline B (22222222)\n"
      + "  message (aaaaaaa1) 11111111 -> 22222222 \"call\"\n"
      + "  return (aaaaaaa2) 22222222 -> 11111111 \"ok\"\n"
      + "  activation (eeeeee01) 22222222 from aaaaaaa1 to aaaaaaa2 extend=12\n"
      + "  activation (eeeeee02) 22222222 from aaaaaaa1 to aaaaaaa2 }");

    assertTrue(written.contains("    activation (eeeeee01) 22222222 from aaaaaaa1 to aaaaaaa2 extend=12\n"), written);
    assertTrue(written.contains("    activation (eeeeee02) 22222222 from aaaaaaa1 to aaaaaaa2\n"), written);
    assertEquals(written, roundTrip(written));
  }

  /** The word extend is a keyword: as a lifeline name it is quoted, as a type it isn't. */
  @Test
  void extendWordAsName() throws Exception {
    String written = roundTrip("sequencediagram { lifeline \"extend\" : extend }");

    assertTrue(written.contains("    lifeline \"extend\" : extend\n"), written);
  }

  /** A fragment with everything it can have is written in the canonical form, with the events indented inside. */
  @Test
  void fragmentKept() throws Exception {
    String source = "sequencediagram { lifeline A (11111111)\n lifeline B (22222222)\n"
      + "fragment (fffffff1) change(added, yellow) y=200 loop \"1, *\" covers 11111111 22222222 {\n"
      + " operand (0f000001) change(added, yellow) height=80 \"ok\" was(blue, \"fine\") at(10%, 20%) {\n"
      + "  message (aaaaaaa1) 11111111 -> 22222222 \"book\"\n"
      + "  fragment opt { operand { destroy (ddddddd1) y=300 22222222 } }\n"
      + " }\n operand \"\" was(blue, \"else\") { }\n}\n}";
    String written = roundTrip(source);

    assertEquals("    fragment (fffffff1) change(added, yellow) y=200 loop \"1, *\" covers 11111111 22222222 {\n"
      + "        operand (0f000001) change(added, yellow) height=80 \"ok\" was(blue, fine) at(10%, 20%) {\n"
      + "            message (aaaaaaa1) 11111111 -> 22222222 \"book\"\n"
      + "            fragment opt {\n"
      + "                operand {\n"
      + "                    destroy (ddddddd1) y=300 22222222\n"
      + "                }\n"
      + "            }\n"
      + "        }\n"
      + "        operand \"\" was(blue, else) {\n"
      + "        }\n"
      + "    }\n", written.substring(written.indexOf("    fragment"), written.lastIndexOf("}")));
    assertEquals(written, roundTrip(written));
    assertEquals(ClassDiagramDump.of(parser.parse(source)), ClassDiagramDump.of(parser.parse(written)));
  }

  /** The pushed sides are written behind covers, left before right, only where they are set, and read again. */
  @Test
  void fragmentReachesKept() throws Exception {
    String source = "sequencediagram { lifeline A (11111111)\n lifeline B (22222222)\n"
      + "fragment (fffffff1) y=200 alt \"t\" covers 11111111 22222222 left=60 right=20 { operand { } }\n"
      + "fragment opt right=15 { operand { } }\n fragment par left=4 { operand { } }\n}";
    String written = roundTrip(source);

    assertTrue(written.contains("    fragment (fffffff1) y=200 alt \"t\" covers 11111111 22222222 left=60 right=20 {\n"),
      written);
    assertTrue(written.contains("    fragment opt right=15 {\n"), written);
    assertTrue(written.contains("    fragment par left=4 {\n"), written);
    assertEquals(written, roundTrip(written));
    assertEquals(ClassDiagramDump.of(parser.parse(source)), ClassDiagramDump.of(parser.parse(written)));
  }

  /** The words fragment, operand, covers and height are keywords: quoted as lifeline names, free as types and operators. */
  @Test
  void fragmentWordsAsNames() throws Exception {
    String written = roundTrip("sequencediagram { lifeline \"fragment\" : operand {covers=height}\n"
      + "lifeline \"loop\" (11111111)\n lifeline alt (22222222)\n }");

    assertTrue(written.contains("    lifeline \"fragment\" : operand {covers=height}\n"), written);
    assertTrue(written.contains("    lifeline loop (11111111)\n"), written);
    assertTrue(written.contains("    lifeline alt (22222222)\n"), written);
  }

  /** The first line is the JSON envelope comment with the version and the model type. */
  @Test
  void envelopeComment() throws SequenceDiagramParseException {
    String written = roundTrip("sequencediagram { }");
    assertTrue(written.startsWith(
        "// {\"classmanVersion\":\"" + ClassmanVersion.getVersion() + "\",\"modelType\":\"SequenceDiagramModel_V001\"}\n"), written);
  }
}
