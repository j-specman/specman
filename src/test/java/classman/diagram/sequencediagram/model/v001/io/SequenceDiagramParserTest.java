package classman.diagram.sequencediagram.model.v001.io;

import classman.diagram.common.model.v001.AnchorLineModel_V001;
import classman.model.v001.shared.ChangeType_V001;
import classman.model.v001.shared.ElementStyleModel_V001;
import classman.model.v001.shared.FontFamily_V001;
import classman.diagram.common.model.v001.Side_V001;
import classman.model.v001.shared.TaggedValueModel_V001;
import classman.diagram.sequencediagram.model.v001.ActivationModel_V001;
import classman.diagram.sequencediagram.model.v001.FragmentModel_V001;
import classman.diagram.sequencediagram.model.v001.FragmentOperator_V001;
import classman.diagram.sequencediagram.model.v001.LifelineKind_V001;
import classman.diagram.sequencediagram.model.v001.LifelineModel_V001;
import classman.diagram.sequencediagram.model.v001.MessageKind_V001;
import classman.diagram.sequencediagram.model.v001.MessageModel_V001;
import classman.diagram.sequencediagram.model.v001.OperandModel_V001;
import classman.diagram.sequencediagram.model.v001.SequenceDiagramModel_V001;
import classman.diagram.sequencediagram.model.v001.SequenceNoteModel_V001;
import org.junit.jupiter.api.Test;

import java.io.IOException;
import java.io.InputStream;
import java.nio.charset.StandardCharsets;
import java.util.List;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertFalse;
import static org.junit.jupiter.api.Assertions.assertNull;
import static org.junit.jupiter.api.Assertions.assertThrows;
import static org.junit.jupiter.api.Assertions.assertTrue;

class SequenceDiagramParserTest {

  private final SequenceDiagramParser_V001 parser = new SequenceDiagramParser_V001();

  private static String example(String name) throws IOException {
    try (InputStream in = SequenceDiagramParserTest.class.getResourceAsStream(
        "/classman/diagram/sequencediagram/model/v001/" + name + ".cld")) {
      return new String(in.readAllBytes(), StandardCharsets.UTF_8);
    }
  }

  /** The zoom is optional and at least 1. */
  @Test
  void zoomOfTheDiagram() throws Exception {
    assertEquals(120, parser.parse("sequencediagram { settings { zoom=120 } lifeline A (11111111) }").settings.zoom);
    assertNull(parser.parse("sequencediagram { }").settings.zoom);
    assertThrows(SequenceDiagramParseException.class, () -> parser.parse("sequencediagram { settings { zoom=0 } }"));
  }

  /** The fields of the lifelines: position, type text and the reference of the type, change mark. */
  @Test
  void lifelineFields() throws Exception {
    SequenceDiagramModel_V001 diagram = parser.parse(example("request-vacation"));

    assertEquals("Request vacation", diagram.name);
    assertEquals("04de91aa", diagram.id);
    LifelineModel_V001 employee = diagram.lifelines().get(0);
    assertEquals(40, employee.x);
    assertEquals("Person", employee.type);
    assertNull(employee.typeId);
    LifelineModel_V001 portal = diagram.lifelines().get(1);
    assertEquals("Time Portal", portal.type);
    assertEquals("0a0b0c0d", portal.typeId);
    LifelineModel_V001 backend = diagram.lifelines().get(2);
    assertNull(backend.x);
    assertNull(backend.type);
    assertEquals(ChangeType_V001.ADDED, backend.change.type);
    assertEquals("yellow", backend.change.changeSet);
  }

  /** The stereotype stands behind the width and before the type, with its text change mark, ID and mark like with a
   * class. It is null without one. */
  @Test
  void lifelineStereotype() throws Exception {
    SequenceDiagramModel_V001 diagram = parser.parse("sequencediagram {\n"
      + "  lifeline A at(100) width=90 <<Service>> was(yellow, Old) (aaaaaaa1) change(added, yellow) : Person\n"
      + "  actor B <<:person>>\n  lifeline C\n}");

    LifelineModel_V001 a = diagram.lifelines().get(0);
    assertEquals("Service", a.stereotype);
    assertEquals("Old", a.stereotypeChange.backup);
    assertEquals("aaaaaaa1", a.stereotypeId);
    assertEquals(ChangeType_V001.ADDED, a.stereotypeElementChange.type);
    assertEquals("Person", a.type);
    assertEquals(":person", diagram.lifelines().get(1).stereotype);
    assertNull(diagram.lifelines().get(2).stereotype);
  }

