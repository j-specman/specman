package classman.model.live.io;

import classman.model.live.AbstractMember_LIMO;
import classman.model.live.Attribute_LIMO;
import classman.model.live.Classifier_LIMO;
import classman.model.live.ClassmanModel_LIMO;
import classman.model.live.Method_LIMO;
import classman.model.v001.ClassifierModel_V001;
import classman.model.v001.shared.AttributeModel_V001;
import classman.model.v001.shared.ClassKind_V001;
import classman.model.v001.shared.InfoModel_V001;
import classman.model.v001.shared.MethodModel_V001;
import classman.model.v001.shared.Visibility_V001;
import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.Test;

import java.util.ArrayList;
import java.util.List;
import java.util.Random;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertNotNull;
import static org.junit.jupiter.api.Assertions.assertNull;
import static org.junit.jupiter.api.Assertions.assertSame;
import static org.junit.jupiter.api.Assertions.assertTrue;

/** What an editor makes of a class reaches the live model as small edits, one step for undo. */
class ClassifierUpdaterTest {
  private ClassmanModel_LIMO model;
  private Classifier_LIMO customer;
  private Attribute_LIMO name;
  private Attribute_LIMO age;
  private Method_LIMO open;
  private ClassifierUpdater updater;

  @BeforeEach
  void setUp() {
    model = new ClassmanModel_LIMO("Bank", new Random(7));
    customer = model.createClassifier(model.root(), "11111111", ClassKind_V001.CLASS, "Customer");
    name = model.createAttribute(customer, "0a0a0a01", Visibility_V001.PRIVATE, "name", "String");
    age = model.createAttribute(customer, "0a0a0a02", Visibility_V001.PRIVATE, "age", "int");
    open = model.createMethod(customer, "0a0a0a03", Visibility_V001.PUBLIC, "open", "Account");
    model.discardHistory();
    updater = new ClassifierUpdater(model);
  }

  private ClassifierModel_V001 wantedLikeNow() {
    ClassifierModel_V001 wanted = new ClassifierModel_V001(customer.name.get(), customer.kind());
    wanted.id = customer.id();
    wanted.style = customer.style.get().copy();
    for (AbstractMember_LIMO member : customer.members()) {
      if (member instanceof Attribute_LIMO attribute) {
        AttributeModel_V001 file = new AttributeModel_V001(attribute.visibility.get(), attribute.name.get(),
          attribute.type.get(), new ArrayList<>());
        file.id = attribute.id();
        wanted.attributes.add(file);
      }
      else {
        Method_LIMO method = (Method_LIMO) member;
        MethodModel_V001 file = new MethodModel_V001(method.visibility.get(), method.name.get(), new ArrayList<>(),
          method.type.get(), new ArrayList<>());
        file.id = method.id();
        wanted.methods.add(file);
      }
    }
    return wanted;
  }

  /** Nothing is different, so nothing is recorded. */
  @Test
  void sameClassChangesNothing() {
    updater.update(customer, wantedLikeNow());

    assertTrue(!model.canUndo());
  }

  /** Name and members which the editor changed are changed in the model, in one step. */
  @Test
  void changesAreOneStep() {
    ClassifierModel_V001 wanted = wantedLikeNow();
    wanted.name = "Client";
    wanted.attributes.get(0).name = "fullName";
    wanted.methods.get(0).infos.add(new InfoModel_V001("final"));

    model.compose(() -> updater.update(customer, wanted));

    assertEquals("Client", customer.name.get());
    assertEquals("fullName", name.name.get());
    assertEquals(1, open.infos.get().size());
    model.undo();
    assertEquals("Customer", customer.name.get());
    assertEquals("name", name.name.get());
    assertTrue(open.infos.get().isEmpty());
    assertTrue(!model.canUndo());
  }

  /** A member without an ID is a new one and gets an ID of the model. */
  @Test
  void memberWithoutIdIsNew() {
    ClassifierModel_V001 wanted = wantedLikeNow();
    wanted.attributes.add(new AttributeModel_V001(Visibility_V001.PUBLIC, "address", "String", new ArrayList<>()));

    updater.update(customer, wanted);

    assertEquals(3, customer.attributes().size());
    Attribute_LIMO created = customer.attributes().get(2);
    assertEquals("address", created.name.get());
    assertNotNull(created.id());
    assertSame(created, model.find(created.id()));
  }

  /** A member which the editor has taken out is taken out of the model. */
  @Test
  void missingMemberIsRemoved() {
    ClassifierModel_V001 wanted = wantedLikeNow();
    wanted.attributes.remove(1);

    updater.update(customer, wanted);

    assertEquals(List.of(name), customer.attributes());
    assertNull(model.find("0a0a0a02"));
  }

  /** The editor puts attributes in another order: the methods stay where they are. */
  @Test
  void attributesAreReordered() {
    ClassifierModel_V001 wanted = wantedLikeNow();
    wanted.attributes.add(0, wanted.attributes.remove(1));

    model.compose(() -> updater.update(customer, wanted));

    assertEquals(List.of(age, name, open), customer.members());
    model.undo();
    assertEquals(List.of(name, age, open), customer.members());
  }

  /** The ID of a member which belongs to another class is not taken over: the member is a new one. */
  @Test
  void idOfOtherClassIsNotTaken() {
    Classifier_LIMO account = model.createClassifier(model.root(), "22222222", ClassKind_V001.CLASS, "Account");
    ClassifierModel_V001 wanted = new ClassifierModel_V001("Account", ClassKind_V001.CLASS);
    wanted.id = "22222222";
    AttributeModel_V001 copied = new AttributeModel_V001(Visibility_V001.PRIVATE, "name", "String", new ArrayList<>());
    copied.id = "0a0a0a01";
    wanted.attributes.add(copied);

    updater.update(account, wanted);

    assertEquals(1, account.attributes().size());
    assertTrue(!"0a0a0a01".equals(account.attributes().get(0).id()));
    assertSame(name, model.find("0a0a0a01"));
  }

  /** A class which the editor has created is put into the package, with its members. */
  @Test
  void createdClassGetsMembers() {
    ClassifierModel_V001 wanted = new ClassifierModel_V001("Order", ClassKind_V001.CLASS);
    wanted.id = "33333333";
    wanted.attributes.add(new AttributeModel_V001(Visibility_V001.PUBLIC, "total", "int", new ArrayList<>()));

    Classifier_LIMO created = updater.create(model.root(), wanted);

    assertSame(created, model.find("33333333"));
    assertSame(model.root(), created.parent());
    assertEquals("total", created.attributes().get(0).name.get());
  }

  /** The ID of a class which the model has, or of something else, is not used for a new class. */
  @Test
  void createdClassNeedsFreeId() {
    ClassifierModel_V001 wanted = new ClassifierModel_V001("Order", ClassKind_V001.CLASS);
    wanted.id = "0a0a0a01";

    assertNull(updater.create(model.root(), wanted));
  }
}
