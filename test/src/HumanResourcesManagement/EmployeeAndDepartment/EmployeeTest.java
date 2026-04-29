package HumanResourcesManagement.EmployeeAndDepartment;

import HumanResourcesManagement.Education;
import HumanResourcesManagement.Generator;
import org.assertj.core.api.SoftAssertions;
import org.junit.jupiter.api.Test;

import java.util.ArrayList;
import java.util.List;

import static org.assertj.core.api.Assertions.assertThat;
import static org.assertj.core.api.Assertions.assertThatThrownBy;

class EmployeeTest {

    // Снимки состояния
    record EmployeeSnapshot(boolean works, Department department, int headcount,
                            IdCard card, boolean cardActive, Education education) {
        static EmployeeSnapshot unemployed(Education edu) {
            return new EmployeeSnapshot(false, null, 0, null, false, edu);
        }

        static EmployeeSnapshot employed(Department dep, IdCard card, Education edu, int headcount) {
            return new EmployeeSnapshot(true, dep, headcount, card, card != null && card.isActive(), edu);
        }
    }

    // Типы событий и фабрики ожидаемых снимков событий
    enum EmployeeEventType {ENROLLED, TRANSFERRED, DISMISSED, STUDIED}

    record EventSnapshot(
            EmployeeEventType type,
            Department prevDept,
            Department currentDept,
            Education prevEd,
            Education currentEd,
            EmployeeSnapshot state
    ) {
        static EventSnapshot enrollEvent(Department dep, Education ed, EmployeeSnapshot employeeState) {
            return new EventSnapshot(EmployeeEventType.ENROLLED, null, dep, ed, ed, employeeState);
        }

        static EventSnapshot transferEvent(Department from, Department to, Education ed, EmployeeSnapshot employeeState) {
            return new EventSnapshot(EmployeeEventType.TRANSFERRED, from, to, ed, ed, employeeState);
        }

        static EventSnapshot dismissEvent(Department prevDept, Education ed, EmployeeSnapshot employeeState) {
            return new EventSnapshot(EmployeeEventType.DISMISSED, prevDept, null, ed, ed, employeeState);
        }

        static EventSnapshot studyEvent(Department dept, Education prevEd, Education newEd, EmployeeSnapshot employeeState) {
            return new EventSnapshot(EmployeeEventType.STUDIED, dept, dept, prevEd, newEd, employeeState);
        }
    }

    // Записывающий слушатель
    static class RecordingEmployeeListener implements EmployeeListener {
        private final List<EmployeeEvent> events = new ArrayList<>();

        @Override
        public void employeeEnrolled(EmployeeEvent e) {
            events.add(e);
        }

        @Override
        public void employeeTransferred(EmployeeEvent e) {
            events.add(e);
        }

        @Override
        public void employeeDismissed(EmployeeEvent e) {
            events.add(e);
        }

        @Override
        public void employeeStudied(EmployeeEvent e) {
            events.add(e);
        }

        public List<EmployeeEvent> events() {
            return List.copyOf(events);
        }
    }

    // жёсткие проверки

    static class EmployeeAssert {
        private final Employee actual;

        EmployeeAssert(Employee actual) {
            this.actual = actual;
        }

        static EmployeeAssert assertThatEmployee(Employee actual) {
            return new EmployeeAssert(actual);
        }

        EmployeeAssert matchesSnapshot(EmployeeSnapshot expected) {
            if (expected.works()) {
                isEmployedIn(expected.department(), expected.card(), expected.education(), expected.headcount());
            } else {
                isUnemployed(expected.education());
            }
            return this;
        }

        EmployeeAssert isUnemployed(Education expectedEducation) {
            assertThat(actual.isWorks()).as("isWorks").isFalse();
            assertThat(actual.getDepartment()).as("department").isNull();
            assertThat(actual.getIdCard()).as("idCard").isNull();
            assertThat(actual.getEducation()).as("education").isEqualTo(expectedEducation);
            return this;
        }

        EmployeeAssert isEmployedIn(Department expectedDept, IdCard expectedCard,
                                    Education expectedEducation, int expectedHeadcount) {
            assertThat(actual.isWorks()).as("isWorks").isTrue();
            assertThat(actual.getDepartment()).as("department").isEqualTo(expectedDept);
            assertThat(actual.getDepartment().getHeadcount()).as("headcount").isEqualTo(expectedHeadcount);
            assertThat(actual.getIdCard()).as("idCard").isEqualTo(expectedCard);
            assertThat(expectedCard).as("expectedCard").isNotNull();
            assertThat(actual.getIdCard().isActive()).as("cardActive").isTrue();
            assertThat(actual.getEducation()).as("education").isEqualTo(expectedEducation);
            return this;
        }
    }

