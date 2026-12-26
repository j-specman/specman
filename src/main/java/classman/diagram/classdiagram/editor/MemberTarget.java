package classman.diagram.classdiagram.editor;

import classman.model.v001.shared.AbstractMemberModel_V001;
import classman.diagram.classdiagram.model.v001.ClassModel_V001;

import classman.diagram.classdiagram.render.MemberAttachTarget;
import classman.diagram.common.render.AttachTarget;

import java.awt.geom.Rectangle2D;
import java.util.function.Supplier;

/** An attribute or a method of a class as the end of a connection. */
class MemberTarget extends ConnectionTarget {
  final ClassModel_V001 owner;
  final AbstractMemberModel_V001 member;
  private final Rectangle2D textBox;

  MemberTarget(ClassModel_V001 owner, AbstractMemberModel_V001 member, Rectangle2D textBox) {
    this.owner = owner;
    this.member = member;
    this.textBox = textBox;
  }

  @Override
  Object element() { return member; }

  @Override
  Rectangle2D frame() { return textBox; }

  @Override
  String ensureId(Supplier<String> newId) {
    if (member.id == null) {
      member.id = newId.get();
    }
    return member.id;
  }

  @Override
  String id() { return member.id; }

  @Override
  void takeIdBack() { member.id = null; }

  @Override
  AttachTarget attachTarget() { return new MemberAttachTarget(asDouble(textBox)); }
}
