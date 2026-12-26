package classman.diagram.sequencediagram.editor.push;

import classman.model.v001.shared.AbstractElementModel_V001;
import classman.diagram.sequencediagram.model.v001.FragmentModel_V001;
import classman.diagram.sequencediagram.model.v001.MessageModel_V001;
import classman.diagram.sequencediagram.model.v001.OperandModel_V001;
import classman.diagram.sequencediagram.model.v001.SequenceDiagramModel_V001;

import java.util.Collections;
import java.util.IdentityHashMap;
import java.util.List;
import java.util.Set;

/** The fragments which move along with a group of messages: everything inside of them belongs to the group (and there is
 * something inside). They are no border for the messages of the group, and none of them takes in a message from outside. */
final class CarriedFragments {
  private final Set<FragmentModel_V001> fragments = Collections.newSetFromMap(new IdentityHashMap<>());
  private final SourceNesting nesting;

  CarriedFragments(SequenceDiagramModel_V001 model, SourceNesting nesting, Set<MessageModel_V001> group) {
    this.nesting = nesting;
    for (FragmentModel_V001 fragment : model.fragments()) {
      if (isCarried(fragment, group)) {
        fragments.add(fragment);
      }
    }
  }

  private static boolean isCarried(FragmentModel_V001 fragment, Set<MessageModel_V001> group) {
    List<AbstractElementModel_V001> contents = fragment.contents();
    return contents.stream().anyMatch(MessageModel_V001.class::isInstance)
      && contents.stream().allMatch(element -> isStructure(element) || isOfGroup(element, group));
  }

  private static boolean isStructure(AbstractElementModel_V001 element) {
    return element instanceof OperandModel_V001 || element instanceof FragmentModel_V001;
  }

  private static boolean isOfGroup(AbstractElementModel_V001 element, Set<MessageModel_V001> group) {
    return element instanceof MessageModel_V001 message && group.contains(message);
  }

  /** @return the fragments, for a place which ignores them */
  Set<FragmentModel_V001> fragments() {
    return fragments;
  }

  boolean contain(FragmentModel_V001 fragment) {
    return fragments.contains(fragment);
  }

  /** @return true if the list is inside of one of them */
  boolean containList(List<?> list) {
    return nesting.fragmentsAround(list).stream().anyMatch(fragments::contains);
  }
}