    static class EmployeeEventAssert {
        private final EmployeeEvent event;

        EmployeeEventAssert(EmployeeEvent event) {
            this.event = event;
        }

        static EmployeeEventAssert assertThatEvent(EmployeeEvent event) {
            return new EmployeeEventAssert(event);
        }

        EmployeeEventAssert matchesSnapshot(EventSnapshot expected) {
            Employee emp = (Employee) event.getSource();
            assertThat(event.getPrevDepartment()).as("prevDept").isEqualTo(expected.prevDept());
            assertThat(event.getCurrentDepartment()).as("currentDept").isEqualTo(expected.currentDept());
            assertThat(event.getPrevEducation()).as("prevEd").isEqualTo(expected.prevEd());
            assertThat(event.getCurrentEducation()).as("currentEd").isEqualTo(expected.currentEd());
            EmployeeAssert.assertThatEmployee(emp).matchesSnapshot(expected.state());
            return this;
        }

        EmployeeEventAssert isEnrollEvent(Department currentDept, Education education,
                                          IdCard expectedCard, int headcount) {
            EmployeeSnapshot state = EmployeeSnapshot.employed(currentDept, expectedCard, education, headcount);
            return matchesSnapshot(EventSnapshot.enrollEvent(currentDept, education, state));
        }

        EmployeeEventAssert isTransferEvent(Department from, Department to, Education education,
                                            IdCard card, int headcountInTarget) {
            EmployeeSnapshot state = EmployeeSnapshot.employed(to, card, education, headcountInTarget);
            return matchesSnapshot(EventSnapshot.transferEvent(from, to, education, state));
        }

        EmployeeEventAssert isDismissEvent(Department prevDept, Education education) {
            EmployeeSnapshot state = EmployeeSnapshot.unemployed(education);
            return matchesSnapshot(EventSnapshot.dismissEvent(prevDept, education, state));
        }

        EmployeeEventAssert isStudyEvent(Department dept, Education prevEd, Education newEd,
                                         IdCard card, boolean employed) {
            EmployeeSnapshot state = employed
                    ? EmployeeSnapshot.employed(dept, card, newEd, dept.getHeadcount())
                    : EmployeeSnapshot.unemployed(newEd);
            return matchesSnapshot(EventSnapshot.studyEvent(dept, prevEd, newEd, state));
        }
    }

    static class EmployeeEventsAssert {
        private final List<EmployeeEvent> events;

        EmployeeEventsAssert(List<EmployeeEvent> events) {
            this.events = events;
        }

        static EmployeeEventsAssert assertThatEvents(List<EmployeeEvent> events) {
            return new EmployeeEventsAssert(events);
        }

        EmployeeEventsAssert isEmpty() {
            assertThat(events).isEmpty();
            return this;
        }

        EmployeeEventsAssert hasSize(int expectedSize) {
            assertThat(events).hasSize(expectedSize);
            return this;
        }

        EmployeeEventAssert eventAt(int index) {
            assertThat(events).hasSizeGreaterThan(index);
            return EmployeeEventAssert.assertThatEvent(events.get(index));
        }

        EmployeeEventsAssert containsExactlyInOrder(EventSnapshot... expectedSnapshots) {
            SoftAssertions softly = new SoftAssertions();
            softly.assertThat(events).as("events size").hasSize(expectedSnapshots.length);
            for (int i = 0; i < expectedSnapshots.length; i++) {
                EventSnapshot exp = expectedSnapshots[i];
                EmployeeEvent event = events.get(i);
                softly.assertThat(event.getPrevDepartment()).as("event[%d] prevDept", i).isEqualTo(exp.prevDept());
                softly.assertThat(event.getCurrentDepartment()).as("event[%d] currentDept", i).isEqualTo(exp.currentDept());
                softly.assertThat(event.getPrevEducation()).as("event[%d] prevEd", i).isEqualTo(exp.prevEd());
                softly.assertThat(event.getCurrentEducation()).as("event[%d] currentEd", i).isEqualTo(exp.currentEd());
                Employee emp = (Employee) event.getSource();
                softly.assertThat(emp.isWorks()).as("event[%d] works", i).isEqualTo(exp.state().works());
                softly.assertThat(emp.getDepartment()).as("event[%d] department", i).isEqualTo(exp.state().department());
                softly.assertThat(emp.getIdCard()).as("event[%d] idCard", i).isEqualTo(exp.state().card());
                if (exp.state().card() != null) {
                    softly.assertThat(emp.getIdCard().isActive()).as("event[%d] cardActive", i).isEqualTo(exp.state().cardActive());
                }
                softly.assertThat(emp.getEducation()).as("event[%d] education", i).isEqualTo(exp.state().education());
            }
            softly.assertAll();
            return this;
        }
    }