  /** The tagged values come last, behind the type, with the marks of a class: a whole tag is added or removed, key and
   * value can carry a text mark. A tag may have no value, or a number, a word or a string as its value. */
  @Test
  void lifelineTaggedValues() throws Exception {
    SequenceDiagramModel_V001 diagram = parser.parse("sequencediagram {\n"
      + "  lifeline A <<Service>> : Person {OWNER=hr, TIER=2, persistent=, NOTE=\"a b\"}\n"
      + "  lifeline B {K=v was(blue, old) change(added, blue), W was(blue, X)=1}\n"
      + "  lifeline C\n}");

    List<TaggedValueModel_V001> tags = diagram.lifelines().get(0).taggedValues;
    assertEquals(4, tags.size());
    assertEquals("OWNER", tags.get(0).key);
    assertEquals("hr", tags.get(0).value);
    assertEquals("2", tags.get(1).value);
    assertNull(tags.get(2).value);
    assertEquals("a b", tags.get(3).value);
    assertEquals("Person", diagram.lifelines().get(0).type);
    TaggedValueModel_V001 added = diagram.lifelines().get(1).taggedValues.get(0);
    assertEquals(ChangeType_V001.ADDED, added.change.type);
    assertEquals("old", added.valueChange.backup);
    assertEquals("X", diagram.lifelines().get(1).taggedValues.get(1).keyChange.backup);
    assertTrue(diagram.lifelines().get(2).taggedValues.isEmpty());
  }

  /** A note has an optional place, width, ID, marks and a text, and can stand between lifelines and messages. */
  @Test
  void noteFields() throws Exception {
    SequenceDiagramModel_V001 diagram = parser.parse("sequencediagram {\n"
      + "  lifeline A (aaaaaaaa)\n"
      + "  note (bbbbbbb1) change(removed, blue) at(300, -90) width=140 \"Check\\nbalance\" was(blue, \"Check\")\n"
      + "  note \"free\"\n}");

    assertEquals(2, diagram.notes().size());
    SequenceNoteModel_V001 placed = diagram.notes().get(0);
    assertEquals("bbbbbbb1", placed.id);
    assertEquals(ChangeType_V001.REMOVED, placed.change.type);
    assertEquals(300, placed.position.x);
    assertEquals(-90, placed.position.y);
    assertEquals(Integer.valueOf(140), placed.width);
    assertEquals("Check\nbalance", placed.text);
    assertEquals("Check", placed.textChange.backup);
    SequenceNoteModel_V001 stacked = diagram.notes().get(1);
    assertNull(stacked.id);
    assertNull(stacked.position);
    assertNull(stacked.width);
    assertEquals("free", stacked.text);
  }

  /** A note without text is no note. */
  @Test
  void noteNeedsText() {
    assertThrows(SequenceDiagramParseException.class, () -> parser.parse("sequencediagram { note at(1, 2) }"));
  }

  /** A note has the style of a class diagram note, behind its width and before its text; without one it is standard. */
  @Test
  void noteStyle() throws Exception {
    SequenceDiagramModel_V001 diagram = parser.parse("sequencediagram {\n"
      + "  note width=140 style(fill=\"#FFEE00\", textcolor=\"#112233\", linecolor=\"#cc0000aa\", font=Roboto, "
      + "fontsize=14) \"styled\"\n  note \"plain\"\n}");

    ElementStyleModel_V001 style = diagram.notes().get(0).style;
    assertEquals("#ffee00", style.fill);
    assertEquals("#112233", style.textColor);
    assertEquals("#cc0000aa", style.lineColor);
    assertEquals(FontFamily_V001.ROBOTO, style.font);
    assertEquals(Integer.valueOf(14), style.fontSize);
    assertNull(diagram.notes().get(1).style.fill);
  }

  /** An entry which stands twice, a color which isn't one, an unknown font or size are mistakes with a position. */
  @Test
  void noteStyleMistakes() {
    assertStyleMistake("style(fill=\"#ffee00\", fill=\"#ffffff\")", "line 1:", "\"fill\" twice");
    assertStyleMistake("style(fill=\"yellow\")", "line 1:", "must be a color");
    assertStyleMistake("style(font=Comic)", "line 1:", "The font of a note must be one of");
    assertStyleMistake("style(fontsize=15)", "line 1:", "The font size of a note must be one of");
  }

  private void assertStyleMistake(String style, String position, String message) {
    SequenceDiagramParseException e = assertThrows(SequenceDiagramParseException.class,
      () -> parser.parse("sequencediagram { note " + style + " \"n\" }"));
    assertTrue(e.getMessage().contains(position), e.getMessage());
    assertTrue(e.getMessage().contains(message), e.getMessage());
  }

  /** A lifeline and an actor have a style behind their width and before the stereotype; without one it is standard. */
  @Test
  void lifelineStyle() throws Exception {
    SequenceDiagramModel_V001 diagram = parser.parse("sequencediagram {"
      + " lifeline A (11111111) at(40) width=120 style(fill=\"#E8F0FF\", font=Roboto, fontsize=14) <<Service>> : T\n"
      + " actor B style(linecolor=\"#003399\")\n lifeline C }");

    LifelineModel_V001 styled = diagram.lifelines().get(0);
    assertEquals("#e8f0ff", styled.style.fill);
    assertEquals(FontFamily_V001.ROBOTO, styled.style.font);
    assertEquals(Integer.valueOf(14), styled.style.fontSize);
    assertEquals("Service", styled.stereotype);
    assertEquals("T", styled.type);
    assertEquals("#003399", diagram.lifelines().get(1).style.lineColor);
    assertNull(diagram.lifelines().get(2).style.fill);
  }

