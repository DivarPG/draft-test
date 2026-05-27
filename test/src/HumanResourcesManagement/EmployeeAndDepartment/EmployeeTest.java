package HumanResourcesManagement.EmployeeAndDepartment;

import HumanResourcesManagement.Education;
import HumanResourcesManagement.Generator;
import org.assertj.core.api.AbstractAssert;
import org.junit.jupiter.api.Test;

import java.util.ArrayList;
import java.util.List;
import java.util.function.Consumer;

import static org.assertj.core.api.Assertions.*;

public class EmployeeTest {

    @Test
    void unemployedPerson() {
        Education ed = Education.bachelorOf(Education.Speciality.SPECIALITY_SOFTWARE_ENGINEER);
        Employee sut = new Employee("Иванов Иван Иванович", ed);

        assertThatEmployee(sut).isUnemployed().hasEducation(ed);
    }

    @Test
    void enroll() {
        Education ed = bachSoft();
        Employee sut = newEmployee("Иванов Иван Иванович", ed);
        Department dep = newDep("Отдел тестирования", 10);
        SnapshotCollector listener = connect(sut);

        boolean ok = sut.enrollIn(dep);
        assertThat(ok).isTrue();

        AssertSuite suite = new AssertSuite();
        suite.assertThatEmployee(sut).isEmployed(dep).hasEducation(ed);
        suite.assertThatDepartment(dep).hasHeadcount(1).hasAvailableVacancies(9);
        suite.apply();

        assertThatEvents(listener.events).containsExactlyInOrder(
                ExpectedEvent.enroll().withSuite(suite)
        );
    }

    @Test
    void enrollTwice() {
        Education ed = bachSoft();
        Employee sut = newEmployee("Иванов Иван Иванович", ed);
        Department testingDep = newDep("Отдел тестирования", 10);
        Department analyticsDep = newDep("Аналитический отдел", 10);
        SnapshotCollector listener = connect(sut);

        boolean firstEnroll = sut.enrollIn(testingDep);
        assertThat(firstEnroll).isTrue();

        assertThatThrownBy(() -> sut.enrollIn(analyticsDep)).isInstanceOf(RuntimeException.class);

        AssertSuite suite = new AssertSuite();
        suite.assertThatEmployee(sut).isEmployed(testingDep).hasEducation(ed);
        suite.assertThatDepartment(testingDep).hasHeadcount(1).hasAvailableVacancies(9);
        suite.apply();

        assertThatDepartment(analyticsDep).hasHeadcount(0).hasAvailableVacancies(10);

        assertThatEvents(listener.events).containsExactlyInOrder(
                ExpectedEvent.enroll().withSuite(suite)
        );
    }

    @Test
    void enrollInOvercrowdedDepartment() {
        Education ed = bachSoft();
        Employee empI = newEmployee("Иванов Иван Иванович", ed);
        Employee empP = newEmployee("Петров Петр Петрович", ed);
        Employee empS = newEmployee("Сидоров Сидор Сидорович", ed);
        Department dep = newDep("Отдел тестирования", 2);

        SnapshotCollector listenerI = connect(empI);
        SnapshotCollector listenerP = connect(empP);
        SnapshotCollector listenerS = connect(empS);

        boolean okI = empI.enrollIn(dep);
        boolean okP = empP.enrollIn(dep);
        boolean okS = empS.enrollIn(dep);

        assertThat(okI).isTrue();
        assertThat(okP).isTrue();
        assertThat(okS).isFalse();

        assertThatDepartment(dep).hasHeadcount(2).hasAvailableVacancies(0);
        assertThatEmployee(empI).isEmployed(dep).hasEducation(ed);
        assertThatEmployee(empP).isEmployed(dep).hasEducation(ed);
        assertThatEmployee(empS).isUnemployed().hasEducation(ed);
        assertThat(empS.getIdCard()).isNull();

        AssertSuite suiteI = new AssertSuite();
        suiteI.assertThatEmployee(empI).isEmployed(dep).hasEducation(ed);
        suiteI.assertThatDepartment(dep).hasHeadcount(1).hasAvailableVacancies(1);
        ExpectedEvent eventI = ExpectedEvent.enroll().withSuite(suiteI);

        AssertSuite suiteP = new AssertSuite();
        suiteP.assertThatEmployee(empP).isEmployed(dep).hasEducation(ed);
        suiteP.assertThatDepartment(dep).hasHeadcount(2).hasAvailableVacancies(0);
        ExpectedEvent eventP = ExpectedEvent.enroll().withSuite(suiteP);

        assertThatEvents(listenerI.events).containsExactlyInOrder(eventI);
        assertThatEvents(listenerP.events).containsExactlyInOrder(eventP);
        assertThatEvents(listenerS.events).containsExactlyInOrder();
    }

