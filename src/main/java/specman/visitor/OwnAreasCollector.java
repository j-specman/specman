package specman.visitor;

import specman.editarea.AbstractListItemEditArea;
import specman.editarea.EditArea;
import specman.editarea.TableEditArea;
import specman.editarea.TextEditArea;
import specman.editarea.image.AbstractImageEditArea;
import specman.view.AbstractSchrittView;
import specman.view.CatchBereich;

import java.util.ArrayList;
import java.util.List;

/**
 * Collects the edit areas which belong to a step itself, in document order: its own areas and the headings of its
 * branches, including the areas inside tables and list items. Everything which belongs to other steps is left out,
 * i.e. the steps inside the step with all they contain, and so are the catch areas, which belong to their sequences.
 * Start the traversal at the step to collect from.
 */
public class OwnAreasCollector implements DiagramVisitor {

  private final AbstractSchrittView step;
  private final List<EditArea<?>> areas = new ArrayList<>();

  public OwnAreasCollector(AbstractSchrittView step) {
    this.step = step;
  }

  public List<EditArea<?>> areas() {
    return areas;
  }

  @Override
  public void visitStep(AbstractSchrittView visitedStep) throws IgnoreChildrenException {
    if (visitedStep != step) {
      throw new IgnoreChildrenException();
    }
  }

  @Override
  public void visitCatchArea(CatchBereich catchArea) throws IgnoreChildrenException {
    throw new IgnoreChildrenException();
  }

  @Override
  public void visitTextArea(TextEditArea textArea) {
    areas.add(textArea);
  }

  @Override
  public void visitImageArea(AbstractImageEditArea imageArea) {
    areas.add(imageArea);
  }

  @Override
  public void visitTable(TableEditArea table) {
    areas.add(table);
  }

  @Override
  public void visitListItem(AbstractListItemEditArea listItem) {
    areas.add(listItem);
  }
}