  /** A fragment has a style behind its operator and before its text; without one it is standard. */
  @Test
  void fragmentStyle() throws Exception {
    SequenceDiagramModel_V001 diagram = parser.parse("sequencediagram { lifeline A (11111111)\n"
      + " fragment alt style(fill=\"#E8F0FF\", font=Roboto, fontsize=14) \"ok\" covers 11111111 { operand { } }\n"
      + " fragment opt { operand { } } }");

    FragmentModel_V001 styled = diagram.fragments().get(0);
    assertEquals("#e8f0ff", styled.style.fill);
    assertEquals(FontFamily_V001.ROBOTO, styled.style.font);
    assertEquals(Integer.valueOf(14), styled.style.fontSize);
    assertEquals("ok", styled.text);
    assertTrue(diagram.fragments().get(1).style.isStandard());
  }

  /** A mistake in the style of a fragment is reported as such, with the word fragment. */
  @Test
  void fragmentStyleMistake() {
    SequenceDiagramParseException e = assertThrows(SequenceDiagramParseException.class,
      () -> parser.parse("sequencediagram { fragment alt style(font=Comic) { operand { } } }"));

    assertTrue(e.getMessage().contains("The font of a fragment must be one of"), e.getMessage());
  }

  /** A mistake in the style of a lifeline is reported as such, with the word lifeline. */
  @Test
  void lifelineStyleMistake() {
    SequenceDiagramParseException e = assertThrows(SequenceDiagramParseException.class,
      () -> parser.parse("sequencediagram { lifeline A style(font=Comic) }"));

    assertTrue(e.getMessage().contains("The font of a lifeline must be one of"), e.getMessage());
  }

  /** The words of a style are usable as a type and in tagged values, and as the name of a lifeline when quoted. */
  @Test
  void styleWordsAsNames() throws Exception {
    SequenceDiagramModel_V001 diagram = parser.parse("sequencediagram { lifeline \"fill\" : font {style=fontsize} }");

    LifelineModel_V001 lifeline = diagram.lifelines().get(0);
    assertEquals("fill", lifeline.name);
    assertEquals("font", lifeline.type);
    assertEquals("style", lifeline.taggedValues.get(0).key);
    assertEquals("fontsize", lifeline.taggedValues.get(0).value);
  }

  /** An anchor line names the note and its target by their IDs and has an optional ID and change mark. */
  @Test
  void anchorLineFields() throws Exception {
    SequenceDiagramModel_V001 diagram = parser.parse("sequencediagram {\n"
      + "  anchor (cccccc01) change(added, yellow) bbbbbbb1 -- 22222222\n"
      + "  anchor bbbbbbb1 -- aaaaaaa1\n}");

    assertEquals(2, diagram.anchorLines().size());
    AnchorLineModel_V001 marked = diagram.anchorLines().get(0);
    assertEquals("cccccc01", marked.id);
    assertEquals(ChangeType_V001.ADDED, marked.change.type);
    assertEquals("bbbbbbb1", marked.startId);
    assertEquals("22222222", marked.targetId);
    AnchorLineModel_V001 plain = diagram.anchorLines().get(1);
    assertNull(plain.id);
    assertNull(plain.change);
    assertEquals("aaaaaaa1", plain.targetId);
  }

  /** A route has the anchors of both ends and waypoints, the end on a message or lifeline line is a percent. */
  @Test
  void anchorLineRoute() throws Exception {
    SequenceDiagramModel_V001 diagram = parser.parse("sequencediagram {\n"
      + "  anchor bbbbbbb1 -- 22222222 route bbbbbbb1.right@10 (120, 40) (130, 60) 22222222@40%\n"
      + "  anchor bbbbbbb1 -- 22222222 route (1, 2)\n"
      + "  anchor bbbbbbb1 -- 22222222 route 22222222.bottom@20\n}");

    AnchorLineModel_V001 full = diagram.anchorLines().get(0);
    assertEquals(Side_V001.RIGHT, full.start.side);
    assertEquals(10, full.start.offset);
    assertEquals(2, full.waypoints.size());
    assertEquals(130, full.waypoints.get(1).x);
    assertEquals(60, full.waypoints.get(1).y);
    assertTrue(full.end.isOnLine());
    assertEquals(40, full.end.offset);
    AnchorLineModel_V001 waypointOnly = diagram.anchorLines().get(1);
    assertNull(waypointOnly.start);
    assertNull(waypointOnly.end);
    assertEquals(1, waypointOnly.waypoints.size());
    AnchorLineModel_V001 endOnly = diagram.anchorLines().get(2);
    assertNull(endOnly.start);
    assertEquals(Side_V001.BOTTOM, endOnly.end.side);
  }