    @Test
    void dismissUnemployedPerson() {
        Education ed = bachSoft();
        Employee sut = newEmployee("Иванов Иван Иванович", ed);
        SnapshotCollector listener = connect(sut);

        assertThatThrownBy(sut::dismiss).isInstanceOf(RuntimeException.class);

        assertThatEmployee(sut).isUnemployed().hasEducation(ed);
        assertThatEvents(listener.events).containsExactlyInOrder();
    }

    @Test
    void dismiss() {
        Education ed = bachSoft();
        Employee sut = newEmployee("Иванов Иван Иванович", ed);
        Department dep = newDep("Отдел тестирования", 10);
        SnapshotCollector listener = connect(sut);

        boolean enrolled = sut.enrollIn(dep);
        IdCard card = sut.getIdCard();
        sut.dismiss();

        assertThatEmployee(sut).isDismissed(card).hasEducation(ed);
        assertThatDepartment(dep).hasHeadcount(0).hasAvailableVacancies(10);
        assertThat(card.isActive()).isFalse();

        AssertSuite enrollSuite = new AssertSuite();
        enrollSuite.assertThatEmployee(sut).isEmployed(dep).hasEducation(ed);
        enrollSuite.assertThatDepartment(dep).hasHeadcount(1).hasAvailableVacancies(9);

        AssertSuite dismissSuite = new AssertSuite();
        dismissSuite.assertThatEmployee(sut).isUnemployed().hasEducation(ed);
        dismissSuite.assertThatDepartment(dep).hasHeadcount(0).hasAvailableVacancies(10);

        assertThatEvents(listener.events).containsExactlyInOrder(
                ExpectedEvent.enroll().withSuite(enrollSuite),
                ExpectedEvent.dismiss().withSuite(dismissSuite)
        );
    }

    @Test
    void dismissTwice() {
        Education ed = bachSoft();
        Employee sut = newEmployee("Иванов Иван Иванович", ed);
        Department dep = newDep("Отдел тестирования", 10);
        SnapshotCollector listener = connect(sut);

        boolean enrolled = sut.enrollIn(dep);
        IdCard card = sut.getIdCard();
        assertThat(enrolled).isTrue();

        sut.dismiss();
        assertThatThrownBy(sut::dismiss).isInstanceOf(RuntimeException.class);

        assertThatEmployee(sut).isDismissed(card).hasEducation(ed);
        assertThatDepartment(dep).hasHeadcount(0).hasAvailableVacancies(10);

        AssertSuite enrollSuite = new AssertSuite();
        enrollSuite.assertThatEmployee(sut).isEmployed(dep).hasEducation(ed);
        enrollSuite.assertThatDepartment(dep).hasHeadcount(1).hasAvailableVacancies(9);

        AssertSuite dismissSuite = new AssertSuite();
        dismissSuite.assertThatEmployee(sut).isDismissed(card).hasEducation(ed);
        dismissSuite.assertThatDepartment(dep).hasHeadcount(0).hasAvailableVacancies(10);

        assertThatEvents(listener.events).containsExactlyInOrder(
                ExpectedEvent.enroll().withSuite(enrollSuite),
                ExpectedEvent.dismiss().withSuite(dismissSuite)
        );
    }

