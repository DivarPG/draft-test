package HumanResourcesManagement.EmployeeAndDepartment;

import HumanResourcesManagement.Education;
import HumanResourcesManagement.Generator;
import org.assertj.core.api.AbstractAssert;
import org.junit.jupiter.api.Test;

import java.util.ArrayList;
import java.util.List;
import java.util.function.Consumer;

import static org.assertj.core.api.Assertions.*;
import static HumanResourcesManagement.TestUtils.History;

public class EmployeeTest {

    @Test
    void unemployedPerson() {
        Education ed = Education.bachelorOf(Education.Speciality.SPECIALITY_SOFTWARE_ENGINEER);
        Employee sut = new Employee("Иванов Иван Иванович", ed);

        assertThatEmployee(sut).isUnemployed().hasEducation(ed);
    }

    @Test
    void enroll() {
        Education ed = Education.bachelorOf(Education.Speciality.SPECIALITY_SOFTWARE_ENGINEER);
        Employee sut = new Employee("Иванов Иван Иванович", ed);
        Department dep = new Department(Generator.generateUniqueName("Отдел тестирования"), 10);
        EventRecorder events = recordEvents(sut);

        sut.enrollIn(dep);

        AssertState state = new AssertState();
        state.assertThatEmployee(sut).isEmployed(dep).hasEducation(ed);
        state.assertThatDepartment(dep).hasHeadcount(1).hasAvailableVacancies(9);
        state.apply();
        assertThatEvents(events.list).containsExactlyInOrder(
                ExpectedEvent.enroll().withState(state)
        );
    }

    @Test
    void enrollTwice() {
        Education ed = Education.bachelorOf(Education.Speciality.SPECIALITY_SOFTWARE_ENGINEER);
        Employee sut = new Employee("Иванов Иван Иванович", ed);
        Department testingDep = new Department(Generator.generateUniqueName("Отдел тестирования"), 10);
        Department analyticsDep = new Department(Generator.generateUniqueName("Аналитический отдел"), 10);
        sut.enrollIn(testingDep);
        EventRecorder events = recordEvents(sut);

        assertThatThrownBy(() -> sut.enrollIn(analyticsDep)).isInstanceOf(RuntimeException.class);

        assertThatEmployee(sut).isEmployed(testingDep).hasEducation(ed);
        assertThatDepartment(testingDep).hasHeadcount(1).hasAvailableVacancies(9);
        assertThatDepartment(analyticsDep).hasHeadcount(0).hasAvailableVacancies(10);
        assertThatEvents(events.list).isEmpty();
    }

    @Test
    void enrollInOvercrowdedDepartment() {
        Education ed = Education.bachelorOf(Education.Speciality.SPECIALITY_SOFTWARE_ENGINEER);
        Employee empI = new Employee("Иванов Иван Иванович", ed);
        Employee empP = new Employee("Петров Петр Петрович", ed);
        Employee empS = new Employee("Сидоров Сидор Сидорович", ed);
        Department dep = new Department(Generator.generateUniqueName("Отдел тестирования"), 2);
        empI.enrollIn(dep);
        empP.enrollIn(dep);
        EventRecorder events = recordEvents(empS);

        empS.enrollIn(dep);

        assertThatDepartment(dep).hasHeadcount(2).hasAvailableVacancies(0);
        assertThatEmployee(empS).isUnemployed().hasEducation(ed);
        assertThatEvents(events.list).isEmpty();
    }

    @Test
    void dismissUnemployedPerson() {
        Education ed = Education.bachelorOf(Education.Speciality.SPECIALITY_SOFTWARE_ENGINEER);
        Employee sut = new Employee("Иванов Иван Иванович", ed);
        EventRecorder events = recordEvents(sut);

        assertThatThrownBy(sut::dismiss).isInstanceOf(RuntimeException.class);

        assertThatEmployee(sut).isUnemployed().hasEducation(ed);
        assertThatEvents(events.list).isEmpty();
    }

