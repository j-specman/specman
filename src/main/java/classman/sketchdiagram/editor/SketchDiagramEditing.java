package classman.sketchdiagram.editor;

import classman.common.editor.AbstractDiagramEditing;
import classman.common.editor.ElementIds;
import classman.common.editor.Handles;
import classman.common.editor.InlineTextSpec;
import classman.common.editor.RubberBand;
import classman.common.editor.SelectionMarks;
import classman.common.model.v001.AbstractElementModel_V001;
import classman.common.render.BoxGeometry;
import classman.common.render.Scene;
import classman.sketchdiagram.model.v001.AbstractShapeModel_V001;
import classman.sketchdiagram.model.v001.BoxModel_V001;
import classman.sketchdiagram.model.v001.LineModel_V001;
import classman.sketchdiagram.model.v001.SketchDiagramModel_V001;
import classman.sketchdiagram.model.v001.TextFieldModel_V001;
import classman.sketchdiagram.model.v001.io.SketchDiagramParseException;
import classman.sketchdiagram.model.v001.io.SketchDiagramParser_V001;
import classman.sketchdiagram.model.v001.io.SketchDiagramSerializer_V001;
import classman.sketchdiagram.render.SketchDiagramLayout;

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
    static final int DEFAULT_GRID = 10;

    private final SketchEditorHost host;
    private final ElementIds elementIds;
    private final SketchDiagramParser_V001 parser = new SketchDiagramParser_V001();
    private final SketchDiagramSerializer_V001 serializer = new SketchDiagramSerializer_V001();
    private final SketchShapeFactory factory = new SketchShapeFactory();
    private final SketchMover mover = new SketchMover();
    private final SketchDeletion deletion = new SketchDeletion();
    private SketchDiagramModel_V001 model;
    private SketchDiagramLayout layout;
    private SketchHits hits;
    private List<AbstractElementModel_V001> selection = new ArrayList<>();
    private SketchDrag drag;
    private RubberBand<AbstractElementModel_V001> band;
    private List<AbstractElementModel_V001> selectionBeforeBand = new ArrayList<>();
    private AbstractShapeModel_V001 pendingTextField;
    private Integer gridBeforePendingTextField;
    private boolean isFormatPainterArmed;
    private SketchTextLook pickedLook;

    /** @throws SketchDiagramParseException if the source has a syntax error
     * @throws IllegalArgumentException if the diagram has an ID twice, or a line glued to something which isn't there */
    public SketchDiagramEditing(String source, SketchEditorHost host) throws SketchDiagramParseException {
        this(source, host, new SecureRandom());
    }

    SketchDiagramEditing(String source, SketchEditorHost host, Random random) throws SketchDiagramParseException {
        super(host);
        this.host = host;
        this.elementIds = new ElementIds(random);
        open(source);
    }

    @Override
    protected void load(String newSource) throws SketchDiagramParseException {
        model = parser.parse(newSource);
        selection = new ArrayList<>();
        isFormatPainterArmed = false;
        drag = null;
        band = null;
        layOut();
    }

    private void layOut() {
        layout = host.renderer().laidOut(model);
        hits = new SketchHits(model, layout);
    }

    private void commit() {
        report(serializer.serialize(model));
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
        return model.grid;
    }

    /** A selected line shows only handles at its start, its waypoints and its end, no frame; everything else a frame.
     * A single selected shape shows square handles for its size and, for a box, a round one for its radius. */
    public SelectionMarks selectionMarks() {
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
        List<Point2D> squareHandles = handlePoints(handle -> handle != ShapeHandle.RADIUS);
        return handles.isEmpty() && squareHandles.isEmpty()
            ? SelectionMarks.framing(frames) : SelectionMarks.handles(handles, squareHandles, frames);
    }

    public boolean hasSelection() {
        return !selection.isEmpty();
    }

    public void deselect() {
        selection = new ArrayList<>();
    }

    /** Selects all elements of the top level. */
    public void selectAllElements() {
        selection = new ArrayList<>(model.elements);
    }

    /** A press: a handle of the selected shape is taken hold of. Otherwise the element at the point is selected unless it
     * is selected already, which keeps a selection of several together, and the selection is prepared to be dragged.
     * Nothing at the point takes the selection away and starts a rubber band.
     * @param tolerance how far from the path of a line, in units of the diagram, the point may be to hit it
     * @param handleTolerance how far from the middle of a handle the point may be to take hold of it */
    public void press(Point2D at, double tolerance, double handleTolerance) {
        drag = null;
        band = null;
        ShapeHandle handle = handleAt(at, handleTolerance);
        if (handle != null) {
            drag = dragOf(handle);
            return;
        }
        AbstractElementModel_V001 hit = hits.elementAt(at, tolerance);
        if (hit == null) {
            selectionBeforeBand = selection;
            selection = new ArrayList<>();
            band = new RubberBand<>(at);
            return;
        }
        if (!selection.contains(hit)) {
            selection = new ArrayList<>(List.of(hit));
        }
        drag = new ElementMoveDrag(mover, selection, boundsOfSelection(), at, new GridSnap(model.grid));
    }

    /** A press with Ctrl: an element at the point is added to the selection or taken out of it. Nothing at the point
     * starts a rubber band which adds to the selection. */
    public void pressWithCtrl(Point2D at, double tolerance) {
        drag = null;
        band = null;
        AbstractElementModel_V001 hit = hits.elementAt(at, tolerance);
        if (hit == null) {
            selectionBeforeBand = selection;
            band = new RubberBand<>(at, selection);
        }
        else if (!selection.remove(hit)) {
            selection.add(hit);
        }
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

    /** @return the points of those handles of the selected shape which are wanted, in the order of the handles */
    private List<Point2D> handlePoints(Predicate<ShapeHandle> wanted) {
        AbstractShapeModel_V001 shape = selectedShape();
        List<Point2D> points = new ArrayList<>();
        if (shape != null) {
            Rectangle2D.Double frame = hits.boundsOf(shape);
            for (ShapeHandle handle : ShapeHandle.of(shape)) {
                if (wanted.test(handle)) {
                    points.add(handle.pointOn(frame, radiusOf(shape)));
                }
            }
        }
        return points;
    }

    private int radiusOf(AbstractShapeModel_V001 shape) {
        return shape instanceof BoxModel_V001 box ? box.radius : 0;
    }

    /** @return the handle of the selected shape which is at most the tolerance away from the point, null if there is
     * none or no single shape is selected */
    ShapeHandle handleAt(Point2D at, double tolerance) {
        AbstractShapeModel_V001 shape = selectedShape();
        if (shape == null) {
            return null;
        }
        int index = Handles.indexAt(handlePoints(handle -> true), at, tolerance);
        return index < 0 ? null : ShapeHandle.of(shape).get(index);
    }

    private SketchDrag dragOf(ShapeHandle handle) {
        AbstractShapeModel_V001 shape = selectedShape();
        Rectangle2D.Double frame = hits.boundsOf(shape);
        if (handle == ShapeHandle.RADIUS) {
            return new RadiusDrag((BoxModel_V001) shape, frame);
        }
        return new ShapeResizeDrag(shape, handle, frame, new GridSnap(model.grid), host.renderer()::minimumHeightOf);
    }

    /** Moves what the mouse drags, or pulls open the rubber band, to where the mouse is. */
    public void dragTo(Point2D at) {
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
            drag.to(at);
            layOut();
        }
    }

    /** The mouse is released: a rubber band is finished, a drag which changed something is an operation. */
    public void endDrag() {
        SketchDrag ended = drag;
        drag = null;
        band = null;
        if (ended != null && ended.hasMoved()) {
            commit();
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

    private GridSnap giveEmptyDiagramAGrid() {
        if (model.grid == null && model.elements.isEmpty()) {
            model.grid = DEFAULT_GRID;
        }
        return new GridSnap(model.grid);
    }

    // ---- looks of the selected shapes ----

    /** @return the boxes, ellipses and text fields among the selection, also those in selected groups, in the order of
     * the source */
    private List<AbstractShapeModel_V001> selectedShapes() {
        Set<AbstractElementModel_V001> selected = SketchElements.withMembers(selection);
        List<AbstractShapeModel_V001> shapes = new ArrayList<>();
        for (AbstractElementModel_V001 element : model.allElements()) {
            if (element instanceof AbstractShapeModel_V001 shape && selected.contains(element)) {
                shapes.add(shape);
            }
        }
        return shapes;
    }

    /** @return the look of the selected shapes, which can tell what they have in common */
    ShapeFormatting formattingOfSelection() {
        return new ShapeFormatting(selectedShapes());
    }

    /** Applies the change to the selected shapes and makes it one operation if it changed anything. */
    void changeFormat(Predicate<ShapeFormatting> change) {
        if (change.test(formattingOfSelection())) {
            layOut();
            commit();
        }
    }

    /** The user asks for the menu at the point: the element there is selected unless it is selected already.
     * @return true if shapes are selected now, so there is a menu for them */
    boolean selectForMenuAt(Point2D at, double tolerance) {
        AbstractElementModel_V001 hit = hits.elementAt(at, tolerance);
        if (hit != null && !selection.contains(hit)) {
            selection = new ArrayList<>(List.of(hit));
        }
        return !selectedShapes().isEmpty();
    }

    public boolean isFormatPainterArmed() {
        return isFormatPainterArmed;
    }

    /** @return true if a shape is selected, whose look the format painter can pick up */
    public boolean canPickUpFormat() {
        return !selectedShapes().isEmpty();
    }

    /** Arms the format painter with the look of the first selected shape, or puts it away if it is armed. */
    public void toggleFormatPainter() {
        if (isFormatPainterArmed) {
            isFormatPainterArmed = false;
        }
        else if (canPickUpFormat()) {
            pickedLook = new SketchTextLook(selectedShapes().get(0));
            isFormatPainterArmed = true;
        }
    }

    public void disarmFormatPainter() {
        isFormatPainterArmed = false;
    }

    /** Gives the shape at the point the look which the format painter has picked up, selects it and puts the tool away:
     * one operation, none if the shape looked like that already. Nothing happens, and the tool stays armed, if there
     * is no shape at the point. */
    public void paintFormatAt(Point2D at) {
        AbstractShapeModel_V001 target = hits.shapeAt(at);
        if (target == null) {
            return;
        }
        boolean changed = pickedLook.applyTo(target);
        selection = new ArrayList<>(List.of(target));
        isFormatPainterArmed = false;
        if (changed) {
            layOut();
            commit();
        }
    }

    // ---- text ----

    /** @return the topmost box, ellipse or text field at the point, also inside a group, null if there is none */
    AbstractShapeModel_V001 shapeAt(Point2D at) {
        return hits.shapeAt(at);
    }

    /** @return what the text field for the text of the shape needs to know */
    InlineTextSpec textSpecOf(AbstractShapeModel_V001 shape) {
        return ShapeTextSpecs.of(hits.layoutOf(shape));
    }

    /** Gives the shape the text, which is an operation. The empty text takes the text away; a text field without text
     * is nothing, so it is deleted then. */
    void setText(AbstractShapeModel_V001 shape, String text) {
        String newText = text.isEmpty() ? null : text;
        if (Objects.equals(shape.text, newText)) {
            return;
        }
        if (newText == null && shape instanceof TextFieldModel_V001) {
            selection = new ArrayList<>(List.of(shape));
            deleteSelected();
            return;
        }
        shape.text = newText;
        layOut();
        commit();
    }

    /** Puts a text field without a text at the point, snapped to the grid, and selects it. It is not an operation yet:
     * it becomes one when it gets its text with {@link #completeTextField}, or is dropped with
     * {@link #cancelPendingTextField}.
     * @return the new text field, so that the text can be typed into it */
    AbstractShapeModel_V001 newTextField(int x, int y) {
        gridBeforePendingTextField = model.grid;
        GridSnap snap = giveEmptyDiagramAGrid();
        pendingTextField = factory.textField(snap.snap(x), snap.snap(y), newId());
        model.elements.add(pendingTextField);
        selection = new ArrayList<>(List.of(pendingTextField));
        layOut();
        return pendingTextField;
    }

    /** Gives the text field which was put with {@link #newTextField} its text, which makes it an operation. The empty
     * text drops it. */
    void completeTextField(String text) {
        if (text.isEmpty()) {
            cancelPendingTextField();
            return;
        }
        pendingTextField.text = text;
        pendingTextField = null;
        layOut();
        commit();
    }

    /** Drops the text field which was put with {@link #newTextField}, and the grid which it brought. */
    void cancelPendingTextField() {
        model.elements.remove(pendingTextField);
        model.grid = gridBeforePendingTextField;
        pendingTextField = null;
        selection = new ArrayList<>();
        layOut();
    }

    private void add(AbstractElementModel_V001 element) {
        model.elements.add(element);
        selection = new ArrayList<>(List.of(element));
        layOut();
        commit();
    }

    private String newId() {
        Set<String> taken = new HashSet<>();
        for (AbstractElementModel_V001 element : model.allElements()) {
            taken.add(element.id);
        }
        if (model.id != null) {
            taken.add(model.id);
        }
        return elementIds.newIdNotIn(taken);
    }

    /** Removes the selected elements, with the lines which are glued to them. */
    public void deleteSelected() {
        if (selection.isEmpty()) {
            return;
        }
        deletion.delete(model, selection);
        selection = new ArrayList<>();
        layOut();
        commit();
    }

    /** @return true if there is a selection which an arrow key can move */
    public boolean canNudge(int dx, int dy) {
        return !selection.isEmpty();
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
