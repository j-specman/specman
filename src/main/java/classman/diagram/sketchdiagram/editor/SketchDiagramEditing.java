package classman.diagram.sketchdiagram.editor;

import classman.diagram.common.editor.shape.BoxPlacementDrag;
import classman.diagram.common.editor.shape.GridSnap;
import classman.diagram.common.editor.shape.ShapeFormatting;
import classman.diagram.common.editor.shape.ShapeHandle;
import classman.diagram.common.editor.shape.ShapeHandles;
import classman.diagram.common.editor.shape.ShapeResizeDrag;
import classman.diagram.common.editor.shape.ShapeTextSpecs;
import classman.diagram.common.editor.shape.TextFieldPlacementDrag;
import classman.diagram.common.editor.shape.VanishingShapes;
import classman.diagram.common.editor.AbstractDiagramEditing;
import classman.diagram.common.editor.EditorKeys;
import classman.diagram.common.editor.ElementIds;
import classman.diagram.common.editor.ElementOrdering;
import classman.diagram.common.editor.Handles;
import classman.diagram.common.editor.InlineTextSpec;
import classman.diagram.common.editor.HostDiagram;
import classman.diagram.common.editor.LinkEditing;
import classman.diagram.common.editor.LinkPlacement;
import classman.diagram.common.editor.RubberBand;
import classman.diagram.common.editor.SelectionMarks;
import classman.model.v001.shared.AbstractElementModel_V001;
import classman.diagram.common.model.v001.change.TextTracking_V001;
import classman.diagram.common.model.v001.LinkModel_V001;
import classman.diagram.common.render.BoxGeometry;
import classman.diagram.common.render.LinkArea;
import classman.diagram.common.render.Scene;
import classman.diagram.common.model.v001.shape.AbstractShapeModel_V001;
import classman.diagram.common.model.v001.shape.BoxModel_V001;
import classman.diagram.sketchdiagram.model.v001.GroupModel_V001;
import classman.diagram.common.model.v001.shape.IconModel_V001;
import classman.diagram.sketchdiagram.model.v001.LineModel_V001;
import classman.diagram.common.model.v001.shape.OutlineModel_V001;
import classman.diagram.sketchdiagram.model.v001.SketchDiagramModel_V001;
import classman.diagram.common.model.v001.shape.TextFieldModel_V001;
import classman.diagram.sketchdiagram.model.v001.change.SketchElementDeleter_V001;
import classman.diagram.common.model.v001.change.ShapeTextSlots_V001;
import classman.diagram.sketchdiagram.model.v001.io.SketchDiagramParseException;
import classman.diagram.sketchdiagram.model.v001.io.SketchDiagramParser_V001;
import classman.diagram.sketchdiagram.model.v001.io.SketchDiagramSerializer_V001;
import classman.diagram.common.render.shape.IconProblem;
import classman.diagram.sketchdiagram.render.SketchDiagramLayout;

import java.awt.Color;
import java.awt.geom.Point2D;
import java.awt.geom.Rectangle2D;
import java.security.SecureRandom;
import java.util.ArrayList;
import java.util.HashSet;
import java.util.List;
import java.util.Objects;
import java.util.Random;
import java.util.Set;
import java.util.function.Predicate;

/** The state of the editing of a sketch diagram: the model, how it is laid out, the selection and the drag or rubber
 * band which is in progress. Every completed operation writes the source anew and reports it to the host, which makes it
 * an undo step. */
public class SketchDiagramEditing extends AbstractDiagramEditing<SketchDiagramParseException> {
    /** The grid which an empty diagram gets with its first element. */
    static final int DEFAULT_GRID = 8;
    /** How far a pasted copy is moved from its original, as near as the grid allows. */
    private static final int PASTE_DISTANCE = 20;

    private final SketchEditorHost host;
    private final ElementIds elementIds;
    private final SketchDiagramParser_V001 parser = new SketchDiagramParser_V001();
    private final SketchDiagramSerializer_V001 serializer = new SketchDiagramSerializer_V001();
    private final SketchShapeFactory factory = new SketchShapeFactory();
    private final SketchMover mover = new SketchMover();
    private final SketchElementDeleter_V001 deleter = new SketchElementDeleter_V001();
    private final NewElementMarker newElements = new NewElementMarker();
    private final SketchArrangement arrangement = new SketchArrangement();
    private final ElementOrdering ordering = new ElementOrdering();
    private final SketchAlignment alignment = new SketchAlignment(mover);
    private final SelectionCopier copier = new SelectionCopier();
    private final SelectionPaster paster;
    private final LinkEditing linkEditing;
    private SketchDiagramModel_V001 model;
    private SketchDiagramLayout layout;
    private SketchHits hits;
    private List<AbstractElementModel_V001> selection = new ArrayList<>();
    private SketchDrag drag;
    /** The member of the selected group which a click (a press without a move) goes into, null if none. */
    private AbstractElementModel_V001 memberToGoInto;
    private RubberBand<AbstractElementModel_V001> band;
    private List<AbstractElementModel_V001> selectionBeforeBand = new ArrayList<>();
    private AbstractElementModel_V001 pendingElement;
    /** The shape which a tool is putting, as long as the mouse has not been dragged: it is not on the diagram yet. */
    private AbstractElementModel_V001 unplacedElement;
    private SketchTool armedTool;
    /** The configuration of the host whose icon the tool for icons puts, as long as that tool is armed. */
    private String armedIconName;
    private final LineWaypoints waypoints = new LineWaypoints();
    private Integer gridBeforePending;
    private boolean isFormatPainterArmed;
    private boolean isGridSuspended;
    private boolean isScalingFromCenter;
    /** Whether the pending text field has the usual width, which it gives up for the width of its text if that is shorter. */
    private boolean widthFollowsText;
    private SketchTextLook pickedLook;
    private SketchLineLook pickedLineLook;
    /** The opacity of the icon whose look the format painter has picked up, null if it has picked up another look. */
    private Integer pickedIconOpacity;
    private String lastPasted;
    private int pastesInARow;

    /** @throws SketchDiagramParseException if the source has a syntax error
     * @throws IllegalArgumentException if the diagram has an ID twice, or a line glued to something which isn't there */
    public SketchDiagramEditing(String source, SketchEditorHost host) throws SketchDiagramParseException {
        this(source, host, new SecureRandom());
    }

    SketchDiagramEditing(String source, SketchEditorHost host, Random random) throws SketchDiagramParseException {
        super(host);
        this.host = host;
        this.elementIds = new ElementIds(random);
        this.paster = new SelectionPaster(elementIds);
        this.linkEditing = new LinkEditing(host, this::selectedLink, link -> hits.areaOf(link), this::trackedFieldColor,
            this::publish);
        open(source);
    }