    @Test
    void reenrollAfterDismiss() {
        Education ed = bachSoft();
        Employee sut = newEmployee("Иванов Иван Иванович", ed);
        Department dep = newDep("Отдел тестирования", 10);
        SnapshotCollector listener = connect(sut);

        boolean firstOk = sut.enrollIn(dep);
        IdCard card1 = sut.getIdCard();
        assertThat(firstOk).isTrue();

        sut.dismiss();

        boolean secondOk = sut.enrollIn(dep);
        assertThat(secondOk).isTrue();

        assertThatEmployee(sut).isEmployed(dep).hasEducation(ed);
        assertThatDepartment(dep).hasHeadcount(1).hasAvailableVacancies(9);
        assertThat(card1.isActive()).isFalse();

        AssertSuite firstEnrollSuite = new AssertSuite();
        firstEnrollSuite.assertThatEmployee(sut).isEmployed(dep).hasEducation(ed);
        firstEnrollSuite.assertThatDepartment(dep).hasHeadcount(1).hasAvailableVacancies(9);

        AssertSuite dismissSuite = new AssertSuite();
        dismissSuite.assertThatEmployee(sut).isDismissed(card1).hasEducation(ed);
        dismissSuite.assertThatDepartment(dep).hasHeadcount(0).hasAvailableVacancies(10);

        AssertSuite secondEnrollSuite = new AssertSuite();
        secondEnrollSuite.assertThatEmployee(sut).isEmployed(dep).hasEducation(ed);
        secondEnrollSuite.assertThatDepartment(dep).hasHeadcount(1).hasAvailableVacancies(9);

        assertThatEvents(listener.events).containsExactlyInOrder(
                ExpectedEvent.enroll().withSuite(firstEnrollSuite),
                ExpectedEvent.dismiss().withSuite(dismissSuite),
                ExpectedEvent.enroll().withSuite(secondEnrollSuite)
        );
    }

    @Test
    void transferUnemployedPerson() {
        Education ed = bachSoft();
        Employee sut = newEmployee("Иванов Иван Иванович", ed);
        Department dep = newDep("Отдел тестирования", 10);
        SnapshotCollector listener = connect(sut);

        assertThatThrownBy(() -> sut.transferTo(dep)).isInstanceOf(RuntimeException.class);

        assertThatEmployee(sut).isUnemployed().hasEducation(ed);
        assertThatDepartment(dep).hasHeadcount(0).hasAvailableVacancies(10);
        assertThatEvents(listener.events).containsExactlyInOrder();
    }

    @Test
    void transfer() {
        Education ed = bachSoft();
        Employee sut = newEmployee("Иванов Иван Иванович", ed);
        Department testingDep = newDep("Отдел тестирования", 10);
        Department analyticsDep = newDep("Аналитический отдел", 10);
        SnapshotCollector listener = connect(sut);

        boolean enrolled = sut.enrollIn(testingDep);
        assertThat(enrolled).isTrue();

        boolean transferred = sut.transferTo(analyticsDep);
        assertThat(transferred).isTrue();

        assertThatEmployee(sut).isEmployed(analyticsDep).hasEducation(ed);
        assertThatDepartment(analyticsDep).hasHeadcount(1).hasAvailableVacancies(9);
        assertThatDepartment(testingDep).hasHeadcount(0).hasAvailableVacancies(10);

        AssertSuite enrollSuite = new AssertSuite();
        enrollSuite.assertThatEmployee(sut).isEmployed(testingDep).hasEducation(ed);
        enrollSuite.assertThatDepartment(testingDep).hasHeadcount(1).hasAvailableVacancies(9);

        AssertSuite transferSuite = new AssertSuite();
        transferSuite.assertThatEmployee(sut).isEmployed(analyticsDep).hasEducation(ed);
        transferSuite.assertThatPreviousDepartment(testingDep).hasHeadcount(0).hasAvailableVacancies(10);
        transferSuite.assertThatDepartment(analyticsDep).hasHeadcount(1).hasAvailableVacancies(9);

        assertThatEvents(listener.events).containsExactlyInOrder(
                ExpectedEvent.enroll().withSuite(enrollSuite),
                ExpectedEvent.transfer().withSuite(transferSuite)
        );
    }