    @Test
    void dismiss() {
        Education ed = Education.bachelorOf(Education.Speciality.SPECIALITY_SOFTWARE_ENGINEER);
        Employee sut = new Employee("Иванов Иван Иванович", ed);
        Department dep = new Department(Generator.generateUniqueName("Отдел тестирования"), 10);
        sut.enrollIn(dep);
        IdCard card = sut.getIdCard();
        EventRecorder events = recordEvents(sut);

        sut.dismiss();

        AssertState dismissSuite = new AssertState();
        dismissSuite.assertThatEmployee(sut).isDismissed(card).hasEducation(ed);
        dismissSuite.assertThatDepartment(dep).hasHeadcount(0).hasAvailableVacancies(10);
        dismissSuite.apply();
        assertThatEvents(events.list).containsExactlyInOrder(
                ExpectedEvent.dismiss().withState(dismissSuite)
        );
    }

    @Test
    void dismissTwice() {
        Education ed = Education.bachelorOf(Education.Speciality.SPECIALITY_SOFTWARE_ENGINEER);
        Employee sut = new Employee("Иванов Иван Иванович", ed);
        Department dep = new Department(Generator.generateUniqueName("Отдел тестирования"), 10);
        sut.enrollIn(dep);
        IdCard card = sut.getIdCard();
        sut.dismiss();
        EventRecorder events = recordEvents(sut);

        assertThatThrownBy(sut::dismiss).isInstanceOf(RuntimeException.class);

        assertThatEmployee(sut).isDismissed(card).hasEducation(ed);
        assertThatDepartment(dep).hasHeadcount(0).hasAvailableVacancies(10);
        assertThatEvents(events.list).isEmpty();
    }

    @Test
    void reenrollAfterDismiss() {
        Education ed = Education.bachelorOf(Education.Speciality.SPECIALITY_SOFTWARE_ENGINEER);
        Employee sut = new Employee("Иванов Иван Иванович", ed);
        Department dep = new Department(Generator.generateUniqueName("Отдел тестирования"), 10);
        sut.enrollIn(dep);
        sut.dismiss();
        EventRecorder events = recordEvents(sut);

        sut.enrollIn(dep);

        AssertState secondEnrollSuite = new AssertState();
        secondEnrollSuite.assertThatEmployee(sut).isEmployed(dep).hasEducation(ed);
        secondEnrollSuite.assertThatDepartment(dep).hasHeadcount(1).hasAvailableVacancies(9);
        secondEnrollSuite.apply();
        assertThatEvents(events.list).containsExactlyInOrder(
                ExpectedEvent.enroll().withState(secondEnrollSuite)
        );
    }

    @Test
    void transferUnemployedPerson() {
        Education ed = Education.bachelorOf(Education.Speciality.SPECIALITY_SOFTWARE_ENGINEER);
        Employee sut = new Employee("Иванов Иван Иванович", ed);
        Department dep = new Department(Generator.generateUniqueName("Отдел тестирования"), 10);
        EventRecorder events = recordEvents(sut);

        assertThatThrownBy(() -> sut.transferTo(dep)).isInstanceOf(RuntimeException.class);

        assertThatEmployee(sut).isUnemployed().hasEducation(ed);
        assertThatDepartment(dep).hasHeadcount(0).hasAvailableVacancies(10);
        assertThatEvents(events.list).isEmpty();
    }

    @Test
    void transfer() {
        Education ed = Education.bachelorOf(Education.Speciality.SPECIALITY_SOFTWARE_ENGINEER);
        Employee sut = new Employee("Иванов Иван Иванович", ed);
        Department testingDep = new Department(Generator.generateUniqueName("Отдел тестирования"), 10);
        Department analyticsDep = new Department(Generator.generateUniqueName("Аналитический отдел"), 10);
        sut.enrollIn(testingDep);
        EventRecorder events = recordEvents(sut);

        sut.transferTo(analyticsDep);

        AssertState transferSuite = new AssertState();
        transferSuite.assertThatEmployee(sut).isEmployed(analyticsDep).hasEducation(ed);
        transferSuite.assertThatPreviousDepartment(testingDep).hasHeadcount(0).hasAvailableVacancies(10);
        transferSuite.assertThatDepartment(analyticsDep).hasHeadcount(1).hasAvailableVacancies(9);
        transferSuite.apply();
        assertThatEvents(events.list).containsExactlyInOrder(
                ExpectedEvent.transfer().withState(transferSuite)
        );
    }