    @Override
    protected void load(String newSource) throws SketchDiagramParseException {
        model = parser.parse(newSource);
        newElements.remember(model);
        selection = new ArrayList<>();
        isFormatPainterArmed = false;
        drag = null;
        band = null;
        unplacedElement = null;
        layOut();
    }

    private void layOut() {
        layout = host.renderer().laidOut(model);
        hits = new SketchHits(model, layout);
    }

    /** Reports the diagram as one operation. While changes are tracked, what has come into the diagram since the last
     * report is marked as added first. */
    private void commit() {
        String changeSet = host.trackedChangeSet();
        if (changeSet != null && newElements.markNew(model, changeSet)) {
            layOut();
        }
        report(serializer.serialize(model));
        newElements.remember(model);
    }

    /** @return the name of the diagram, null if it has none */
    public String diagramName() {
        return model.name;
    }

    /** @return the scene of the diagram as it is now, while a drag is in progress as it would be if the drag ended now */
    public Scene scene() {
        return layout.scene;
    }

    /** @return the scene without the marks of the editing, which is the diagram as it is exported */
    public Scene plainScene() {
        return layout.scene;
    }

    /** @return the distance of the grid points, null for a diagram without a grid */
    public Integer grid() {
        return model.settings.grid;
    }

    /** A selected line shows only handles at its start, its waypoints and its end, no frame; everything else a frame.
     * A single selected shape shows square handles for its size and, for a box, a round one for its radius. A single
     * closed line shows the square handles on a frame around it, too. The groups around a selected member keep a dashed
     * outline. */
    public SelectionMarks selectionMarks() {
        return marksOfSelection().withDashedFrames(outlinesOfGroupsAroundSelection());
    }

    /** @return the frames of the groups which hold selected elements and are not selected themselves, each once */
    private List<Rectangle2D> outlinesOfGroupsAroundSelection() {
        List<AbstractElementModel_V001> groups = new ArrayList<>();
        for (AbstractElementModel_V001 element : selection) {
            List<AbstractElementModel_V001> chain = SketchElements.chainTo(model, element);
            for (AbstractElementModel_V001 around : chain.subList(0, Math.max(0, chain.size() - 1))) {
                if (!SketchElements.holds(selection, around) && !SketchElements.holds(groups, around)) {
                    groups.add(around);
                }
            }
        }
        List<Rectangle2D> outlines = new ArrayList<>();
        for (AbstractElementModel_V001 group : groups) {
            if (hits.boundsOf(group) != null) {
                outlines.add(hits.boundsOf(group));
            }
        }
        return outlines;
    }

    private SelectionMarks marksOfSelection() {
        List<Rectangle2D> frames = new ArrayList<>();
        List<Point2D> handles = new ArrayList<>(handlePoints(handle -> handle == ShapeHandle.RADIUS));
        for (AbstractElementModel_V001 element : selection) {
            if (element instanceof LineModel_V001) {
                handles.addAll(hits.pathOf(element));
            }
            else if (hits.boundsOf(element) != null) {
                frames.add(hits.boundsOf(element));
            }
        }
        if (band != null) {
            return SelectionMarks.drawingArea(band.rectangle(), frames);
        }
        addFrameOfGlueTarget(frames);
        if (selectedClosedLine() != null) {
            frames.add(handleFrame());
        }
        List<Point2D> squareHandles = handlePoints(handle -> handle != ShapeHandle.RADIUS);
        return handles.isEmpty() && squareHandles.isEmpty()
            ? SelectionMarks.framing(frames) : SelectionMarks.handles(handles, squareHandles, frames);
    }

    /** The shape which a dragged end of a line would be glued to if the mouse were released now gets the usual frame. */
    private void addFrameOfGlueTarget(List<Rectangle2D> frames) {
        if (drag instanceof LineHandleDrag lineDrag && lineDrag.glueTarget() != null
            && hits.boundsOf(lineDrag.glueTarget()) != null) {
            frames.add(hits.boundsOf(lineDrag.glueTarget()));
        }
    }

    public boolean hasSelection() {
        return !selection.isEmpty();
    }

    /** @return what the editor does with the selected link: open it, show it in the model, change its name */
    public LinkEditing linkEditing() {
        return linkEditing;
    }

    /** @return the link which is selected alone, null if the selection is anything else */
    public LinkModel_V001 selectedLink() {
        return selection.size() == 1 && selection.get(0) instanceof LinkModel_V001 link ? link : null;
    }

    /** @return where the links are drawn, in the order of the source */
    List<LinkArea> linkAreas() {
        return layout.links;
    }

    /** @return the selected elements, in the order in which they were selected */
    List<AbstractElementModel_V001> selectedElements() {
        return List.copyOf(selection);
    }

    /** Puts a link to each diagram into the picture, the first with its top left corner at the point and every next
     * one below the one before, snapped to the grid, as one operation. The last one is selected. Nothing happens
     * without diagrams.
     * @param diagrams the diagrams which the host keeps, with the name and kind which they have now */
    public void putLinks(List<HostDiagram> diagrams, int x, int y) {
        if (diagrams.isEmpty()) {
            return;
        }
        GridSnap snap = giveEmptyDiagramAGrid();
        LinkModel_V001 last = LinkPlacement.linksTo(diagrams, x, y, Integer.MIN_VALUE, link -> {
            link.x = snap.snap(link.x);
            link.y = snap.snap(link.y);
            link.id = newId();
            model.elements.add(link);
        });
        selection = new ArrayList<>(List.of(last));
        layOut();
        commit();
    }

    /** @return the link at the point, null if there is none */
    LinkModel_V001 linkAt(Point2D at) {
        return hits.leafAt(at, 0) instanceof LinkModel_V001 link ? link : null;
    }

    /** @return the pale color of the change set which tracks changes, for the background of a text field, null if
     * changes are not tracked */
    private Color trackedFieldColor() {
        String changeSet = host.trackedChangeSet();
        return changeSet != null ? Color.decode(host.renderer().changePalette().pale(changeSet)) : null;
    }

    /** Shows the diagram as it is now and reports it as one operation. */
    private void publish() {
        layOut();
        commit();
    }

    public void deselect() {
        selection = new ArrayList<>();
    }

    /** Selects all elements of the top level. */
    public void selectAllElements() {
        selection = new ArrayList<>(model.elements);
    }

    /** Selects the icons which show the stereotype of that name, together. Nothing is selected if there is none. */
    public void selectIconsNamed(String stereotypeName) {
        selection = new ArrayList<>(model.allElements().stream()
            .filter(element -> element instanceof IconModel_V001 icon && icon.iconName.equals(stereotypeName)).toList());
    }