  /** A side anchor with a percent is a point of that side in percent of its length, not in pixels. */
  @Test
  void anchorLineRouteWithPercentOnSide() throws Exception {
    SequenceDiagramModel_V001 diagram = parser.parse("sequencediagram {\n"
      + "  anchor bbbbbbb1 -- 22222222 route bbbbbbb1.left@5 22222222.right@30%\n}");

    AnchorLineModel_V001 line = diagram.anchorLines().get(0);
    assertFalse(line.start.percent);
    assertEquals(Side_V001.RIGHT, line.end.side);
    assertEquals(30, line.end.offset);
    assertTrue(line.end.percent);
    assertFalse(line.end.isOnLine());
  }

  /** An anchor of a route belongs to the note or to the target, each once. */
  @Test
  void anchorLineRouteAnchorsChecked() {
    assertThrows(SequenceDiagramParseException.class, () -> parser.parse(
      "sequencediagram { anchor bbbbbbb1 -- 22222222 route 99999999.top@3 }"));
    assertThrows(SequenceDiagramParseException.class, () -> parser.parse(
      "sequencediagram { anchor bbbbbbb1 -- 22222222 route 22222222.top@3 22222222.left@4 }"));
  }

  /** An anchor line without its target is no anchor line. */
  @Test
  void anchorLineNeedsBothEnds() {
    assertThrows(SequenceDiagramParseException.class, () -> parser.parse("sequencediagram { anchor bbbbbbb1 -- }"));
  }

  /** A stereotype which begins with a colon refers to a configuration and needs a valid name, like with a class. */
  @Test
  void invalidStereotypeReference() {
    SequenceDiagramParseException error = assertThrows(SequenceDiagramParseException.class,
      () -> parser.parse("sequencediagram {\n  lifeline A <<:not valid>>\n}"));

    assertTrue(error.getMessage().contains("refers to a configuration"), error.getMessage());
  }

  /** A lifeline can be an actor, which is told by the keyword. All the other fields are the same as with a lifeline. */
  @Test
  void actorKind() throws Exception {
    SequenceDiagramModel_V001 diagram = parser.parse(
      "sequencediagram { actor Employee (11111111) at(100) width=90 : Person lifeline Portal }");

    LifelineModel_V001 employee = diagram.lifelines().get(0);
    assertEquals(LifelineKind_V001.ACTOR, employee.kind);
    assertEquals(100, employee.x);
    assertEquals(90, employee.width);
    assertEquals("Person", employee.type);
    assertEquals(LifelineKind_V001.LIFELINE, diagram.lifelines().get(1).kind);
  }

  /** The width of a lifeline head stands behind the position and before the type, and is null without it. */
  @Test
  void lifelineWidth() throws Exception {
    SequenceDiagramModel_V001 diagram = parser.parse(
      "sequencediagram { lifeline A at(100) width=120 : Person lifeline B at(300) }");

    assertEquals(120, diagram.lifelines().get(0).width);
    assertEquals("Person", diagram.lifelines().get(0).type);
    assertNull(diagram.lifelines().get(1).width);
  }

  /** The fields of the messages: kind, ends, text and the mark of a changed text. */
  @Test
  void messageFields() throws Exception {
    SequenceDiagramModel_V001 diagram = parser.parse(example("request-vacation"));

    MessageModel_V001 check = diagram.messages().get(1);
    assertEquals(MessageKind_V001.MESSAGE, check.kind);
    assertEquals("22222222", check.fromId);
    assertEquals("33333333", check.toId);
    assertEquals("check balance", check.text);
    assertEquals("check", check.textChange.backup);
    MessageModel_V001 balanceOk = diagram.messages().get(2);
    assertEquals(MessageKind_V001.RETURN, balanceOk.kind);
    assertNull(balanceOk.id);
  }

  /** message, async and return have the same parts and differ in the kind; async is usable as a type. */
  @Test
  void messageKinds() throws Exception {
    SequenceDiagramModel_V001 diagram = parser.parse("sequencediagram { lifeline A (11111111) : async\n"
      + "  lifeline B (22222222)\n  message 11111111 -> 22222222\n"
      + "  async (aaaaaaa1) change(added, yellow) 11111111 -> 22222222 \"notify\" was(yellow, old)\n"
      + "  return 22222222 -> 11111111 }");

    assertEquals("async", diagram.lifelines().get(0).type);
    assertEquals(MessageKind_V001.MESSAGE, diagram.messages().get(0).kind);
    MessageModel_V001 async = diagram.messages().get(1);
    assertEquals(MessageKind_V001.ASYNC, async.kind);
    assertEquals("aaaaaaa1", async.id);
    assertEquals("notify", async.text);
    assertEquals("old", async.textChange.backup);
    assertEquals(MessageKind_V001.RETURN, diagram.messages().get(2).kind);
  }