    @Test
    void transferIntoSameDepartment() {
        Education ed = Education.bachelorOf(Education.Speciality.SPECIALITY_SOFTWARE_ENGINEER);
        Employee sut = new Employee("Иванов Иван Иванович", ed);
        Department dep = new Department(Generator.generateUniqueName("Отдел тестирования"), 10);
        sut.enrollIn(dep);
        EventRecorder events = recordEvents(sut);

        assertThatThrownBy(() -> sut.transferTo(dep)).isInstanceOf(RuntimeException.class);

        assertThatEmployee(sut).isEmployed(dep).hasEducation(ed);
        assertThatDepartment(dep).hasHeadcount(1).hasAvailableVacancies(9);
        assertThatEvents(events.list).isEmpty();
    }

    @Test
    void transferInOvercrowdedDepartment() {
        Education ed = Education.bachelorOf(Education.Speciality.SPECIALITY_SOFTWARE_ENGINEER);
        Employee empI = new Employee("Иванов Иван Иванович", ed);
        Employee empP = new Employee("Петров Петр Петрович", ed);
        Employee empS = new Employee("Сидоров Сидор Сидорович", ed);
        Department testingDep = new Department(Generator.generateUniqueName("Отдел тестирования"), 2);
        Department analyticsDep = new Department(Generator.generateUniqueName("Аналитический отдел"), 2);
        empI.enrollIn(testingDep);
        empP.enrollIn(testingDep);
        empS.enrollIn(analyticsDep);
        EventRecorder eventsS = recordEvents(empS);

        empS.transferTo(testingDep);

        assertThatEmployee(empS).isEmployed(analyticsDep).hasEducation(ed);
        assertThatDepartment(analyticsDep).hasHeadcount(1).hasAvailableVacancies(1);
        assertThatDepartment(testingDep).hasHeadcount(2).hasAvailableVacancies(0);
        assertThatEvents(eventsS.list).isEmpty();
    }

    @Test
    void cyclicTransfer() {
        Education ed = Education.bachelorOf(Education.Speciality.SPECIALITY_SOFTWARE_ENGINEER);
        Employee sut = new Employee("Иванов Иван Иванович", ed);
        Department testingDep = new Department(Generator.generateUniqueName("Отдел тестирования"), 2);
        Department analyticsDep = new Department(Generator.generateUniqueName("Аналитический отдел"), 2);
        sut.enrollIn(testingDep);
        EventRecorder events = recordEvents(sut);

        sut.transferTo(analyticsDep);
        sut.transferTo(testingDep);

        AssertState toAnalyticsSuite = new AssertState();
        toAnalyticsSuite.assertThatEmployee(sut).isEmployed(analyticsDep).hasEducation(ed);
        toAnalyticsSuite.assertThatPreviousDepartment(testingDep).hasHeadcount(0).hasAvailableVacancies(2);
        toAnalyticsSuite.assertThatDepartment(analyticsDep).hasHeadcount(1).hasAvailableVacancies(1);

        AssertState backToTestingSuite = new AssertState();
        backToTestingSuite.assertThatEmployee(sut).isEmployed(testingDep).hasEducation(ed);
        backToTestingSuite.assertThatPreviousDepartment(analyticsDep).hasHeadcount(0).hasAvailableVacancies(2);
        backToTestingSuite.assertThatDepartment(testingDep).hasHeadcount(1).hasAvailableVacancies(1);
        backToTestingSuite.apply();

        assertThatEvents(events.list).containsExactlyInOrder(
                ExpectedEvent.transfer().withState(toAnalyticsSuite),
                ExpectedEvent.transfer().withState(backToTestingSuite)
        );
    }

    @Test
    void nextOnlyDegreeOfStudyForUnemployedPerson() {
        Education baseEd = Education.bachelorOf(Education.Speciality.SPECIALITY_SOFTWARE_ENGINEER);
        Education nextEd = baseEd.nextDegree();
        Employee sut = new Employee("Иванов Иван Иванович", baseEd);
        EventRecorder events = recordEvents(sut);

        sut.completeNextDegreeOfStudy();

        AssertState state = new AssertState();
        state.assertThatEmployee(sut).isUnemployed().hasEducation(nextEd);
        state.apply();
        assertThatEvents(events.list).containsExactlyInOrder(
                ExpectedEvent.study().withState(state).withEducationChange(baseEd, nextEd)
        );
    }