    /** Selects the links which lead to the diagram with the ID, together if there are several. Nothing changes if the
     * diagram has none.
     * @return whether the diagram has one */
    public boolean selectLinksToDiagram(String diagramId) {
        List<AbstractElementModel_V001> links = new ArrayList<>(model.links().stream()
            .filter(link -> diagramId.equals(link.targetDiagramId()) && hits.areaOf(link) != null).toList());
        if (links.isEmpty()) {
            return false;
        }
        selection = links;
        return true;
    }

    /** @return the icon which is selected alone, null if the selection is anything else */
    private IconModel_V001 selectedIcon() {
        return selection.size() == 1 && selection.get(0) instanceof IconModel_V001 icon ? icon : null;
    }

    /** @return whether one icon is selected whose configuration the host can show where it keeps it */
    public boolean canShowSelectedIconInModel() {
        IconModel_V001 icon = selectedIcon();
        return icon != null && host.canShowConfigInModel(icon.iconName);
    }

    /** Shows the configuration of the selected icon where the host keeps it. */
    public void showSelectedIconInModel() {
        if (canShowSelectedIconInModel()) {
            host.showConfigInModel(selectedIcon().iconName);
        }
    }

    /** @return the smallest area which holds the selection, null if nothing is selected */
    public Rectangle2D selectionArea() {
        return boundsOfSelection();
    }

    /** A press: a handle of the selected shape is taken hold of. Otherwise the element at the point is selected unless it
     * is selected already, which keeps a selection of several together, and the selection is prepared to be dragged.
     * Nothing at the point takes the selection away and starts a rubber band.
     * @param tolerance how far from the path of a line, in units of the diagram, the point may be to hit it
     * @param handleTolerance how far from the middle of a handle the point may be to take hold of it */
    public void press(Point2D at, double tolerance, double handleTolerance) {
        drag = null;
        band = null;
        memberToGoInto = null;
        unplacedElement = null;
        if (armedTool != null) {
            if (armedTool.isPlacement()) {
                startPlacement(at);
            }
            else if (armedTool.isIcon()) {
                startIconPlacement(at);
            }
            else if (armedTool.isTextField()) {
                startTextFieldPlacement(at);
            }
            else {
                startLine(at, handleTolerance);
            }
            return;
        }
        ShapeHandle handle = handleAt(at, handleTolerance);
        if (handle != null) {
            drag = dragOf(handle);
            return;
        }
        int lineHandle = lineHandleAt(at, handleTolerance);
        if (lineHandle >= 0) {
            LineModel_V001 line = selectedLine();
            List<Point2D.Double> path = hits.pathOf(line);
            drag = new LineHandleDrag(line, lineHandle, path, at, gridSnap(model.settings.grid), handleTolerance,
                endGluing(line, lineHandle, path));
            return;
        }
        AbstractElementModel_V001 hit = pick(at, tolerance);
        if (hit == null) {
            selectionBeforeBand = selection;
            selection = new ArrayList<>();
            band = new RubberBand<>(at);
            return;
        }
        if (!selection.contains(hit)) {
            selection = new ArrayList<>(List.of(hit));
        }
        else if (selection.size() == 1 && hit instanceof GroupModel_V001) {
            memberToGoInto = memberOfGroupAt(hit, at, tolerance);
        }
        drag = new ElementMoveDrag(mover, selection, boundsOfSelection(), at, gridSnap(model.settings.grid));
    }

    /** A press with Ctrl: an element at the point is added to the selection or taken out of it. Nothing at the point
     * starts a rubber band which adds to the selection. */
    public void pressWithCtrl(Point2D at, double tolerance) {
        drag = null;
        band = null;
        memberToGoInto = null;
        AbstractElementModel_V001 hit = pick(at, tolerance);
        if (hit == null) {
            selectionBeforeBand = selection;
            band = new RubberBand<>(at, selection);
        }
        else if (!selection.remove(hit)) {
            Set<AbstractElementModel_V001> inside = SketchElements.withMembers(List.of(hit));
            selection.removeIf(inside::contains);
            selection.add(hit);
        }
    }

    /** @return the element which a click at the point means: the one at the point in the level of the selection (the top
     * level if nothing is selected), or if there is none, the one of the top level; null if nothing is at the point */
    private AbstractElementModel_V001 pick(Point2D at, double tolerance) {
        AbstractElementModel_V001 leaf = hits.leafAt(at, tolerance);
        if (leaf == null) {
            return null;
        }
        List<AbstractElementModel_V001> chain = SketchElements.chainTo(model, leaf);
        List<AbstractElementModel_V001> level = levelOfSelection();
        if (level != null) {
            for (AbstractElementModel_V001 element : chain) {
                if (SketchElements.holds(level, element)) {
                    return element;
                }
            }
        }
        return chain.get(0);
    }

    /** @return the member of the group which holds the point, a subgroup as a whole; null if there is none */
    private AbstractElementModel_V001 memberOfGroupAt(AbstractElementModel_V001 group, Point2D at, double tolerance) {
        AbstractElementModel_V001 leaf = hits.leafAt(at, tolerance);
        List<AbstractElementModel_V001> chain = leaf == null ? List.of() : SketchElements.chainTo(model, leaf);
        int index = chain.indexOf(group);
        return index >= 0 && index + 1 < chain.size() ? chain.get(index + 1) : null;
    }

    /** @return the list which holds all selected elements, the top level if nothing is selected; null if the selected
     * elements are in different lists */
    private List<AbstractElementModel_V001> levelOfSelection() {
        List<AbstractElementModel_V001> level = null;
        for (AbstractElementModel_V001 element : selection) {
            List<AbstractElementModel_V001> own = SketchElements.levelOf(model, element);
            if (level != null && own != level) {
                return null;
            }
            level = own;
        }
        return level == null ? model.elements : level;
    }

    private Rectangle2D.Double boundsOfSelection() {
        Rectangle2D.Double union = null;
        for (AbstractElementModel_V001 element : selection) {
            union = BoxGeometry.union(union, hits.boundsOf(element));
        }
        return union;
    }

    /** @return the shape whose handles are shown, and which text editing starts on by key: the selected one if it is the
     * only one, else null */
    AbstractShapeModel_V001 selectedShape() {
        if (selection.size() == 1 && selection.get(0) instanceof AbstractShapeModel_V001 shape) {
            return shape;
        }
        return null;
    }

    /** @return the points of those handles of the selected shape or closed line which are wanted, in the order of the
     * handles */
    private List<Point2D> handlePoints(Predicate<ShapeHandle> wanted) {
        return ShapeHandles.pointsOf(selectedHandles(), handleFrame(), radiusOf(selectedShape()), wanted);
    }

    /** @return the handles which the selection shows: for a single shape its size handles and, for a box, the radius
     * handle, for a single closed line its size handles, else none */
    private List<ShapeHandle> selectedHandles() {
        AbstractShapeModel_V001 shape = selectedShape();
        if (shape != null) {
            return ShapeHandle.of(shape);
        }
        return selectedClosedLine() == null ? List.of() : ShapeHandle.sizeHandles();
    }