    // Фабрики сущностей
    private static Education bachSoft() {
        return Education.bachelorOf(Education.Speciality.SPECIALITY_SOFTWARE_ENGINEER);
    }

    private static Education docSoft() {
        return Education.doctoralOf(Education.Speciality.SPECIALITY_SOFTWARE_ENGINEER);
    }

    private static Education bachRobot() {
        return Education.bachelorOf(Education.Speciality.SPECIALITY_ROBOTICS);
    }

    private static Education nextSoft() {
        return bachSoft().nextDegree();
    }

    private static Education nextRobot() {
        return bachRobot().nextDegree();
    }

    private static Department newDep(String prefix, int cap) {
        return new Department(Generator.generateUniqueName(prefix), cap);
    }

    private static Employee newEmployee(String name, Education edu) {
        return new Employee(name, edu);
    }

    // ТЕСТЫ
    @Test
    void shouldBeUnemployedAfterCreation() {
        Education ed = bachSoft();
        Employee emp = newEmployee("Иванов Иван Иванович", ed);
        EmployeeAssert.assertThatEmployee(emp).isUnemployed(ed);
    }

    @Test
    void shouldEnrollSuccessfully() {
        Education ed = bachSoft();
        Employee emp = newEmployee("Иванов Иван Иванович", ed);
        Department dep = newDep("Отдел", 10);
        RecordingEmployeeListener listener = new RecordingEmployeeListener();
        emp.addEmployeeListener(listener);

        boolean ok = emp.enrollIn(dep);
        assertThat(ok).isTrue();
        IdCard card = emp.getIdCard();

        EmployeeAssert.assertThatEmployee(emp).matchesSnapshot(
                EmployeeSnapshot.employed(dep, card, ed, dep.getHeadcount())
        );
        EmployeeEventsAssert.assertThatEvents(listener.events())
                .containsExactlyInOrder(
                        EventSnapshot.enrollEvent(dep, ed,
                                EmployeeSnapshot.employed(dep, card, ed, dep.getHeadcount()))
                );
    }

    @Test
    void shouldThrowWhenEnrollingAlreadyEmployed() {
        Education ed = bachSoft();
        Employee emp = newEmployee("Иванов Иван Иванович", ed);
        Department testing = newDep("Тест", 10);
        Department analytics = newDep("Аналитика", 10);
        emp.addEmployeeListener(new RecordingEmployeeListener());
        emp.enrollIn(testing);
        IdCard card = emp.getIdCard();

        assertThatThrownBy(() -> emp.enrollIn(analytics)).isInstanceOf(RuntimeException.class);
        EmployeeAssert.assertThatEmployee(emp).matchesSnapshot(
                EmployeeSnapshot.employed(testing, card, ed, testing.getHeadcount())
        );
    }

    @Test
    void shouldReturnFalseWhenDepartmentFull() {
        Education ed = bachSoft();
        Department dep = newDep("Малый", 2);
        Employee e1 = newEmployee("Иванов", ed);
        Employee e2 = newEmployee("Петров", ed);
        Employee e3 = newEmployee("Сидоров", ed);
        RecordingEmployeeListener listener3 = new RecordingEmployeeListener();
        e3.addEmployeeListener(listener3);
        e1.enrollIn(dep);
        e2.enrollIn(dep);

        boolean ok = e3.enrollIn(dep);
        assertThat(ok).isFalse();
        assertThat(dep.getHeadcount()).isEqualTo(2);
        EmployeeAssert.assertThatEmployee(e3).matchesSnapshot(
                EmployeeSnapshot.unemployed(ed)
        );
        EmployeeEventsAssert.assertThatEvents(listener3.events()).isEmpty();
    }