    @Test
    void noNextOnlyDegreeOfStudyForUnemployedPerson() {
        Education baseEd = Education.doctoralOf(Education.Speciality.SPECIALITY_SOFTWARE_ENGINEER);
        Employee sut = new Employee("Иванов Иван Иванович", baseEd);
        EventRecorder events = recordEvents(sut);

        sut.completeNextDegreeOfStudy();

        assertThatEmployee(sut).isUnemployed().hasEducation(baseEd);
        assertThatEvents(events.list).isEmpty();
    }

    @Test
    void nextDegreeWithChangeSpecialityForUnemployedPerson() {
        Education baseEd = Education.bachelorOf(Education.Speciality.SPECIALITY_SOFTWARE_ENGINEER);
        Education nextEd = Education.bachelorOf(Education.Speciality.SPECIALITY_ROBOTICS).nextDegree();
        Employee sut = new Employee("Иванов Иван Иванович", baseEd);
        EventRecorder events = recordEvents(sut);

        sut.completeNextDegreeOfStudy(Education.Speciality.SPECIALITY_ROBOTICS);

        AssertState state = new AssertState();
        state.assertThatEmployee(sut).isUnemployed().hasEducation(nextEd);
        state.apply();
        assertThatEvents(events.list).containsExactlyInOrder(
                ExpectedEvent.study().withState(state).withEducationChange(baseEd, nextEd)
        );
    }

    @Test
    void nextOnlyDegreeOfStudyForWorkingPerson() {
        Education baseEd = Education.bachelorOf(Education.Speciality.SPECIALITY_SOFTWARE_ENGINEER);
        Education nextEd = baseEd.nextDegree();
        Employee sut = new Employee("Иванов Иван Иванович", baseEd);
        Department dep = new Department(Generator.generateUniqueName("Отдел тестирования"), 10);
        sut.enrollIn(dep);
        EventRecorder events = recordEvents(sut);

        sut.completeNextDegreeOfStudy();

        AssertState studySuite = new AssertState();
        studySuite.assertThatEmployee(sut).isEmployed(dep).hasEducation(nextEd);
        studySuite.assertThatDepartment(dep).hasHeadcount(1).hasAvailableVacancies(9);
        studySuite.apply();
        assertThatEvents(events.list).containsExactlyInOrder(
                ExpectedEvent.study().withState(studySuite).withEducationChange(baseEd, nextEd)
        );
    }

    @Test
    void nextOnlyDegreeWithChangeSpecialityForWorkingPerson() {
        Education baseEd = Education.bachelorOf(Education.Speciality.SPECIALITY_SOFTWARE_ENGINEER);
        Education nextEd = Education.bachelorOf(Education.Speciality.SPECIALITY_ROBOTICS).nextDegree();
        Employee sut = new Employee("Иванов Иван Иванович", baseEd);
        Department dep = new Department(Generator.generateUniqueName("Отдел тестирования"), 10);
        sut.enrollIn(dep);
        EventRecorder events = recordEvents(sut);

        sut.completeNextDegreeOfStudy(Education.Speciality.SPECIALITY_ROBOTICS);

        AssertState studySuite = new AssertState();
        studySuite.assertThatEmployee(sut).isEmployed(dep).hasEducation(nextEd);
        studySuite.assertThatDepartment(dep).hasHeadcount(1).hasAvailableVacancies(9);
        assertThatEvents(events.list).containsExactlyInOrder(
                ExpectedEvent.study().withState(studySuite).withEducationChange(baseEd, nextEd)
        );
    }

    //region DSL
    private static EmployeeAssert assertThatEmployee(Employee actual) {
        return EmployeeAssert.assertThatEmployee(actual);
    }

    private static DepartmentAssert assertThatDepartment(Department actual) {
        return DepartmentAssert.assertThatDepartment(actual);
    }

    private static EventsAssert assertThatEvents(List<EventSnapshot> actual) {
        return EventsAssert.assertThatEvents(actual);
    }

    enum EmployeeEventType {ENROLLED, TRANSFERRED, DISMISSED, STUDIED}

    record EventSnapshot(
            EmployeeEventType type,
            Employee source,
            History<Department> departments,
            History<Education> educations,
            EmployeeStateSnapshot employeeState,
            History<DepartmentStateSnapshot> departmentStates
    ) {
    }