    /** @return the rectangle on which the handles stand: the shape as it is drawn, for a closed line the rectangle around
     * it with some room, so that the handles don't cover its corners; null if no handles are shown */
    private Rectangle2D.Double handleFrame() {
        AbstractShapeModel_V001 shape = selectedShape();
        if (shape != null) {
            return hits.boundsOf(shape);
        }
        LineModel_V001 line = selectedClosedLine();
        if (line == null) {
            return null;
        }
        Rectangle2D.Double bounds = hits.boundsOf(line);
        return new Rectangle2D.Double(bounds.x - LineResizeDrag.OUTSET, bounds.y - LineResizeDrag.OUTSET,
            bounds.width + 2 * LineResizeDrag.OUTSET, bounds.height + 2 * LineResizeDrag.OUTSET);
    }

    private LineModel_V001 selectedClosedLine() {
        LineModel_V001 line = selectedLine();
        return line != null && line.isClosed() ? line : null;
    }

    private int radiusOf(AbstractShapeModel_V001 shape) {
        return shape instanceof BoxModel_V001 box ? box.radius : 0;
    }

    /** @return the handle of the selected shape or closed line which is at most the tolerance away from the point, null
     * if there is none or no single one is selected. Where the radius handle stands on the handle of the top left corner,
     * or close to it, a point at its right takes the radius handle and one at its left the corner. */
    ShapeHandle handleAt(Point2D at, double tolerance) {
        return ShapeHandles.at(selectedHandles(), handleFrame(), radiusOf(selectedShape()), at, tolerance);
    }

    private SketchDrag dragOf(ShapeHandle handle) {
        LineModel_V001 closedLine = selectedClosedLine();
        if (closedLine != null) {
            return new LineResizeDrag(closedLine, handle, hits.boundsOf(closedLine), gridSnap(model.settings.grid),
                () -> isScalingFromCenter);
        }
        AbstractShapeModel_V001 shape = selectedShape();
        Rectangle2D.Double frame = hits.boundsOf(shape);
        return new ShapeDragAdapter(ShapeHandles.dragOf(handle, shape, frame, gridSnap(model.settings.grid),
            host.renderer()::minimumHeightOf, () -> isScalingFromCenter));
    }

    /** Moves what the mouse drags, or pulls open the rubber band, to where the mouse is. */
    public void dragTo(Point2D at) {
        dragTo(at, false);
    }

    /** Moves what the mouse drags, or pulls open the rubber band, to where the mouse is.
     * @param keepsProportions true while Shift is held: the corner handle of a size keeps the proportions */
    public void dragTo(Point2D at, boolean keepsProportions) {
        if (band != null) {
            band.to(at);
            selection = new ArrayList<>(band.keptElements());
            for (AbstractElementModel_V001 element : hits.elementsWithin(band.rectangle())) {
                if (!selection.contains(element)) {
                    selection.add(element);
                }
            }
        }
        else if (drag != null) {
            putUnplacedElement();
            drag.to(at, keepsProportions);
            layOut();
        }
    }

    /** The mouse is released: a rubber band is finished, a drag which changed something is an operation. */
    public void endDrag() {
        SketchDrag ended = drag;
        drag = null;
        band = null;
        if (memberToGoInto != null && ended != null && !ended.hasMoved()) {
            selection = new ArrayList<>(List.of(memberToGoInto));
        }
        memberToGoInto = null;
        if (isPlacingTextField()) {
            finishTextFieldPlacement(ended == null || !ended.hasMoved());
        }
        else if (isPlacing()) {
            finishPlacement();
        }
        else if (pendingElement instanceof LineModel_V001) {
            finishPendingLine(ended);
        }
        else if (ended != null && ended.hasMoved()) {
            commit();
        }
    }

    /** A shape which was put with a tool is an operation, with the size it has: the usual one after a click, the one which
     * was pulled open after a drag. The tool is put away. */
    private void finishPlacement() {
        putUnplacedElement();
        pendingElement = null;
        armedTool = null;
        layOut();
        commit();
    }

    private boolean isPlacing() {
        return armedTool != null && (armedTool.isPlacement() || armedTool.isTextField() || armedTool.isIcon())
            && (pendingElement != null || unplacedElement != null);
    }

    private boolean isPlacingTextField() {
        return isPlacing() && armedTool.isTextField();
    }

    /** The text field which was put with its tool stays on the diagram as a pending element, to be typed into: it is no
     * operation yet. The tool is put away.
     * @param isClick true if the mouse was not pulled, so that the field has the usual width, which it gives up for the
     * width of its text if that is shorter */
    private void finishTextFieldPlacement(boolean isClick) {
        putUnplacedElement();
        widthFollowsText = isClick;
        armedTool = null;
        layOut();
    }

    /** @return the text field which was put and waits for its text, null if there is none */
    AbstractShapeModel_V001 pendingTextField() {
        return pendingElement instanceof TextFieldModel_V001 field ? field : null;
    }

    /** Puts the shape which a tool is putting onto the diagram, at the first move of the mouse or when it is released. */
    private void putUnplacedElement() {
        if (unplacedElement != null) {
            giveEmptyDiagramAGrid();
            putPending(unplacedElement);
            unplacedElement = null;
        }
    }

    /** A line which was drawn is an operation if the mouse moved it away from its start, else it is dropped. */
    private void finishPendingLine(SketchDrag ended) {
        if (ended != null && ended.hasMoved()) {
            pendingElement = null;
            armedTool = null;
            commit();
        }
        else {
            dropPending();
            layOut();
        }
    }

    /** @return true if a drag was in progress which has changed something, which is put back now, or a rubber band which
     * has been pulled open, which gives the selection back */
    public boolean cancelDrag() {
        if (band != null) {
            boolean pulled = band.hasMoved();
            band = null;
            if (pulled) {
                selection = selectionBeforeBand;
            }
            return pulled;
        }
        SketchDrag cancelled = drag;
        drag = null;
        if (unplacedElement != null) {
            unplacedElement = null;
            return true;
        }
        if (isPlacing() || pendingElement instanceof LineModel_V001) {
            dropPending();
            layOut();
            return true;
        }
        if (cancelled == null || !cancelled.hasMoved()) {
            return false;
        }
        cancelled.cancel();
        layOut();
        return true;
    }

    /** Puts a new box with its top left corner at the point, snapped to the grid, and selects it. */
    public void createBox(int x, int y) {
        GridSnap snap = giveEmptyDiagramAGrid();
        add(factory.box(snap.snap(x), snap.snap(y), newId()));
    }

    /** Puts a new ellipse with its top left corner at the point, snapped to the grid, and selects it. */
    public void createEllipse(int x, int y) {
        GridSnap snap = giveEmptyDiagramAGrid();
        add(factory.ellipse(snap.snap(x), snap.snap(y), newId()));
    }