    @Test
    void shouldThrowWhenDismissingUnemployed() {
        Education ed = bachSoft();
        Employee emp = newEmployee("Иванов Иван Иванович", ed);
        RecordingEmployeeListener listener = new RecordingEmployeeListener();
        emp.addEmployeeListener(listener);

        assertThatThrownBy(emp::dismiss).isInstanceOf(RuntimeException.class);
        EmployeeAssert.assertThatEmployee(emp).matchesSnapshot(
                EmployeeSnapshot.unemployed(ed)
        );
        EmployeeEventsAssert.assertThatEvents(listener.events()).isEmpty();
    }

    @Test
    void shouldDismissAndDeactivateCard() {
        Education ed = bachSoft();
        Employee emp = newEmployee("Иванов Иван Иванович", ed);
        Department dep = newDep("Отдел", 10);
        RecordingEmployeeListener listener = new RecordingEmployeeListener();
        emp.addEmployeeListener(listener);
        emp.enrollIn(dep);
        IdCard card = emp.getIdCard();

        emp.dismiss();

        EmployeeAssert.assertThatEmployee(emp).matchesSnapshot(
                EmployeeSnapshot.unemployed(ed)
        );
        assertThat(card.isActive()).isFalse();
        assertThat(dep.getHeadcount()).isEqualTo(0);
        EmployeeEventsAssert.assertThatEvents(listener.events())
                .containsExactlyInOrder(
                        EventSnapshot.enrollEvent(dep, ed,
                                EmployeeSnapshot.employed(dep, card, ed, 1)),
                        EventSnapshot.dismissEvent(dep, ed,
                                EmployeeSnapshot.unemployed(ed))
                );
    }

    @Test
    void shouldThrowWhenDismissingTwice() {
        Education ed = bachSoft();
        Employee emp = newEmployee("Иванов Иван Иванович", ed);
        Department dep = newDep("Отдел", 10);
        emp.enrollIn(dep);
        emp.dismiss();

        assertThatThrownBy(emp::dismiss).isInstanceOf(RuntimeException.class);
        EmployeeAssert.assertThatEmployee(emp).matchesSnapshot(
                EmployeeSnapshot.unemployed(ed)
        );
    }

    @Test
    void shouldReenrollWithNewCardAfterDismiss() {
        Education ed = bachSoft();
        Employee emp = newEmployee("Иванов Иван Иванович", ed);
        Department dep = newDep("Отдел", 10);
        RecordingEmployeeListener listener = new RecordingEmployeeListener();
        emp.addEmployeeListener(listener);
        emp.enrollIn(dep);
        IdCard oldCard = emp.getIdCard();
        emp.dismiss();

        boolean ok = emp.enrollIn(dep);
        IdCard newCard = emp.getIdCard();
        assertThat(ok).isTrue();
        assertThat(newCard).isNotEqualTo(oldCard);
        EmployeeAssert.assertThatEmployee(emp).matchesSnapshot(
                EmployeeSnapshot.employed(dep, newCard, ed, dep.getHeadcount())
        );
        EmployeeEventsAssert.assertThatEvents(listener.events())
                .containsExactlyInOrder(
                        EventSnapshot.enrollEvent(dep, ed,
                                EmployeeSnapshot.employed(dep, oldCard, ed, 1)),
                        EventSnapshot.dismissEvent(dep, ed,
                                EmployeeSnapshot.unemployed(ed)),
                        EventSnapshot.enrollEvent(dep, ed,
                                EmployeeSnapshot.employed(dep, newCard, ed, 1))
                );
    }

    @Test
    void shouldThrowWhenTransferUnemployed() {
        Education ed = bachSoft();
        Employee emp = newEmployee("Иванов Иван Иванович", ed);
        Department dep = newDep("Отдел", 10);
        RecordingEmployeeListener listener = new RecordingEmployeeListener();
        emp.addEmployeeListener(listener);

        assertThatThrownBy(() -> emp.transferTo(dep)).isInstanceOf(RuntimeException.class);
        EmployeeAssert.assertThatEmployee(emp).matchesSnapshot(
                EmployeeSnapshot.unemployed(ed)
        );
        EmployeeEventsAssert.assertThatEvents(listener.events()).isEmpty();
    }

