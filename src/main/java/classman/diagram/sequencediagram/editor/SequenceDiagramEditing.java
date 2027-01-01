package classman.diagram.sequencediagram.editor;

import classman.diagram.common.editor.AbstractDiagramEditing;
import classman.diagram.common.editor.AttachCandidate;
import classman.diagram.common.editor.AttachCandidatePicker;
import classman.diagram.common.editor.AttachLineHandleMover;
import classman.diagram.common.editor.AttachLineRouting;
import classman.diagram.common.editor.BoxBorderHits;
import classman.diagram.common.editor.Can;
import classman.diagram.common.editor.HandleSelection;
import classman.diagram.common.editor.HostClass;
import classman.diagram.common.editor.HostDiagram;
import classman.diagram.common.editor.LinkMenuActions;
import classman.diagram.common.editor.LinkNameSpecs;
import classman.diagram.common.editor.LinkPlacement;
import classman.diagram.common.editor.ResizeEdge;
import classman.diagram.common.editor.ResizeEdges;
import classman.diagram.common.editor.EditorTexts;
import classman.diagram.common.editor.ElementGroup;
import classman.diagram.common.editor.FormatPainter;
import classman.diagram.common.editor.ElementIds;
import classman.diagram.common.editor.PendingBlankText;
import classman.diagram.common.editor.ResizeSide;
import classman.diagram.common.editor.RubberBand;
import classman.diagram.common.editor.TaggedValueEditing;
import classman.diagram.common.editor.WaypointEndRepair;
import classman.diagram.common.editor.SelectionMarks;
import classman.diagram.common.editor.InlineTextSpec;
import classman.diagram.common.editor.shape.FreeBoxEditing;
import classman.diagram.common.editor.shape.FreeBoxPlacement;
import classman.diagram.common.editor.shape.FreeBoxTool;
import classman.diagram.common.editor.shape.FreeBoxMenuActions;
import classman.diagram.common.editor.shape.FreeBoxOrder;
import classman.diagram.common.editor.shape.ShapeDrag;
import classman.diagram.common.editor.shape.ShapeFormatting;
import classman.diagram.common.editor.shape.ShapeHandle;
import classman.diagram.common.editor.shape.ShapeLook;
import classman.diagram.common.editor.shape.ShapeMoveDrag;
import classman.diagram.common.editor.shape.VanishingShapes;
import classman.diagram.common.model.v001.shape.AbstractShapeModel_V001;
import classman.diagram.common.model.v001.shape.BoxModel_V001;
import classman.diagram.common.render.shape.ShapeLayout;
import classman.model.v001.shared.Metaclass_V001;
import classman.model.v001.shared.ChangeModel_V001;
import classman.model.v001.shared.ChangeType_V001;
import classman.model.v001.shared.ElementStyleModel_V001;
import classman.model.v001.shared.StereotypeReference_V001;
import classman.model.v001.shared.StyleProperty_V001;
import classman.diagram.common.model.v001.change.StereotypeChanger_V001;
import classman.diagram.common.model.v001.change.TaggedValueChanger_V001;
import classman.diagram.common.model.v001.change.StereotypeSlot_V001;
import classman.model.v001.shared.TaggedValueModel_V001;
import classman.diagram.common.model.v001.PositionModel_V001;
import classman.model.v001.shared.RelationEnd_V001;
import classman.diagram.common.render.DiagramStyle;
import classman.diagram.common.render.PathGeometry;
import classman.diagram.common.render.Scene;
import classman.diagram.common.render.SceneConnectionLine;
import classman.diagram.common.render.SceneLine;
import classman.diagram.common.render.TextLeader;
import classman.model.v001.shared.AbstractElementModel_V001;
import classman.diagram.common.model.v001.AbstractDiagramElementModel_V001;
import classman.diagram.common.model.v001.AnchorLineModel_V001;
import classman.diagram.common.model.v001.LinkModel_V001;
import classman.diagram.common.render.LinkArea;
import classman.diagram.common.render.AbstractSceneElement;
import classman.diagram.common.render.AttachTarget;
import classman.diagram.sequencediagram.model.v001.ActivationModel_V001;
import classman.diagram.sequencediagram.model.v001.DestroyModel_V001;
import classman.diagram.sequencediagram.model.v001.FragmentModel_V001;
import classman.diagram.sequencediagram.model.v001.FragmentOperator_V001;
import classman.diagram.sequencediagram.model.v001.LifelineKind_V001;
import classman.diagram.sequencediagram.model.v001.LifelineModel_V001;
import classman.diagram.sequencediagram.model.v001.MessageKind_V001;
import classman.diagram.sequencediagram.model.v001.MessageModel_V001;
import classman.diagram.sequencediagram.model.v001.OperandModel_V001;
import classman.diagram.sequencediagram.model.v001.SequenceDiagramModel_V001;
import classman.diagram.sequencediagram.model.v001.SequenceNoteModel_V001;
import classman.diagram.sequencediagram.model.v001.change.SequenceTextSlots_V001;
import classman.diagram.sequencediagram.model.v001.change.MessageTextChanger_V001;
import classman.diagram.sequencediagram.model.v001.change.LifelineNameChanger_V001;
import classman.diagram.sequencediagram.model.v001.change.NoteTextChanger_V001;
import classman.diagram.sequencediagram.model.v001.change.OperandGuardChanger_V001;
import classman.diagram.sequencediagram.model.v001.change.SequenceElementDeleter_V001;
import classman.diagram.sequencediagram.editor.push.EventKeeping;
import classman.diagram.sequencediagram.editor.push.PushSolver;
import classman.diagram.sequencediagram.editor.push.SequenceModelEdits;
import classman.diagram.sequencediagram.model.v001.io.SequenceDiagramParseException;
import classman.diagram.sequencediagram.model.v001.io.SequenceDiagramParser_V001;
import classman.diagram.sequencediagram.model.v001.io.SequenceDiagramSerializer_V001;
import classman.diagram.sequencediagram.render.AnchorLineArea;
import classman.diagram.sequencediagram.render.ActivationArea;
import classman.diagram.sequencediagram.render.FragmentArea;
import classman.diagram.sequencediagram.render.LifelineArea;
import classman.diagram.sequencediagram.render.MessageArea;
import classman.diagram.sequencediagram.render.NoteArea;
import classman.diagram.sequencediagram.render.OperandArea;
import classman.diagram.sequencediagram.render.SequenceDiagramLayout;

import java.awt.Color;
import java.awt.geom.Line2D;
import java.awt.geom.Point2D;
import java.awt.geom.Rectangle2D;
import java.security.SecureRandom;
import java.util.ArrayList;
import java.util.HashSet;
import java.util.IdentityHashMap;
import java.util.LinkedHashSet;
import java.util.List;
import java.util.Map;
import java.util.Objects;
import java.util.Set;
import java.util.function.Consumer;
import java.util.function.Predicate;
import java.util.stream.Collectors;

