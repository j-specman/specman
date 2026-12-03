package classman.sequencediagram.editor.push;

import classman.sequencediagram.model.v001.ActivationModel_V001;
import classman.sequencediagram.model.v001.EventModel_V001;

import java.util.ArrayList;
import java.util.Collections;
import java.util.List;

/** The writes which the push solver makes to a model, kept so that a gesture can take them back. */
public final class SequenceModelEdits {
  private final List<Runnable> restorers = new ArrayList<>();

  void setY(EventModel_V001 event, Integer y) {
    Integer before = event.y;
    restorers.add(() -> event.y = before);
    event.y = y;
  }

  void setExtension(ActivationModel_V001 activation, int extension) {
    int before = activation.extension;
    restorers.add(() -> activation.extension = before);
    activation.extension = extension;
  }

  <T> void swap(List<T> list, int first, int second) {
    Collections.swap(list, first, second);
    restorers.add(() -> Collections.swap(list, first, second));
  }

  <T> void add(List<T> list, int index, T element) {
    list.add(index, element);
    restorers.add(() -> list.remove(index));
  }

  /** @return true if nothing was written */
  public boolean isEmpty() {
    return restorers.isEmpty();
  }

  /** Puts everything back as it was before the first write. */
  public void revert() {
    for (int i = restorers.size() - 1; i >= 0; i--) {
      restorers.get(i).run();
    }
    restorers.clear();
  }
}