    @Test
    void transferIntoSameDepartment() {
        Education ed = bachSoft();
        Employee sut = newEmployee("Иванов Иван Иванович", ed);
        Department dep = newDep("Отдел тестирования", 10);
        SnapshotCollector listener = connect(sut);

        boolean enrolled = sut.enrollIn(dep);
        assertThat(enrolled).isTrue();

        assertThatThrownBy(() -> sut.transferTo(dep)).isInstanceOf(RuntimeException.class);

        assertThatEmployee(sut).isEmployed(dep).hasEducation(ed);
        assertThatDepartment(dep).hasHeadcount(1).hasAvailableVacancies(9);

        AssertSuite suite = new AssertSuite();
        suite.assertThatEmployee(sut).isEmployed(dep).hasEducation(ed);
        suite.assertThatDepartment(dep).hasHeadcount(1).hasAvailableVacancies(9);

        assertThatEvents(listener.events).containsExactlyInOrder(
                ExpectedEvent.enroll().withSuite(suite)
        );
    }

    @Test
    void transferInOvercrowdedDepartment() {
        Education ed = bachSoft();
        Employee empI = newEmployee("Иванов Иван Иванович", ed);
        Employee empP = newEmployee("Петров Петр Петрович", ed);
        Employee empS = newEmployee("Сидоров Сидор Сидорович", ed);
        Department testingDep = newDep("Отдел тестирования", 2);
        Department analyticsDep = newDep("Аналитический отдел", 2);

        SnapshotCollector listenerS = connect(empS);

        empI.enrollIn(testingDep);
        empP.enrollIn(testingDep);
        empS.enrollIn(analyticsDep);

        boolean transferOk = empS.transferTo(testingDep);
        assertThat(transferOk).isTrue();

        assertThatEmployee(empS).isEmployed(analyticsDep).hasEducation(ed);
        assertThatDepartment(testingDep).hasHeadcount(2).hasAvailableVacancies(0);
        assertThatDepartment(analyticsDep).hasHeadcount(1).hasAvailableVacancies(1);

        AssertSuite suiteS = new AssertSuite();
        suiteS.assertThatEmployee(empS).isEmployed(analyticsDep).hasEducation(ed);
        suiteS.assertThatDepartment(analyticsDep).hasHeadcount(1).hasAvailableVacancies(1);

        assertThatEvents(listenerS.events).containsExactlyInOrder(
                ExpectedEvent.enroll().withSuite(suiteS)
        );
    }