    /** Puts a new closed line of the kind with the top left corner of the rectangle around it at the point, snapped to
     * the grid, and selects it. */
    public void createClosedLine(SketchShapeKind kind, int x, int y) {
        GridSnap snap = giveEmptyDiagramAGrid();
        add(factory.closedLine(kind, snap.snap(x), snap.snap(y), newId()));
    }

    private GridSnap giveEmptyDiagramAGrid() {
        gridBeforePending = model.settings.grid;
        if (model.settings.grid == null && model.elements.isEmpty()) {
            model.settings.grid = DEFAULT_GRID;
        }
        return gridSnap(model.settings.grid);
    }

    private GridSnap gridSnap(Integer grid) {
        return new GridSnap(grid, () -> isGridSuspended);
    }

    /** Gives the diagram a grid of the width, or none. An operation of its own, the elements stay where they are.
     * @param width null for no grid */
    void setGrid(Integer width) {
        if (!Objects.equals(model.settings.grid, width)) {
            model.settings.grid = width;
            commit();
        }
    }

    /** @return the zoom of the editor in percent which the diagram has stored, null if it has none */
    public Integer zoomPercent() {
        return model.settings.zoom;
    }

    /** Stores the zoom of the editor in the diagram, as an operation of its own, unless it is stored already. */
    void rememberZoom(int percent) {
        if (!Objects.equals(model.settings.zoom, percent)) {
            model.settings.zoom = percent;
            commit();
        }
    }

    /** Switches the grid off for what is placed and dragged from now on, while the user holds the key for that, and on
     * again when the key is let go, also in the middle of a drag. */
    void suspendGrid(boolean isSuspended) {
        isGridSuspended = isSuspended;
    }

    /** Scales a shape or closed line around its center while the user holds the key for that and drags a size handle, and
     * with the opposite edges fixed when the key is let go, also in the middle of a drag. */
    void scaleFromCenter(boolean isFromCenter) {
        isScalingFromCenter = isFromCenter;
    }

    /** @return true if the point is on a handle of the selection which a press takes hold of */
    boolean isHandleAt(Point2D at, double tolerance) {
        return handleAt(at, tolerance) != null || lineHandleAt(at, tolerance) >= 0;
    }

    // ---- lines ----

    public boolean isToolArmed() {
        return armedTool != null;
    }

    /** @return the tool which is switched on, null if none is */
    public SketchTool armedTool() {
        return armedTool;
    }

    /** Switches the tool on, or off if it is on. A tool and the format painter are never on together. */
    public void toggleTool(SketchTool tool) {
        armedTool = armedTool == tool ? null : tool;
        if (armedTool != null) {
            isFormatPainterArmed = false;
        }
    }

    /** Switches the tool on, whether it is on or not. A tool and the format painter are never on together. */
    public void armTool(SketchTool tool) {
        armedTool = tool;
        isFormatPainterArmed = false;
    }

    public void disarmTool() {
        armedTool = null;
    }

    /** Switches the tool for icons on for the icon of the configuration, whether it is on or not. A tool and the format
     * painter are never on together. */
    public void armIcon(String configName) {
        armedTool = SketchTool.ICON;
        armedIconName = configName;
        isFormatPainterArmed = false;
    }

    /** Switches the tool for the icon of the configuration on, or off if it is on for that icon. */
    public void toggleIcon(String configName) {
        if (armedTool == SketchTool.ICON && configName.equals(armedIconName)) {
            armedTool = null;
        }
        else {
            armIcon(configName);
        }
    }

    /** @return the configuration whose icon the tool for icons puts, null if that tool is not on */
    public String armedIconName() {
        return armedTool == SketchTool.ICON ? armedIconName : null;
    }

    /** A press with a tool on starts a line at the point, snapped to the grid, and drags its end. The line is no operation
     * until the mouse has moved it away from its start and is released. */
    private void startLine(Point2D at, double tolerance) {
        GridSnap snap = giveEmptyDiagramAGrid();
        LineModel_V001 line = factory.line(snap.snap(at.getX()), snap.snap(at.getY()), armedTool.endArrowhead, newId());
        putPending(line);
        layOut();
        List<Point2D.Double> path = hits.pathOf(line);
        drag = new LineHandleDrag(line, 1, path, at, snap, tolerance, endGluing(line, 1, path));
    }

    /** A press with a tool for a shape prepares the shape with its top left corner at the point, snapped to the grid, in
     * the size which a new one has, and lets the mouse pull it open. Nothing is shown before the mouse moves, and the
     * shape is no operation until the mouse is released. */
    private void startPlacement(Point2D at) {
        GridSnap snap = placementSnap();
        int x = snap.snap(at.getX());
        int y = snap.snap(at.getY());
        SketchShapeKind kind = armedTool.shape;
        if (kind.isClosedLine()) {
            LineModel_V001 line = factory.closedLine(kind, x, y, newId());
            unplacedElement = line;
            drag = new ShapeDragAdapter(new ClosedLinePlacementDrag(line, kind, x, y, snap, factory));
        }
        else {
            AbstractShapeModel_V001 shape = kind == SketchShapeKind.BOX ? factory.box(x, y, newId())
                : factory.ellipse(x, y, newId());
            unplacedElement = shape;
            drag = new ShapeDragAdapter(new BoxPlacementDrag(shape, snap, host.renderer()::minimumHeightOf));
        }
    }

    /** A press with the tool for icons prepares an icon with its top left corner at the point, snapped to the grid, and
     * lets the mouse pull it open. Nothing is shown before the mouse moves. */
    private void startIconPlacement(Point2D at) {
        GridSnap snap = placementSnap();
        IconModel_V001 icon = factory.icon(snap.snap(at.getX()), snap.snap(at.getY()), armedIconName, newId());
        unplacedElement = icon;
        drag = new ShapeDragAdapter(new IconPlacementDrag(icon, snap));
    }

    /** A press with the tool of the text field prepares a text field with its top left corner at the point, snapped to the
     * grid, and lets the mouse pull its width, and if the mouse goes higher than the text needs its height, open. Nothing
     * is shown before the mouse moves. The field is no operation until it has its text, see {@link #completeTextField}. */
    private void startTextFieldPlacement(Point2D at) {
        GridSnap snap = placementSnap();
        AbstractShapeModel_V001 field = factory.textField(snap.snap(at.getX()), snap.snap(at.getY()), newId());
        unplacedElement = field;
        drag = new ShapeDragAdapter(new TextFieldPlacementDrag(field, snap, host.renderer()::minimumHeightOf));
    }