    @Test
    void shouldTransferSuccessfully() {
        Education ed = bachSoft();
        Employee emp = newEmployee("Иванов Иван Иванович", ed);
        Department testing = newDep("Тест", 10);
        Department analytics = newDep("Аналитика", 10);
        RecordingEmployeeListener listener = new RecordingEmployeeListener();
        emp.addEmployeeListener(listener);
        emp.enrollIn(testing);
        IdCard card = emp.getIdCard();

        boolean ok = emp.transferTo(analytics);
        assertThat(ok).isTrue();
        EmployeeAssert.assertThatEmployee(emp).matchesSnapshot(
                EmployeeSnapshot.employed(analytics, card, ed, analytics.getHeadcount())
        );
        assertThat(testing.getHeadcount()).isEqualTo(0);
        EmployeeEventsAssert.assertThatEvents(listener.events())
                .containsExactlyInOrder(
                        EventSnapshot.enrollEvent(testing, ed,
                                EmployeeSnapshot.employed(testing, card, ed, 1)),
                        EventSnapshot.transferEvent(testing, analytics, ed,
                                EmployeeSnapshot.employed(analytics, card, ed, analytics.getHeadcount()))
                );
    }

    @Test
    void shouldThrowWhenTransferIntoSameDepartment() {
        Education ed = bachSoft();
        Employee emp = newEmployee("Иванов Иван Иванович", ed);
        Department dep = newDep("Отдел", 10);
        RecordingEmployeeListener listener = new RecordingEmployeeListener();
        emp.addEmployeeListener(listener);
        emp.enrollIn(dep);
        IdCard card = emp.getIdCard();

        assertThatThrownBy(() -> emp.transferTo(dep)).isInstanceOf(RuntimeException.class);
        EmployeeAssert.assertThatEmployee(emp).matchesSnapshot(
                EmployeeSnapshot.employed(dep, card, ed, dep.getHeadcount())
        );
        EmployeeEventsAssert.assertThatEvents(listener.events())
                .containsExactlyInOrder(
                        EventSnapshot.enrollEvent(dep, ed,
                                EmployeeSnapshot.employed(dep, card, ed, 1))
                );
    }

    @Test
    void shouldStayWhenTransferToFullDepartment() {
        Education ed = bachSoft();
        Employee empI = newEmployee("Иванов", ed);
        Employee empP = newEmployee("Петров", ed);
        Employee empS = newEmployee("Сидоров", ed);
        Department testing = newDep("Тест", 2);
        Department analytics = newDep("Аналитика", 2);
        RecordingEmployeeListener listenerS = new RecordingEmployeeListener();
        empS.addEmployeeListener(listenerS);

        empI.enrollIn(testing);
        empP.enrollIn(testing);
        empS.enrollIn(analytics);
        IdCard cardS = empS.getIdCard();

        boolean ok = empS.transferTo(testing);
        assertThat(ok).isTrue();
        EmployeeAssert.assertThatEmployee(empS).matchesSnapshot(
                EmployeeSnapshot.employed(analytics, cardS, ed, analytics.getHeadcount())
        );
        assertThat(testing.getHeadcount()).isEqualTo(2);
        assertThat(analytics.getHeadcount()).isEqualTo(1);
        EmployeeEventsAssert.assertThatEvents(listenerS.events())
                .containsExactlyInOrder(
                        EventSnapshot.enrollEvent(analytics, ed,
                                EmployeeSnapshot.employed(analytics, cardS, ed, analytics.getHeadcount()))
                );
    }

    @Test
    void shouldHandleCyclicTransfer() {
        Education ed = bachSoft();
        Employee emp = newEmployee("Иванов Иван Иванович", ed);
        Department testing = newDep("Тест", 10);
        Department analytics = newDep("Аналитика", 10);
        RecordingEmployeeListener listener = new RecordingEmployeeListener();
        emp.addEmployeeListener(listener);
        emp.enrollIn(testing);
        IdCard card = emp.getIdCard();

        emp.transferTo(analytics);
        boolean ok = emp.transferTo(testing);
        assertThat(ok).isTrue();
        EmployeeAssert.assertThatEmployee(emp).matchesSnapshot(
                EmployeeSnapshot.employed(testing, card, ed, testing.getHeadcount())
        );
        assertThat(analytics.getHeadcount()).isEqualTo(0);
        EmployeeEventsAssert.assertThatEvents(listener.events())
                .containsExactlyInOrder(
                        EventSnapshot.enrollEvent(testing, ed,
                                EmployeeSnapshot.employed(testing, card, ed, 1)),
                        EventSnapshot.transferEvent(testing, analytics, ed,
                                EmployeeSnapshot.employed(analytics, card, ed, 1)),
                        EventSnapshot.transferEvent(analytics, testing, ed,
                                EmployeeSnapshot.employed(testing, card, ed, 1))
                );
    }