  /** A lost message has no lifeline at its end, a found one none at its start; the dot may have a place. */
  @Test
  void lostAndFoundMessages() throws Exception {
    SequenceDiagramModel_V001 diagram = parser.parse("sequencediagram { lifeline A (11111111) : lost\n"
      + "  message 11111111 -> lost \"timeout\"\n  async (aaaaaaa1) found at(-30) -> 11111111 }");

    MessageModel_V001 lost = diagram.messages().get(0);
    assertEquals("11111111", lost.fromId);
    assertNull(lost.toId);
    assertTrue(lost.isLost());
    assertNull(lost.openEndX);
    assertEquals("timeout", lost.text);
    MessageModel_V001 found = diagram.messages().get(1);
    assertNull(found.fromId);
    assertEquals("11111111", found.toId);
    assertTrue(found.isFound());
    assertEquals(-30, found.openEndX);
    assertEquals("lost", diagram.lifelines().get(0).type);
  }

  /** Only message and async can be lost or found, a return can't, and the error names the line. */
  @Test
  void returnWithOpenEnd() {
    SequenceDiagramParseException error = assertThrows(SequenceDiagramParseException.class,
      () -> parser.parse("sequencediagram {\n  lifeline A (11111111)\n  return 11111111 -> lost\n}"));
    assertTrue(error.getMessage().startsWith("line 3:"), error.getMessage());
  }

  /** A create is a message kind with the same parts, but it can't be lost or found. */
  @Test
  void createMessage() throws Exception {
    SequenceDiagramModel_V001 diagram = parser.parse("sequencediagram { lifeline A (11111111)\n"
      + "  lifeline B (22222222)\n  create (aaaaaaa1) 11111111 -> 22222222 \"new\" }");

    assertEquals(MessageKind_V001.CREATE, diagram.messages().get(0).kind);
    assertEquals("22222222", diagram.messages().get(0).toId);
    assertThrows(SequenceDiagramParseException.class,
      () -> parser.parse("sequencediagram { lifeline A (11111111)\n  create 11111111 -> lost }"));
  }

  /** A delete is a message kind like create and can't be lost or found either. */
  @Test
  void deleteMessage() throws Exception {
    SequenceDiagramModel_V001 diagram = parser.parse("sequencediagram { lifeline A (11111111)\n"
      + "  lifeline B (22222222)\n  delete (aaaaaaa1) 11111111 -> 22222222 }");

    assertEquals(MessageKind_V001.DELETE, diagram.messages().get(0).kind);
    assertThrows(SequenceDiagramParseException.class,
      () -> parser.parse("sequencediagram { lifeline A (11111111)\n  delete found -> 11111111 }"));
  }

  /** A message can't have two open ends. */
  @Test
  void bothEndsOpen() {
    assertThrows(SequenceDiagramParseException.class,
      () -> parser.parse("sequencediagram { message found -> lost }"));
  }

  /** An activation names its lifeline, the message which starts it and the one which ends it, the last one may be
   * missing. */
  @Test
  void activationParts() throws Exception {
    SequenceDiagramModel_V001 diagram = parser.parse("sequencediagram { lifeline A (11111111)\n"
      + "  lifeline B (22222222)\n  message (aaaaaaa1) 11111111 -> 22222222 \"call\"\n"
      + "  return (aaaaaaa2) 22222222 -> 11111111 \"ok\"\n"
      + "  activation (eeeeee01) change(added, yellow) 22222222 from aaaaaaa1 to aaaaaaa2\n"
      + "  activation 22222222 from aaaaaaa1 }");

    ActivationModel_V001 activation = diagram.activations().get(0);
    assertEquals(2, diagram.activations().size());
    assertEquals("22222222", activation.lifelineId);
    assertEquals("aaaaaaa1", activation.fromId);
    assertEquals("aaaaaaa2", activation.toId);
    assertEquals("eeeeee01", activation.id);
    assertEquals("added", activation.change.type.keyword());
    assertNull(diagram.activations().get(1).toId);
  }

  /** An activation needs its two keywords from and to. */
  @Test
  void activationMistakes() {
    assertThrows(SequenceDiagramParseException.class,
      () -> parser.parse("sequencediagram { activation 22222222 aaaaaaa1 to aaaaaaa2 }"));
    assertThrows(SequenceDiagramParseException.class,
      () -> parser.parse("sequencediagram { activation 22222222 from aaaaaaa1 aaaaaaa2 }"));
  }

