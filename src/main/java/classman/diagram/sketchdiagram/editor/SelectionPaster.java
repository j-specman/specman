package classman.diagram.sketchdiagram.editor;

import classman.diagram.common.editor.ElementIds;
import classman.model.v001.shared.AbstractElementModel_V001;
import classman.diagram.sketchdiagram.model.v001.AbstractShapeModel_V001;
import classman.diagram.sketchdiagram.model.v001.LineEndModel_V001;
import classman.diagram.sketchdiagram.model.v001.LineModel_V001;
import classman.diagram.sketchdiagram.model.v001.SketchDiagramModel_V001;
import classman.diagram.sketchdiagram.model.v001.io.SketchDiagramParseException;
import classman.diagram.sketchdiagram.model.v001.io.SketchDiagramParser_V001;
import classman.diagram.sketchdiagram.model.v001.rules.SketchRuleChecker_V001;

import java.util.HashMap;
import java.util.HashSet;
import java.util.List;
import java.util.Map;
import java.util.Set;

/** Puts the elements of a sketch diagram which was copied into another one, or the same one. Every element gets an ID of
 * its own, the lines which are glued to copied shapes are glued to the copies. Change marks are not taken over. If the
 * diagram has elements with the IDs of the copied ones, the copies are moved by one step, so that they are not hidden
 * behind the originals, and by one step more for every paste of the same content in a row. */
final class SelectionPaster {
    private final SketchDiagramParser_V001 parser = new SketchDiagramParser_V001();
    private final SketchRuleChecker_V001 ruleChecker = new SketchRuleChecker_V001();
    private final SketchMover mover = new SketchMover();
    private final ElementIds elementIds;

    SelectionPaster(ElementIds elementIds) {
        this.elementIds = elementIds;
    }

    /** @param source what was on the clipboard
     * @param takenIds the IDs the diagram has, to which the IDs of the copies are added
     * @param step how far a copy is moved to be seen next to its original
     * @param earlierPastes how many times the same content was pasted in a row before
     * @return the pasted elements of the top level, empty if the source is no sketch diagram or has no elements */
    List<AbstractElementModel_V001> paste(SketchDiagramModel_V001 target, String source, Set<String> takenIds, int step,
                                          int earlierPastes) {
        SketchDiagramModel_V001 pasted = parse(source);
        if (pasted == null || pasted.elements.isEmpty()) {
            return List.of();
        }
        int moves = earlierPastes + (hasCopiedIdsOf(pasted, takenIds) ? 1 : 0);
        giveNewIds(pasted, takenIds);
        for (AbstractElementModel_V001 element : pasted.elements) {
            mover.translate(element, moves * step, moves * step);
        }
        if (target.settings.grid == null && target.elements.isEmpty()) {
            target.settings.grid = pasted.settings.grid;
        }
        target.elements.addAll(pasted.elements);
        return pasted.elements;
    }

    private SketchDiagramModel_V001 parse(String source) {
        try {
            SketchDiagramModel_V001 pasted = parser.parse(source);
            return ruleChecker.problems(pasted).isEmpty() ? pasted : null;
        }
        catch (SketchDiagramParseException notASketch) {
            return null;
        }
    }

    private boolean hasCopiedIdsOf(SketchDiagramModel_V001 pasted, Set<String> takenIds) {
        for (AbstractElementModel_V001 element : pasted.allElements()) {
            if (element.id != null && takenIds.contains(element.id)) {
                return true;
            }
        }
        return false;
    }

    private void giveNewIds(SketchDiagramModel_V001 pasted, Set<String> takenIds) {
        Map<String, String> newIds = new HashMap<>();
        Set<String> taken = new HashSet<>(takenIds);
        for (AbstractElementModel_V001 element : pasted.allElements()) {
            element.change = null;
            if (element instanceof AbstractShapeModel_V001 shape) {
                shape.textChange = null;
            }
            if (element.id != null) {
                String newId = elementIds.newIdNotIn(taken);
                taken.add(newId);
                newIds.put(element.id, newId);
                element.id = newId;
            }
        }
        takenIds.addAll(newIds.values());
        for (AbstractElementModel_V001 element : pasted.allElements()) {
            if (element instanceof LineModel_V001 line) {
                line.start = glueToCopy(line.start, newIds);
                line.end = glueToCopy(line.end, newIds);
            }
        }
    }

    private LineEndModel_V001 glueToCopy(LineEndModel_V001 end, Map<String, String> newIds) {
        if (!end.isGlued()) {
            return end;
        }
        String id = newIds.get(end.shapeId);
        return end.percent == null ? LineEndModel_V001.glued(id) : LineEndModel_V001.gluedAt(id, end.percent);
    }
}