    // --- study tests ---
    @Test
    void shouldAdvanceDegreeForUnemployed() {
        Education base = bachSoft();
        Education next = nextSoft();
        Employee emp = newEmployee("Иванов Иван Иванович", base);
        RecordingEmployeeListener listener = new RecordingEmployeeListener();
        emp.addEmployeeListener(listener);

        emp.completeNextDegreeOfStudy();

        EmployeeAssert.assertThatEmployee(emp).matchesSnapshot(
                EmployeeSnapshot.unemployed(next)
        );
        EmployeeEventsAssert.assertThatEvents(listener.events())
                .containsExactlyInOrder(
                        EventSnapshot.studyEvent(null, base, next,
                                EmployeeSnapshot.unemployed(next))
                );
    }

    @Test
    void shouldNotAdvanceDoctoralDegree() {
        Education base = docSoft();
        Employee emp = newEmployee("Иванов Иван Иванович", base);
        RecordingEmployeeListener listener = new RecordingEmployeeListener();
        emp.addEmployeeListener(listener);

        emp.completeNextDegreeOfStudy();

        EmployeeAssert.assertThatEmployee(emp).matchesSnapshot(
                EmployeeSnapshot.unemployed(base)
        );
        EmployeeEventsAssert.assertThatEvents(listener.events()).isEmpty();
    }

    @Test
    void shouldChangeSpecialityForUnemployed() {
        Education base = bachSoft();
        Education next = nextRobot();
        Employee emp = newEmployee("Иванов Иван Иванович", base);
        RecordingEmployeeListener listener = new RecordingEmployeeListener();
        emp.addEmployeeListener(listener);

        emp.completeNextDegreeOfStudy(Education.Speciality.SPECIALITY_ROBOTICS);

        EmployeeAssert.assertThatEmployee(emp).matchesSnapshot(
                EmployeeSnapshot.unemployed(next)
        );
        EmployeeEventsAssert.assertThatEvents(listener.events())
                .containsExactlyInOrder(
                        EventSnapshot.studyEvent(null, base, next,
                                EmployeeSnapshot.unemployed(next))
                );
    }

    @Test
    void shouldAdvanceDegreeForWorkingEmployee() {
        Education base = bachSoft();
        Education next = nextSoft();
        Employee emp = newEmployee("Иванов Иван Иванович", base);
        Department dep = newDep("Отдел", 10);
        RecordingEmployeeListener listener = new RecordingEmployeeListener();
        emp.addEmployeeListener(listener);
        emp.enrollIn(dep);
        IdCard card = emp.getIdCard();

        emp.completeNextDegreeOfStudy();

        EmployeeAssert.assertThatEmployee(emp).matchesSnapshot(
                EmployeeSnapshot.employed(dep, card, next, dep.getHeadcount())
        );
        EmployeeEventsAssert.assertThatEvents(listener.events())
                .containsExactlyInOrder(
                        EventSnapshot.enrollEvent(dep, base,
                                EmployeeSnapshot.employed(dep, card, base, 1)),
                        EventSnapshot.studyEvent(dep, base, next,
                                EmployeeSnapshot.employed(dep, card, next, dep.getHeadcount()))
                );
    }

    @Test
    void shouldChangeSpecialityForWorkingEmployee() {
        Education base = bachSoft();
        Education next = nextRobot();
        Employee emp = newEmployee("Иванов Иван Иванович", base);
        Department dep = newDep("Отдел", 10);
        RecordingEmployeeListener listener = new RecordingEmployeeListener();
        emp.addEmployeeListener(listener);
        emp.enrollIn(dep);
        IdCard card = emp.getIdCard();

        emp.completeNextDegreeOfStudy(Education.Speciality.SPECIALITY_ROBOTICS);

        EmployeeAssert.assertThatEmployee(emp).matchesSnapshot(
                EmployeeSnapshot.employed(dep, card, next, dep.getHeadcount())
        );
        EmployeeEventsAssert.assertThatEvents(listener.events())
                .containsExactlyInOrder(
                        EventSnapshot.enrollEvent(dep, base,
                                EmployeeSnapshot.employed(dep, card, base, 1)),
                        EventSnapshot.studyEvent(dep, base, next,
                                EmployeeSnapshot.employed(dep, card, next, dep.getHeadcount()))
                );
    }
}