  /** The extension of an activation is a number of units behind its end message, 0 if it has none. */
  @Test
  void activationExtension() throws Exception {
    SequenceDiagramModel_V001 diagram = parser.parse("sequencediagram { lifeline A (11111111)\n"
      + "  lifeline B (22222222)\n  message (aaaaaaa1) 11111111 -> 22222222 \"call\"\n"
      + "  return (aaaaaaa2) 22222222 -> 11111111 \"ok\"\n"
      + "  activation (eeeeee01) 22222222 from aaaaaaa1 to aaaaaaa2 extend=12\n"
      + "  activation (eeeeee02) 22222222 from aaaaaaa1 to aaaaaaa2 }");

    assertEquals(12, diagram.activations().get(0).extension);
    assertEquals(0, diagram.activations().get(1).extension);
  }

  /** The y of a message or a destroy stands behind its ID and change mark, and is null where it is missing. */
  @Test
  void eventPlace() throws Exception {
    SequenceDiagramModel_V001 diagram = parser.parse("sequencediagram { lifeline A (11111111)\n"
      + "  message (aaaaaaa1) change(added, yellow) y=120 11111111 -> lost \"far\"\n  message 11111111 -> lost\n"
      + "  destroy (dddddd01) y=300 11111111\n  destroy 11111111 }");

    assertEquals(120, diagram.messages().get(0).y);
    assertNull(diagram.messages().get(1).y);
    assertEquals(300, diagram.destroys().get(0).y);
    assertNull(diagram.destroys().get(1).y);
  }

  /** A y needs its number, and stands before the lifelines of a message. */
  @Test
  void eventPlaceMistakes() {
    assertThrows(SequenceDiagramParseException.class,
      () -> parser.parse("sequencediagram { lifeline A (11111111) message y=x 11111111 -> lost }"));
    assertThrows(SequenceDiagramParseException.class,
      () -> parser.parse("sequencediagram { lifeline A (11111111) message 11111111 -> lost y=10 }"));
    assertThrows(SequenceDiagramParseException.class,
      () -> parser.parse("sequencediagram { lifeline A (11111111) destroy y 11111111 }"));
  }

  /** A message end names its bar with leaves(...) and arrives(...), behind the text and its place. */
  @Test
  void activationOfAMessageEnd() throws Exception {
    SequenceDiagramModel_V001 diagram = parser.parse("sequencediagram { lifeline A (11111111)\n"
      + "  message 11111111 -> lost \"far\" at(70%, -14) leaves(eeeeee01)\n"
      + "  message 11111111 -> 11111111 arrives(eeeeee02)\n  message 11111111 -> 11111111 leaves(eeeeee03) arrives(eeeeee04)\n"
      + "  message 11111111 -> 11111111 }");

    assertEquals("eeeeee01", diagram.messages().get(0).fromActivationId);
    assertNull(diagram.messages().get(0).toActivationId);
    assertNull(diagram.messages().get(1).fromActivationId);
    assertEquals("eeeeee02", diagram.messages().get(1).toActivationId);
    assertEquals("eeeeee03", diagram.messages().get(2).fromActivationId);
    assertEquals("eeeeee04", diagram.messages().get(2).toActivationId);
    assertNull(diagram.messages().get(3).fromActivationId);
    assertNull(diagram.messages().get(3).toActivationId);
  }

  /** The bar needs an ID in parentheses, and arrives can't come before leaves. */
  @Test
  void activationOfAMessageEndMistakes() {
    assertThrows(SequenceDiagramParseException.class,
      () -> parser.parse("sequencediagram { lifeline A (11111111) message 11111111 -> lost leaves(abc) }"));
    assertThrows(SequenceDiagramParseException.class,
      () -> parser.parse("sequencediagram { lifeline A (11111111) message 11111111 -> lost leaves eeeeee01 }"));
    assertThrows(SequenceDiagramParseException.class, () -> parser.parse("sequencediagram { lifeline A (11111111) "
      + "message 11111111 -> 11111111 arrives(eeeeee01) leaves(eeeeee02) }"));
  }

  /** An extension needs an end message to extend from, and a number. */
  @Test
  void activationExtensionMistakes() {
    assertThrows(SequenceDiagramParseException.class,
      () -> parser.parse("sequencediagram { activation 22222222 from aaaaaaa1 extend=12 }"));
    assertThrows(SequenceDiagramParseException.class,
      () -> parser.parse("sequencediagram { activation 22222222 from aaaaaaa1 to aaaaaaa2 extend=x }"));
  }

  /** The text of a message which the user has moved has a place behind it and behind its change mark. */
  @Test
  void textPlaceOfMessage() throws Exception {
    SequenceDiagramModel_V001 diagram = parser.parse("sequencediagram { lifeline A (11111111)\n"
      + "  message 11111111 -> lost \"far\" was(yellow, near) at(70%, -14)\n  message 11111111 -> lost \"plain\" }");

    MessageModel_V001 moved = diagram.messages().get(0);
    assertEquals(70, moved.textPlace.along);
    assertEquals(-14, moved.textPlace.across);
    assertTrue(moved.textPlace.isPercent);
    assertEquals("near", moved.textChange.backup);
    assertNull(diagram.messages().get(1).textPlace);
  }

