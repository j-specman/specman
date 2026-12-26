package classman.diagram.sketchdiagram.editor;

import classman.model.v001.shared.AbstractElementModel_V001;
import classman.diagram.common.render.Scene;
import classman.diagram.sketchdiagram.model.v001.GroupModel_V001;
import classman.diagram.sketchdiagram.model.v001.LineEndModel_V001;
import classman.diagram.sketchdiagram.model.v001.LineModel_V001;
import classman.diagram.sketchdiagram.model.v001.SketchDiagramModel_V001;
import classman.diagram.sketchdiagram.model.v001.io.SketchDiagramParseException;
import classman.diagram.sketchdiagram.model.v001.io.SketchDiagramParser_V001;
import classman.diagram.sketchdiagram.model.v001.io.SketchDiagramSerializer_V001;

import java.awt.geom.Point2D;
import java.util.Collections;
import java.util.HashSet;
import java.util.IdentityHashMap;
import java.util.List;
import java.util.Map;
import java.util.Set;
import java.util.function.Function;

/** Makes a sketch diagram of its own from selected elements (members of groups too, without their group), which goes on
 * the clipboard. It works on a copy of the diagram, so the diagram itself stays as it is. The elements keep their order.
 * An end of a line which is glued to a shape which is not copied becomes a free point where the end stands now. */
final class SelectionCopier {
    private final SketchDiagramParser_V001 parser = new SketchDiagramParser_V001();
    private final SketchDiagramSerializer_V001 serializer = new SketchDiagramSerializer_V001();

    /** @param hits tells where the lines of the diagram run
     * @param sceneOf lays a diagram out for the picture */
    SketchClip copy(SketchDiagramModel_V001 model, List<AbstractElementModel_V001> selection, SketchHits hits,
                    Function<SketchDiagramModel_V001, Scene> sceneOf) {
        SketchDiagramModel_V001 duplicate = duplicateOf(model);
        Set<AbstractElementModel_V001> selected = Collections.newSetFromMap(new IdentityHashMap<>());
        selected.addAll(selection);

        SketchDiagramModel_V001 clip = new SketchDiagramModel_V001(null);
        clip.settings.grid = model.settings.grid;
        Set<AbstractElementModel_V001> inSelectedGroups = membersOfSelectedGroups(selected);
        List<AbstractElementModel_V001> originals = model.allElements();
        List<AbstractElementModel_V001> duplicates = duplicate.allElements();
        for (int index = 0; index < originals.size(); index++) {
            if (selected.contains(originals.get(index)) && !inSelectedGroups.contains(originals.get(index))) {
                clip.elements.add(duplicates.get(index));
            }
        }
        freeEndsGluedOutside(clip, originals, duplicates, hits);
        return new SketchClip(serializer.serialize(clip), sceneOf.apply(clip));
    }

    /** @return the members, and their members, of the groups among the elements, which come with their group */
    private Set<AbstractElementModel_V001> membersOfSelectedGroups(Set<AbstractElementModel_V001> selected) {
        Set<AbstractElementModel_V001> members = Collections.newSetFromMap(new IdentityHashMap<>());
        for (AbstractElementModel_V001 element : selected) {
            if (element instanceof GroupModel_V001 group) {
                members.addAll(SketchElements.withMembers(group.members));
            }
        }
        return members;
    }

    private SketchDiagramModel_V001 duplicateOf(SketchDiagramModel_V001 model) {
        try {
            return parser.parse(serializer.serialize(model));
        }
        catch (SketchDiagramParseException ownSourceDoesNotParse) {
            throw new IllegalStateException(ownSourceDoesNotParse);
        }
    }

    private void freeEndsGluedOutside(SketchDiagramModel_V001 clip, List<AbstractElementModel_V001> originals,
                                      List<AbstractElementModel_V001> duplicates, SketchHits hits) {
        Set<String> copiedIds = new HashSet<>();
        for (AbstractElementModel_V001 element : clip.allElements()) {
            copiedIds.add(element.id);
        }
        Map<AbstractElementModel_V001, AbstractElementModel_V001> originalOf = new IdentityHashMap<>();
        for (int index = 0; index < duplicates.size(); index++) {
            originalOf.put(duplicates.get(index), originals.get(index));
        }
        for (AbstractElementModel_V001 element : clip.allElements()) {
            if (element instanceof LineModel_V001 line) {
                List<Point2D.Double> path = hits.pathOf(originalOf.get(line));
                line.start = freedIfGluedOutside(line.start, copiedIds, path.get(0));
                line.end = freedIfGluedOutside(line.end, copiedIds, path.get(path.size() - 1));
            }
        }
    }

    private LineEndModel_V001 freedIfGluedOutside(LineEndModel_V001 end, Set<String> copiedIds, Point2D standsAt) {
        if (!end.isGlued() || copiedIds.contains(end.shapeId)) {
            return end;
        }
        return LineEndModel_V001.free((int) Math.round(standsAt.getX()), (int) Math.round(standsAt.getY()));
    }
}
