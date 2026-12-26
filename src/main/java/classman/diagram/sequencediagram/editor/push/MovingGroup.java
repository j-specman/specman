package classman.diagram.sequencediagram.editor.push;

import classman.diagram.sequencediagram.model.v001.ActivationModel_V001;
import classman.diagram.sequencediagram.model.v001.MessageModel_V001;
import classman.diagram.sequencediagram.model.v001.SequenceDiagramModel_V001;
import classman.diagram.sequencediagram.render.SequenceDiagramLayout;

import java.util.ArrayDeque;
import java.util.Collection;
import java.util.Collections;
import java.util.Deque;
import java.util.IdentityHashMap;
import java.util.Set;

/** The messages which move up together when some of them are moved: with a message go the activations which it starts
 * (rule 10), and with those all the messages at them. Nothing is pulled along from the other end of a message. */
final class MovingGroup {
  private MovingGroup() {
  }

  static Set<MessageModel_V001> of(SequenceDiagramModel_V001 model, SequenceDiagramLayout layout,
                                   Collection<MessageModel_V001> seeds) {
    Set<MessageModel_V001> group = Collections.newSetFromMap(new IdentityHashMap<>());
    Deque<MessageModel_V001> queue = new ArrayDeque<>(seeds);
    while (!queue.isEmpty()) {
      MessageModel_V001 message = queue.poll();
      if (group.add(message) && message.id != null) {
        for (ActivationModel_V001 activation : model.activations()) {
          if (message.id.equals(activation.fromId)) {
            queue.addAll(layout.messagesAtBar(layout.areaOf(activation)));
          }
        }
      }
    }
    return group;
  }
}
