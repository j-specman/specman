package classman.sketchdiagram.editor;

import classman.common.editor.AbstractDiagramEditing;
import classman.common.editor.ElementIds;
import classman.common.editor.SelectionMarks;
import classman.common.model.v001.AbstractElementModel_V001;
import classman.common.render.BoxGeometry;
import classman.common.render.Scene;
import classman.sketchdiagram.model.v001.SketchDiagramModel_V001;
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
import java.util.Random;
import java.util.Set;

/** The state of the editing of a sketch diagram: the model, how it is laid out, the selection and the drag which is in
 * progress. Every completed operation writes the source anew and reports it to the host, which makes it an undo step. */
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
    private ElementMoveDrag drag;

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
        drag = null;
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

    public SelectionMarks selectionMarks() {
        List<Rectangle2D> frames = new ArrayList<>();
        for (AbstractElementModel_V001 element : selection) {
            Rectangle2D bounds = hits.boundsOf(element);
            if (bounds != null) {
                frames.add(bounds);
            }
        }
        return SelectionMarks.framing(frames);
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

    /** A press: selects the element at the point unless it is selected already, which keeps a selection of several
     * together, and prepares to drag the selection. Nothing at the point takes the selection away.
     * @param tolerance how far from the path of a line, in units of the diagram, the point may be to hit it */
    public void press(Point2D at, double tolerance) {
        drag = null;
        AbstractElementModel_V001 hit = hits.elementAt(at, tolerance);
        if (hit == null) {
            deselect();
            return;
        }
        if (!selection.contains(hit)) {
            selection = new ArrayList<>(List.of(hit));
        }
        drag = new ElementMoveDrag(mover, selection, boundsOfSelection(), at, new GridSnap(model.grid));
    }

    private Rectangle2D.Double boundsOfSelection() {
        Rectangle2D.Double union = null;
        for (AbstractElementModel_V001 element : selection) {
            union = BoxGeometry.union(union, hits.boundsOf(element));
        }
        return union;
    }

    /** Moves the selection with the mouse, to where it would be if the mouse were released at the point. */
    public void dragTo(Point2D at) {
        if (drag != null) {
            drag.to(at);
            layOut();
        }
    }

    /** The mouse is released: a drag which moved the selection is an operation. */
    public void endDrag() {
        ElementMoveDrag ended = drag;
        drag = null;
        if (ended != null && ended.hasMoved()) {
            commit();
        }
    }

    /** @return true if a drag was in progress which has moved something, which is put back now */
    public boolean cancelDrag() {
        ElementMoveDrag cancelled = drag;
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