    /** @return the grid for what a tool puts on the diagram: an empty diagram gets the usual grid with its first element */
    private GridSnap placementSnap() {
        boolean isGridToBeGiven = model.settings.grid == null && model.elements.isEmpty();
        Integer grid = isGridToBeGiven ? Integer.valueOf(DEFAULT_GRID) : model.settings.grid;
        return gridSnap(grid);
    }

    private EndGluing endGluing(LineModel_V001 line, int index, List<Point2D.Double> path) {
        boolean isStart = index == 0;
        return new EndGluing(new GlueFinder(model, layout, line, isStart), isStart ? line.start : line.end,
            path.get(index), this::newId);
    }

    private LineModel_V001 selectedLine() {
        return selection.size() == 1 && selection.get(0) instanceof LineModel_V001 line ? line : null;
    }

    /** @return the index in its path of the point of the selected line which is at most the tolerance away from the point,
     * -1 if there is none */
    private int lineHandleAt(Point2D at, double tolerance) {
        LineModel_V001 line = selectedLine();
        if (line == null) {
            return -1;
        }
        return Handles.indexAt(new ArrayList<Point2D>(hits.pathOf(line)), at, tolerance);
    }

    /** @return true if a point of the selected line can be taken hold of at the point */
    boolean isOnLineHandle(Point2D at, double tolerance) {
        return lineHandleAt(at, tolerance) >= 0;
    }

    /** A double click on a line: on a waypoint of the selected line it takes the waypoint out, on the path of a line it
     * puts a new waypoint there. One operation each, none if the line can't have it (a closed line keeps its corners).
     * @return true if there is a line at the point, so the double click is not for anything else */
    boolean editWaypointAt(Point2D at, double tolerance, double handleTolerance) {
        LineModel_V001 selected = selectedLine();
        if (selected != null) {
            List<Point2D.Double> path = hits.pathOf(selected);
            int handle = Handles.indexAt(new ArrayList<Point2D>(path), at, handleTolerance);
            if (handle > 0 && handle < path.size() - 1) {
                changeLine(waypoints.delete(selected, handle - 1));
                return true;
            }
        }
        AbstractElementModel_V001 hit = hits.leafAt(at, tolerance);
        if (!(hit instanceof LineModel_V001 line)) {
            return false;
        }
        selection = new ArrayList<>(List.of(line));
        changeLine(waypoints.insertAt(line, hits.pathOf(line), at, tolerance));
        return true;
    }

    private void changeLine(boolean changed) {
        if (changed) {
            layOut();
            commit();
        }
    }

    // ---- looks of the selected shapes ----

    /** @return the boxes, ellipses and text fields among the selection, also those in selected groups, in the order of
     * the source */
    /** @return the selected boxes, ellipses and text fields: an icon has no style, text or look to take over */
    private List<AbstractShapeModel_V001> selectedShapes() {
        List<AbstractShapeModel_V001> shapes = selectedOf(AbstractShapeModel_V001.class);
        shapes.removeIf(shape -> shape instanceof IconModel_V001);
        return shapes;
    }

    private List<LineModel_V001> selectedLines() {
        return selectedOf(LineModel_V001.class);
    }

    private <T extends AbstractElementModel_V001> List<T> selectedOf(Class<T> kind) {
        Set<AbstractElementModel_V001> selected = SketchElements.withMembers(selection);
        List<T> found = new ArrayList<>();
        for (AbstractElementModel_V001 element : model.allElements()) {
            if (kind.isInstance(element) && selected.contains(element)) {
                found.add(kind.cast(element));
            }
        }
        return found;
    }

    /** @return the look of the selected shapes, which can tell what they have in common */
    ShapeFormatting formattingOfSelection() {
        return new ShapeFormatting(selectedShapes());
    }

    /** @return the look of the selected icons, which can tell what they have in common */
    IconFormatting iconFormattingOfSelection() {
        return new IconFormatting(selectedOf(IconModel_V001.class));
    }

    /** @return the look of the selected lines, which can tell what they have in common */
    LineFormatting lineFormattingOfSelection() {
        return new LineFormatting(selectedLines());
    }

    /** Applies the change to the selected lines and makes it one operation if it changed anything. */
    void changeLineFormat(Predicate<LineFormatting> change) {
        if (change.test(lineFormattingOfSelection())) {
            giveSketchyElementsAnId();
            layOut();
            commit();
        }
    }

    /** Applies the change to the selected icons and makes it one operation if it changed anything. */
    void changeIconFormat(Predicate<IconFormatting> change) {
        if (change.test(iconFormattingOfSelection())) {
            layOut();
            commit();
        }
    }

    /** Applies the change to the selected shapes and makes it one operation if it changed anything. */
    void changeFormat(Predicate<ShapeFormatting> change) {
        if (change.test(formattingOfSelection())) {
            giveSketchyElementsAnId();
            layOut();
            commit();
        }
    }

    /** The user asks for the menu at the point: the element there is selected unless it is selected already.
     * @return true if elements are selected now, so there is a menu for them */
    boolean selectForMenuAt(Point2D at, double tolerance) {
        AbstractElementModel_V001 hit = pick(at, tolerance);
        if (hit != null && !selection.contains(hit)) {
            selection = new ArrayList<>(List.of(hit));
        }
        return !selection.isEmpty();
    }

    public boolean isFormatPainterArmed() {
        return isFormatPainterArmed;
    }

    /** @return true if a shape or a line is selected, whose look the format painter can pick up */
    public boolean canPickUpFormat() {
        return !selectedShapes().isEmpty() || !selectedLines().isEmpty() || !iconFormattingOfSelection().isEmpty();
    }

    /** Arms the format painter with the look of the first selected shape, or puts it away if it is armed. */
    public void toggleFormatPainter() {
        if (isFormatPainterArmed) {
            isFormatPainterArmed = false;
        }
        else if (canPickUpFormat()) {
            pickUpFormat();
            isFormatPainterArmed = true;
            armedTool = null;
        }
    }

    /** Picks up the look of the first selected shape or line, in the order of the source. */
    private void pickUpFormat() {
        Set<AbstractElementModel_V001> selected = SketchElements.withMembers(selection);
        pickedLook = null;
        pickedLineLook = null;
        pickedIconOpacity = null;
        for (AbstractElementModel_V001 element : model.allElements()) {
            if (!selected.contains(element)) {
                continue;
            }
            if (element instanceof IconModel_V001 icon) {
                pickedIconOpacity = icon.opacity;
                return;
            }
            if (element instanceof AbstractShapeModel_V001 shape) {
                pickedLook = new SketchTextLook(shape);
                return;
            }
            if (element instanceof LineModel_V001 line) {
                pickedLineLook = new SketchLineLook(line);
                return;
            }
        }
    }

    public void disarmFormatPainter() {
        isFormatPainterArmed = false;
    }