    @Test
    void cyclicTransfer() {
        Education ed = bachSoft();
        Employee sut = newEmployee("Иванов Иван Иванович", ed);
        Department testingDep = newDep("Отдел тестирования", 2);
        Department analyticsDep = newDep("Аналитический отдел", 2);
        SnapshotCollector listener = connect(sut);

        sut.enrollIn(testingDep);
        sut.transferTo(analyticsDep);
        sut.transferTo(testingDep);

        assertThatEmployee(sut).isEmployed(testingDep).hasEducation(ed);
        assertThatDepartment(testingDep).hasHeadcount(1).hasAvailableVacancies(1);
        assertThat(analyticsDep.getHeadcount()).isEqualTo(0);

        AssertSuite enrollSuite = new AssertSuite();
        enrollSuite.assertThatEmployee(sut).isEmployed(testingDep).hasEducation(ed);
        enrollSuite.assertThatDepartment(testingDep).hasHeadcount(1).hasAvailableVacancies(1);

        AssertSuite toAnalyticsSuite = new AssertSuite();
        toAnalyticsSuite.assertThatEmployee(sut).isEmployed(analyticsDep).hasEducation(ed);
        toAnalyticsSuite.assertThatPreviousDepartment(testingDep).hasHeadcount(0).hasAvailableVacancies(2);
        toAnalyticsSuite.assertThatDepartment(analyticsDep).hasHeadcount(1).hasAvailableVacancies(1);

        AssertSuite backToTestingSuite = new AssertSuite();
        backToTestingSuite.assertThatEmployee(sut).isEmployed(testingDep).hasEducation(ed);
        backToTestingSuite.assertThatPreviousDepartment(analyticsDep).hasHeadcount(0).hasAvailableVacancies(2);
        backToTestingSuite.assertThatDepartment(testingDep).hasHeadcount(1).hasAvailableVacancies(1);

        assertThatEvents(listener.events).containsExactlyInOrder(
                ExpectedEvent.enroll().withSuite(enrollSuite),
                ExpectedEvent.transfer().withSuite(toAnalyticsSuite),
                ExpectedEvent.transfer().withSuite(backToTestingSuite)
        );
    }

    @Test
    void nextOnlyDegreeOfStudyForUnemployedPerson() {
        Education baseEd = bachSoft();
        Education nextEd = baseEd.nextDegree();
        Employee sut = newEmployee("Иванов Иван Иванович", baseEd);
        SnapshotCollector listener = connect(sut);

        sut.completeNextDegreeOfStudy();

        AssertSuite suite = new AssertSuite();
        suite.assertThatEmployee(sut).isUnemployed().hasEducation(nextEd);
        suite.apply();

        assertThatEvents(listener.events).containsExactlyInOrder(
                ExpectedEvent.study().withSuite(suite).withEducation(baseEd, nextEd)
        );
    }

    @Test
    void noNextOnlyDegreeOfStudyForUnemployedPerson() {
        Education baseEd = Education.doctoralOf(Education.Speciality.SPECIALITY_SOFTWARE_ENGINEER);
        Employee sut = newEmployee("Иванов Иван Иванович", baseEd);
        SnapshotCollector listener = connect(sut);

        sut.completeNextDegreeOfStudy();

        assertThatEmployee(sut).isUnemployed().hasEducation(baseEd);
        assertThatEvents(listener.events).containsExactlyInOrder();
    }

    @Test
    void nextDegreeWithChangeSpecialityForUnemployedPerson() {
        Education baseEd = bachSoft();
        Education nextEd = Education.bachelorOf(Education.Speciality.SPECIALITY_ROBOTICS).nextDegree();
        Employee sut = newEmployee("Иванов Иван Иванович", baseEd);
        SnapshotCollector listener = connect(sut);

        sut.completeNextDegreeOfStudy(Education.Speciality.SPECIALITY_ROBOTICS);

        AssertSuite suite = new AssertSuite();
        suite.assertThatEmployee(sut).isUnemployed().hasEducation(nextEd);
        suite.apply();

        assertThatEvents(listener.events).containsExactlyInOrder(
                ExpectedEvent.study().withSuite(suite).withEducation(baseEd, nextEd)
        );
    }