    record EmployeeStateSnapshot(
            boolean employed, Department department, IdCard card,
            boolean cardActive, Education education
    ) {
    }

    record DepartmentStateSnapshot(int headcount, int availableVacancies) {
    }

    private static class EventRecorder implements EmployeeListener {
        private final List<EventSnapshot> list = new ArrayList<>();

        private static EmployeeStateSnapshot stateOf(Employee e) {
            IdCard c = e.getIdCard();
            return new EmployeeStateSnapshot(e.isWorks(), e.getDepartment(), c,
                    c != null && c.isActive(), e.getEducation());
        }

        private static DepartmentStateSnapshot deptStateOf(Department d) {
            return d == null ? new DepartmentStateSnapshot(0, 0) : new DepartmentStateSnapshot(d.getHeadcount(), d.availableVacancies());
        }

        @Override
        public void employeeEnrolled(EmployeeEvent e) {
            Employee emp = (Employee) e.getSource();
            Department cur = e.getCurrentDepartment();
            list.add(new EventSnapshot(EmployeeEventType.ENROLLED, emp,
                    History.onlyCurrent(cur),
                    History.unchanged(emp.getEducation()),
                    stateOf(emp),
                    History.onlyCurrent(deptStateOf(cur))));
        }

        @Override
        public void employeeTransferred(EmployeeEvent e) {
            Employee emp = (Employee) e.getSource();
            Department prev = e.getPrevDepartment();
            Department cur = e.getCurrentDepartment();
            list.add(new EventSnapshot(EmployeeEventType.TRANSFERRED, emp,
                    History.of(prev, cur),
                    History.unchanged(emp.getEducation()),
                    stateOf(emp),
                    History.of(deptStateOf(prev), deptStateOf(cur))));
        }

        @Override
        public void employeeDismissed(EmployeeEvent e) {
            Employee emp = (Employee) e.getSource();
            Department prev = e.getPrevDepartment();
            list.add(new EventSnapshot(EmployeeEventType.DISMISSED, emp,
                    History.onlyPrevious(prev),
                    History.unchanged(emp.getEducation()),
                    stateOf(emp),
                    History.onlyCurrent(deptStateOf(prev))));
        }

        @Override
        public void employeeStudied(EmployeeEvent e) {
            Employee emp = (Employee) e.getSource();
            Department cur = emp.getDepartment();
            list.add(new EventSnapshot(EmployeeEventType.STUDIED, emp,
                    cur != null ? History.unchanged(cur) : History.onlyCurrent(null),
                    History.of(e.getPrevEducation(), e.getCurrentEducation()),
                    stateOf(emp),
                    cur != null ? History.unchanged(deptStateOf(cur)) : History.onlyCurrent(new DepartmentStateSnapshot(0, 0))));
        }
    }

    static class AssertState {
        private final List<Consumer<EmployeeAssert>> employeeChecks = new ArrayList<>();
        private final List<Consumer<DepartmentAssert>> departmentChecks = new ArrayList<>();
        private final List<Consumer<DepartmentAssert>> prevDepartmentChecks = new ArrayList<>();

        private Employee employee;
        private Department department;
        private Department prevDepartment;

        EmployeeAssert assertThatEmployee(Employee emp) {
            this.employee = emp;
            return new SuiteEmployeeAssert(this);
        }

        DepartmentAssert assertThatDepartment(Department dep) {
            this.department = dep;
            return new SuiteDepartmentAssert(this, false);
        }

        DepartmentAssert assertThatPreviousDepartment(Department dep) {
            this.prevDepartment = dep;
            return new SuiteDepartmentAssert(this, true);
        }

        void addEmployeeCheck(Consumer<EmployeeAssert> check) {
            employeeChecks.add(check);
        }

        void addDepartmentCheck(Consumer<DepartmentAssert> check, boolean isPrevious) {
            if (isPrevious) prevDepartmentChecks.add(check);
            else departmentChecks.add(check);
        }

        void apply() {
            if (employee != null) {
                EmployeeAssert realAssert = EmployeeAssert.assertThatEmployee(employee);
                employeeChecks.forEach(c -> c.accept(realAssert));
            }
            if (department != null) {
                DepartmentAssert realAssert = DepartmentAssert.assertThatDepartment(department);
                departmentChecks.forEach(c -> c.accept(realAssert));
            }
            if (prevDepartment != null) {
                DepartmentAssert realAssert = DepartmentAssert.assertThatDepartment(prevDepartment);
                prevDepartmentChecks.forEach(c -> c.accept(realAssert));
            }
        }