  /** A place without a percent sign is a distance in units from the start of the arrow, which may be negative. */
  @Test
  void textPlaceInUnits() throws Exception {
    SequenceDiagramModel_V001 diagram = parser.parse("sequencediagram { lifeline A (11111111)\n"
      + "  message 11111111 -> lost \"a\" at(340, 12)\n  message 11111111 -> lost \"b\" at(-35, -12) }");

    assertFalse(diagram.messages().get(0).textPlace.isPercent);
    assertEquals(340, diagram.messages().get(0).textPlace.along);
    assertEquals(-35, diagram.messages().get(1).textPlace.along);
    assertEquals(-12, diagram.messages().get(1).textPlace.across);
  }

  /** A place needs a text it belongs to. */
  @Test
  void textPlaceWithoutText() {
    assertThrows(SequenceDiagramParseException.class,
      () -> parser.parse("sequencediagram { lifeline A (11111111) message 11111111 -> lost at(70%, 5) }"));
  }

  /** A type reference without a type text is rejected with the line of the error. */
  @Test
  void typeReferenceWithoutType() {
    SequenceDiagramParseException error = assertThrows(SequenceDiagramParseException.class,
        () -> parser.parse("sequencediagram {\n    lifeline A (11111111) type(0a0b0c0d)\n}"));
    assertTrue(error.getMessage().startsWith("line 2:"), error.getMessage());
  }

  /** A change type other than added and removed is rejected. */
  @Test
  void unknownChangeType() {
    SequenceDiagramParseException error = assertThrows(SequenceDiagramParseException.class,
        () -> parser.parse("sequencediagram { lifeline A (11111111) change(moved, yellow) }"));
    assertTrue(error.getMessage().contains("Unknown change type moved"), error.getMessage());
  }

  private static final String FRAGMENT_LIFELINES = "lifeline A (11111111)\nlifeline B (22222222)\n";

  /** All parts of a fragment and its operands, and an inner fragment inside of an operand. */
  @Test
  void fragmentParts() throws Exception {
    SequenceDiagramModel_V001 diagram = parser.parse("sequencediagram {\n" + FRAGMENT_LIFELINES
      + "fragment (fffffff1) change(added, yellow) y=200 loop \"1, *\" covers 11111111 22222222 {\n"
      + "  operand (0f000001) change(added, yellow) height=80 \"balance ok\" was(blue, \"ok\") at(10%, 20%) {\n"
      + "    message (aaaaaaa1) 11111111 -> 22222222 \"book\"\n"
      + "    fragment opt { operand { destroy 22222222 } }\n"
      + "  }\n"
      + "  operand \"else\" { message (aaaaaaa2) 22222222 -> 11111111 \"reject\" }\n"
      + "}\n}");

    FragmentModel_V001 fragment = (FragmentModel_V001) diagram.elements.get(2);
    assertEquals(FragmentOperator_V001.LOOP, fragment.operator);
    assertEquals("fffffff1", fragment.id);
    assertEquals(ChangeType_V001.ADDED, fragment.change.type);
    assertEquals(200, fragment.y);
    assertEquals("1, *", fragment.text);
    assertEquals(List.of("11111111", "22222222"), fragment.coveredLifelineIds);
    assertEquals(2, fragment.operands.size());
    OperandModel_V001 first = fragment.operands.get(0);
    assertEquals("0f000001", first.id);
    assertEquals(ChangeType_V001.ADDED, first.change.type);
    assertEquals(80, first.height);
    assertEquals("balance ok", first.guard);
    assertEquals("ok", first.guardChange.backup);
    assertEquals(10, first.guardPlace.xPercent);
    assertEquals(20, first.guardPlace.yPercent);
    assertEquals(2, first.events.size());
    FragmentModel_V001 inner = (FragmentModel_V001) first.events.get(1);
    assertEquals(FragmentOperator_V001.OPT, inner.operator);
    assertTrue(inner.coveredLifelineIds.isEmpty());
    assertNull(inner.operands.get(0).guard);
    assertNull(inner.operands.get(0).height);
    assertEquals(1, inner.operands.get(0).events.size());
    assertEquals("else", fragment.operands.get(1).guard);
  }