    /** Gives the shape at the point the look which the format painter has picked up, selects it and puts the tool away:
     * one operation, none if the shape looked like that already. Nothing happens, and the tool stays armed, if there
     * is no shape or line at the point. A shape and a line give each other what
     * the other can show: the parts of the style which both have and the outline. An icon only takes the
     * opacity of another icon, and gives it to nothing else. */
    public void paintFormatAt(Point2D at, double tolerance) {
        AbstractElementModel_V001 target = hits.leafAt(at, tolerance);
        if (!canPaint(target)) {
            return;
        }
        boolean changed = paint(target);
        selection = new ArrayList<>(List.of(target));
        isFormatPainterArmed = false;
        if (changed) {
            giveSketchyElementsAnId();
            layOut();
            commit();
        }
    }

    private boolean canPaint(AbstractElementModel_V001 target) {
        if (target instanceof IconModel_V001) {
            return pickedIconOpacity != null;
        }
        boolean isShape = target instanceof AbstractShapeModel_V001;
        return (isShape || target instanceof LineModel_V001) && (pickedLook != null || pickedLineLook != null);
    }

    private boolean paint(AbstractElementModel_V001 target) {
        if (target instanceof IconModel_V001 icon) {
            boolean changed = icon.opacity != pickedIconOpacity;
            icon.opacity = pickedIconOpacity;
            return changed;
        }
        if (target instanceof AbstractShapeModel_V001 shape) {
            return pickedLook != null ? pickedLook.applyTo(shape) : pickedLineLook.applyTo(shape);
        }
        LineModel_V001 line = (LineModel_V001) target;
        return pickedLineLook != null ? pickedLineLook.applyTo(line) : pickedLook.applyTo(line);
    }

    /** The hand-drawn look of an element follows from its ID, so a sketchy element gets one if it has none, which makes
     * equal elements look different. */
    private void giveSketchyElementsAnId() {
        for (AbstractElementModel_V001 element : model.allElements()) {
            OutlineModel_V001 outline = SketchElements.outlineOf(element);
            if (outline != null && outline.isSketchy && element.id == null) {
                element.id = newId();
            }
        }
    }

    // ---- text ----

    /** @return the icon at the point, null if there is none */
    IconModel_V001 iconAt(Point2D at) {
        return hits.leafAt(at, 0) instanceof IconModel_V001 icon ? icon : null;
    }

    /** @return why the icon shows the problem icon instead of its picture, NONE if it shows its picture */
    IconProblem problemOf(IconModel_V001 icon) {
        return host.renderer().problemOf(icon.iconName);
    }

    /** @return the topmost box, ellipse or text field at the point, also inside a group, null if there is none */
    AbstractShapeModel_V001 shapeAt(Point2D at) {
        return hits.shapeAt(at);
    }

    /** @return what the text field for the text of the shape needs to know */
    InlineTextSpec textSpecOf(AbstractShapeModel_V001 shape) {
        return ShapeTextSpecs.of(hits.layoutOf(shape));
    }

    /** Gives the shape the text, which is an operation. The empty text takes the text away; a text field without text
     * is nothing, so it is deleted then, and so is a box or an ellipse with a transparent fill and line. While changes are tracked, the old text becomes the backup of the change set,
     * unless the shape itself is added or removed, which is a change as a whole. */
    void setText(AbstractShapeModel_V001 shape, String text) {
        String newText = text.isEmpty() ? null : text;
        if (Objects.equals(shape.text, newText)) {
            return;
        }
        if (newText == null && VanishingShapes.vanishesWithoutText(shape)) {
            selection = new ArrayList<>(List.of(shape));
            deleteSelected();
            return;
        }
        TextTracking_V001.set(ShapeTextSlots_V001.textOf(shape), text, host.trackedChangeSet(), shape.change == null);
        layOut();
        commit();
    }

    /** Puts a text field without a text at the point, snapped to the grid, and selects it. It is not an operation yet:
     * it becomes one when it gets its text with {@link #completeTextField}, or is dropped with
     * {@link #cancelPendingTextField}.
     * @return the new text field, so that the text can be typed into it */
    AbstractShapeModel_V001 newTextField(int x, int y) {
        GridSnap snap = giveEmptyDiagramAGrid();
        AbstractShapeModel_V001 field = factory.textField(snap.snap(x), snap.snap(y), newId());
        putPending(field);
        widthFollowsText = true;
        layOut();
        return field;
    }

    /** Puts the element into the diagram and selects it, without making it an operation, and notes the grid which was
     * there before, so that dropping the element takes back the grid which it brought. */
    private void putPending(AbstractElementModel_V001 element) {
        model.elements.add(element);
        selection = new ArrayList<>(List.of(element));
        pendingElement = element;
    }

    /** Gives the text field which was put with {@link #newTextField} its text, which makes it an operation; a field which
     * has the usual width gets the width of the text if that is shorter. The empty
     * text drops it. */
    void completeTextField(String text) {
        if (text.isEmpty()) {
            cancelPendingTextField();
            return;
        }
        AbstractShapeModel_V001 field = (AbstractShapeModel_V001) pendingElement;
        field.text = text;
        if (widthFollowsText) {
            field.width = Math.max(ShapeResizeDrag.minimumWidthOf(field), (int) Math.ceil(host.renderer().fittingWidthOf(field)));
        }
        pendingElement = null;
        layOut();
        commit();
    }

    /** Drops the text field which was put with {@link #newTextField}, and the grid which it brought. */
    void cancelPendingTextField() {
        dropPending();
        layOut();
    }

    private void dropPending() {
        model.elements.remove(pendingElement);
        model.settings.grid = gridBeforePending;
        pendingElement = null;
        selection = new ArrayList<>();
    }

    private void add(AbstractElementModel_V001 element) {
        model.elements.add(element);
        selection = new ArrayList<>(List.of(element));
        layOut();
        commit();
    }

    private String newId() {
        return elementIds.newIdNotIn(takenIds());
    }

    private Set<String> takenIds() {
        Set<String> taken = new HashSet<>();
        for (AbstractElementModel_V001 element : model.allElements()) {
            taken.add(element.id);
        }
        if (model.id != null) {
            taken.add(model.id);
        }
        return taken;
    }

    /** Removes the selected elements, with the lines which are glued to them. While changes are tracked, what the change
     * set has added is removed and the rest is marked as removed, so that the deletion can be rejected. */
    public void deleteSelected() {
        if (selection.isEmpty()) {
            return;
        }
        String changeSet = host.trackedChangeSet();
        for (AbstractElementModel_V001 element : new ArrayList<>(selection)) {
            if (changeSet == null) {
                deleter.delete(model, element);
            }
            else {
                deleter.delete(model, element, changeSet);
            }
        }
        selection = new ArrayList<>();
        layOut();
        commit();
    }

    /** @return true if two elements at least are selected which are on one level, which a group can be made of */
    public boolean canGroup() {
        return levelOfSelection() != null && arrangement.canGroup(selection);
    }