        void applyToSnapshot(EmployeeStateSnapshot empSnapshot,
                             History<DepartmentStateSnapshot> deptStates) {
            if (!employeeChecks.isEmpty()) {
                EmployeeAssert empAssert = EmployeeAssert.assertThatState(empSnapshot);
                employeeChecks.forEach(c -> c.accept(empAssert));
            }
            if (!departmentChecks.isEmpty()) {
                DepartmentStateSnapshot current = deptStates.current() != null ?
                        deptStates.current() : new DepartmentStateSnapshot(0, 0);
                DepartmentAssert deptAssert = DepartmentAssert.assertThatState(current);
                departmentChecks.forEach(c -> c.accept(deptAssert));
            }
            if (!prevDepartmentChecks.isEmpty()) {
                DepartmentStateSnapshot prev = deptStates.previous() != null ?
                        deptStates.previous() : new DepartmentStateSnapshot(0, 0);
                DepartmentAssert prevDeptAssert = DepartmentAssert.assertThatState(prev);
                prevDepartmentChecks.forEach(c -> c.accept(prevDeptAssert));
            }
        }

        private static class SuiteEmployeeAssert extends EmployeeAssert {
            private final AssertState state;

            SuiteEmployeeAssert(AssertState state) {
                super(state.employee);
                this.state = state;
            }

            @Override
            public EmployeeAssert isEmployed(Department dep) {
                state.addEmployeeCheck(a -> a.isEmployed(dep));
                return this;
            }

            @Override
            public EmployeeAssert isUnemployed() {
                state.addEmployeeCheck(EmployeeAssert::isUnemployed);
                return this;
            }

            @Override
            public EmployeeAssert isDismissed(IdCard oldCard) {
                state.addEmployeeCheck(a -> a.isDismissed(oldCard));
                return this;
            }

            @Override
            public EmployeeAssert hasEducation(Education edu) {
                state.addEmployeeCheck(a -> a.hasEducation(edu));
                return this;
            }
        }

        private static class SuiteDepartmentAssert extends DepartmentAssert {
            private final AssertState state;
            private final boolean isPrevious;

            SuiteDepartmentAssert(AssertState state, boolean isPrevious) {
                super(state.department);
                this.state = state;
                this.isPrevious = isPrevious;
            }

            @Override
            public DepartmentAssert hasHeadcount(int count) {
                state.addDepartmentCheck(d -> d.hasHeadcount(count), isPrevious);
                return this;
            }

            @Override
            public DepartmentAssert hasAvailableVacancies(int vac) {
                state.addDepartmentCheck(d -> d.hasAvailableVacancies(vac), isPrevious);
                return this;
            }
        }
    }

    static class ExpectedEvent {
        private final EmployeeEventType type;
        private AssertState state;
        private Education prevEducation;
        private Education currentEducation;

        private ExpectedEvent(EmployeeEventType type) {
            this.type = type;
        }

        static ExpectedEvent enroll() {
            return new ExpectedEvent(EmployeeEventType.ENROLLED);
        }

        static ExpectedEvent transfer() {
            return new ExpectedEvent(EmployeeEventType.TRANSFERRED);
        }

        static ExpectedEvent dismiss() {
            return new ExpectedEvent(EmployeeEventType.DISMISSED);
        }

        static ExpectedEvent study() {
            return new ExpectedEvent(EmployeeEventType.STUDIED);
        }

        ExpectedEvent withState(AssertState state) {
            this.state = state;
            return this;
        }

        ExpectedEvent withEducationChange(Education prev, Education current) {
            this.prevEducation = prev;
            this.currentEducation = current;
            return this;
        }

        void verify(EventSnapshot snapshot) {
            assertThat(snapshot.type()).isEqualTo(type);
            if (prevEducation != null)
                assertThat(snapshot.educations().previous()).isEqualTo(prevEducation);
            if (currentEducation != null)
                assertThat(snapshot.educations().current()).isEqualTo(currentEducation);
            if (state != null)
                state.applyToSnapshot(snapshot.employeeState(), snapshot.departmentStates());
        }
    }

