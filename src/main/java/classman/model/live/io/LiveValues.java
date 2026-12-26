package classman.model.live.io;

import classman.model.live.Info_LIMO;
import classman.model.live.TaggedValue_LIMO;
import classman.model.v001.shared.InfoModel_V001;
import classman.model.v001.shared.TaggedValueModel_V001;

import java.util.ArrayList;
import java.util.List;

/** The values of the live model made from what a file or an editor says about them. */
final class LiveValues {
  private LiveValues() {
  }

  static List<Info_LIMO> infos(List<InfoModel_V001> file) {
    List<Info_LIMO> infos = new ArrayList<>();
    for (InfoModel_V001 info : file) {
      infos.add(new Info_LIMO(info.text, info.change, info.textChange));
    }
    return infos;
  }

  static List<TaggedValue_LIMO> tags(List<TaggedValueModel_V001> file) {
    List<TaggedValue_LIMO> tags = new ArrayList<>();
    for (TaggedValueModel_V001 tag : file) {
      tags.add(new TaggedValue_LIMO(tag.key, tag.value, tag.change, tag.keyChange, tag.valueChange));
    }
    return tags;
  }
}