    /** @return true if a group is selected, and nothing which is on another level */
    public boolean canUngroup() {
        return levelOfSelection() != null && arrangement.canUngroup(selection);
    }

    /** @return true if the order of the selected elements can be changed: they are on one level */
    public boolean canOrder() {
        return levelOfSelection() != null;
    }

    /** Puts the selected elements into a group on their level, which is selected then. */
    public void groupSelected() {
        if (!canGroup()) {
            return;
        }
        GroupModel_V001 group = arrangement.group(levelOfSelection(), selection, newId());
        selection = new ArrayList<>(List.of(group));
        layOut();
        commit();
    }

    /** Dissolves the selected groups; their members are selected then. */
    public void ungroupSelected() {
        if (canUngroup()) {
            selection = arrangement.ungroup(levelOfSelection(), selection);
            layOut();
            commit();
        }
    }

    /** Puts the selected elements on top of all others of their level. Nothing happens if they are on top already. */
    public void selectedToFront() {
        if (canOrder()) {
            commitIfChanged(ordering.toFront(levelOfSelection(), selection));
        }
    }

    /** Puts the selected elements below all others of their level. Nothing happens if they are at the bottom already. */
    public void selectedToBack() {
        if (canOrder()) {
            commitIfChanged(ordering.toBack(levelOfSelection(), selection));
        }
    }

    /** @return true if the selection has elements enough which can be aligned with each other */
    public boolean canAlign() {
        return alignable().size() >= SketchAlignment.MINIMUM_TO_ALIGN;
    }

    /** @return true if the selection has elements enough which can be distributed */
    public boolean canDistribute() {
        return alignable().size() >= SketchAlignment.MINIMUM_TO_DISTRIBUTE;
    }

    /** Aligns the selected elements with each other, as one operation if one of them moved. */
    public void alignSelected(SketchAlign kind) {
        commitIfChanged(alignment.align(alignable(), hits::boundsOf, kind));
    }

    /** Gives the selected elements equal gaps between them, horizontally or vertically. */
    public void distributeSelected(boolean isHorizontal) {
        commitIfChanged(alignment.distribute(alignable(), hits::boundsOf, isHorizontal));
    }

    /** @return the selected elements which are moved by aligning: all but the lines with an end glued to a shape, which
     * follow their shapes */
    private List<AbstractElementModel_V001> alignable() {
        return selection.stream()
            .filter(element -> !(element instanceof LineModel_V001 line && (line.start.isGlued() || line.end.isGlued())))
            .toList();
    }

    /** Puts each selected element one step forward: above the next element above it which overlaps it. */
    public void selectedForward() {
        if (canOrder()) {
            commitIfChanged(ordering.forward(levelOfSelection(), selection, this::isOverlapping));
        }
    }

    /** Puts each selected element one step backward: below the next element below it which overlaps it. */
    public void selectedBackward() {
        if (canOrder()) {
            commitIfChanged(ordering.backward(levelOfSelection(), selection, this::isOverlapping));
        }
    }

    private boolean isOverlapping(AbstractElementModel_V001 first, AbstractElementModel_V001 second) {
        Rectangle2D.Double a = hits.boundsOf(first);
        Rectangle2D.Double b = hits.boundsOf(second);
        if (a == null || b == null) {
            return false;
        }
        return a.getMaxX() >= b.getX() && b.getMaxX() >= a.getX() && a.getMaxY() >= b.getY() && b.getMaxY() >= a.getY();
    }

    private void commitIfChanged(boolean changed) {
        if (changed) {
            layOut();
            commit();
        }
    }

    /** @return what the selection puts on the clipboard: a sketch diagram of its own with the selected elements, null if
     * nothing is selected */
    SketchClip clipOfSelection() {
        if (selection.isEmpty()) {
            return null;
        }
        return copier.copy(model, selection, hits, copy -> host.renderer().laidOut(copy).scene);
    }

    /** Puts the elements of a sketch diagram which was copied into the diagram and selects them, as one operation. The
     * source of something else than a sketch diagram is ignored.
     * @return true if elements were pasted */
    boolean paste(String clipboardSource) {
        return paste(clipboardSource, null);
    }

    /** Like {@link #paste(String)}, but the pasted elements stand with the top left corner of their frame at the point,
     * snapped to the grid.
     * @return true if elements were pasted */
    boolean pasteAt(String clipboardSource, Point2D topLeft) {
        return paste(clipboardSource, topLeft);
    }

    private boolean paste(String clipboardSource, Point2D topLeft) {
        int earlier = clipboardSource.equals(lastPasted) ? pastesInARow : 0;
        List<AbstractElementModel_V001> pasted = paster.paste(model, clipboardSource, takenIds(), pasteStep(), earlier);
        if (pasted.isEmpty()) {
            return false;
        }
        lastPasted = clipboardSource;
        pastesInARow = earlier + 1;
        selection = new ArrayList<>(pasted);
        layOut();
        if (topLeft != null) {
            moveSelectionTo(topLeft);
            layOut();
        }
        commit();
        return true;
    }

    private void moveSelectionTo(Point2D topLeft) {
        Rectangle2D.Double frame = boundsOfSelection();
        GridSnap snap = gridSnap(model.settings.grid);
        int dx = snap.snap(topLeft.getX()) - (int) Math.round(frame.getX());
        int dy = snap.snap(topLeft.getY()) - (int) Math.round(frame.getY());
        for (AbstractElementModel_V001 element : selection) {
            mover.translate(element, dx, dy);
        }
    }

    /** @return how far a copy is moved to stand next to its original: about the same everywhere, a whole number of grid
     * steps if there is a grid */
    private int pasteStep() {
        if (model.settings.grid == null) {
            return PASTE_DISTANCE;
        }
        return model.settings.grid * Math.max(1, Math.round((float) PASTE_DISTANCE / model.settings.grid));
    }

    /** @return true if there is a selection which an arrow key can move */
    public boolean canNudge(int dx, int dy) {
        return !selection.isEmpty();
    }

    /** @return the distance of an arrow key: one grid width if the diagram has a grid, else one unit */
    public int plainNudgeStep() {
        return model.settings.grid != null ? model.settings.grid : EditorKeys.NUDGE_STEP;
    }

    /** @return the distance of an arrow key with Shift: one unit to fine tune if the diagram has a grid, else ten */
    public int shiftNudgeStep() {
        return model.settings.grid != null ? EditorKeys.NUDGE_STEP : EditorKeys.BIG_NUDGE_STEP;
    }

    /** Moves the selection by the distance, whatever the grid is, which is an operation of its own. */
    public void nudgeSelected(int dx, int dy) {
        for (AbstractElementModel_V001 element : selection) {
            mover.translate(element, dx, dy);
        }
        layOut();
        commit();
    }
}