    @Test
    void nextOnlyDegreeOfStudyForWorkingPerson() {
        Education baseEd = bachSoft();
        Education nextEd = baseEd.nextDegree();
        Employee sut = newEmployee("Иванов Иван Иванович", baseEd);
        Department dep = newDep("Отдел тестирования", 10);
        SnapshotCollector listener = connect(sut);

        boolean ok = sut.enrollIn(dep);
        assertThat(ok).isTrue();

        sut.completeNextDegreeOfStudy();

        AssertSuite currentSuite = new AssertSuite();
        currentSuite.assertThatEmployee(sut).isEmployed(dep).hasEducation(nextEd);
        currentSuite.assertThatDepartment(dep).hasHeadcount(1).hasAvailableVacancies(9);
        currentSuite.apply();

        AssertSuite enrollSuite = new AssertSuite();
        enrollSuite.assertThatEmployee(sut).isEmployed(dep).hasEducation(baseEd);
        enrollSuite.assertThatDepartment(dep).hasHeadcount(1).hasAvailableVacancies(9);

        AssertSuite studySuite = new AssertSuite();
        studySuite.assertThatEmployee(sut).isEmployed(dep).hasEducation(nextEd);
        studySuite.assertThatDepartment(dep).hasHeadcount(1).hasAvailableVacancies(9);

        assertThatEvents(listener.events).containsExactlyInOrder(
                ExpectedEvent.enroll().withSuite(enrollSuite),
                ExpectedEvent.study().withSuite(studySuite).withEducation(baseEd, nextEd)
        );
    }

    @Test
    void nextOnlyDegreeWithChangeSpecialityForWorkingPerson() {
        Education baseEd = bachSoft();
        Education nextEd = Education.bachelorOf(Education.Speciality.SPECIALITY_ROBOTICS).nextDegree();
        Employee sut = newEmployee("Иванов Иван Иванович", baseEd);
        Department dep = newDep("Отдел тестирования", 10);
        SnapshotCollector listener = connect(sut);

        boolean ok = sut.enrollIn(dep);
        assertThat(ok).isTrue();

        sut.completeNextDegreeOfStudy(Education.Speciality.SPECIALITY_ROBOTICS);

        AssertSuite currentSuite = new AssertSuite();
        currentSuite.assertThatEmployee(sut).isEmployed(dep).hasEducation(nextEd);
        currentSuite.assertThatDepartment(dep).hasHeadcount(1).hasAvailableVacancies(9);
        currentSuite.apply();

        AssertSuite enrollSuite = new AssertSuite();
        enrollSuite.assertThatEmployee(sut).isEmployed(dep).hasEducation(baseEd);
        enrollSuite.assertThatDepartment(dep).hasHeadcount(1).hasAvailableVacancies(9);

        AssertSuite studySuite = new AssertSuite();
        studySuite.assertThatEmployee(sut).isEmployed(dep).hasEducation(nextEd);
        studySuite.assertThatDepartment(dep).hasHeadcount(1).hasAvailableVacancies(9);

        assertThatEvents(listener.events).containsExactlyInOrder(
                ExpectedEvent.enroll().withSuite(enrollSuite),
                ExpectedEvent.study().withSuite(studySuite).withEducation(baseEd, nextEd)
        );
    }

    // DSL
    private static EmployeeAssert assertThatEmployee(Employee actual) {
        return EmployeeAssert.assertThatEmployee(actual);
    }

    private static DepartmentAssert assertThatDepartment(Department actual) {
        return DepartmentAssert.assertThatDepartment(actual);
    }

    private static EventsAssert assertThatEvents(List<EventSnapshot> actual) {
        return EventsAssert.assertThatEvents(actual);
    }

    record History<T>(T previous, T current) {
        static <T> History<T> of(T prev, T curr) {
            return new History<>(prev, curr);
        }

        static <T> History<T> onlyCurrent(T curr) {
            return new History<>(null, curr);
        }

        static <T> History<T> onlyPrevious(T prev) {
            return new History<>(prev, null);
        }

        static <T> History<T> unchanged(T value) {
            return new History<>(value, value);
        }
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