  /** The messages and destroys inside of fragments are part of the flat lists, in the order of the source. */
  @Test
  void eventsInsideOfFragments() throws Exception {
    SequenceDiagramModel_V001 diagram = parser.parse("sequencediagram {\n" + FRAGMENT_LIFELINES
      + "message (aaaaaaa1) 11111111 -> 22222222 \"one\"\n"
      + "fragment alt { operand { message (aaaaaaa2) 11111111 -> 22222222 \"two\" }\n"
      + "  operand { fragment par { operand { message (aaaaaaa3) 22222222 -> 11111111 \"three\" } } } }\n"
      + "destroy (ddddddd1) 22222222\n}");

    assertEquals(List.of("aaaaaaa1", "aaaaaaa2", "aaaaaaa3"), diagram.messages().stream().map(m -> m.id).toList());
    assertEquals(4, diagram.timeline().size());
    assertEquals(2, diagram.fragments().size());
    assertEquals(FragmentOperator_V001.ALT, diagram.fragments().get(0).operator);
    assertEquals(FragmentOperator_V001.PAR, diagram.fragments().get(1).operator);
    assertEquals(5, diagram.elements.size(), "the fragment holds its events itself");
  }

  /** The operator must be one of the list, a fragment needs an operand, and only events stand inside of an operand. */
  @Test
  void fragmentMistakes() {
    SequenceDiagramParseException unknown = assertThrows(SequenceDiagramParseException.class,
      () -> parser.parse("sequencediagram {\n fragment ref { operand { } }\n}"));
    assertTrue(unknown.getMessage().startsWith("line 2:"), unknown.getMessage());
    assertTrue(unknown.getMessage().contains("Unknown fragment operator ref, expected alt, opt, loop"),
      unknown.getMessage());
    assertThrows(SequenceDiagramParseException.class, () -> parser.parse("sequencediagram { fragment alt { } }"));
    assertThrows(SequenceDiagramParseException.class,
      () -> parser.parse("sequencediagram { fragment alt { message 11111111 -> lost } }"));
    assertThrows(SequenceDiagramParseException.class,
      () -> parser.parse("sequencediagram { fragment alt { operand { activation 22222222 from aaaaaaa1 } } }"));
    assertThrows(SequenceDiagramParseException.class,
      () -> parser.parse("sequencediagram { fragment alt { operand { note \"x\" } } }"));
  }

  /** The pushed sides stand behind covers, or behind the text without covers, left before right. */
  @Test
  void fragmentReaches() throws Exception {
    SequenceDiagramModel_V001 diagram = parser.parse("sequencediagram {\n" + FRAGMENT_LIFELINES
      + "fragment alt \"t\" covers 11111111 22222222 left=60 right=20 { operand { } }\n"
      + "fragment opt covers 11111111 right=15 { operand { } }\n"
      + "fragment loop left=5 { operand { } }\n"
      + "fragment par { operand { } }\n}");

    assertEquals(60, diagram.fragments().get(0).leftReach);
    assertEquals(20, diagram.fragments().get(0).rightReach);
    assertNull(diagram.fragments().get(1).leftReach);
    assertEquals(15, diagram.fragments().get(1).rightReach);
    assertEquals(5, diagram.fragments().get(2).leftReach);
    assertNull(diagram.fragments().get(2).rightReach);
    assertNull(diagram.fragments().get(3).leftReach);
    assertEquals(List.of("11111111", "22222222"), diagram.fragments().get(0).coveredLifelineIds);
  }

  /** A distance can't be negative, needs its number and stands in the order left, right. */
  @Test
  void fragmentReachMistakes() {
    SequenceDiagramParseException negative = assertThrows(SequenceDiagramParseException.class,
      () -> parser.parse("sequencediagram {\n fragment alt left=-5 { operand { } }\n}"));
    assertTrue(negative.getMessage().startsWith("line 2:"), negative.getMessage());
    assertTrue(negative.getMessage().contains("can't be negative"), negative.getMessage());
    assertThrows(SequenceDiagramParseException.class,
      () -> parser.parse("sequencediagram { fragment alt right=-1 { operand { } } }"));
    assertThrows(SequenceDiagramParseException.class,
      () -> parser.parse("sequencediagram { fragment alt right=5 left=5 { operand { } } }"));
    assertThrows(SequenceDiagramParseException.class,
      () -> parser.parse("sequencediagram { fragment alt left { operand { } } }"));
    assertThrows(SequenceDiagramParseException.class,
      () -> parser.parse("sequencediagram { fragment alt left=5 covers 11111111 { operand { } } }"));
  }

  /** The guard place is two percents and needs a guard; a height needs its number. */
  @Test
  void operandMistakes() {
    assertThrows(SequenceDiagramParseException.class,
      () -> parser.parse("sequencediagram { fragment alt { operand \"g\" at(10, 20) { } } }"));
    assertThrows(SequenceDiagramParseException.class,
      () -> parser.parse("sequencediagram { fragment alt { operand at(10%, 20%) { } } }"));
    assertThrows(SequenceDiagramParseException.class,
      () -> parser.parse("sequencediagram { fragment alt { operand height=x { } } }"));
    assertThrows(SequenceDiagramParseException.class,
      () -> parser.parse("sequencediagram { fragment alt { operand \"g\" height=80 { } } }"));
  }
}