/** The operations of the sequence diagram editor on the diagram, without any window. Each operation writes the new
* source and reports it to the host. The host keeps the history: undo and redo are forwarded to it, but only for the
* sources which this editing reported itself, so they never reach back to what happened before the editor was opened. */
public class SequenceDiagramEditing extends AbstractDiagramEditing<SequenceDiagramParseException>
   implements HandleSelection, FreeBoxMenuActions, LinkMenuActions {
 private static final double DEFAULT_LINE_TOLERANCE = 4;
 /** A head which starts higher than this stands in the top row, the others are constructed by a message further down. */
 private static final double HEADS_TOP_ROW_MAX_Y = 1;
 private final SequenceEditorHost host;
 private final SequenceDiagramSerializer_V001 serializer = new SequenceDiagramSerializer_V001();
 private SequenceDiagramModel_V001 model;
 private SequenceDiagramLayout layout;
 private LifelineModel_V001 selected;
 private MessageModel_V001 selectedMessage;
 private SequenceNoteModel_V001 selectedNote;
 private LinkModel_V001 selectedLink;
 private AnchorLineModel_V001 selectedAnchorLine;
 private DestroyModel_V001 selectedDestroy;
 private ActivationModel_V001 selectedActivation;
 private FragmentModel_V001 selectedFragment;
 private BoxModel_V001 selectedFreeBox;
 private BoxModel_V001 pendingFreeText;
 private FreeBoxTool armedFreeBoxTool;
 private FreeBoxPlacement placement;
 private BoxModel_V001 placedFreeText;
 private ShapeLook pickedBoxLook;
 private final FreeBoxEditing freeBoxEditing;
 private final ElementGroup<AbstractElementModel_V001> group = new ElementGroup<>();
 private RubberBand<AbstractElementModel_V001> band;
 private AbstractElementModel_V001 pressedMember;
 private final ElementIds ids = new ElementIds(new SecureRandom());
 private DiagramGesture drag;
 private MessageKind_V001 armedMessageKind;
 private SpecialMessageTool armedSpecialTool;
 private FragmentOperator_V001 armedFragmentOperator;
 private boolean isAnchorToolArmed;
 private boolean isFormatPainterArmed;
 private final FormatPainter formatPainter = new FormatPainter();
 private ConnectionDrawing drawing;
 private LifelineModel_V001 hoveredLifeline;
 private final MessageTextChanger_V001 textChanger = new MessageTextChanger_V001();
 private final StereotypeChanger_V001 stereotypeChanger = new StereotypeChanger_V001();
 private final TaggedValueChanger_V001 taggedValueChanger = new TaggedValueChanger_V001();
 private final NoteTextChanger_V001 noteTextChanger = new NoteTextChanger_V001();
 private final OperandGuardChanger_V001 guardChanger = new OperandGuardChanger_V001();
 private final EditorTexts texts;
 private PendingBlankText pendingStereotype = new PendingBlankText("");
 private TaggedValueEditing taggedValueEditing = new TaggedValueEditing();
 private LifelineTypeEditing typeEditing = new LifelineTypeEditing();
 private final SequenceElementDeleter_V001 deleter = new SequenceElementDeleter_V001();
 private final AttachLineRouting attachLineRouting = new AttachLineRouting();
 private MessageModel_V001 pendingMessage;
 private SequenceModelEdits pendingMessageEdits;
 private final PushSolver pushSolver;
 private SequenceNoteModel_V001 pendingNote;
 private LifelineModel_V001 pendingLifeline;
 private LifelinePositionFreezer pendingLifelineFreezer;
 private final LifelineNameChanger_V001 lifelineNameChanger = new LifelineNameChanger_V001();
 private final List<LifelineModel_V001> lifelinesGivenId = new ArrayList<>();

 /** @throws SequenceDiagramParseException if the source has a syntax error
  * @throws IllegalArgumentException if the diagram refers to a lifeline which it doesn't have */
 public SequenceDiagramEditing(String source, SequenceEditorHost host) throws SequenceDiagramParseException {
   super(host);
   this.host = host;
   this.texts = new EditorTexts(host.locale());
   this.freeBoxEditing = new FreeBoxEditing(box -> host.renderer().minimumHeightOf(box));
   this.pushSolver = new PushSolver(diagram -> host.renderer().laidOut(diagram));
   open(source);
 }

 @Override
 protected void load(String newSource) throws SequenceDiagramParseException {
   model = new SequenceDiagramParser_V001().parse(newSource);
   layout = host.renderer().laidOut(model);
   selected = null;
   selectedMessage = null;
   selectedNote = null;
   selectedLink = null;
   selectedAnchorLine = null;
   selectedDestroy = null;
   selectedActivation = null;
   selectedFragment = null;
   selectedFreeBox = null;
   pendingFreeText = null;
   placement = null;
   placedFreeText = null;
   pickedBoxLook = null;
   group.clear();
   band = null;
   drag = null;
   putToolsAway();
   isAnchorToolArmed = false;
   isFormatPainterArmed = false;
   drawing = null;
   hoveredLifeline = null;
   pendingMessage = null;
   pendingMessageEdits = null;
   pendingNote = null;
   pendingLifeline = null;
   pendingLifelineFreezer = null;
   pendingStereotype = new PendingBlankText("");
   taggedValueEditing = new TaggedValueEditing();
   typeEditing = new LifelineTypeEditing();
   lifelinesGivenId.clear();
 }

 /** @return the name which the diagram has in its source, null if it has none. The editor doesn't change it. */
 public String diagramName() { return model.name; }

 /** @return the model as it is now, in the middle of a drag too: for tests of what the gesture has done so far */
 SequenceDiagramModel_V001 model() { return model; }

 /** @return the layout of the model as it is now, in the middle of a drag too: what the preview shows */
 SequenceDiagramLayout layout() { return layout; }

 /** @return the picture of the diagram as it is now, without what the editing marks: the thicker line of the selection */
 public Scene plainScene() { return layout.scene; }

 /** @return the picture of the diagram as it is now, with the line of the selected anchor line, message or lifeline
  * drawn thicker, and the line of the lifeline which a message that is drawn would end at */
 public Scene scene() {
   Map<AbstractSceneElement, AbstractSceneElement> replacements = new IdentityHashMap<>();
   if (selectedAnchorLine != null) {
     AnchorLineArea area = layout.areaOf(selectedAnchorLine);
     replacements.put(area.line, area.withStrokeWidth(DiagramStyle.SELECTED_LINE_WIDTH).line);
   }
   if (selectedMessage != null) {
     MessageArea area = layout.areaOf(selectedMessage);
     replacements.put(area.line, area.lineWithStrokeWidth(DiagramStyle.SELECTED_LINE_WIDTH));
     for (AbstractSceneElement mark : area.marks) {
       replacements.put(mark, SceneConnectionLine.widened(mark, DiagramStyle.SELECTED_LINE_WIDTH));
     }
   }
   if (selected != null) {
     SceneLine line = layout.areaOf(selected).line;
     replacements.put(line, line.withStrokeWidth(DiagramStyle.SELECTED_LINE_WIDTH));
   }
   LifelineModel_V001 dropCandidate = dropCandidate();
   if (dropCandidate != null) {
     SceneLine line = layout.areaOf(dropCandidate).line;
     replacements.put(line, line.withStrokeWidth(DiagramStyle.SELECTED_LINE_WIDTH));
   }
   if (selectedDestroy != null) {
     for (SceneLine line : layout.areaOf(selectedDestroy).cross) {
       replacements.put(line, line.withStrokeWidth(DiagramStyle.SELECTED_LINE_WIDTH));
     }
   }
   if (replacements.isEmpty()) {
     return layout.scene;
   }
   Scene plain = layout.scene;
   return new Scene(plain.elementsReplacing(replacements), plain.x, plain.y, plain.width, plain.height);
 }

 /** Selects the note whose box is at the point of the diagram, which is drawn on top of the rest, or else the lifeline
  * whose head is there or whose line is at most the tolerance away, or else the message whose text is there or whose
  * arrow is at most the tolerance away, or else the destroy whose X is at most the tolerance away from it, or else
  * the activation whose bar the point is on (before the lifeline and the message, whose line and arrow reach it), or else
  * the fragment whose border is at most the tolerance away or whose pentagon the point is on (before the lifeline, whose
  * line runs below the pentagon), or else the lifeline
  * the anchor line which is at most the tolerance away, or else the free box whose border or text is there (the inside of
 * a box is empty ground), or nothing if there is none. Only one thing is selected at a
  * time. A point on a handle of the selected anchor line, or at the bottom of the bar of the selected activation,
  * keeps it selected. */
 public void selectAt(Point2D point, double tolerance) {
   if (!group.isEmpty() && group.contains(ElementHits.at(layout, point, tolerance))) {
     return;
   }
   if (isOnHandle(point, tolerance) || isOnActivationEnd(point, tolerance)
       || freeBoxHandleAt(point, tolerance) != null) {
     return;
   }
   if (movableMessageTextAt(point) != null && layout.noteAreaAt(point, tolerance) == null) {
     return;
   }
   if (movableGuardAt(point) != null && layout.noteAreaAt(point, tolerance) == null) {
     return;
   }
   select(ElementHits.at(layout, point, tolerance));
 }

 /** Makes the element the only selected one, or selects nothing if it is null. */
 private void select(AbstractElementModel_V001 element) {
   deselect();
   if (element instanceof LifelineModel_V001 lifeline) {
     selected = lifeline;
   }
   else if (element instanceof MessageModel_V001 message) {
     selectedMessage = message;
   }
   else if (element instanceof SequenceNoteModel_V001 note) {
     selectedNote = note;
   }
   else if (element instanceof LinkModel_V001 link) {
     selectedLink = link;
   }
   else if (element instanceof DestroyModel_V001 destroy) {
     selectedDestroy = destroy;
   }
   else if (element instanceof ActivationModel_V001 activation) {
     selectedActivation = activation;
   }
   else if (element instanceof FragmentModel_V001 fragment) {
     selectedFragment = fragment;
   }
   else if (element instanceof AnchorLineModel_V001 anchorLine) {
     selectedAnchorLine = anchorLine;
   }
   else if (element instanceof BoxModel_V001 freeBox) {
     selectedFreeBox = freeBox;
   }
 }

 /** Selects the note, lifeline, message, destroy, activation or anchor line at the point, or nothing if there is none. */
 public void selectAt(Point2D point) {
   selectAt(point, DEFAULT_LINE_TOLERANCE);
 }

 public void deselect() {
   selected = null;
   selectedMessage = null;
   selectedNote = null;
   selectedLink = null;
   selectedAnchorLine = null;
   selectedDestroy = null;
   selectedActivation = null;
   selectedFragment = null;
   selectedFreeBox = null;
   group.clear();
 }

 public boolean hasSelection() {
   return selected != null || selectedMessage != null || selectedNote != null || selectedLink != null || selectedAnchorLine != null
     || selectedDestroy != null || selectedActivation != null || selectedFragment != null || selectedFreeBox != null
     || !group.isEmpty();
 }

 // ---- selecting several elements ----

 /** @return the elements which are selected: the ones of the group, the one which is selected, none if nothing is */
 public List<AbstractElementModel_V001> selectedElements() {
   if (!group.isEmpty()) {
     return group.members();
   }
   AbstractElementModel_V001 single = selectedElement();
   return single != null ? List.of(single) : List.of();
 }

 /** @return whether the selected group is made of notes and links only: such a group can be moved together */
 private boolean isGroupOfAnnotations() {
   List<AbstractElementModel_V001> members = group.members();
   return !members.isEmpty()
     && members.stream().allMatch(member -> member instanceof SequenceNoteModel_V001 || member instanceof LinkModel_V001);
 }

 private <T extends AbstractElementModel_V001> List<T> membersOfGroup(Class<T> type) {
   return group.members().stream().filter(type::isInstance).map(type::cast).toList();
 }

 /** @return the lifelines of the selected group, null if there is no group or something else than lifelines is in it: a
  * group of lifelines only can be moved sideways together */
 private List<LifelineModel_V001> lifelinesOfGroup() {
   List<AbstractElementModel_V001> members = group.members();
   if (members.isEmpty() || !members.stream().allMatch(member -> member instanceof LifelineModel_V001)) {
     return null;
   }
   return members.stream().map(member -> (LifelineModel_V001) member).toList();
 }

 /** @return the free boxes of the selected group, null if there is no group or something else than free boxes is in
  * it: a group of free boxes only can be moved */
 private List<BoxModel_V001> freeBoxesOfGroup() {
   List<AbstractElementModel_V001> members = group.members();
   if (members.isEmpty() || !members.stream().allMatch(member -> member instanceof BoxModel_V001)) {
     return null;
   }
   return members.stream().map(member -> (BoxModel_V001) member).toList();
 }

 /** @return the drag which moves the selected group, null if it can't be moved: a group of notes and links only, of
  * lifelines only, or of free boxes only */
 private DiagramGesture groupDrag(Point2D at) {
   if (isGroupOfAnnotations()) {
     return new AnnotationGroupDrag(membersOfGroup(SequenceNoteModel_V001.class), membersOfGroup(LinkModel_V001.class), at,
       layout, new NotePositionFreezer(layout, model.notes()));
   }
   List<BoxModel_V001> freeBoxes = freeBoxesOfGroup();
   if (freeBoxes != null) {
     return new FreeBoxGesture(freeBoxes.stream().<ShapeDrag>map(box -> new ShapeMoveDrag(box, at)).toList());
   }
   List<LifelineModel_V001> lifelines = lifelinesOfGroup();
   return lifelines == null ? null
     : new LifelineDrag(model, pushSolver, lifelines, at.getX(), layout,
       new LifelinePositionFreezer(layout, model.lifelines()));
 }

 /** Selects the elements together, if there are two or more. One element is selected like any, and none means nothing
  * selected. */
 private void selectElements(List<AbstractElementModel_V001> elements) {
   if (elements.size() < 2) {
     select(elements.isEmpty() ? null : elements.get(0));
     return;
   }
   deselect();
   group.replace(elements);
 }

 /** A press with Ctrl: the element at the point is added to the selected ones, or taken out if it is one of them.
  * Where there is no element, a rectangle is started which adds the elements in it to the selected ones. */
 public void pressWithCtrl(Point2D at, double tolerance) {
   AbstractElementModel_V001 element = ElementHits.at(layout, at, tolerance);
   if (element != null) {
     List<AbstractElementModel_V001> elements = new ArrayList<>(selectedElements());
     if (!elements.remove(element)) {
       elements.add(element);
     }
     selectElements(elements);
     return;
   }
   if (drag == null && drawing == null && band == null) {
     band = new RubberBand<>(at, selectedElements());
   }
 }

 /** Starts to pull a rectangle open from the point, if nothing is selected. Dragging makes it grow, and the elements
  * which lie completely inside of it are selected when the mouse is released. */
 public void startRubberBand(Point2D at) {
   if (!hasSelection() && drag == null && drawing == null) {
     band = new RubberBand<>(at);
   }
 }

 /** Selects everything which can be selected. */
 public void selectAllElements() {
   selectElements(SequenceElementFrames.selectable(model, layout));
 }

 private void finishBand() {
   RubberBand<AbstractElementModel_V001> finished = band;
   band = null;
   if (finished.isAdditive() && !finished.hasMoved()) {
     return;
   }
   selectElements(elementsOf(finished));
 }

 /** @return the elements which the rectangle selects as it is now: the ones which stay, and the ones inside of it */
 private List<AbstractElementModel_V001> elementsOf(RubberBand<AbstractElementModel_V001> pulled) {
   Set<AbstractElementModel_V001> elements = new LinkedHashSet<>(pulled.keptElements());
   elements.addAll(SequenceElementFrames.inside(model, layout, pulled.rectangle()));
   return List.copyOf(elements);
 }

 private SelectionMarks groupMarks() {
   List<AbstractElementModel_V001> shown = band != null ? elementsOf(band) : group.members();
   List<Rectangle2D> frames = new ArrayList<>();
   for (AbstractElementModel_V001 element : shown) {
     frames.add(SequenceElementFrames.of(layout, element));
   }
   return new SelectionMarks(frames, List.of(), List.of(), List.of(), null, null, null,
     band != null ? band.rectangle() : null, null);
 }

 /** @return true if the point is at the bottom of the bar of the selected activation, at most the tolerance away from
  * it, where dragging puts the bottom somewhere else */
 boolean isOnActivationEnd(Point2D point, double tolerance) {
   ActivationArea area = selectedActivation != null ? layout.areaOf(selectedActivation) : null;
   if (area == null) {
     return false;
   }
   Rectangle2D.Double bar = area.bar;
   return Math.abs(point.getY() - bar.getMaxY()) <= tolerance
     && point.getX() >= bar.x - tolerance && point.getX() <= bar.getMaxX() + tolerance;
 }

 /** @return true if the point is on the dot of the selected lost or found message, at most the tolerance away from it,
  * where dragging moves the dot sideways */
 boolean isOnOpenEndOfSelectedMessage(Point2D at, double tolerance) {
   return selectedMessage != null && layout.areaOf(selectedMessage).isOnOpenEnd(at, tolerance);
 }

 private DiagramGesture openEndDrag(Point2D at) {
   String lifelineId = selectedMessage.isFound() ? selectedMessage.toId : selectedMessage.fromId;
   double lifelineX = layout.lifelineAreaWithId(lifelineId).centerX();
   return new OpenEndDrag(layout.areaOf(selectedMessage), lifelineX, at.getX());
 }

 /** @return true if the point is on a handle at an end of the selected message, where dragging hangs the end onto
  * another lifeline */
 boolean isOnEndOfSelectedMessage(Point2D at, double tolerance) {
   return selectedMessage != null && isOnHandle(at, tolerance);
 }

 private boolean isOnArrowOfSelectedMessage(Point2D at, double tolerance) {
   if (selectedMessage == null) {
     return false;
   }
   MessageArea hit = layout.messageAreaAt(at, tolerance);
   return hit != null && hit.message == selectedMessage;
 }

 private DiagramGesture activationResize(Point2D at) {
   ActivationArea area = layout.areaOf(selectedActivation);
   return new ActivationResize(selectedActivation, ActivationEndChoices.of(selectedActivation, layout),
     ActivationReach.of(area, layout, model.isEnded(selectedActivation.lifelineId)), area.bar.getMaxY() - at.getY(), this::ensureId);
 }

 public LifelineModel_V001 selectedLifeline() { return selected; }

 public MessageModel_V001 selectedMessage() { return selectedMessage; }

 public DestroyModel_V001 selectedDestroy() { return selectedDestroy; }

 public ActivationModel_V001 selectedActivation() { return selectedActivation; }

 public SequenceNoteModel_V001 selectedNote() { return selectedNote; }

 /** @return the link which is selected, null if something else or nothing is selected */
 public LinkModel_V001 selectedLink() { return selectedLink; }

 public AnchorLineModel_V001 selectedAnchorLine() { return selectedAnchorLine; }

 /** @return the points of the selected anchor line where it starts, bends and ends, or the two ends of the selected
  * message if they can be hung onto other lifelines, empty if there is none */
 @Override
 public List<Point2D> selectedHandles() {
   if (selectedAnchorLine != null) {
     return layout.areaOf(selectedAnchorLine).points();
   }
   return selectedMessage != null ? MessageEndHandles.pointsOf(model, layout, layout.areaOf(selectedMessage),
     host.trackedChangeSet() != null) : List.of();
 }

 /** @return the end of the selected anchor line which the point is on, null if it is on none: a message has handles at
  * its ends too, but they are no ends of an anchor line, which the menu is about */
 @Override
 public RelationEnd_V001 endHandleAt(Point2D point, double tolerance) {
   return selectedAnchorLine != null ? HandleSelection.super.endHandleAt(point, tolerance) : null;
 }

 /** @return the head of the selected lifeline, null if none is selected */
 public Rectangle2D selectedArea() {
   return selected != null ? layout.areaOf(selected).head : null;
 }

 /** Selects the lifelines whose type is the class with the ID, together. Nothing is selected if there is none. */
 public void selectLifelinesOfType(String classId) {
   selectElements(ReferringElements.lifelinesOfType(model, classId));
 }

 /** Selects the lifelines and fragments which have the text as stereotype, together. Nothing is selected if there is
  * none. */
 public void selectUsersOfStereotype(String stereotypeText) {
   selectElements(ReferringElements.withStereotype(model, stereotypeText));
 }

 /** @return the smallest area which holds the frames of the selection, null if nothing is framed */
 public Rectangle2D selectionArea() {
   Rectangle2D.Double union = null;
   for (Rectangle2D frame : selectionMarks().frames) {
     if (union == null) {
       union = new Rectangle2D.Double(frame.getX(), frame.getY(), frame.getWidth(), frame.getHeight());
     }
     else {
       union.add(frame);
     }
   }
   return union;
 }

 /** @return whether the selected lifeline can be shown where the host keeps its class: the host has a place for it and
  * the type of the lifeline is a class of the host */
 public boolean canShowInModel() {
   return host.canShowInModel() && selected != null && selected.typeId != null;
 }

 /** Shows the class which is the type of the selected lifeline where the host keeps it. */
 public void showSelectionInModel() {
   if (canShowInModel()) {
     host.showInModel(selected.typeId);
   }
 }

 /** @return whether the diagram itself can be shown where the host keeps it: the host has a place for it and the
  * diagram knows its ID */
 public boolean canShowDiagramInModel() {
   return host.canShowInModel() && model.id != null;
 }

 /** Shows the diagram where the host keeps it. */
 public void showDiagramInModel() {
   if (canShowDiagramInModel()) {
     host.showInModel(model.id);
   }
 }

 /** Puts a link to each diagram into the picture, the first with its top left corner at the point and every next one
  * below the one before, as one operation. The links are marked as added while changes are tracked. The last one is
  * selected. Nothing happens without diagrams.
  * @param diagrams the diagrams which the host keeps, with the name and kind which they have now */
 public void putLinks(List<HostDiagram> diagrams, int x, int y) {
   if (diagrams.isEmpty()) {
     return;
   }
   discardPendingNote();
   discardPendingFreeText();
   String changeSet = host.trackedChangeSet();
   LinkModel_V001 last = null;
   int top = Math.max(0, y);
   for (HostDiagram diagram : diagrams) {
     last = LinkPlacement.linkTo(diagram, x, top);
     last.id = ids.newIdNotIn(takenIds());
     if (changeSet != null) {
       last.change = new ChangeModel_V001(ChangeType_V001.ADDED, changeSet);
     }
     model.elements.add(last);
     top += LinkPlacement.DROP_STEP;
   }
   publish();
   select(last);
 }

 /** @return the link which the point is in, the one drawn on top if there are several, null if there is none */
 public LinkModel_V001 linkAt(Point2D point) {
   LinkArea area = layout.linkAreaAt(point);
   return area != null ? area.link : null;
 }

 /** @return whether the selected link leads to a diagram which the host can show */
 @Override
 public boolean canOpenSelectedLink() {
   return selectedLink != null && selectedLink.targetDiagramId() != null
     && host.canOpenDiagram(selectedLink.targetDiagramId());
 }

 /** Shows the diagram which the selected link leads to. Nothing in this diagram changes. */
 @Override
 public void openSelectedLink() {
   if (canOpenSelectedLink()) {
     host.openDiagram(selectedLink.targetDiagramId());
   }
 }

 @Override
 public boolean canShowSelectedLinkTargetInModel() {
   return host.canShowInModel() && canOpenSelectedLink();
 }

 @Override
 public void showSelectedLinkTargetInModel() {
   if (canShowSelectedLinkTargetInModel()) {
     host.showInModel(selectedLink.targetDiagramId());
   }
 }

 /** @return whether the selected link has a name which the user can change: no change set has removed it */
 @Override
 public boolean canRenameSelectedLink() {
   return selectedLink != null && !selectedLink.isRemoved();
 }

 /** @return whether the point is on the name of the selected link, the lower part of it, and not on its icon */
 public boolean isOnNameOfSelectedLink(Point2D point) {
   LinkArea area = selectedLink != null ? layout.areaOf(selectedLink) : null;
   return area != null && area.isOnName(point);
 }

 /** @return what the text field for the name of the link needs to know */
 InlineTextSpec linkNameSpecOf(LinkModel_V001 link) {
   return LinkNameSpecs.of(layout.areaOf(link), trackedFieldColor());
 }

 /** Gives the link the name which the user typed, which is one operation, see {@link LinkModel_V001#rename}. Nothing
  * happens if the name stays as it is, or a change set has removed the link. */
 void setLinkName(LinkModel_V001 link, String text) {
   if (!link.isRemoved() && link.rename(text)) {
     publish();
   }
 }

 /** @return what the canvas shows to mark the selection: a frame around the head of the selected lifeline, or around
  * the box of the selected note, and while a message is drawn the line of the message and a frame
  * around the lifeline it would end at. A selected message has no frame, its line is drawn thicker, see {@link #scene}. */
 public SelectionMarks selectionMarks() {
   if (drawing != null && drawing.area() != null) {
     return SelectionMarks.drawingArea(drawing.area(), drawing.frames());
   }
   if (drawing != null) {
     return SelectionMarks.hanging(drawing.line(), drawing.frames(), drawing.ghostBars());
   }
   if (drag != null && drag.marks() != null) {
     return drag.marks();
   }
   if (band != null || !group.isEmpty()) {
     return groupMarks();
   }
   if (dropCandidate() != null) {
     return SelectionMarks.framing(List.of(layout.areaOf(dropCandidate()).head));
   }
   if (selectedAnchorLine != null) {
     Rectangle2D connectionTarget = drag != null ? drag.connectionTarget() : null;
     return SelectionMarks.handles(draggableHandles(),
       connectionTarget != null ? List.of(connectionTarget) : List.of());
   }
   if (selected != null) {
     return SelectionMarks.framing(List.of(selectedArea()));
   }
   if (selectedFreeBox != null) {
     return freeBoxMarks();
   }
   if (selectedNote != null) {
     return SelectionMarks.framing(List.of(layout.areaOf(selectedNote).frame));
   }
   if (selectedLink != null) {
     return SelectionMarks.framing(List.of(layout.areaOf(selectedLink).frame));
   }
   if (selectedActivation != null) {
     return SelectionMarks.framing(List.of(layout.areaOf(selectedActivation).bar));
   }
   if (selectedFragment != null) {
     return SelectionMarks.framing(List.of(layout.areaOf(selectedFragment).box));
   }
   if (selectedMessage != null) {
     return SelectionMarks.handlesAndLeaders(selectedHandles(), selectedMessageLeaders());
   }
   return SelectionMarks.none();
 }

 // ---- deleting ----

 /** Deletes the selected lifeline with the messages which start or end at it, or the selected message, note, activation or anchor
  * line, as one operation, and selects nothing afterwards. What hangs on the element goes with it: the anchor lines of
  * a note, lifeline or message, the bars of a lifeline, the messages linked with a deleted bar, and the bar which a
  * deleted message starts, see {@code SequenceDeletionCascade_V001}. While changes are tracked, what the change set has
  * added is removed and the rest is marked as removed, so that the deletion can be rejected. Several selected elements
  * of any kinds are deleted together, as one operation: one which has gone with another is not deleted twice. Nothing
  * happens if nothing is selected. */
 public void deleteSelected() {
   List<AbstractElementModel_V001> elements = selectedElements();
   if (elements.isEmpty()) {
     return;
   }
   ActivationAssignments.complete(layout, this::ensureId);
   SequenceDiagramLayout before = layout;
   String changeSet = host.trackedChangeSet();
   for (AbstractElementModel_V001 element : elements) {
     if (model.allElements().contains(element)) {
       deleteFromModel(element, changeSet);
     }
   }
   EventKeeping.keepInPlace(model, before, diagram -> host.renderer().laidOut(diagram));
   deselect();
   publish();
 }

 /** Deletes the element with what goes with it: while changes are tracked it is marked as removed, or gone at once if
  * the change set has added it. */
 private void deleteFromModel(AbstractElementModel_V001 element, String changeSet) {
   if (changeSet != null) {
     ensureId(element);
     deleter.delete(model, element, changeSet);
   }
   else {
     deleter.delete(model, element);
   }
 }

 private AbstractElementModel_V001 selectedElement() {
   if (selected != null) {
     return selected;
   }
   if (selectedMessage != null) {
     return selectedMessage;
   }
   if (selectedNote != null) {
     return selectedNote;
   }
   if (selectedLink != null) {
     return selectedLink;
   }
   if (selectedFragment != null) {
     return selectedFragment;
   }
   if (selectedFreeBox != null) {
     return selectedFreeBox;
   }
   return selectedAnchorLine != null ? selectedAnchorLine : selectedDestroy != null ? selectedDestroy : selectedActivation;
 }

 // ---- the waypoints of an anchor line ----

 /** Deletes the waypoint of the selected anchor line which the point is on, as one operation. The handles at the ends
  * of the line are no waypoints. Not marked as a change, a route never is.
  * @return true if a waypoint was deleted */
 public boolean deleteWaypointAt(Point2D point, double tolerance) {
   if (selectedAnchorLine == null) {
     return false;
   }
   int handle = handleIndexAt(point, tolerance);
   boolean isWaypoint = handle > 0 && handle <= selectedAnchorLine.waypoints.size();
   if (isWaypoint) {
     attachLineRouting.deleteWaypoint(selectedAnchorLine, handle - 1);
     publish();
   }
   return isWaypoint;
 }

 /** Puts a new waypoint on the selected anchor line, at the point of the line which is closest to the given point, if
  * that is at most the tolerance away from it and not on a handle, as one operation. Not marked as a change.
  * @return true if a waypoint was added */
 public boolean insertWaypointAt(Point2D point, double tolerance) {
   if (selectedAnchorLine == null) {
     return false;
   }
   AnchorLineArea area = layout.areaOf(selectedAnchorLine);
   if (area.distanceTo(point) > tolerance || handleIndexAt(point, tolerance) >= 0) {
     return false;
   }
   int segment = area.nearestSegment(point);
   attachLineRouting.insertWaypoint(selectedAnchorLine, segment, area.nearestPointOnSegment(segment, point));
   publish();
   return true;
 }

 /** @return whether the end of the selected anchor line is fixed at a point, so that it can be linked to the center of
  * the note or the derived point on the target again; no if no anchor line is selected */
 public Can canCenterEnd(RelationEnd_V001 end) {
   if (selectedAnchorLine == null) {
     return Can.NOT;
   }
   return attachLineRouting.canReset(selectedAnchorLine, end, texts);
 }

 /** Lets the layout work out the end of the selected anchor line again. Not marked as a change, a route never is. One
  * operation. Nothing happens if the user may not. */
 public void centerEnd(RelationEnd_V001 end) {
   if (!canCenterEnd(end).can()) {
     return;
   }
   attachLineRouting.reset(selectedAnchorLine, end);
   publish();
 }

 // ---- moving a lifeline ----

 /** Starts to drag, from the point where the mouse was pressed: the selected note, or a side of it, or a side of a head, if the point is at most the
  * tolerance away from it, which makes that lifeline the selected one, else the selected lifeline, if there is one.
  * Nothing is dragged if the user only clicks. */
 public void startDrag(Point2D at, double tolerance) {
   pressedMember = null;
   if (!group.isEmpty()) {
     pressedMember = ElementHits.at(layout, at, tolerance);
     drag = groupDrag(at);
     return;
   }
   if (selectedAnchorLine != null) {
     drag = anchorLineHandleDrag(at, tolerance);
     return;
   }
   if (selectedActivation != null) {
     drag = isOnActivationEnd(at, tolerance)
       ? activationResize(at)
       : new BarDragChoice(at, new BarDrag(model, selectedActivation, pushSolver, at.getY()),
         new BarHangDrag(model, layout, selectedActivation, pushSolver, this::ensureId));
     return;
   }
   if (selectedFragment != null) {
     ResizeEdge<FragmentArea> edge = fragmentEdgeAt(at, tolerance);
     OperandDivider divider = dividerOfSelectedFragment(at, tolerance);
     OperandArea guard = movableGuardAt(at);
     if (guard != null) {
       drag = new GuardTextDrag(guard, at);
     }
     else if (edge != null && edge.item.fragment == selectedFragment) {
       drag = new FragmentEdgeDrag(model, layout, selectedFragment, edge.side, at.getX());
     }
     else if (isOnPentagonOfSelectedFragment(at)) {
       drag = new FragmentDrag(model, selectedFragment, pushSolver, at.getY());
     }
     else if (divider != null) {
       drag = new OperandDividerDrag(model, divider, pushSolver, at.getY());
     }
     else {
       drag = null;
     }
     return;
   }
   if (selectedFreeBox != null) {
     ShapeDrag freeBoxDrag = freeBoxEditing.dragOf(selectedFreeBox, layout.freeBoxOf(selectedFreeBox), at, tolerance);
     drag = freeBoxDrag == null ? null : new FreeBoxGesture(List.of(freeBoxDrag));
     return;
   }
   if (selectedLink != null) {
     LinkArea linkArea = layout.areaOf(selectedLink);
     drag = linkArea != null && linkArea.frame.contains(at) ? new LinkGesture(selectedLink, at) : null;
     return;
   }
   if (selectedNote != null) {
     NotePositionFreezer freezer = new NotePositionFreezer(layout, model.notes());
     ResizeEdge<NoteArea> noteEdge = noteEdgeAt(at, tolerance);
     drag = noteEdge != null && noteEdge.item.note == selectedNote
       ? new NoteResize(selectedNote, noteEdge.side, layout, minimumWidthOf(selectedNote), freezer)
       : new NoteDrag(selectedNote, at, layout, freezer);
     return;
   }
   if (isOnOpenEndOfSelectedMessage(at, tolerance)) {
     drag = openEndDrag(at);
     return;
   }
   int endHandle = selectedMessage != null ? handleIndexAt(at, tolerance) : -1;
   if (endHandle >= 0) {
     MessageArea area = layout.areaOf(selectedMessage);
     boolean isSourceEnd = MessageEndHandles.sidesOf(model, layout, area, host.trackedChangeSet() != null)
       .get(endHandle);
     drag = new MessageEndDrag(model, layout, area, isSourceEnd, tolerance, pushSolver,
       () -> new NewBars(ids, this::takenIds, host.trackedChangeSet()), this::ensureId);
     return;
   }
   MessageArea movableText = movableMessageTextAt(at);
   if (movableText != null) {
     drag = new MessageTextDrag(movableText, at, tolerance);
     return;
   }
   if (isOnArrowOfSelectedMessage(at, tolerance)) {
     drag = new MessageDrag(model, selectedMessage, pushSolver, at.getY(),
       () -> new NewBars(ids, this::takenIds, host.trackedChangeSet()));
     return;
   }
   ResizeEdge<LifelineArea> edge = resizeEdgeAt(at, tolerance);
   if (edge != null) {
     selected = edge.item.lifeline;
     selectedMessage = null;
     selectedAnchorLine = null;
     drag = new LifelineResize(edge.item.lifeline, edge.side, layout, minimumWidthOf(edge.item.lifeline),
       new LifelinePositionFreezer(layout, model.lifelines()));
   }
   else {
     drag = selected != null
       ? new LifelineDrag(model, pushSolver, List.of(selected), at.getX(), layout,
         new LifelinePositionFreezer(layout, model.lifelines()))
       : null;
   }
 }

 /** Starts to drag the selected lifeline, if there is one, from the point where the mouse was pressed. */
 public void startDrag(Point2D at) {
   startDrag(at, DEFAULT_LINE_TOLERANCE);
 }

 // ---- moving by keys ----

 /** @return true if the selected element can be moved by that distance: a note any way, a lifeline sideways, a message,
  * a bar and a fragment up and down. Nothing can while the mouse is dragging or a message is drawn. */
 public boolean canNudge(int dx, int dy) {
   if (drag != null || drawing != null || band != null) {
     return false;
   }
   boolean canMoveSideways = selectedNote != null || selectedLink != null || selected != null || isGroupOfAnnotations()
     || lifelinesOfGroup() != null || isFreeBoxMovable();
   boolean canMoveUpAndDown = selectedNote != null || selectedLink != null || selectedMessage != null
     || selectedActivation != null || selectedFragment != null || isGroupOfAnnotations() || isFreeBoxMovable();
   return dx != 0 && canMoveSideways || dy != 0 && canMoveUpAndDown;
 }

 private boolean isFreeBoxMovable() {
   return selectedFreeBox != null || freeBoxesOfGroup() != null;
 }

 /** Moves the selected element by the distance, as dragging it by that distance with the mouse would, so the same rules
  * hold: what is pushed, what stops. One operation. Nothing happens if the element can't move that way, or if the
  * drop would not be allowed. */
 public void nudgeSelected(int dx, int dy) {
   if (!canNudge(dx, dy)) {
     return;
   }
   Point2D start = new Point2D.Double(0, 0);
   if (!group.isEmpty()) {
     drag = groupDrag(start);
   }
   else if (selectedActivation != null) {
     drag = new BarDrag(model, selectedActivation, pushSolver, 0);
   }
   else if (selectedFragment != null) {
     drag = new FragmentDrag(model, selectedFragment, pushSolver, 0);
   }
   else if (selectedNote != null) {
     drag = new NoteDrag(selectedNote, start, layout, new NotePositionFreezer(layout, model.notes()));
   }
   else if (selectedLink != null) {
     drag = new LinkGesture(selectedLink, start);
   }
   else if (selectedFreeBox != null) {
     drag = new FreeBoxGesture(List.of(freeBoxEditing.moveFromOrigin(selectedFreeBox)));
   }
   else if (selectedMessage != null) {
     drag = new MessageDrag(model, selectedMessage, pushSolver, 0,
       () -> new NewBars(ids, this::takenIds, host.trackedChangeSet()));
   }
   else {
     drag = new LifelineDrag(model, pushSolver, List.of(selected), 0, layout,
       new LifelinePositionFreezer(layout, model.lifelines()));
   }
   drag.to(new Point2D.Double(dx, dy));
   endDrag();
 }

 /** @return the note or link which the anchor line starts at, null if the diagram has none with that ID */
 private AbstractElementModel_V001 startOf(AnchorLineModel_V001 anchorLine) {
   for (SequenceNoteModel_V001 note : model.notes()) {
     if (anchorLine.startId.equals(note.id)) {
       return note;
     }
   }
   for (LinkModel_V001 link : model.links()) {
     if (anchorLine.startId.equals(link.id)) {
       return link;
     }
   }
   return null;
 }

 /** A line which starts at a link has no handle at its start: where it leaves the link is always worked out. */
 @Override
 public int handleIndexAt(Point2D point, double tolerance) {
   int handle = HandleSelection.super.handleIndexAt(point, tolerance);
   return handle == 0 && startsAtLink() ? -1 : handle;
 }

 private boolean startsAtLink() {
   return selectedAnchorLine != null && startOf(selectedAnchorLine) instanceof LinkModel_V001;
 }

 /** @return the handles which are marked, those of {@link #selectedHandles()} which the user can drag */
 private List<Point2D> draggableHandles() {
   List<Point2D> handles = selectedHandles();
   return startsAtLink() ? handles.subList(1, handles.size()) : handles;
 }

 /** @return the drag of the handle of the selected anchor line which the point is at, null if it is at none */
 private DiagramGesture anchorLineHandleDrag(Point2D at, double tolerance) {
   int handle = handleIndexAt(at, tolerance);
   AbstractElementModel_V001 note = startOf(selectedAnchorLine);
   AttachTarget target = layout.attachTargetWithId(selectedAnchorLine.targetId);
   if (handle < 0 || note == null || target == null) {
     return null;
   }
   Rectangle2D noteArea = SequenceElementFrames.of(layout, note);
   LifelineArea endLifeline = layout.lifelineAreaWithId(selectedAnchorLine.targetId);
   List<Point2D> path = selectedHandles();
   WaypointEndRepair endRepair = new WaypointEndRepair(handle, path.size(), noteArea,
     endLifeline != null ? endLifeline.head : null);
   AttachCandidate own = new AttachCandidate(selectedAnchorLine.targetId, target,
     layout.attachFrameWithId(selectedAnchorLine.targetId));
   return new AnchorLineHandleDrag(new AttachLineHandleMover(selectedAnchorLine, noteArea, handle, path, at, own,
     anchorLinePicker(selectedAnchorLine, note), endRepair), tolerance);
 }

 /** @return what decides which lifeline or message the end of the line is hung onto: any one the note is not attached
  * to by another line, but while changes are tracked none, unless a change set has added the line, because the
  * format can't mark a changed target, and none for a line which a change set has removed. A target without an ID is
  * given one when the end is hung onto it. */
 private AttachCandidatePicker anchorLinePicker(AnchorLineModel_V001 line, AbstractElementModel_V001 note) {
   if (line.isRemoved() || host.trackedChangeSet() != null && line.change == null) {
     return (point, tolerance) -> null;
   }
   Set<String> takenIds = attachedIdsOf(note, line);
   return (point, tolerance) -> {
     AnchorTargetPick pick = AnchorTargetPick.at(layout, point, tolerance, takenIds);
     if (pick == null) {
       return null;
     }
     AbstractElementModel_V001 element = pick.element;
     return new AttachCandidate(() -> element.id, () -> ensureId(element), () -> element.id = null, pick.target,
       pick.frame);
   };
 }

 /** @return the side of a note which the point is at, where dragging changes its width: at most the tolerance away
  * from the left or right side, along the height of the note. The note which is drawn on top wins. Null if the point
  * is at none. */
 ResizeEdge<NoteArea> noteEdgeAt(Point2D point, double tolerance) {
   return ResizeEdges.at(this, layout.noteAreas, area -> area.frame, point, tolerance);
 }

 /** @return the side of a note or a head which the point is at, where dragging changes the width, null if it is at
  * none */
 ResizeSide resizeSideAt(Point2D point, double tolerance) {
   ResizeEdge<NoteArea> noteEdge = noteEdgeAt(point, tolerance);
   if (noteEdge != null) {
     return noteEdge.side;
   }
   ResizeEdge<FragmentArea> fragmentEdge = fragmentEdgeAt(point, tolerance);
   if (fragmentEdge != null) {
     return fragmentEdge.side;
   }
   ResizeEdge<LifelineArea> edge = resizeEdgeAt(point, tolerance);
   return edge != null ? edge.side : null;
 }

 /** @return the line below an operand of the selected fragment which the point is on, where dragging makes the operand
  * higher or lower: a line between two operands or the bottom edge of the box; null if the point is on none */
 OperandDivider dividerOfSelectedFragment(Point2D point, double tolerance) {
   OperandDivider hit = FragmentHits.dividerAt(layout, point, tolerance);
   return hit != null && hit.fragment.fragment == selectedFragment ? hit : null;
 }

 /** @return true if the point is on a line below an operand of a fragment, whatever is selected */
 boolean isOnDividerOfFragment(Point2D point, double tolerance) {
   return FragmentHits.dividerAt(layout, point, tolerance) != null;
 }

 /** @return true if the point is on the pentagon of the selected fragment, which is grabbed to move the fragment up or
  * down */
 boolean isOnPentagonOfSelectedFragment(Point2D point) {
   return selectedFragment != null && layout.areaOf(selectedFragment).pentagon.contains(point);
 }

 /** @return the left or right side of a fragment box which the point is at, where dragging changes which lifelines it
  * covers: the innermost fragment wins. Null if the point is at none, or over a note. */
 ResizeEdge<FragmentArea> fragmentEdgeAt(Point2D point, double tolerance) {
   if (layout.noteAreaAt(point, tolerance) != null) {
     return null;
   }
   return ResizeEdges.at(this, layout.fragmentAreas, area -> area.box, point, tolerance);
 }

 /** @return the side of a head which the point is at, where dragging changes its width: at most the tolerance away
  * from the left or right side, along the height of the head. The head which is drawn on top wins. Null if the point is
  * at none or over a note. */
 ResizeEdge<LifelineArea> resizeEdgeAt(Point2D point, double tolerance) {
   if (layout.noteAreaAt(point, tolerance) != null) {
     return null;
   }
   return ResizeEdges.at(this, layout.lifelineAreas, area -> area.head, point, tolerance);
 }

 /** @return the width below which the note can't be made: what the layout makes of it with the least width */
 private double minimumWidthOf(SequenceNoteModel_V001 note) {
   Integer widthBefore = note.width;
   note.width = 1;
   double minimum = host.renderer().laidOut(model).areaOf(note).frame.width;
   note.width = widthBefore;
   return minimum;
 }

 /** @return the width below which the head can't be made: what the layout makes of it with the least width */
 private double minimumWidthOf(LifelineModel_V001 lifeline) {
   Integer widthBefore = lifeline.width;
   lifeline.width = 1;
   double minimum = host.renderer().laidOut(model).areaOf(lifeline).head.getWidth();
   lifeline.width = widthBefore;
   return minimum;
 }

 /** Shows the dragged lifeline or note, or the message which is drawn, where the mouse is. Nothing is reported to the host
  * until the drag ends. */
 public void dragTo(Point2D at) {
   if (placement != null) {
     pullPlacement(at);
   }
   else if (band != null) {
     band.to(at);
   }
   else if (drawing != null) {
     drawing.to(at, layout);
   }
   else if (drag != null) {
     drag.to(at);
     layout = host.renderer().laidOut(model);
   }
 }

 /** @return true while a drag has moved something and letting go now would not work: the diagram would break a rule
  * which it didn't break before (or a lifeline would be too close to another), so the drag would be put back */
 public boolean isDropForbidden() {
   return drag != null && drag.isDropForbidden(layout) || drawing != null && drawing.isForbidden();
 }

 /** Leaves the dragged lifeline or note where it is. If it has moved, that is one operation. A lifeline which would end up
  * with its head closer than 12 units to the head of another one (or over it) is put back where it was: nothing is
  * reported then, so the history doesn't get an entry. A message which is drawn and ends at a lifeline becomes the
  * pending message, see {@link #hasPendingMessage()}. */
 public void endDrag() {
   if (placement != null) {
     finishPlacement();
     return;
   }
   if (band != null) {
     finishBand();
     return;
   }
   if (drawing != null) {
     endDrawing();
     return;
   }
   DiagramGesture ended = drag;
   drag = null;
   AbstractElementModel_V001 pressed = pressedMember;
   pressedMember = null;
   if (ended == null || !ended.hasMoved()) {
     if (pressed != null && !group.isEmpty()) {
       select(pressed);
     }
     return;
   }
   try {
     ended.finish();
     layout = host.renderer().laidOut(model);
   }
   catch (IllegalArgumentException | IllegalStateException cannotFinish) {
     ended.cancel();
     layout = host.renderer().laidOut(model);
     return;
   }
   if (!ended.isAcceptable(layout)) {
     ended.cancel();
     layout = host.renderer().laidOut(model);
     return;
   }
   publish();
 }

 /** Puts the dragged lifeline back where it was before the drag, or stops the message which is drawn.
  * @return false if there was no drag which had moved something, and no message was drawn */
 public boolean cancelDrag() {
   if (placement != null) {
     cancelPlacement();
     return true;
   }
   if (band != null) {
     band = null;
     return true;
   }
   if (drawing != null) {
     drawing = null;
     return true;
   }
   DiagramGesture cancelled = drag;
   drag = null;
   pressedMember = null;
   if (cancelled == null || !cancelled.hasMoved()) {
     return false;
   }
   cancelled.cancel();
   layout = host.renderer().laidOut(model);
   return true;
 }

 // ---- moving the text of a message ----

 /** @return the area of the selected message if the point is on its text and the message has one: the user can move
  * that text along the arrow. Null if not. */
 public MessageArea movableMessageTextAt(Point2D point) {
   if (selectedMessage == null || selectedMessage.text == null || selectedMessage.text.isEmpty()) {
     return null;
   }
   MessageArea area = layout.areaOf(selectedMessage);
   return area.textArea.contains(point) ? area : null;
 }

 /** @return true if the user has put the text of the message somewhere, so that the layout doesn't place it */
 public boolean hasFixedTextPlace(MessageModel_V001 message) {
   return message.textPlace != null;
 }

 /** Gives the text of the message back to the layout, which centers it above the arrow. Not marked as a change while
  * changes are tracked, as moving it isn't. One operation. */
 public void resetTextPlace(MessageModel_V001 message) {
   if (hasFixedTextPlace(message)) {
     message.textPlace = null;
     publish();
   }
 }

 /** @return the operand of the selected fragment whose guard is drawn where the point is, which can be moved, null if
  * the point is on none */
 public OperandArea movableGuardAt(Point2D point) {
   if (selectedFragment == null) {
     return null;
   }
   return FragmentHits.guardAt(layout.areaOf(selectedFragment), point);
 }

 /** @return true if the user has put the guard of the operand somewhere, so that the layout doesn't place it */
 public boolean hasFixedGuardPlace(OperandModel_V001 operand) {
   return operand.guardPlace != null;
 }

 /** Gives the guard of the operand back to the layout, which puts it in the top left corner of the operand. Not marked
  * as a change while changes are tracked, as moving it isn't. One operation. */
 public void resetGuardPlace(OperandModel_V001 operand) {
   if (hasFixedGuardPlace(operand)) {
     operand.guardPlace = null;
     publish();
   }
 }

 /** @return the thin line which joins the text of the selected message to its arrow if the user has put it far from
  * it, none otherwise */
 private List<Line2D> selectedMessageLeaders() {
   if (selectedMessage == null || selectedMessage.textPlace == null) {
     return List.of();
   }
   MessageArea area = layout.areaOf(selectedMessage);
   List<Point2D> arrow = area.path();
   Line2D.Double leader = TextLeader.of(arrow, area.textArea, selectedMessage.textPlace.across,
     selectedMessage.textPlace.distanceAlong(PathGeometry.length(arrow)));
   return leader == null ? List.of() : List.of(leader);
 }

 // ---- adding a message ----

 /** Arms the tool for the kind of message, or puts it away if it is armed already. */
 public void toggleMessageTool(MessageKind_V001 kind) {
   armMessageTool(armedMessageKind == kind ? null : kind);
 }

 /** Arms the tool for the kind of message, or puts every tool away if it is null. */
 public void armMessageTool(MessageKind_V001 kind) {
   putToolsAway();
   armedMessageKind = kind;
   isAnchorToolArmed = false;
   isFormatPainterArmed = false;
   hoveredLifeline = null;
   deselect();
 }

 /** Arms the tool which makes a message by a click or a drag of its own, or puts it away if it is armed already. */
 public void toggleSpecialTool(SpecialMessageTool tool) {
   armSpecialTool(armedSpecialTool == tool ? null : tool);
 }

 /** Arms the tool which makes a message by a click or a drag of its own, or puts every tool away if it is null. */
 public void armSpecialTool(SpecialMessageTool tool) {
   putToolsAway();
   armedSpecialTool = tool;
   isAnchorToolArmed = false;
   isFormatPainterArmed = false;
   hoveredLifeline = null;
   deselect();
 }

 /** Arms the tool which draws a fragment with the operator, or puts it away if it is armed with that operator already. */
 public void toggleFragmentTool(FragmentOperator_V001 operator) {
   FragmentOperator_V001 wasArmed = armedFragmentOperator;
   armFragmentTool(wasArmed == operator ? null : operator);
 }

 /** Arms the tool which draws a fragment with the operator, or puts every tool away if it is null. */
 public void armFragmentTool(FragmentOperator_V001 operator) {
   putToolsAway();
   armedFragmentOperator = operator;
   isAnchorToolArmed = false;
   isFormatPainterArmed = false;
   hoveredLifeline = null;
   deselect();
 }

 private void putToolsAway() {
   armedMessageKind = null;
   armedSpecialTool = null;
   armedFragmentOperator = null;
   armedFreeBoxTool = null;
 }

 /** Remembers the lifeline which a press at the point would start a message at, while the tool for messages is armed
  * and no message is drawn yet: the one whose head is there or whose line is at most the tolerance away, unless it has
  * ended. It is marked like the lifeline which a message that is drawn would end at.
  * @return true if that changed the lifeline which is marked, so that the canvas must show the diagram again */
 public boolean hoverAt(Point2D at, double tolerance) {
   LifelineArea hit = armedMessageKind != null && drawing == null ? layout.areaAt(at, tolerance) : null;
   LifelineModel_V001 hovered = hit != null && !model.isEnded(hit.lifeline.id) ? hit.lifeline : null;
   boolean isChanged = hovered != hoveredLifeline;
   hoveredLifeline = hovered;
   return isChanged;
 }

 /** @return the lifeline which is marked as the place a message would start or end at: the one which the mouse hovers
  * over while the tool is armed, or the one which the message that is drawn would end at, null if there is none */
 private LifelineModel_V001 dropCandidate() {
   if (drawing instanceof MessageDrawing messageDrawing) {
     return messageDrawing.target();
   }
   return armedMessageKind != null && drawing == null ? hoveredLifeline : null;
 }

 public boolean isMessageToolArmed() { return armedMessageKind != null; }

 /** @return true if a tool is armed, the one for a message, the one for an anchor line or the format painter */
 public boolean isToolArmed() {
   return armedMessageKind != null || armedSpecialTool != null || armedFragmentOperator != null || isAnchorToolArmed
     || armedFreeBoxTool != null || isFormatPainterArmed;
 }

 /** @return the operator of the fragment which the armed tool draws, null if the tool for fragments is not armed */
 FragmentOperator_V001 armedFragmentOperator() { return armedFragmentOperator; }

 /** @return the kind of message which the armed tool draws, null if no tool is armed */
 public MessageKind_V001 armedMessageKind() { return armedMessageKind; }

 /** @return the armed tool which makes a message by a click or a drag of its own, null if none is armed */
 SpecialMessageTool armedSpecialTool() { return armedSpecialTool; }

 public void disarmTool() {
   putToolsAway();
   isAnchorToolArmed = false;
   isFormatPainterArmed = false;
 }

 // ---- adding an anchor line ----

 /** Arms the tool for an anchor line, or puts it away if it is armed already. */
 public void toggleAnchorTool() {
   isAnchorToolArmed = !isAnchorToolArmed;
   putToolsAway();
   isFormatPainterArmed = false;
   deselect();
 }

 public boolean isAnchorToolArmed() { return isAnchorToolArmed; }

 // ---- putting a free box or text ----

 /** Arms the tool which puts a free box or a free text behind the diagram, or puts it away if it is armed already. */
 public void toggleFreeBoxTool(FreeBoxTool tool) {
   FreeBoxTool wasArmed = armedFreeBoxTool;
   putToolsAway();
   isAnchorToolArmed = false;
   isFormatPainterArmed = false;
   hoveredLifeline = null;
   armedFreeBoxTool = wasArmed == tool ? null : tool;
   deselect();
 }

 /** @return the tool for free boxes or free texts which is armed, null if none is */
 public FreeBoxTool armedFreeBoxTool() { return armedFreeBoxTool; }

 /** A press with the tool prepares the new shape with its top left corner at the point, and lets the mouse pull it
  * open. It is no part of the diagram before the mouse moves or is released. */
 private void startPlacement(Point2D at) {
   discardPendingFreeText();
   placement = freeBoxEditing.startPlacement(armedFreeBoxTool, (int) Math.round(at.getX()), (int) Math.round(at.getY()),
     ids.newIdNotIn(takenIds()), host.trackedChangeSet());
 }

 private void pullPlacement(Point2D at) {
   putPlacement();
   placement.to(at);
   layout = host.renderer().laidOut(model);
 }

 /** Puts the shape which the tool places into the diagram, selected, if that isn't done yet. A text then waits for its
  * content, like one which was dropped from the palette. */
 private void putPlacement() {
   if (placement.putInto(model.elements)) {
     if (placement.isText()) {
       pendingFreeText = placement.box();
     }
     select(placement.box());
   }
 }

 /** The mouse is released: a box is one operation, with the size it has, the usual one after a click. A text is no
  * operation until it has its content, see {@link #takePlacedFreeText}. The tool is put away. */
 private void finishPlacement() {
   putPlacement();
   FreeBoxPlacement finished = placement;
   placement = null;
   armedFreeBoxTool = null;
   if (finished.isText()) {
     placedFreeText = finished.box();
     layout = host.renderer().laidOut(model);
   }
   else {
     publish();
   }
 }

 /** Takes the shape away which the mouse was pulling open, and leaves the tool armed. */
 private void cancelPlacement() {
   FreeBoxPlacement cancelled = placement;
   placement = null;
   if (!cancelled.isPut()) {
     return;
   }
   cancelled.takeOutOf(model.elements);
   if (cancelled.isText()) {
     pendingFreeText = null;
   }
   if (selectedFreeBox == cancelled.box()) {
     selectedFreeBox = null;
   }
   layout = host.renderer().laidOut(model);
 }

 /** @return the text which the tool has just put on the diagram, which the user types the content of now, once; null
  * if no text was put */
 BoxModel_V001 takePlacedFreeText() {
   BoxModel_V001 text = placedFreeText;
   placedFreeText = null;
   return text;
 }

 /** @return true if the box is a text which waits for its content and is no part of the diagram before it has it */
 boolean isPendingFreeText(BoxModel_V001 box) {
   return box == pendingFreeText;
 }

 // ---- ending a lifeline ----

 /** @return whether the lifeline can get a destroy or have it taken away: no, with the reason, if it doesn't belong
  * to the diagram; a lifeline which a delete message has ended can't get one, because it has ended already and no
  * second end is allowed */
 public Can canEndLifeline(LifelineModel_V001 lifeline) {
   if (!model.lifelines().contains(lifeline)) {
     return Can.NOT;
   }
   DestroyModel_V001 destroy = model.destroyOf(lifeline.id);
   boolean endsDelete = destroy == null && model.isEnded(lifeline.id);
   return Can.IF(!endsDelete, texts.get("reason.lifeline.ended"));
 }

 /** @return true if the lifeline is ended by a destroy, which the context menu can take away */
 public boolean hasDestroy(LifelineModel_V001 lifeline) {
   return model.destroyOf(lifeline.id) != null;
 }

 /** Puts a destroy on the lifeline, at the end of the time, or takes it away again: the entry of the context menu
  * which switches both ways. One operation each. While changes are tracked, the destroy is marked as added, and
  * taking it away is like deleting: what the change set has added goes at once, anything else is marked as removed.
  * Nothing happens if the user may not.
  * @throws IllegalArgumentException if {@link #canEndLifeline} says no */
 public void endLifeline(LifelineModel_V001 lifeline) {
   if (!canEndLifeline(lifeline).can()) {
     throw new IllegalArgumentException("The lifeline can't be ended: " + lifeline.name);
   }
   DestroyModel_V001 destroy = model.destroyOf(lifeline.id);
   if (destroy == null) {
     ensureId(lifeline);
     destroy = new DestroyModel_V001(lifeline.id);
     destroy.id = ids.newIdNotIn(takenIds());
     String changeSet = host.trackedChangeSet();
     if (changeSet != null) {
       destroy.change = new ChangeModel_V001(ChangeType_V001.ADDED, changeSet);
     }
     model.elements.add(destroy);
   }
   else {
     String changeSet = host.trackedChangeSet();
     if (changeSet == null) {
       model.elements.remove(destroy);
     }
     else {
       deleter.delete(model, destroy, changeSet);
     }
   }
   publish();
 }

 /** Starts to draw what the armed tool draws at the point: a message at the lifeline whose head is there, or whose
  * line is at most the tolerance away, an anchor line at the note whose box is there. Nothing is drawn if there is
  * none. Drag to the lifeline, or for an anchor line also the message, which the line is to end at. */
 public void startDrawing(Point2D at, double tolerance) {
   drawing = null;
   hoveredLifeline = null;
   if (armedFreeBoxTool != null) {
     startPlacement(at);
     return;
   }
   if (isAnchorToolArmed) {
     LinkArea link = layout.linkAreaAt(at);
     NoteArea note = link == null ? layout.noteAreaAt(at, tolerance) : null;
     if (link != null) {
       drawing = new AnchorDrawing(link.link, link.frame, at, attachedIdsOf(link.link, null), tolerance);
     }
     else if (note != null) {
       drawing = new AnchorDrawing(note.note, note.frame, at, attachedIdsOf(note.note, null), tolerance);
     }
     return;
   }
   if (armedFragmentOperator != null) {
     drawing = fragmentDrawingAt(at);
     return;
   }
   if (armedSpecialTool == SpecialMessageTool.SELF || armedSpecialTool == SpecialMessageTool.SELF_ASYNC) {
     drawing = selfMessageDrawingAt(at, armedSpecialTool == SpecialMessageTool.SELF_ASYNC
       ? MessageKind_V001.ASYNC : MessageKind_V001.MESSAGE);
     return;
   }
   if (armedSpecialTool == SpecialMessageTool.FOUND) {
     drawing = foundMessageDrawingAt(at, tolerance);
     return;
   }
   if (armedSpecialTool == SpecialMessageTool.LOST) {
     drawing = lostMessageDrawingAt(at, tolerance);
     return;
   }
   LifelineArea hit = layout.areaAt(at, tolerance);
   if (hit == null || armedMessageKind == null || model.isEnded(hit.lifeline.id)) {
     return;
   }
   FragmentBarrier barrier = new FragmentBarrier(layout, Math.round(at.getY()), hit.centerX());
   ActivationArea returnTarget = armedMessageKind == MessageKind_V001.RETURN
     ? new ReturnTarget(model, layout).barFor(hit.lifeline.id, barrier.y()) : null;
   boolean isReturnWithoutTarget = armedMessageKind == MessageKind_V001.RETURN && returnTarget == null;
   if (!isReturnWithoutTarget && canStartMessage(armedMessageKind, barrier, hit)) {
     drawing = new MessageDrawing(model, armedMessageKind, hit, at, tolerance, barrier, returnTarget);
   }
 }

 /** @return the start of a fragment at the point, null if there is no room for one there, see {@link NewFragmentSpace} */
 private FragmentDrawing fragmentDrawingAt(Point2D at) {
   NewFragmentSpace space = NewFragmentSpace.at(model, layout, host.renderer().fragmentSizes(), armedFragmentOperator, at);
   return space == null ? null : new FragmentDrawing(space, armedFragmentOperator, at);
 }

 /** @return the click of the tool for a message of the kind (synchronous or asynchronous) from a bar to itself, null if the
  * point is on no bar of a lifeline which has not ended, or the bar is in a place where no message can start, see
  * {@link #canStartMessage} */
 private SelfMessageDrawing selfMessageDrawingAt(Point2D at, MessageKind_V001 kind) {
   ActivationArea bar = layout.activationAreaAt(at);
   LifelineArea lifeline = bar == null ? null : layout.lifelineAreaWithId(bar.activation.lifelineId);
   if (lifeline == null || model.isEnded(lifeline.lifeline.id)
       || !canStartMessage(kind, new FragmentBarrier(layout, Math.round(at.getY()), lifeline.centerX()), lifeline)) {
     return null;
   }
   return new SelfMessageDrawing(kind, lifeline, bar, at);
 }

 /** @return the start of a lost message at the lifeline whose head is at the point or whose line is at most the tolerance
  * away, null if there is none, it has ended, or no message can start in that place, see {@link #canStartMessage} */
 private LostMessageDrawing lostMessageDrawingAt(Point2D at, double tolerance) {
   LifelineArea hit = layout.areaAt(at, tolerance);
   if (hit == null || model.isEnded(hit.lifeline.id)) {
     return null;
   }
   FragmentBarrier barrier = new FragmentBarrier(layout, Math.round(at.getY()), hit.centerX());
   return canStartMessage(MessageKind_V001.ASYNC, barrier, hit) ? new LostMessageDrawing(hit, at, tolerance, barrier)
     : null;
 }

 /** @return the start of a found message, null if the point is on a lifeline, a bar or a note, above the first row, or in
  * a place of a fragment where no message can start, see {@link #canStartMessage} */
 private FoundMessageDrawing foundMessageDrawingAt(Point2D at, double tolerance) {
   boolean isFree = layout.areaAt(at, tolerance) == null && layout.activationAreaAt(at) == null
     && layout.noteAreaAt(at, tolerance) == null;
   FragmentBarrier barrier = new FragmentBarrier(layout, Math.round(at.getY()), at.getX());
   boolean mayStart = isPlacedAtPress(MessageKind_V001.ASYNC, barrier.y())
     && barrier.allowsStartAt(at.getX());
   return isFree && mayStart ? new FoundMessageDrawing(model, at, tolerance, barrier) : null;
 }

 /** @return true if a message of the kind can start at the lifeline in the place of the barrier: anywhere outside of the
  * fragments, inside of one only for a message which goes where it is pressed, below the header row of an operand, at a
  * lifeline which the fragment covers. A create and a delete are the last message and don't go into a fragment. */
 private boolean canStartMessage(MessageKind_V001 kind, FragmentBarrier barrier, LifelineArea lifeline) {
   if (!barrier.isInsideOfFragment()) {
     return true;
   }
   return isPlacedAtPress(kind, barrier.y()) && barrier.allowsStartAt(lifeline.centerX());
 }

 /** @param start the note or link
  * @param ignored an anchor line of the start which doesn't count, null if all of them do
  * @return the IDs of what the note or link is attached to */
 private Set<String> attachedIdsOf(AbstractElementModel_V001 start, AnchorLineModel_V001 ignored) {
   Set<String> attached = new HashSet<>();
   for (AnchorLineModel_V001 line : model.anchorLines()) {
     if (line != ignored && line.startId.equals(start.id)) {
       attached.add(line.targetId);
     }
   }
   return attached;
 }

 private void endDrawing() {
   ConnectionDrawing ended = drawing;
   drawing = null;
   if (ended instanceof NewMessageDrawing message) {
     endMessageDrawing(message);
   }
   else if (ended instanceof AnchorDrawing anchor) {
     endAnchorDrawing(anchor);
   }
   else if (ended instanceof FragmentDrawing fragment) {
     endFragmentDrawing(fragment);
   }
 }

 /** The fragment which is drawn is added to the diagram as one operation, with the mark of the change set if changes are
  * tracked, and the tool is put away. Nothing happens if the box makes no fragment: the tool stays armed. */
 private void endFragmentDrawing(FragmentDrawing ended) {
   if (!ended.isAccepted()
       || !FragmentInsertion.insert(model, ended, ids, host.trackedChangeSet(), pushSolver, host.renderer()::laidOut)) {
     return;
   }
   putToolsAway();
   publish();
 }

 /** The anchor line which is drawn and ends at a lifeline or a message is added to the diagram as one operation, with
  * the IDs which it needs for the note and its target, and the tool is put away. While changes are tracked it is
  * marked as added. Nothing happens if it does not end at anything: the tool stays armed. */
 private void endAnchorDrawing(AnchorDrawing ended) {
   AbstractElementModel_V001 target = ended.target();
   if (target == null) {
     return;
   }
   ensureId(ended.from());
   ensureId(target);
   AnchorLineModel_V001 line = new AnchorLineModel_V001(ended.from().id, target.id);
   line.id = ids.newIdNotIn(takenIds());
   String changeSet = host.trackedChangeSet();
   if (changeSet != null) {
     line.change = new ChangeModel_V001(ChangeType_V001.ADDED, changeSet);
   }
   model.elements.add(line);
   isAnchorToolArmed = false;
   publish();
 }

 /** The message which is drawn and ends at a lifeline is added to the diagram, without a text and not yet reported to
  * the host: it is pending until its text is typed, see {@link #hasPendingMessage()}. It is a draft at the place where
  * the mouse was pressed, between the events above and below that place, and nothing moves for it yet; a message which
  * is started in the row of the heads, and a create or a delete, are the last one. A message which can't go there is
  * not added. */
 private void endMessageDrawing(NewMessageDrawing ended) {
   if (pendingMessage != null) {
     cancelPendingMessage();
   }
   if (!ended.isAccepted()) {
     return;
   }
   String fromId = idGivenTo(ended.from());
   String toId = idGivenTo(ended.target());
   pendingMessage = new MessageModel_V001(ended.kind(), fromId, toId);
   pendingMessage.openEndX = ended.openEndX();
   pendingMessage.id = ids.newIdNotIn(takenIds());
   try {
     pendingMessageEdits = pushSolver.insertDraft(model, pendingMessage, draftY(ended));
     layout = host.renderer().laidOut(model);
   }
   catch (IllegalArgumentException cannotGoThere) {
     cancelPendingMessage();
   }
 }

 /** @return the y of the press rounded, or null if the message is to be the last one: when it was pressed in the row of
  * the heads, or the message is a create or a delete */
 private Integer draftY(NewMessageDrawing drawing) {
   return isPlacedAtPress(drawing.kind(), drawing.y()) ? (Integer) (int) Math.round(drawing.y()) : null;
 }

 /** @return true if a message of the kind stands where it was pressed: not in the row of the heads, and not a create or a
  * delete, which are the last message */
 private boolean isPlacedAtPress(MessageKind_V001 kind, double y) {
   boolean isEnding = kind == MessageKind_V001.CREATE || kind == MessageKind_V001.DELETE;
   double headsBottom = layout.lifelineAreas.stream().filter(area -> area.head.y < HEADS_TOP_ROW_MAX_Y)
     .mapToDouble(area -> area.head.getMaxY()).max().orElse(0);
   return !isEnding && y > headsBottom;
 }

 /** @return true if a message has been drawn from one lifeline to another and waits for its text: the caller lets the
  * user type it, and then completes the message or cancels it */
 public boolean hasPendingMessage() { return pendingMessage != null; }

 /** @return where the pending message and the place for its text are, null if there is none */
 public MessageArea pendingMessageArea() {
   return pendingMessage != null ? layout.areaOf(pendingMessage) : null;
 }

 /** Reports the pending message with the text which the user typed, as one operation, and puts the tool away. An empty
  * text is no message, unless its kind can have no text: it is dropped, see {@link #cancelPendingMessage()}. Changes
  * which are tracked mark the message as added. */
 public void completeMessage(String text) {
   boolean isEmpty = text == null || text.isBlank();
   if (isEmpty && !pendingMessage.kind.canHaveNoText()) {
     cancelPendingMessage();
     return;
   }
   MessageModel_V001 completed = pendingMessage;
   pendingMessage = null;
   pendingMessageEdits = null;
   lifelinesGivenId.clear();
   putToolsAway();
   String changeSet = host.trackedChangeSet();
   try {
     pushSolver.completeInsertion(model, completed, () -> complete(completed, isEmpty ? null : text, changeSet));
   }
   catch (IllegalArgumentException | IllegalStateException cannotComplete) {
     restoreLastSource();
     return;
   }
   publish();
 }

 /** Takes the diagram back to the source which was reported last, after an operation failed half way. */
 private void restoreLastSource() {
   try {
     load(source());
   }
   catch (SequenceDiagramParseException notPossible) {
     throw new IllegalStateException("The source which was reported last can't be read", notPossible);
   }
 }

 private void complete(MessageModel_V001 message, String text, String changeSet) {
   message.isDraft = false;
   message.text = text;
   if (changeSet != null) {
     message.change = new ChangeModel_V001(ChangeType_V001.ADDED, changeSet);
   }
   layout = host.renderer().laidOut(model);
   addImplicitActivations(message, changeSet);
 }

 /** Gives the new message the bars it ends at, see {@link ImplicitActivations}: a return ends at the bar which its call
  * left, which reaches down to it, any other end gets a short bar. New bars are added with the message, marked as added
  * like it. */
 private void addImplicitActivations(MessageModel_V001 message, String changeSet) {
   Set<String> extended = Set.of();
   if (message.kind == MessageKind_V001.RETURN) {
     ActivationArea target = new ReturnTarget(model, layout).barFor(message.fromId, layout.areaOf(message).arrowY);
     extended = target == null ? Set.of()
       : ImplicitActivations.reachTargetOfReturn(message, target, layout, changeSet, this::ensureId);
   }
   NewBars newBars = new NewBars(ids, this::takenIds, changeSet);
   model.elements.addAll(ImplicitActivations.preparedForNewMessage(message, layout, extended, newBars));
 }

 /** Takes the pending message out of the diagram again, with the IDs which its lifelines got for it: the user didn't
  * want it after all. Nothing was reported to the host, so the history has no entry. */
 public void cancelPendingMessage() {
   if (pendingMessage != null) {
     if (pendingMessageEdits != null) {
       pendingMessageEdits.revert();
     }
     lifelinesGivenId.forEach(lifeline -> lifeline.id = null);
     layout = host.renderer().laidOut(model);
   }
   pendingMessage = null;
   pendingMessageEdits = null;
   lifelinesGivenId.clear();
   putToolsAway();
 }

 // ---- the text of a message ----

 /** @return the message whose text is at the point of the diagram, or whose arrow is at most the tolerance away, null
  * if there is none */
 public MessageArea editableMessageAt(Point2D point, double tolerance) {
   return layout.messageAreaAt(point, tolerance);
 }

 /** @return the text of the message, empty if it has none */
 public String textOf(MessageModel_V001 message) {
   return message.text != null ? message.text : "";
 }

 /** @return the pale color of the change set which tracks changes, for the background of a text field, null if changes
  * are not tracked */
 public Color trackedFieldColor() {
   String changeSet = host.trackedChangeSet();
   return changeSet != null ? Color.decode(host.renderer().paleColorOf(changeSet)) : null;
 }

 /** Gives the message the text, as one operation. The empty text removes it. While changes are tracked, the text gets
  * the mark of the change set, unless the message is added or removed. Nothing happens if the text is the same. */
 public void setMessageText(MessageModel_V001 message, String newText) {
   if (newText.equals(textOf(message))) {
     return;
   }
   String changeSet = host.trackedChangeSet();
   if (changeSet != null) {
     textChanger.setText(message, newText, changeSet);
   }
   else {
     textChanger.setText(message, newText);
   }
   publish();
 }

 // ---- the fragment: operator and texts ----

 /** @return the selected fragment, null if none is selected */
 public FragmentModel_V001 selectedFragment() { return selectedFragment; }

 /** @return the text at the point: the free text of a fragment if the point is on its pentagon, the free text of its
  * stereotype if it is in the stereotype row and the user can type it (not a reference to a configuration, which the
  * user chooses from the menu), the guard of an operand if it is in the header row of the operand, null if it is on
  * none */
 FragmentTextTarget editableFragmentTextAt(Point2D point) {
   FragmentTextTarget target = FragmentHits.textAt(layout, point);
   if (target != null && target.isStereotype()
       && (!canChangeStereotypeOf(target.fragment).can()
         || StereotypeReference_V001.isReference(stereotypeTextOf(target.fragment)))) {
     return null;
   }
   return target;
 }

 /** @return the text which the target holds, empty if there is none */
 String textOf(FragmentTextTarget target) {
   String text = target.isGuard() ? target.operand.guard : target.fragment.text;
   return text != null ? text : "";
 }

 /** Gives the guard of the operand, or the free text of the fragment, the text, as one operation. The empty text removes
  * it. The guard gets the mark of the change set while changes are tracked, unless its operand or fragment is added or
  * removed; the free text of a fragment is never marked. Nothing happens if the text is the same. */
 void setText(FragmentTextTarget target, String newText) {
   if (newText.equals(textOf(target))) {
     return;
   }
   if (!target.isGuard()) {
     target.fragment.text = newText.isEmpty() ? null : newText;
   }
   else if (host.trackedChangeSet() != null) {
     guardChanger.setGuard(target.operand, newText, host.trackedChangeSet(), target.fragment.change != null);
   }
   else {
     guardChanger.setGuard(target.operand, newText);
   }
   publish();
 }

 /** Gives the fragment the operator, as one operation. Not marked as a change, which a change set only tracks for what is
  * added or removed, and the texts. Nothing happens if it has the operator already. */
 public void setOperator(FragmentModel_V001 fragment, FragmentOperator_V001 operator) {
   if (fragment.operator == operator) {
     return;
   }
   fragment.operator = operator;
   publish();
 }

// ---- the operands of a fragment ----

/** @return the operand of the fragment which the y of the point is in: the one whose box holds it, the last one if the
 * point is below all of them */
public OperandModel_V001 operandAt(FragmentModel_V001 fragment, Point2D at) {
  List<OperandArea> operands = layout.areaOf(fragment).operands;
  for (OperandArea operand : operands) {
    if (at.getY() <= operand.box.getMaxY()) {
      return operand.operand;
    }
  }
  return operands.get(operands.size() - 1).operand;
}

/** @return whether the operand can be removed: no, with the reason, if a change set has removed it already, or it is the
 * only one left, which would leave a fragment without one (the user deletes the fragment then) */
public Can canRemoveOperand(FragmentModel_V001 fragment, OperandModel_V001 operand) {
  if (operand.isRemoved()) {
    return Can.not(texts.get("reason.operand.removed"));
  }
  long left = fragment.operands.stream().filter(other -> !other.isRemoved()).count();
  return Can.IF(left > 1, texts.get("reason.operand.only"));
}

/** Removes the operand with everything inside of it, as one operation, like any deletion: what hangs on the content goes
 * with it, what is left stays where it is, and while changes are tracked what the change set has added is removed and
 * the rest is marked as removed. Nothing happens if the user may not. */
public void removeOperand(FragmentModel_V001 fragment, OperandModel_V001 operand) {
  if (!canRemoveOperand(fragment, operand).can()) {
    return;
  }
  ActivationAssignments.complete(layout, this::ensureId);
  SequenceDiagramLayout before = layout;
  String changeSet = host.trackedChangeSet();
  if (changeSet != null) {
    ensureId(operand);
    deleter.delete(model, operand, changeSet);
  }
  else {
    deleter.delete(model, operand);
  }
  EventKeeping.keepInPlace(model, before, diagram -> host.renderer().laidOut(diagram));
  deselect();
  publish();
}

/** @return whether the fragment can get another operand: no, with the reason, for a group, which only frames what
 * belongs together and has no cases to tell apart */
public Can canAddOperand(FragmentModel_V001 fragment) {
  return Can.IF(!fragment.operator.hasSingleOperand(), texts.get("reason.operand.group"));
}

/** Puts a new, empty operand behind the last one of the fragment, as one operation. While changes are tracked it is
 * marked as added. What follows the fragment stays where it is, but for what the box has grown over. Nothing happens if
 * the user may not. */
public void addOperand(FragmentModel_V001 fragment) {
  if (!canAddOperand(fragment).can()) {
    return;
  }
  OperandModel_V001 operand = new OperandModel_V001();
  operand.id = ids.newIdNotIn(takenIds());
  String changeSet = host.trackedChangeSet();
  if (changeSet != null) {
    operand.change = new ChangeModel_V001(ChangeType_V001.ADDED, changeSet);
  }
  try {
    pushSolver.messageMover().operandAppended(model, fragment, operand);
  }
  catch (IllegalArgumentException | IllegalStateException cannotBeLaidOut) {
    return;
  }
  publish();
}

/** @param isUp true to ask about moving the operand up, false for down
 * @return whether the operand can change places with its neighbor: no, with the reason, if it is the first or the last
 * one, or the diagram would break a rule by it, as when a bar runs from one of the two to the other */
public Can canMoveOperand(FragmentModel_V001 fragment, OperandModel_V001 operand, boolean isUp) {
  int index = fragment.operands.indexOf(operand);
  if (isUp && index == 0) {
    return Can.not(texts.get("reason.operand.first"));
  }
  if (!isUp && index == fragment.operands.size() - 1) {
    return Can.not(texts.get("reason.operand.last"));
  }
  return Can.IF(isSwapFine(fragment, isUp ? index - 1 : index), texts.get("reason.operand.swap"));
}

/** Lets the operand and its neighbor above or below change places, with everything inside of them, as one operation.
 * Not marked as a change: only what is added or removed is. Nothing happens if the user may not. */
public void moveOperand(FragmentModel_V001 fragment, OperandModel_V001 operand, boolean isUp) {
  if (!canMoveOperand(fragment, operand, isUp).can()) {
    return;
  }
  int index = fragment.operands.indexOf(operand);
  try {
    pushSolver.messageMover().operandsSwapped(model, fragment, isUp ? index - 1 : index);
  }
  catch (IllegalArgumentException | IllegalStateException cannotBeLaidOut) {
    return;
  }
  publish();
}

/** @return true if the two operands can change places: the diagram can be laid out after it and breaks no rule which it
 * didn't break before. The model is as before the call. */
private boolean isSwapFine(FragmentModel_V001 fragment, int upperIndex) {
  RuleViolations violations = new RuleViolations();
  Set<String> before = violations.of(model);
  SequenceModelEdits edits;
  try {
    edits = pushSolver.messageMover().operandsSwapped(model, fragment, upperIndex);
  }
  catch (IllegalArgumentException | IllegalStateException cannotBeLaidOut) {
    return false;
  }
  try {
    host.renderer().laidOut(model);
    return before.containsAll(violations.of(model));
  }
  catch (IllegalArgumentException | IllegalStateException cannotBeLaidOut) {
    return false;
  }
  finally {
    edits.revert();
  }
}

// ---- free boxes ----

 /** @return the free box which is selected, the colored area below the parts of the diagram, null if something else
  * or nothing is selected */
 BoxModel_V001 selectedFreeBox() { return selectedFreeBox; }

 /** @return the handle of the selected free box which the point is at most the tolerance away from, null if there is
  * none or no free box is selected */
 ShapeHandle freeBoxHandleAt(Point2D point, double tolerance) {
   if (selectedFreeBox == null) {
     return null;
   }
   return freeBoxEditing.handleAt(selectedFreeBox, layout.freeBoxOf(selectedFreeBox), point, tolerance);
 }

 /** @return the frame of the selected free box with the handles for its size and its radius */
 private SelectionMarks freeBoxMarks() {
   ShapeLayout shape = layout.freeBoxOf(selectedFreeBox);
   List<Rectangle2D> frames = shape == null ? List.of() : List.of(shape.frame);
   return new SelectionMarks(frames, freeBoxEditing.handlePoints(selectedFreeBox, shape, true),
     freeBoxEditing.handlePoints(selectedFreeBox, shape, false), List.of(), List.of(), null, null, null, null, null);
 }

 /** Puts a new box behind the diagram, its top left corner at the given point, in the usual size, with its text at the
  * top left, selected. It lies on top of the boxes which are there. It is marked as added while changes are tracked.
  * One operation.
  * @return the box */
 BoxModel_V001 newFreeBox(int x, int y) {
   BoxModel_V001 box = freeBoxEditing.putNewBox(model.elements, x, y, ids.newIdNotIn(takenIds()),
     host.trackedChangeSet());
   select(box);
   publish();
   return box;
 }

 /** Puts a box without text, fill and line into the picture, which is a text behind the diagram, its top left corner at
  * the given point, selected, for the text to be typed into. It is no part of the diagram until it is given a text with
  * {@link #setFreeBoxText}, which is one operation, and goes away again if it stays empty.
  * @return the box */
 BoxModel_V001 newFreeText(int x, int y) {
   discardPendingFreeText();
   BoxModel_V001 box = freeBoxEditing.putNewText(model.elements, x, y, ids.newIdNotIn(takenIds()),
     host.trackedChangeSet());
   pendingFreeText = box;
   select(box);
   layout = host.renderer().laidOut(model);
   return box;
 }

 /** Takes the text which waits for its content out of the diagram again: the user did not want it after all. Nothing
  * was reported to the host, so the history has no entry. */
 void cancelPendingFreeText() {
   if (discardPendingFreeText()) {
     layout = host.renderer().laidOut(model);
   }
 }

 private boolean discardPendingFreeText() {
   if (pendingFreeText == null) {
     return false;
   }
   model.elements.remove(pendingFreeText);
   if (selectedFreeBox == pendingFreeText) {
     selectedFreeBox = null;
   }
   pendingFreeText = null;
   return true;
 }

 /** @return what the text field for the text of the free box needs to know */
 InlineTextSpec freeBoxTextSpecOf(AbstractShapeModel_V001 box) {
   return freeBoxEditing.textSpecOf(layout.freeBoxOf(box));
 }

 /** Gives the free box the text, which is one operation; the empty text takes the text away. While changes are
  * tracked, the old text becomes the backup of the change set, unless a change set has added or removed the box
  * itself, which is a change as a whole. Nothing happens if the box has that text already, or a change set has
  * removed the box. A box which is nothing but its text, because its fill and line are transparent, is deleted when
  * its text is deleted. The text which was just put on the diagram is no operation until it has a text. */
 void setFreeBoxText(AbstractShapeModel_V001 box, String text) {
   if (box == pendingFreeText) {
     giveNewFreeTextItsText(text);
   }
   else if (box.isRemoved()) {
     return;
   }
   else if (text.isEmpty() && box.text != null && VanishingShapes.vanishesWithoutText(box)) {
     deleteFromModel(box, host.trackedChangeSet());
     deselect();
     publish();
   }
   else if (freeBoxEditing.setText(box, text, host.trackedChangeSet())) {
     publish();
   }
 }

 private void giveNewFreeTextItsText(String text) {
   if (text.isEmpty()) {
     cancelPendingFreeText();
     return;
   }
   BoxModel_V001 box = pendingFreeText;
   pendingFreeText = null;
   box.text = text;
   publish();
 }

 @Override
 public ShapeFormatting freeBoxFormatting() {
   if (selectedFreeBox == null) {
     throw new IllegalStateException("No free box is selected");
   }
   return new ShapeFormatting(List.of(selectedFreeBox));
 }

 /** Changes the look of the selected free box, as one operation if the change changed something. Not marked as a
  * change which a change set tracks. */
 @Override
 public void changeFreeBoxFormat(Predicate<ShapeFormatting> change) {
   if (canChangeFreeBox() && change.test(freeBoxFormatting())) {
     publish();
   }
 }

 @Override
 public boolean canChangeFreeBox() {
   return selectedFreeBox != null && !selectedFreeBox.isRemoved();
 }

 @Override
 public boolean canOrderFreeBox() {
   return selectedFreeBox != null && model.freeBoxes().size() > 1;
 }

 @Override
 public void orderFreeBox(FreeBoxOrder.Step step) {
   if (canOrderFreeBox() && new FreeBoxOrder().move(model.elements, layout::freeBoxOf, selectedFreeBox, step)) {
     publish();
   }
 }

// ---- adding a note ----

 /** Puts a note without a text at the point of the diagram, not left of its left side (above the top it may stand, over
  * the heads of the lifelines), and selects it.
  * It is part of the picture, but not reported to the host, until it is given a text with {@link #completeNote}:
  * the text is typed into it at once. While changes are tracked it is marked as added by the change set.
  * @return where the note and its text are */
 public NoteArea newNote(int x, int y) {
   discardPendingNote();
   SequenceNoteModel_V001 note = new SequenceNoteModel_V001("");
   note.id = ids.newIdNotIn(takenIds());
   note.position = new PositionModel_V001(Math.max(0, x), y);
   note.width = DiagramStyle.NEW_BOX_WIDTH;
   String changeSet = host.trackedChangeSet();
   if (changeSet != null) {
     note.change = new ChangeModel_V001(ChangeType_V001.ADDED, changeSet);
   }
   model.elements.add(note);
   pendingNote = note;
   deselect();
   selectedNote = note;
   layout = host.renderer().laidOut(model);
   return layout.areaOf(note);
 }

 /** @return true if a note has been put into the picture and waits for its text */
 public boolean hasPendingNote() { return pendingNote != null; }

 /** Reports the pending note with the text which the user typed, as one operation. It keeps no width of its own, the
  * text decides about it. An empty text is no note: it is dropped, see {@link #cancelPendingNote()}. */
 public void completeNote(String text) {
   if (text == null || text.isBlank()) {
     cancelPendingNote();
     return;
   }
   SequenceNoteModel_V001 completed = pendingNote;
   pendingNote = null;
   completed.text = text;
   completed.width = null;
   publish();
 }

 /** Takes the pending note out of the diagram again: the user did not want it after all. Nothing was reported to the
  * host, so the history has no entry. */
 public void cancelPendingNote() {
   if (discardPendingNote()) {
     layout = host.renderer().laidOut(model);
   }
 }

 private boolean discardPendingNote() {
   if (pendingNote == null) {
     return false;
   }
   model.elements.remove(pendingNote);
   if (selectedNote == pendingNote) {
     selectedNote = null;
   }
   pendingNote = null;
   return true;
 }

 // ---- adding a lifeline, changing the name of a lifeline ----

 /** Puts a lifeline without a name into the diagram, its head's middle at the x, and selects it. All other lifelines get
  * their positions, so that they stay where they are. The lifeline is part of the picture, but not reported to the host,
  * until it is given a name with {@link #completeLifeline}: the name is typed into it at once. While changes are
  * tracked it is marked as added by the change set.
  * @return the new lifeline */
 public LifelineModel_V001 newLifeline(int x, LifelineKind_V001 kind) {
   return newLifeline(x, kind, null);
 }

 /** Puts a lifeline without a name into the diagram like {@link #newLifeline(int, LifelineKind_V001)}, which has the
  * class of the host as its type, so that the type follows the class.
  * @return the new lifeline */
 public LifelineModel_V001 newLifelineOfClass(int x, HostClass hostClass) {
   return newLifeline(x, LifelineKind_V001.LIFELINE, hostClass);
 }

 private LifelineModel_V001 newLifeline(int x, LifelineKind_V001 kind, HostClass hostClass) {
   discardPendingLifeline();
   pendingLifelineFreezer = new LifelinePositionFreezer(layout, model.lifelines());
   pendingLifelineFreezer.freeze();
   LifelineModel_V001 lifeline = new LifelineModel_V001("");
   lifeline.id = ids.newIdNotIn(takenIds());
   lifeline.x = x;
   lifeline.kind = kind;
   if (hostClass != null) {
     lifeline.type = hostClass.name();
     lifeline.typeId = hostClass.id();
   }
   String changeSet = host.trackedChangeSet();
   if (changeSet != null) {
     lifeline.change = new ChangeModel_V001(ChangeType_V001.ADDED, changeSet);
   }
   model.elements.add(indexAfterLastLifeline(), lifeline);
   pendingLifeline = lifeline;
   deselect();
   selected = lifeline;
   layout = host.renderer().laidOut(model);
   return lifeline;
 }

 private int indexAfterLastLifeline() {
   int index = 0;
   for (int i = 0; i < model.elements.size(); i++) {
     if (model.elements.get(i) instanceof LifelineModel_V001) {
       index = i + 1;
     }
   }
   return index;
 }

 /** @return the right edge of the head of the lifeline, where the next lifeline can start */
 public double headRightEdgeOf(LifelineModel_V001 lifeline) {
   return layout.areaOf(lifeline).head.getMaxX();
 }

 /** @return where the name of the lifeline is, or would be if it has none yet, which is where the user types it */
 public Rectangle2D nameTextArea(LifelineModel_V001 lifeline) {
   return layout.areaOf(lifeline).nameText;
 }

 /** @return true if a lifeline has been put into the picture and waits for its name */
 public boolean hasPendingLifeline() { return pendingLifeline != null; }

 /** Reports the pending lifeline with the name which the user typed, as one operation. Its head is as wide as the name
  * needs, so the lifelines right of its place move to the right as far as that takes to give it room, as one block with the
  * notes which stand there, and the lifeline itself moves right if the one left of it is too close. An empty name is no
  * lifeline: it is dropped, see {@link #cancelPendingLifeline()}. */
 public void completeLifeline(String name) {
   if (name == null || name.isBlank()) {
     cancelPendingLifeline();
     return;
   }
   LifelineModel_V001 completed = pendingLifeline;
   pendingLifeline = null;
   pendingLifelineFreezer = null;
   completed.name = name;
   layout = host.renderer().laidOut(model);
   new LifelineRoom(model, layout).make(completed);
   publish();
 }

 /** Takes the pending lifeline out of the diagram again: the user did not want it after all. Nothing was reported to the
  * host, so the history has no entry. */
 public void cancelPendingLifeline() {
   if (discardPendingLifeline()) {
     layout = host.renderer().laidOut(model);
   }
 }

 private boolean discardPendingLifeline() {
   if (pendingLifeline == null) {
     return false;
   }
   model.elements.remove(pendingLifeline);
   if (selected == pendingLifeline) {
     selected = null;
   }
   pendingLifelineFreezer.restore();
   pendingLifeline = null;
   pendingLifelineFreezer = null;
   return true;
 }

 /** @return the lifeline whose name the point is at, the row of the name across the width of its head: the user can
  * change the name there. Null if there is none, or a change set has removed the lifeline. */
 public LifelineModel_V001 editableLifelineNameAt(Point2D point) {
   for (LifelineArea area : layout.lifelineAreas) {
     Rectangle2D row = new Rectangle2D.Double(area.head.x, area.nameText.y, area.head.width, area.nameText.height);
     if (row.contains(point) && !area.lifeline.isRemoved()) {
       return area.lifeline;
     }
   }
   return null;
 }

 /** Gives the lifeline the name, as one operation. While changes are tracked the name gets the mark of the change set
  * with the former name, unless the lifeline is added. The empty text is no name: the lifeline keeps its old one. Nothing
  * happens if the name is the same. */
 public void setLifelineName(LifelineModel_V001 lifeline, String newName) {
   if (newName.isEmpty() || newName.equals(lifeline.name)) {
     return;
   }
   String changeSet = host.trackedChangeSet();
   if (changeSet != null) {
     lifelineNameChanger.setName(lifeline, newName, changeSet);
   }
   else {
     lifelineNameChanger.setName(lifeline, newName);
   }
   publish();
 }

 // ---- the text of a note ----

 /** @return the note whose box is at the point of the diagram, if the user can change its text, null otherwise: there
  * is none, or a change set has removed it */
 public NoteArea editableNoteAt(Point2D point, double tolerance) {
   NoteArea area = layout.noteAreaAt(point, tolerance);
   return area != null && !area.note.isRemoved() ? area : null;
 }

 /** Gives the note the text, as one operation. While changes are tracked, the text gets the mark of the change set,
  * unless the note is added or removed. The empty text is no text: the note keeps its old one. Nothing happens if the
  * text is the same. */
 public void setNoteText(SequenceNoteModel_V001 note, String newText) {
   if (newText.isEmpty() || newText.equals(note.text)) {
     return;
   }
   String changeSet = host.trackedChangeSet();
   if (changeSet != null) {
     noteTextChanger.setText(note, newText, changeSet);
   }
   else {
     noteTextChanger.setText(note, newText);
   }
   publish();
 }

 // ---- the style of a note or a lifeline ----

 /** @return whether the note can get a style of its own: no change set has removed it */
 public Can canChangeStyle(SequenceNoteModel_V001 note) {
   return Can.IF(!note.isRemoved(), texts.get("reason.note.removed"));
 }

 /** @return whether the lifeline can get a style of its own: no change set has removed it */
 public Can canChangeStyle(LifelineModel_V001 lifeline) {
   return Can.IF(!lifeline.isRemoved(), texts.get("reason.lifeline.removed"));
 }

 /** Gives the note the style, a style without any part gives it the standard look. Not marked as a change, like the
  * width. One operation, none if the note looks like that already. The note keeps a copy, so the style can't be
  * changed from outside. Nothing happens if the user may not. */
 public void setStyle(SequenceNoteModel_V001 note, ElementStyleModel_V001 style) {
   setStyle(note, canChangeStyle(note), style);
 }

 /** Gives the lifeline the style, with the same rules as for a note. */
 public void setStyle(LifelineModel_V001 lifeline, ElementStyleModel_V001 style) {
   setStyle(lifeline, canChangeStyle(lifeline), style);
 }

 /** @return whether the fragment can get a style of its own: no change set has removed it */
 public Can canChangeStyle(FragmentModel_V001 fragment) {
   return Can.IF(!fragment.isRemoved(), texts.get("reason.fragment.removed"));
 }

 /** Gives the fragment the style, with the same rules as for a note. */
 public void setStyle(FragmentModel_V001 fragment, ElementStyleModel_V001 style) {
   applyStyle(fragment.style, chosen -> fragment.style = chosen, canChangeStyle(fragment), style);
 }

 private void setStyle(AbstractDiagramElementModel_V001 element, Can can, ElementStyleModel_V001 style) {
   applyStyle(element.style, chosen -> element.style = chosen, can, style);
 }

 private void applyStyle(ElementStyleModel_V001 current, Consumer<ElementStyleModel_V001> assign, Can can,
                         ElementStyleModel_V001 style) {
   if (can.can() && !current.equals(style)) {
     assign.accept(style.copy());
     publish();
   }
 }

 // ---- the format painter ----

 public boolean isFormatPainterArmed() { return isFormatPainterArmed; }

 /** @return true if a note, a lifeline or a fragment is selected, whose style the format painter can pick up */
 public boolean canPickUpFormat() {
   return selectedStyled() != null || selectedFragment != null;
 }

 /** @return the selected note, lifeline or free box, null if there is none: what has a style as an element of the
  * diagram */
 private AbstractDiagramElementModel_V001 selectedStyled() {
   if (selectedNote != null) {
     return selectedNote;
   }
   return selected != null ? selected : selectedFreeBox;
 }

 /** Arms the format painter with the style of the selected note, lifeline or fragment, or disarms it if it is armed.
  * Nothing happens if no element which has a style is selected. */
 public void toggleFormatPainter() {
   if (isFormatPainterArmed) {
     isFormatPainterArmed = false;
   }
   else if (canPickUpFormat()) {
     if (selectedFragment != null) {
       formatPainter.pickUp(selectedFragment.style, StyleProperty_V001.ALL);
     }
     else {
       formatPainter.pickUp(selectedStyled());
     }
     pickedBoxLook = selectedFreeBox != null ? new ShapeLook(selectedFreeBox) : null;
     putToolsAway();
     isAnchorToolArmed = false;
     isFormatPainterArmed = true;
   }
 }

 /** Gives the note, fragment or lifeline at the point the style which the format painter has picked up, as far as the
  * two have the same parts, and leaves the tool. The target is selected. One operation, which is none if the target
  * looks like that already. Nothing happens, and the tool stays armed so that the user can try again, if there is none
  * at the point or a change set has removed it. A note is found before a fragment (its pentagon, border or lines) and a
  * fragment before a lifeline, as when selecting. */
 public void paintFormatAt(Point2D at, double tolerance) {
   NoteArea noteHit = layout.noteAreaAt(at, tolerance);
   if (noteHit != null) {
     paint(noteHit.note, canChangeStyle(noteHit.note));
     return;
   }
   FragmentArea fragmentHit = FragmentHits.selectableAt(layout, at, tolerance);
   if (fragmentHit != null) {
     paintFragment(fragmentHit.fragment);
     return;
   }
   LifelineArea lifelineHit = layout.areaAt(at, tolerance);
   if (lifelineHit != null) {
     paint(lifelineHit.lifeline, canChangeStyle(lifelineHit.lifeline));
     return;
   }
   ShapeLayout freeBoxHit = BoxBorderHits.at(layout.freeBoxes, at, tolerance);
   if (freeBoxHit != null) {
     paintFreeBox((BoxModel_V001) freeBoxHit.shape);
   }
 }

 /** Gives the free box the look which the format painter has picked up: from a free box the look of its text and its
  * outline too, from another element the style. */
 private void paintFreeBox(BoxModel_V001 target) {
   Can can = Can.IF(!target.isRemoved(), texts.get("reason.freebox.removed"));
   if (!can.can()) {
     return;
   }
   if (pickedBoxLook != null) {
     if (pickedBoxLook.applyTo(target)) {
       publish();
     }
   }
   else {
     setStyle(target, can, formatPainter.styleFor(target));
   }
   deselect();
   selectedFreeBox = target;
   isFormatPainterArmed = false;
 }

 private void paintFragment(FragmentModel_V001 target) {
   Can can = canChangeStyle(target);
   if (!can.can()) {
     return;
   }
   setStyle(target, formatPainter.styleFor(target.style, StyleProperty_V001.ALL));
   deselect();
   selectedFragment = target;
   isFormatPainterArmed = false;
 }

 private void paint(AbstractDiagramElementModel_V001 target, Can can) {
   if (!can.can()) {
     return;
   }
   setStyle(target, can, formatPainter.styleFor(target));
   deselect();
   if (target instanceof SequenceNoteModel_V001 note) {
     selectedNote = note;
   }
   else {
     selected = (LifelineModel_V001) target;
   }
   isFormatPainterArmed = false;
 }

 // ---- the stereotype of a lifeline or a fragment ----

 /** @return the names of the configurations of the host which a stereotype can refer to */
 public List<String> stereotypeConfigs() {
   return host.stereotypeConfigs();
 }

 /** @return the names of the configurations which the lifeline can be given as stereotype */
 public List<String> stereotypeConfigsFor(LifelineModel_V001 lifeline) {
   return host.stereotypeConfigsFor(Metaclass_V001.LIFELINE);
 }

 /** @return the names of the configurations which the fragment can be given as stereotype */
 public List<String> stereotypeConfigsFor(FragmentModel_V001 fragment) {
   return host.stereotypeConfigsFor(Metaclass_V001.COMBINED_FRAGMENT);
 }

 /** @return whether the lifeline can get another stereotype, or have its stereotype changed or removed: no change set
  * has removed the lifeline */
 public Can canChangeStereotypeOf(LifelineModel_V001 lifeline) {
   if (!model.lifelines().contains(lifeline)) {
     return Can.NOT;
   }
   return Can.IF(!lifeline.isRemoved(), texts.get("reason.lifeline.removed"));
 }

 /** @return whether the fragment can get another stereotype, or have its stereotype changed or removed: no change set
  * has removed the fragment */
 public Can canChangeStereotypeOf(FragmentModel_V001 fragment) {
   if (!model.fragments().contains(fragment)) {
     return Can.NOT;
   }
   return Can.IF(!fragment.isRemoved(), texts.get("reason.fragment.removed"));
 }

 /** @return whether the lifeline has a stereotype which can be removed: one which a change set has removed doesn't
  * count */
 public Can canRemoveStereotypeOf(LifelineModel_V001 lifeline) {
   return canRemoveStereotype(canChangeStereotypeOf(lifeline), stereotypeOf(lifeline),
     "reason.lifeline.stereotype.missing");
 }

 /** @return whether the fragment has a stereotype which can be removed: one which a change set has removed doesn't
  * count */
 public Can canRemoveStereotypeOf(FragmentModel_V001 fragment) {
   return canRemoveStereotype(canChangeStereotypeOf(fragment), stereotypeOf(fragment),
     "reason.fragment.stereotype.missing");
 }

 private Can canRemoveStereotype(Can change, StereotypeSlot_V001 stereotype, String missingReason) {
   if (!change.can()) {
     return change;
   }
   return Can.IF(!stereotypeTextOf(stereotype).isEmpty(), texts.get(missingReason));
 }

 /** @return the name of the configuration of the host which the stereotype of the lifeline refers to, null if the
  * lifeline has no stereotype or one which is a free text */
 public String stereotypeConfigOf(LifelineModel_V001 lifeline) {
   return configOf(stereotypeOf(lifeline));
 }

 /** @return the name of the configuration of the host which the stereotype of the fragment refers to, null if the
  * fragment has no stereotype or one which is a free text */
 public String stereotypeConfigOf(FragmentModel_V001 fragment) {
   return configOf(stereotypeOf(fragment));
 }

 private static String configOf(StereotypeSlot_V001 stereotype) {
   String text = stereotypeTextOf(stereotype);
   return StereotypeReference_V001.isReference(text) ? StereotypeReference_V001.nameOf(text) : null;
 }

 /** @return true if the lifeline has a stereotype which is a free text */
 public boolean hasFreeTextStereotype(LifelineModel_V001 lifeline) {
   return isFreeText(stereotypeOf(lifeline));
 }

 /** @return true if the fragment has a stereotype which is a free text */
 public boolean hasFreeTextStereotype(FragmentModel_V001 fragment) {
   return isFreeText(stereotypeOf(fragment));
 }

 private static boolean isFreeText(StereotypeSlot_V001 stereotype) {
   String text = stereotypeTextOf(stereotype);
   return !text.isEmpty() && StereotypeReference_V001.isFreeText(text);
 }

 private static StereotypeSlot_V001 stereotypeOf(LifelineModel_V001 lifeline) {
   return SequenceTextSlots_V001.stereotypeSlotOf(lifeline);
 }

 private static StereotypeSlot_V001 stereotypeOf(FragmentModel_V001 fragment) {
   return SequenceTextSlots_V001.stereotypeSlotOf(fragment);
 }

 /** A stereotype which a change set has removed still stands in the head, struck through, but counts as missing:
  * typing it again takes the removal back, and another text changes the stereotype. */
 private static String stereotypeTextOf(StereotypeSlot_V001 stereotype) {
   boolean isRemoved = stereotype.elementChange() != null && stereotype.elementChange().type == ChangeType_V001.REMOVED;
   return isRemoved || stereotype.text() == null ? "" : stereotype.text();
 }

 /** @return the selected lifeline if the point is in the row of its stereotype and the user can type it: the
  * stereotype is a free text, or there is none to be seen, not a reference to a configuration, which the user chooses
  * from the menu. Null otherwise. */
 public LifelineModel_V001 editableStereotypeAt(Point2D point) {
   if (selected == null || !canChangeStereotypeOf(selected).can()
       || StereotypeReference_V001.isReference(stereotypeTextOf(stereotypeOf(selected)))) {
     return null;
   }
   Rectangle2D.Double row = layout.areaOf(selected).stereotypeRow;
   return row != null && row.contains(point) ? selected : null;
 }

 /** @return the text of the stereotype which the user edits, empty if the lifeline has none */
 public String stereotypeTextOf(LifelineModel_V001 lifeline) {
   return stereotypeTextOf(stereotypeOf(lifeline));
 }

 /** @return the text of the stereotype which the user edits, empty if the fragment has none */
 public String stereotypeTextOf(FragmentModel_V001 fragment) {
   return stereotypeTextOf(stereotypeOf(fragment));
 }

 /** Gives the lifeline the stereotype which refers to the configuration of the host, in place of the one it has. Like
  * any other text, a stereotype which is chosen is marked while changes are tracked, with the former one as backup.
  * @throws IllegalArgumentException if the lifeline can't get a stereotype, or the name isn't one which a
  * configuration can have */
 public void setStereotypeConfig(LifelineModel_V001 lifeline, String configName) {
   setStereotypeConfig(canChangeStereotypeOf(lifeline), stereotypeOf(lifeline), lifeline.taggedValues, configName);
 }

 /** Gives the fragment the stereotype which refers to the configuration of the host, with the rules of
  * {@link #setStereotypeConfig(LifelineModel_V001, String)}.
  * @throws IllegalArgumentException if the fragment can't get a stereotype, or the name isn't one which a
  * configuration can have */
 public void setStereotypeConfig(FragmentModel_V001 fragment, String configName) {
   setStereotypeConfig(canChangeStereotypeOf(fragment), stereotypeOf(fragment), List.of(), configName);
 }

 private void setStereotypeConfig(Can can, StereotypeSlot_V001 stereotype, List<TaggedValueModel_V001> tags,
                                  String configName) {
   if (!can.can() || !StereotypeReference_V001.isValidName(configName)) {
     throw new IllegalArgumentException("The element can't get the stereotype " + configName);
   }
   String reference = StereotypeReference_V001.textOf(configName);
   if (reference.equals(stereotypeTextOf(stereotype))) {
     discardPendingStereotype();
     return;
   }
   pendingStereotype.discard();
   changeStereotype(stereotype, tags, reference);
   publish();
 }

 /** Gives the element the stereotype, or none for the empty text. The tagged values which only the former stereotype
  * defined a key for go with it: those whose key is among the keys of the former stereotype and not among the keys of the
  * new one. A tagged value with a key of its own stays, and so does one whose key the new stereotype has too. While
  * changes are tracked the ones which go are marked as removed, and one which a change set has removed already is left
  * alone.
  * @param tags the tagged values of the element, none for an element which has none */
 private void changeStereotype(StereotypeSlot_V001 stereotype, List<TaggedValueModel_V001> tags, String newText) {
   String changeSet = host.trackedChangeSet();
   Set<String> formerKeys = tagKeysOf(stereotype);
   stereotypeChanger.set(stereotype, newText, changeSet);
   Set<String> goneKeys = new HashSet<>(formerKeys);
   goneKeys.removeAll(tagKeysOf(stereotype));
   for (TaggedValueModel_V001 tag : List.copyOf(tags)) {
     boolean isRemovedAlready = tag.change != null && tag.change.type == ChangeType_V001.REMOVED;
     if (goneKeys.contains(tag.key) && !isRemovedAlready) {
       taggedValueChanger.delete(tags, tag, changeSet);
     }
   }
 }

 /** @return the keys which the stereotype suggests, none if it has none or is a free text */
 private Set<String> tagKeysOf(StereotypeSlot_V001 stereotype) {
   return new HashSet<>(orderedTagKeysOf(stereotype));
 }

 private List<String> orderedTagKeysOf(StereotypeSlot_V001 stereotype) {
   String text = stereotypeTextOf(stereotype);
   return StereotypeReference_V001.isReference(text)
     ? host.tagKeysOf(StereotypeReference_V001.nameOf(text)) : List.of();
 }

 /** Takes the stereotype away from the lifeline. While changes are tracked it stays, marked as removed.
  * @throws IllegalArgumentException if the lifeline has no stereotype to remove */
 public void removeStereotype(LifelineModel_V001 lifeline) {
   removeStereotype(canRemoveStereotypeOf(lifeline), stereotypeOf(lifeline), lifeline.taggedValues);
 }

 /** Takes the stereotype away from the fragment. While changes are tracked it stays, marked as removed.
  * @throws IllegalArgumentException if the fragment has no stereotype to remove */
 public void removeStereotype(FragmentModel_V001 fragment) {
   removeStereotype(canRemoveStereotypeOf(fragment), stereotypeOf(fragment), List.of());
 }

 private void removeStereotype(Can can, StereotypeSlot_V001 stereotype, List<TaggedValueModel_V001> tags) {
   if (!can.can()) {
     throw new IllegalArgumentException("The element has no stereotype to remove");
   }
   pendingStereotype.discard();
   changeStereotype(stereotype, tags, "");
   publish();
 }

 /** Gives the place to type a stereotype of free text into. A lifeline without a stereotype gets a blank row, and so
  * does one whose stereotype refers to a configuration, in its place; the reference is back when the row is dropped or
  * left empty. The blank row is part of the picture, but not of the diagram, until it is given a text with
  * {@link #setStereotypeText}. For a free text it is the text of the stereotype, and for a stereotype which a change
  * set has removed the struck row, which is there already.
  * @return the area of the text between the angle brackets
  * @throws IllegalArgumentException if the lifeline can't get a stereotype */
 public Rectangle2D stereotypeTextArea(LifelineModel_V001 lifeline) {
   putBlankStereotypeRow(canChangeStereotypeOf(lifeline), stereotypeOf(lifeline));
   return layout.areaOf(lifeline).stereotypeText;
 }

 /** Gives the place to type a stereotype of free text into, like {@link #stereotypeTextArea(LifelineModel_V001)}, in the
  * pentagon of the fragment.
  * @throws IllegalArgumentException if the fragment can't get a stereotype */
 public Rectangle2D stereotypeTextArea(FragmentModel_V001 fragment) {
   putBlankStereotypeRow(canChangeStereotypeOf(fragment), stereotypeOf(fragment));
   return layout.areaOf(fragment).stereotypeText;
 }

 private void putBlankStereotypeRow(Can can, StereotypeSlot_V001 stereotype) {
   if (!can.can()) {
     throw new IllegalArgumentException("The element can't get a stereotype");
   }
   if (stereotype.text() == null || StereotypeReference_V001.isReference(stereotypeTextOf(stereotype))) {
     pendingStereotype.replace(stereotype.text(), stereotype::setText);
     layout = host.renderer().laidOut(model);
   }
 }

 /** @return false if the text can't be a stereotype of free text: it is one line without a closing angle bracket, and
  * doesn't begin like a reference to a configuration */
 public boolean acceptsStereotypeText(String newText) {
   return !newText.contains("\n") && !newText.contains(">") && StereotypeReference_V001.isFreeText(newText);
 }

 /** Gives the lifeline the stereotype of free text, as one operation. The empty text removes it. While changes are
  * tracked, the stereotype is marked as added, removed, or changed with the former text as backup. The text it has
  * already is no operation, and a blank row which stays empty goes away.
  * @throws IllegalArgumentException if {@link #acceptsStereotypeText} says no */
 public void setStereotypeText(LifelineModel_V001 lifeline, String newText) {
   setStereotypeText(stereotypeOf(lifeline), lifeline.taggedValues, newText);
 }

 /** Gives the fragment the stereotype of free text, with the rules of
  * {@link #setStereotypeText(LifelineModel_V001, String)}.
  * @throws IllegalArgumentException if {@link #acceptsStereotypeText} says no */
 public void setStereotypeText(FragmentModel_V001 fragment, String newText) {
   setStereotypeText(stereotypeOf(fragment), List.of(), newText);
 }

 private void setStereotypeText(StereotypeSlot_V001 stereotype, List<TaggedValueModel_V001> tags, String newText) {
   if (stereotypeTextOf(stereotype).equals(newText)) {
     discardPendingStereotype();
     return;
   }
   if (!acceptsStereotypeText(newText)) {
     throw new IllegalArgumentException("The stereotype can't have the content: " + newText);
   }
   pendingStereotype.discard();
   changeStereotype(stereotype, tags, newText);
   publish();
 }

 /** Takes away the blank row for a stereotype, if it is still there, and gives back the stereotype which it replaced.
  * Nothing is reported to the host, so the history has no entry. */
 public void discardPendingStereotype() {
   if (pendingStereotype.discard()) {
     layout = host.renderer().laidOut(model);
   }
 }

 // ---- the type of a lifeline ----

 /** @return whether the lifeline can get a type, or have its type changed or removed: no change set has removed the
  * lifeline */
 public Can canChangeTypeOf(LifelineModel_V001 lifeline) {
   return canChangeStereotypeOf(lifeline);
 }

 /** @return the text of the type which the user edits, empty if the lifeline shows none */
 public String typeTextOf(LifelineModel_V001 lifeline) {
   return typeEditing.textOf(lifeline);
 }

 /** Gives the place to type the type into. A lifeline which shows no type gets a blank row, which is part of the
  * picture, but not of the diagram, until it is given a text with {@link #setTypeText}, or dropped with
  * {@link #discardPendingType()}.
  * @return the area of the text behind the colon
  * @throws IllegalArgumentException if the lifeline can't get a type */
 public Rectangle2D typeTextArea(LifelineModel_V001 lifeline) {
   if (!canChangeTypeOf(lifeline).can()) {
     throw new IllegalArgumentException("The lifeline can't get a type: " + lifeline.name);
   }
   if (typeEditing.putBlankRowIfMissing(lifeline)) {
     layout = host.renderer().laidOut(model);
   }
   return layout.areaOf(lifeline).typeText;
 }

 /** @return the lifeline whose row of the type the point is at, across the width of its head: the user can change the
  * type there. Null if there is none, the lifeline shows no type, or a change set has removed it. */
 public LifelineModel_V001 editableTypeAt(Point2D point) {
   for (LifelineArea area : layout.lifelineAreas) {
     if (area.typeText == null || area.lifeline.isRemoved() || "".equals(area.lifeline.type)) {
       continue;
     }
     Rectangle2D row = new Rectangle2D.Double(area.head.x, area.typeText.y, area.head.width, area.typeText.height);
     if (row.contains(point)) {
       return area.lifeline;
     }
   }
   return null;
 }

 /** @return false if the text can't be a type: it is one line. The empty text is fine, it removes the type. */
 public boolean acceptsTypeText(String newText) {
   return !newText.contains("\n");
 }

 /** Gives the lifeline the type, as one operation. The empty text removes it. While changes are tracked the type gets
  * the mark of the change set with the former type, unless the lifeline is added, and a removed type stays as the empty
  * text with its mark. The type it has already is no operation, and a blank row which stays empty goes away.
  * @throws IllegalArgumentException if the lifeline can't get a type, or {@link #acceptsTypeText} says no */
 public void setTypeText(LifelineModel_V001 lifeline, String newText) {
   if (!canChangeTypeOf(lifeline).can() || !acceptsTypeText(newText)) {
     throw new IllegalArgumentException("The lifeline can't get the type: " + newText);
   }
   if (typeEditing.set(lifeline, newText, host.trackedChangeSet())) {
     publish();
   }
   else {
     layout = host.renderer().laidOut(model);
   }
 }

 /** Takes away the blank row for a type, if it is still there. Nothing is reported to the host, so the history has no
  * entry. */
 public void discardPendingType() {
   if (typeEditing.discardPending()) {
     layout = host.renderer().laidOut(model);
   }
 }

 /** @return the classes of the host which a lifeline can take as its type, empty if the host has none */
 public List<HostClass> classesOfHost() {
   return host.classes();
 }

 /** Gives the lifeline the class of the host as its type, as one operation: it shows the name of the class and refers
  * to it, so that the name follows when the class is renamed. Nothing happens if the lifeline has that class as its
  * type already. While changes are tracked the type is the text of the name, with the mark of the change set.
  * @throws IllegalArgumentException if the lifeline can't get a type */
 public void setTypeFromHostClass(LifelineModel_V001 lifeline, HostClass hostClass) {
   if (!canChangeTypeOf(lifeline).can()) {
     throw new IllegalArgumentException("The lifeline can't get the type: " + hostClass.name());
   }
   if (typeEditing.setFromModel(lifeline, hostClass, host.trackedChangeSet())) {
     publish();
   }
   else {
     layout = host.renderer().laidOut(model);
   }
 }

 // ---- the tagged values of a lifeline ----

 /** @return whether the lifeline can get another tagged value, or have one changed or deleted: no change set has
  * removed the lifeline */
 public Can canAddTaggedValueTo(LifelineModel_V001 lifeline) {
   return canChangeStereotypeOf(lifeline);
 }

 /** Puts a blank row after the last tagged value of the lifeline, for a new one to be typed into. It is part of the
  * picture, but not of the diagram, until it is given a text with {@link #setTaggedValueText}.
  * @return the tagged value which stands for the blank row, see {@link #taggedValueRowOf}
  * @throws IllegalArgumentException if the lifeline can't get a tagged value */
 public TaggedValueModel_V001 addTaggedValueRow(LifelineModel_V001 lifeline) {
   if (!canAddTaggedValueTo(lifeline).can()) {
     throw new IllegalArgumentException("The lifeline can't get a tagged value: " + lifeline.name);
   }
   TaggedValueModel_V001 pending = taggedValueEditing.beginAtEnd(lifeline.taggedValues);
   layout = host.renderer().laidOut(model);
   return pending;
 }

 /** @return the keys which the stereotype of the lifeline suggests for a tagged value and the lifeline doesn't have yet,
  * in the order of the stereotype. None if the lifeline has no stereotype which refers to a configuration of the host,
  * or the configuration has no keys. A key which isn't among them can still be typed. */
 public List<String> offeredTagKeys(LifelineModel_V001 lifeline) {
   Set<String> had = lifeline.taggedValues.stream().map(tag -> tag.key).collect(Collectors.toSet());
   return orderedTagKeysOf(stereotypeOf(lifeline)).stream().filter(key -> !had.contains(key)).toList();
 }

 /** @return where the row of the tagged value is, null if there is none: the tagged value belongs to no lifeline of
  * the diagram, or a change set has removed it */
 public Rectangle2D taggedValueRowOf(LifelineModel_V001 lifeline, TaggedValueModel_V001 tag) {
   LifelineArea area = layout.areaOf(lifeline);
   return area == null ? null : area.taggedValueRows.get(tag);
 }

 /** @return the tagged value of the selected lifeline whose row is at the point, if the user can change it, null
  * otherwise: no lifeline is selected, a change set has removed the lifeline or the tagged value, or the point is
  * elsewhere */
 public TaggedValueModel_V001 editableTaggedValueAt(Point2D point) {
   if (selected == null || !canAddTaggedValueTo(selected).can()) {
     return null;
   }
   for (Map.Entry<TaggedValueModel_V001, Rectangle2D.Double> row : layout.areaOf(selected).taggedValueRows.entrySet()) {
     if (row.getValue().contains(point)) {
       return row.getKey();
     }
   }
   return null;
 }

 /** @return the text of the tagged value which the user edits, KEY=value, empty for the blank row of a new one */
 public String taggedValueTextOf(TaggedValueModel_V001 tag) {
   return taggedValueEditing.textOf(tag);
 }

 /** @return false if the text is no tagged value: it needs a key, an equals sign and a value. The empty text is
  * fine, it deletes the tagged value. */
 public boolean acceptsTaggedValueText(String newText) {
   return taggedValueEditing.accepts(newText);
 }

 /** Gives the row its text, as one operation: the tagged value changes, a new one comes, or it is deleted if the text
  * is empty. While changes are tracked, a new one is marked as added, a deleted one as removed and a change gets
  * the old text as backup. The blank row of a new tagged value which stays empty goes away, nothing is reported then.
  * @throws IllegalArgumentException if {@link #acceptsTaggedValueText} says no */
 public void setTaggedValueText(LifelineModel_V001 lifeline, TaggedValueModel_V001 tag, String newText) {
   if (!acceptsTaggedValueText(newText)) {
     throw new IllegalArgumentException("The text is no tagged value: " + newText);
   }
   if (taggedValueTextOf(tag).equals(newText)) {
     discardPendingTaggedValue();
     return;
   }
   if (taggedValueEditing.setText(lifeline.taggedValues, tag, newText, host.trackedChangeSet())) {
     publish();
   }
   else {
     layout = host.renderer().laidOut(model);
   }
 }

 /** Takes away the blank row for a tagged value, if it is still there. Nothing is reported to the host, so the history
  * has no entry. */
 public void discardPendingTaggedValue() {
   if (taggedValueEditing.discardPending()) {
     layout = host.renderer().laidOut(model);
   }
 }

 private void ensureId(AbstractElementModel_V001 element) {
   if (element.id == null) {
     element.id = ids.newIdNotIn(takenIds());
   }
 }

 /** @return the ID of the lifeline, which it is given if it has none, null if there is no lifeline: the end of a lost or
  * found message is a dot */
 private String idGivenTo(LifelineModel_V001 lifeline) {
   if (lifeline == null) {
     return null;
   }
   giveIdIfMissing(lifeline);
   return lifeline.id;
 }

 private void giveIdIfMissing(LifelineModel_V001 lifeline) {
   if (lifeline.id == null) {
     lifeline.id = ids.newIdNotIn(takenIds());
     lifelinesGivenId.add(lifeline);
   }
 }

 private Set<String> takenIds() {
   return model.usedIds();
 }

 /** @return the zoom of the editor in percent which the diagram has stored, null if it has none */
 public Integer zoomPercent() {
   return model.settings.zoom;
 }

 /** Stores the zoom of the editor in the diagram, as an operation of its own, unless it is stored already. */
 public void rememberZoom(int percent) {
   if (!Objects.equals(model.settings.zoom, percent)) {
     model.settings.zoom = percent;
     publish();
   }
 }

 private void publish() {
   taggedValueEditing.discardPending();
   pendingStereotype.discard();
   typeEditing.discardPending();
   layout = host.renderer().laidOut(model);
   ActivationAssignments.complete(layout, this::ensureId);
   report(serializer.serialize(model));
 }
}