    private static class SnapshotCollector implements EmployeeListener {
        final List<EventSnapshot> events = new ArrayList<>();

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
            events.add(new EventSnapshot(EmployeeEventType.ENROLLED, emp,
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
            events.add(new EventSnapshot(EmployeeEventType.TRANSFERRED, emp,
                    History.of(prev, cur),
                    History.unchanged(emp.getEducation()),
                    stateOf(emp),
                    History.of(deptStateOf(prev), deptStateOf(cur))));
        }

        @Override
        public void employeeDismissed(EmployeeEvent e) {
            Employee emp = (Employee) e.getSource();
            Department prev = e.getPrevDepartment();
            events.add(new EventSnapshot(EmployeeEventType.DISMISSED, emp,
                    History.onlyPrevious(prev),
                    History.unchanged(emp.getEducation()),
                    stateOf(emp),
                    History.onlyPrevious(deptStateOf(prev))));
        }

        @Override
        public void employeeStudied(EmployeeEvent e) {
            Employee emp = (Employee) e.getSource();
            Department cur = emp.getDepartment();
            events.add(new EventSnapshot(EmployeeEventType.STUDIED, emp,
                    cur != null ? History.unchanged(cur) : History.onlyCurrent(null),
                    History.of(e.getPrevEducation(), e.getCurrentEducation()),
                    stateOf(emp),
                    cur != null ? History.unchanged(deptStateOf(cur)) : History.onlyCurrent(new DepartmentStateSnapshot(0, 0))));
        }
    }

    static class AssertSuite {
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
            private final AssertSuite suite;

            SuiteEmployeeAssert(AssertSuite suite) {
                super(suite.employee);
                this.suite = suite;
            }

            @Override
            public EmployeeAssert isEmployed(Department dep) {
                suite.addEmployeeCheck(a -> a.isEmployed(dep));
                return this;
            }

            @Override
            public EmployeeAssert isUnemployed() {
                suite.addEmployeeCheck(EmployeeAssert::isUnemployed);
                return this;
            }

            @Override
            public EmployeeAssert isDismissed(IdCard card) {
                suite.addEmployeeCheck(a -> a.isDismissed(card));
                return this;
            }

            @Override
            public EmployeeAssert hasEducation(Education edu) {
                suite.addEmployeeCheck(a -> a.hasEducation(edu));
                return this;
            }
        }

        private static class SuiteDepartmentAssert extends DepartmentAssert {
            private final AssertSuite suite;
            private final boolean isPrevious;

            SuiteDepartmentAssert(AssertSuite suite, boolean isPrevious) {
                super(suite.department);
                this.suite = suite;
                this.isPrevious = isPrevious;
            }

            @Override
            public DepartmentAssert hasHeadcount(int count) {
                suite.addDepartmentCheck(d -> d.hasHeadcount(count), isPrevious);
                return this;
            }

            @Override
            public DepartmentAssert hasAvailableVacancies(int vac) {
                suite.addDepartmentCheck(d -> d.hasAvailableVacancies(vac), isPrevious);
                return this;
            }
        }
    }

    static class ExpectedEvent {
        private final EmployeeEventType type;
        private AssertSuite suite;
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

        ExpectedEvent withSuite(AssertSuite suite) {
            this.suite = suite;
            return this;
        }

        ExpectedEvent withEducation(Education prev, Education current) {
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
            if (suite != null)
                suite.applyToSnapshot(snapshot.employeeState(), snapshot.departmentStates());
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

        public EmployeeAssert isDismissed(IdCard expectedCard) {
            isUnemployed();
            assertThat(expectedCard).isNotNull();
            assertThat(expectedCard.isActive()).isFalse();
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

    private Education bachSoft() {
        return Education.bachelorOf(Education.Speciality.SPECIALITY_SOFTWARE_ENGINEER);
    }

    private Department newDep(String name, int maxSize) {
        return new Department(Generator.generateUniqueName(name), maxSize);
    }

    private Employee newEmployee(String fio, Education edu) {
        return new Employee(fio, edu);
    }

    private SnapshotCollector connect(Employee employee) {
        SnapshotCollector collector = new SnapshotCollector();
        employee.addEmployeeListener(collector);
        return collector;
    }
}