    static class EventsAssert extends AbstractAssert<EventsAssert, List<EventSnapshot>> {
        private EventsAssert(List<EventSnapshot> actual) {
            super(actual, EventsAssert.class);
        }

        static EventsAssert assertThatEvents(List<EventSnapshot> actual) {
            return new EventsAssert(actual);
        }

        void containsExactlyInOrder(ExpectedEvent... expectations) {
            isNotNull();
            if (actual.size() != expectations.length) {
                failWithMessage("Ожидалось %d событий, но получено %d", expectations.length, actual.size());
            }
            for (int i = 0; i < expectations.length; i++) {
                expectations[i].verify(actual.get(i));
            }
        }

        void isEmpty() {
            isNotNull();
            assertThat(actual).isEmpty();
        }
    }

    static class EmployeeAssert extends AbstractAssert<EmployeeAssert, Employee> {
        private final EmployeeStateSnapshot state;

        EmployeeAssert(Employee actual) {
            super(actual, EmployeeAssert.class);
            this.state = null;
        }

        EmployeeAssert(EmployeeStateSnapshot state) {
            super(null, EmployeeAssert.class);
            this.state = state;
        }

        static EmployeeAssert assertThatEmployee(Employee actual) {
            return new EmployeeAssert(actual);
        }

        static EmployeeAssert assertThatState(EmployeeStateSnapshot state) {
            return new EmployeeAssert(state);
        }

        private boolean isSnapshot() {
            return state != null;
        }

        private boolean employed() {
            return isSnapshot() ? state.employed() : actual.isWorks();
        }

        private Department department() {
            return isSnapshot() ? state.department() : actual.getDepartment();
        }

        private IdCard card() {
            return isSnapshot() ? state.card() : actual.getIdCard();
        }

        private boolean cardActive() {
            if (isSnapshot()) return state.cardActive();
            IdCard c = actual.getIdCard();
            return c != null && c.isActive();
        }

        private Education education() {
            return isSnapshot() ? state.education() : actual.getEducation();
        }

        public EmployeeAssert isEmployed(Department dep) {
            if (!isSnapshot()) isNotNull();
            assertThat(employed()).isTrue();
            assertThat(department()).isEqualTo(dep);
            assertThat(card()).isNotNull();
            assertThat(cardActive()).isTrue();
            return this;
        }

        public EmployeeAssert isUnemployed() {
            if (!isSnapshot()) isNotNull();
            assertThat(employed()).isFalse();
            assertThat(department()).isNull();
            assertThat(card()).isNull();
            return this;
        }

        public EmployeeAssert isDismissed(IdCard oldCard) {
            isUnemployed();
            assertThat(oldCard).isNotNull();
            assertThat(oldCard.isActive()).isFalse();
            return this;
        }

        public EmployeeAssert hasEducation(Education expected) {
            assertThat(education()).isEqualTo(expected);
            return this;
        }
    }

    static class DepartmentAssert extends AbstractAssert<DepartmentAssert, Department> {
        private final DepartmentStateSnapshot state;

        DepartmentAssert(Department actual) {
            super(actual, DepartmentAssert.class);
            this.state = null;
        }

        DepartmentAssert(DepartmentStateSnapshot state) {
            super(null, DepartmentAssert.class);
            this.state = state;
        }

        static DepartmentAssert assertThatDepartment(Department actual) {
            return new DepartmentAssert(actual);
        }

        static DepartmentAssert assertThatState(DepartmentStateSnapshot state) {
            return new DepartmentAssert(state);
        }

        private boolean isSnapshot() {
            return state != null;
        }

        private int headcount() {
            return isSnapshot() ? state.headcount() : actual.getHeadcount();
        }

        private int vacancies() {
            return isSnapshot() ? state.availableVacancies() : actual.availableVacancies();
        }

        public DepartmentAssert hasHeadcount(int expected) {
            assertThat(headcount()).isEqualTo(expected);
            return this;
        }

        public DepartmentAssert hasAvailableVacancies(int expected) {
            assertThat(vacancies()).isEqualTo(expected);
            return this;
        }
    }
    
    private EventRecorder recordEvents(Employee employee) {
        EventRecorder collector = new EventRecorder();
        employee.addEmployeeListener(collector);
        return collector;
    }
    //endregion
}