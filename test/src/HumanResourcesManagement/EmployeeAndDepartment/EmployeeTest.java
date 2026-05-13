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
    public void unemployedPerson() {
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
        IdCard card = sut.getIdCard();

        assertThat(ok).isTrue();
        assertThatEmployee(sut).isEmployed(dep, card).hasEducation(ed);
        assertThatDepartment(dep).hasHeadcount(1).hasAvailableVacancies(9);

        // Тестирование событий
        ExpectedEvent enrollEvent = assertEnrollEvent();
        enrollEvent.assertThatEmployee(sut).isEmployed(dep, card).hasEducation(ed);
        enrollEvent.assertThatDepartment(dep).hasHeadcount(1).hasAvailableVacancies(9);

        assertThatEvents(listener.events).containsExactlyInOrder(enrollEvent);
    }

    @Test
    public void enrollTwice() {
        Education ed = bachSoft();
        Employee sut = newEmployee("Иванов Иван Иванович", ed);
        Department testingDep = newDep("Отдел тестирования", 10);
        Department analyticsDep = newDep("Аналитический отдел", 10);
        SnapshotCollector listener = connect(sut);

        boolean firstEnroll = sut.enrollIn(testingDep);
        IdCard card = sut.getIdCard();

        assertThatThrownBy(() -> sut.enrollIn(analyticsDep)).isInstanceOf(RuntimeException.class); // secondEnroll

        assertThat(firstEnroll).isTrue();
        assertThatEmployee(sut).isEmployed(testingDep, card).hasEducation(ed);
        assertThatDepartment(testingDep).hasHeadcount(1).hasAvailableVacancies(9);
        assertThatDepartment(analyticsDep).hasHeadcount(0).hasAvailableVacancies(10);

        // Тестирование событий
        ExpectedEvent enrollEvent = assertEnrollEvent();
        enrollEvent.assertThatEmployee(sut).isEmployed(testingDep, card).hasEducation(ed);
        enrollEvent.assertThatDepartment(testingDep).hasHeadcount(1).hasAvailableVacancies(9);

        assertThatEvents(listener.events).containsExactlyInOrder(enrollEvent);
    }

    @Test
    public void enrollInOvercrowdedDepartment() {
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

        assertThatDepartment(dep).hasHeadcount(2).hasAvailableVacancies(0); // Отдел заполнен

        // Первые два сотрудника успешно зачислены
        IdCard cardI = empI.getIdCard();
        IdCard cardP = empP.getIdCard();
        assertThatEmployee(empI).isEmployed(dep, cardI).hasEducation(ed);
        assertThatEmployee(empP).isEmployed(dep, cardP).hasEducation(ed);

        // Третий сотрудник остался безработным
        assertThatEmployee(empS).isUnemployed().hasEducation(ed);
        assertThat(empS.getIdCard()).isNull();

        // События первого сотрудника
        ExpectedEvent eventI = assertEnrollEvent();
        eventI.assertThatEmployee(empI).isEmployed(dep, cardI).hasEducation(ed);
        assertThatEvents(listenerI.events).containsExactlyInOrder(eventI);

        // События второго сотрудника
        ExpectedEvent eventP = assertEnrollEvent();
        eventP.assertThatEmployee(empP).isEmployed(dep, cardP).hasEducation(ed);
        assertThatEvents(listenerP.events).containsExactlyInOrder(eventP);

        // У третьего сотрудника событий не было
        assertThatEvents(listenerS.events).containsExactlyInOrder();
    }

    @Test
    public void dismissUnemployedPerson() {
        Education ed = bachSoft();
        Employee sut = newEmployee("Иванов Иван Иванович", ed);
        SnapshotCollector listener = connect(sut);

        assertThatThrownBy(sut::dismiss).isInstanceOf(RuntimeException.class);

        assertThatEmployee(sut).isUnemployed().hasEducation(ed);
        assertThatEvents(listener.events).containsExactlyInOrder();
    }

    @Test
    public void dismiss() {
        Education ed = bachSoft();
        Employee sut = newEmployee("Иванов Иван Иванович", ed);
        Department dep = newDep("Отдел тестирования", 10);
        SnapshotCollector listener = connect(sut);

        // Зачисление
        boolean enrolled = sut.enrollIn(dep);
        IdCard card = sut.getIdCard();

        // Увольнение
        sut.dismiss();

        // Состояние сотрудника после увольнения
        assertThatEmployee(sut).isDismissed(card).hasEducation(ed);

        // Состояние отдела после увольнения
        assertThatDepartment(dep).hasHeadcount(0).hasAvailableVacancies(10);

        // События
        ExpectedEvent enrollEvent = assertEnrollEvent();
        enrollEvent.assertThatEmployee(sut).isEmployed(dep, card).hasEducation(ed);
        enrollEvent.assertThatDepartment(dep).hasHeadcount(1).hasAvailableVacancies(9);

        ExpectedEvent dismissEvent = assertDismissEvent();
        dismissEvent.assertThatEmployee(sut).isUnemployed().hasEducation(ed);
        dismissEvent.assertThatDepartment(dep).hasHeadcount(0).hasAvailableVacancies(10);

        assertThatEvents(listener.events).containsExactlyInOrder(enrollEvent, dismissEvent);
    }

    @Test
    public void dismissTwice() {
        Education ed = bachSoft();
        Employee sut = newEmployee("Иванов Иван Иванович", ed);
        Department dep = newDep("Отдел тестирования", 10);
        SnapshotCollector listener = connect(sut);

        // Зачисление
        boolean enrolled = sut.enrollIn(dep);
        IdCard card = sut.getIdCard();
        assertThat(enrolled).isTrue();

        // Первое увольнение
        sut.dismiss();

        // Попытка уволить ещё раз должна выбросить исключение
        assertThatThrownBy(sut::dismiss).isInstanceOf(RuntimeException.class);

        // Состояние сотрудника после попыток
        assertThatEmployee(sut).isDismissed(card).hasEducation(ed);

        // Отдел пуст
        assertThatDepartment(dep).hasHeadcount(0).hasAvailableVacancies(10);

        // События зачисление и первое увольнение
        ExpectedEvent enrollEvent = assertEnrollEvent();
        enrollEvent.assertThatEmployee(sut).isEmployed(dep, card).hasEducation(ed);
        enrollEvent.assertThatDepartment(dep).hasHeadcount(1).hasAvailableVacancies(9);

        ExpectedEvent dismissEvent = assertDismissEvent();
        dismissEvent.assertThatEmployee(sut).isDismissed(card).hasEducation(ed);
        dismissEvent.assertThatDepartment(dep).hasHeadcount(0).hasAvailableVacancies(10);

        assertThatEvents(listener.events).containsExactlyInOrder(enrollEvent, dismissEvent);
    }

    @Test
    public void reenrollAfterDismiss() {
        Education ed = bachSoft();
        Employee sut = newEmployee("Иванов Иван Иванович", ed);
        Department dep = newDep("Отдел тестирования", 10);
        SnapshotCollector listener = connect(sut);

        // Первое зачисление
        boolean firstOk = sut.enrollIn(dep);
        IdCard card1 = sut.getIdCard();
        assertThat(firstOk).isTrue();

        // Увольнение
        sut.dismiss();

        // Второе зачисление
        boolean secondOk = sut.enrollIn(dep);
        IdCard card2 = sut.getIdCard();
        assertThat(secondOk).isTrue();

        // Итоговое состояние сотрудника и карт
        assertThatEmployee(sut).isEmployed(dep, card2).hasEducation(ed);
        assertThat(card1.isActive()).isFalse();
        assertThat(card2.isActive()).isTrue();
        assertThat(card2).isNotEqualTo(card1);

        // Состояние отдела (снова 1 сотрудник)
        assertThatDepartment(dep).hasHeadcount(1).hasAvailableVacancies(9);

        // События: зачисление -> увольнение -> повторное зачисление
        ExpectedEvent firstEnroll = assertEnrollEvent();
        firstEnroll.assertThatEmployee(sut).isEmployed(dep, card1).hasEducation(ed);
        firstEnroll.assertThatDepartment(dep).hasHeadcount(1).hasAvailableVacancies(9);

        ExpectedEvent dismissEvent = assertDismissEvent();
        dismissEvent.assertThatEmployee(sut).isDismissed(card1).hasEducation(ed);
        dismissEvent.assertThatDepartment(dep).hasHeadcount(0).hasAvailableVacancies(10);

        ExpectedEvent secondEnroll = assertEnrollEvent();
        secondEnroll.assertThatEmployee(sut).isEmployed(dep, card2).hasEducation(ed);
        secondEnroll.assertThatDepartment(dep).hasHeadcount(1).hasAvailableVacancies(9);

        assertThatEvents(listener.events).containsExactlyInOrder(firstEnroll, dismissEvent, secondEnroll);
    }

    @Test
    public void transferUnemployedPerson() {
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
    public void transfer() {
        Education ed = bachSoft();
        Employee sut = newEmployee("Иванов Иван Иванович", ed);
        Department testingDep = newDep("Отдел тестирования", 10);
        Department analyticsDep = newDep("Аналитический отдел", 10);
        SnapshotCollector listener = connect(sut);

        // Зачисление в тестирование
        boolean enrolled = sut.enrollIn(testingDep);
        IdCard card = sut.getIdCard();
        assertThat(enrolled).isTrue();

        // Перевод в аналитику
        boolean transferred = sut.transferTo(analyticsDep);
        assertThat(transferred).isTrue();

        // Итоговое состояние сотрудника
        assertThatEmployee(sut).isEmployed(analyticsDep, card).hasEducation(ed);
        assertThat(card.isActive()).isTrue();

        // Состояние отделов после перевода
        assertThatDepartment(testingDep).hasHeadcount(0).hasAvailableVacancies(10);
        assertThatDepartment(analyticsDep).hasHeadcount(1).hasAvailableVacancies(9);

        // События: зачисление + перевод
        ExpectedEvent enrollEvent = assertEnrollEvent();
        enrollEvent.assertThatEmployee(sut).isEmployed(testingDep, card).hasEducation(ed);
        enrollEvent.assertThatDepartment(testingDep).hasHeadcount(1).hasAvailableVacancies(9);

        ExpectedEvent transferEvent = assertTransferEvent();
        transferEvent.assertThatEmployee(sut).isEmployed(analyticsDep, card).hasEducation(ed);
        // предыдущий отдел (testingDep) на момент перевода
        transferEvent.assertThatPreviousDepartment(testingDep).hasHeadcount(0).hasAvailableVacancies(10);
        // текущий отдел (analyticsDep) на момент перевода
        transferEvent.assertThatDepartment(analyticsDep).hasHeadcount(1).hasAvailableVacancies(9);

        assertThatEvents(listener.events).containsExactlyInOrder(enrollEvent, transferEvent);
    }

    @Test
    public void transferIntoSameDepartment() {
        Education ed = bachSoft();
        Employee sut = newEmployee("Иванов Иван Иванович", ed);
        Department dep = newDep("Отдел тестирования", 10);
        SnapshotCollector listener = connect(sut);

        // Зачисление
        boolean enrolled = sut.enrollIn(dep);
        IdCard card = sut.getIdCard();
        assertThat(enrolled).isTrue();

        // Попытка перевода в тот же отдел – должно выбросить исключение
        assertThatThrownBy(() -> sut.transferTo(dep)).isInstanceOf(RuntimeException.class);

        // Состояние сотрудника не изменилось
        assertThatEmployee(sut).isEmployed(dep, card).hasEducation(ed);
        assertThat(card.isActive()).isTrue();

        // Состояние отдела не изменилось
        assertThatDepartment(dep).hasHeadcount(1).hasAvailableVacancies(9);

        // Только одно событие – зачисление
        ExpectedEvent enrollEvent = assertEnrollEvent();
        enrollEvent.assertThatEmployee(sut).isEmployed(dep, card).hasEducation(ed);
        enrollEvent.assertThatDepartment(dep).hasHeadcount(1).hasAvailableVacancies(9);

        assertThatEvents(listener.events).containsExactlyInOrder(enrollEvent);
    }

    @Test
    public void transferInOvercrowdedDepartment() {
        Education ed = bachSoft();
        Employee empI = newEmployee("Иванов Иван Иванович", ed);
        Employee empP = newEmployee("Петров Петр Петрович", ed);
        Employee empS = newEmployee("Сидоров Сидор Сидорович", ed);
        Department testingDep = newDep("Отдел тестирования", 2);
        Department analyticsDep = newDep("Аналитический отдел", 2);

        SnapshotCollector listenerI = connect(empI);
        SnapshotCollector listenerP = connect(empP);
        SnapshotCollector listenerS = connect(empS);

        // Иванов и Петров заполняют тестирование (2 места)
        boolean okI = empI.enrollIn(testingDep);
        boolean okP = empP.enrollIn(testingDep);
        assertThat(okI).isTrue();
        assertThat(okP).isTrue();

        // Сидоров зачисляется в аналитику (там 1 место)
        boolean okS = empS.enrollIn(analyticsDep);
        IdCard cardS = empS.getIdCard();
        assertThat(okS).isTrue();

        // Попытка перевода в заполненный testingDep – должна вернуть true, но сотрудник остаётся в analyticsDep
        boolean transferOk = empS.transferTo(testingDep);
        assertThat(transferOk).isTrue();

        // Итоговое состояние сотрудника Сидорова
        assertThatEmployee(empS).isEmployed(analyticsDep, cardS).hasEducation(ed);
        assertThat(cardS.isActive()).isTrue();

        // Состояние отделов
        assertThatDepartment(testingDep).hasHeadcount(2).hasAvailableVacancies(0);
        assertThatDepartment(analyticsDep).hasHeadcount(1).hasAvailableVacancies(1);

        // События Сидорова: только зачисление, перевод не сгенерирован
        ExpectedEvent enrollEventS = assertEnrollEvent();
        enrollEventS.assertThatEmployee(empS).isEmployed(analyticsDep, cardS).hasEducation(ed);
        enrollEventS.assertThatDepartment(analyticsDep).hasHeadcount(1).hasAvailableVacancies(1);

        assertThatEvents(listenerS.events).containsExactlyInOrder(enrollEventS);
    }

    @Test
    public void cyclicTransfer() {
        Education ed = bachSoft();
        Employee sut = newEmployee("Иванов Иван Иванович", ed);
        Department testingDep = newDep("Отдел тестирования", 2);
        Department analyticsDep = newDep("Аналитический отдел", 2);
        SnapshotCollector listener = connect(sut);

        // Зачисление в тестирование
        boolean enrolled = sut.enrollIn(testingDep);
        IdCard card = sut.getIdCard();
        assertThat(enrolled).isTrue();

        // Перевод в аналитику
        boolean transfer1 = sut.transferTo(analyticsDep);
        assertThat(transfer1).isTrue();

        // Перевод обратно в тестирование
        boolean transfer2 = sut.transferTo(testingDep);
        assertThat(transfer2).isTrue();

        // Итоговое состояние сотрудника
        assertThatEmployee(sut).isEmployed(testingDep, card).hasEducation(ed);
        assertThat(card.isActive()).isTrue();

        // Состояние отделов после всех действий
        assertThatDepartment(testingDep).hasHeadcount(1).hasAvailableVacancies(1);
        assertThatDepartment(analyticsDep).hasHeadcount(0).hasAvailableVacancies(2);

        // События: зачисление → перевод в аналитику → перевод обратно в тестирование
        ExpectedEvent enrollEvent = assertEnrollEvent();
        enrollEvent.assertThatEmployee(sut).isEmployed(testingDep, card).hasEducation(ed);
        enrollEvent.assertThatDepartment(testingDep).hasHeadcount(1).hasAvailableVacancies(1);

        ExpectedEvent transferToAnalytics = assertTransferEvent();
        transferToAnalytics.assertThatEmployee(sut).isEmployed(analyticsDep, card).hasEducation(ed);
        transferToAnalytics.assertThatPreviousDepartment(testingDep).hasHeadcount(0).hasAvailableVacancies(2);
        transferToAnalytics.assertThatDepartment(analyticsDep).hasHeadcount(1).hasAvailableVacancies(1);

        ExpectedEvent transferBackToTesting = assertTransferEvent();
        transferBackToTesting.assertThatEmployee(sut).isEmployed(testingDep, card).hasEducation(ed);
        transferBackToTesting.assertThatPreviousDepartment(analyticsDep).hasHeadcount(0).hasAvailableVacancies(2);
        transferBackToTesting.assertThatDepartment(testingDep).hasHeadcount(1).hasAvailableVacancies(1);

        assertThatEvents(listener.events).containsExactlyInOrder(enrollEvent, transferToAnalytics, transferBackToTesting);
    }

    @Test
    public void nextOnlyDegreeOfStudyForUnemployedPerson() {
        Education baseEd = bachSoft();
        Education nextEd = baseEd.nextDegree();

        Employee sut = newEmployee("Иванов Иван Иванович", baseEd);
        SnapshotCollector listener = connect(sut);

        sut.completeNextDegreeOfStudy();

        assertThatEmployee(sut).isUnemployed().hasEducation(nextEd);

        ExpectedEvent studyEvent = assertStudyEvent();
        studyEvent.assertThatEmployee(sut).isUnemployed().hasEducation(nextEd);

        assertThatEvents(listener.events).containsExactlyInOrder(studyEvent);
    }

    @Test
    public void noNextOnlyDegreeOfStudyForUnemployedPerson() {
        Education baseEd = Education.doctoralOf(Education.Speciality.SPECIALITY_SOFTWARE_ENGINEER);

        Employee sut = newEmployee("Иванов Иван Иванович", baseEd);
        SnapshotCollector listener = connect(sut);

        sut.completeNextDegreeOfStudy();

        assertThatEmployee(sut).isUnemployed().hasEducation(baseEd);
        assertThatEvents(listener.events).containsExactlyInOrder();
    }

    @Test
    public void nextDegreeWithChangeSpecialityForUnemployedPerson() {
        Education baseEd = bachSoft();
        Education nextEd = Education.bachelorOf(Education.Speciality.SPECIALITY_ROBOTICS).nextDegree();

        Employee sut = newEmployee("Иванов Иван Иванович", baseEd);
        SnapshotCollector listener = connect(sut);

        sut.completeNextDegreeOfStudy(Education.Speciality.SPECIALITY_ROBOTICS);

        assertThatEmployee(sut).isUnemployed().hasEducation(nextEd);

        ExpectedEvent studyEvent = assertStudyEvent();
        studyEvent.assertThatEmployee(sut).isUnemployed().hasEducation(nextEd);

        assertThatEvents(listener.events).containsExactlyInOrder(studyEvent);
    }

    @Test
    public void nextOnlyDegreeOfStudyForWorkingPerson() {
        Education baseEd = bachSoft();
        Education nextEd = baseEd.nextDegree();

        Employee sut = newEmployee("Иванов Иван Иванович", baseEd);
        Department dep = newDep("Отдел тестирования", 10);
        SnapshotCollector listener = connect(sut);

        // Зачисление
        boolean ok = sut.enrollIn(dep);
        IdCard card = sut.getIdCard();
        assertThat(ok).isTrue();

        // Повышение квалификации
        sut.completeNextDegreeOfStudy();

        // Итоговое состояние сотрудника
        assertThatEmployee(sut).isEmployed(dep, card).hasEducation(nextEd);

        // Состояние отдела не изменилось
        assertThatDepartment(dep).hasHeadcount(1).hasAvailableVacancies(9);

        // События: зачисление и изучение
        ExpectedEvent enrollEvent = assertEnrollEvent();
        enrollEvent.assertThatEmployee(sut).isEmployed(dep, card).hasEducation(baseEd);
        enrollEvent.assertThatDepartment(dep).hasHeadcount(1).hasAvailableVacancies(9);

        ExpectedEvent studyEvent = assertStudyEvent();
        studyEvent.assertThatEmployee(sut).isEmployed(dep, card).hasEducation(nextEd);
        studyEvent.assertThatDepartment(dep).hasHeadcount(1).hasAvailableVacancies(9);

        assertThatEvents(listener.events).containsExactlyInOrder(enrollEvent, studyEvent);
    }

    @Test
    public void nextOnlyDegreeWithChangeSpecialityForWorkingPerson() {
        Education baseEd = bachSoft();
        Education nextEd = Education.bachelorOf(Education.Speciality.SPECIALITY_ROBOTICS).nextDegree();

        Employee sut = newEmployee("Иванов Иван Иванович", baseEd);
        Department dep = newDep("Отдел тестирования", 10);
        SnapshotCollector listener = connect(sut);

        // Зачисление
        boolean ok = sut.enrollIn(dep);
        IdCard card = sut.getIdCard();
        assertThat(ok).isTrue();

        // Повышение квалификации со сменой специальности
        sut.completeNextDegreeOfStudy(Education.Speciality.SPECIALITY_ROBOTICS);

        // Итоговое состояние сотрудника
        assertThatEmployee(sut).isEmployed(dep, card).hasEducation(nextEd);

        // Состояние отдела не изменилось
        assertThatDepartment(dep).hasHeadcount(1).hasAvailableVacancies(9);

        // События: зачисление + изучение
        ExpectedEvent enrollEvent = assertEnrollEvent();
        enrollEvent.assertThatEmployee(sut).isEmployed(dep, card).hasEducation(baseEd);
        enrollEvent.assertThatDepartment(dep).hasHeadcount(1).hasAvailableVacancies(9);

        ExpectedEvent studyEvent = assertStudyEvent();
        studyEvent.assertThatEmployee(sut).isEmployed(dep, card).hasEducation(nextEd);
        studyEvent.assertThatDepartment(dep).hasHeadcount(1).hasAvailableVacancies(9);

        assertThatEvents(listener.events).containsExactlyInOrder(enrollEvent, studyEvent);
    }

    //region dsl

    // ---------------------------------------------------------------
    // Типы событий и снимок события
    public enum EmployeeEventType {ENROLLED, TRANSFERRED, DISMISSED, STUDIED}

    // ---------------------------------------------------------------
    // Кастомное утверждение для Employee
    public static class EmployeeAssert extends AbstractAssert<EmployeeAssert, Employee> {

        private final EmployeeStateSnapshot _snapshotState;

        public EmployeeAssert(Employee actual) {
            super(actual, EmployeeAssert.class);
            this._snapshotState = null;
        }

        EmployeeAssert(EmployeeStateSnapshot state) {
            super(null, EmployeeAssert.class);
            this._snapshotState = state;
        }

        public static EmployeeAssert assertThatEmployee(Employee actual) {
            return new EmployeeAssert(actual);
        }

        static EmployeeAssert assertThatState(EmployeeStateSnapshot state) {
            return new EmployeeAssert(state);
        }

        // ====== Общие методы для получения состояния ======
        private boolean isSnapshot() {
            return _snapshotState != null;
        }

        private boolean employed() {
            return isSnapshot() ? _snapshotState.employed() : actual.isWorks();
        }

        private Department department() {
            return isSnapshot() ? _snapshotState.department() : actual.getDepartment();
        }

        private IdCard card() {
            return isSnapshot() ? _snapshotState.card() : actual.getIdCard();
        }

        private boolean cardActive() {
            if (isSnapshot()) {
                return _snapshotState.cardActive();
            }
            IdCard c = actual.getIdCard();
            return c != null && c.isActive();
        }

        private Education education() {
            return isSnapshot() ? _snapshotState.education() : actual.getEducation();
        }

        // ====== Публичные проверки ======
        public EmployeeAssert isEmployed(Department expectedDepartment, IdCard expectedIdCard) {
            if (!isSnapshot()) {
                isNotNull();
            }
            if (expectedDepartment == null) {
                failWithMessage("Ожидаемый отдел не должен быть null");
            }
            if (!employed()) {
                failWithMessage("Сотрудник должен быть работающим");
            }
            Department actualDept = department();
            if (actualDept == null) {
                failWithMessage("У работающего сотрудника должен быть отдел");
            }
            if (actualDept != expectedDepartment) {
                failWithMessage("Ожидался отдел <%s>, но фактический <%s>",
                        expectedDepartment.getName(), actualDept.getName());
            }
            IdCard actualCard = card();
            if (actualCard == null) {
                failWithMessage("У работающего сотрудника должен быть пропуск");
            }
            if (actualCard != expectedIdCard) {
                failWithMessage("Ожидаемый пропуск не совпадает с фактическим");
            }
            if (!cardActive()) {
                failWithMessage("Пропуск сотрудника должен быть активным");
            }
            return this;
        }

        public EmployeeAssert isUnemployed() {
            if (!isSnapshot()) {
                isNotNull();
            }
            if (employed()) {
                failWithMessage("Сотрудник не должен быть работающим");
            }
            if (department() != null) {
                failWithMessage("У неработающего сотрудника не должно быть отдела");
            }
            if (card() != null) {
                failWithMessage("У неработающего сотрудника не должно быть пропуска");
            }
            return this;
        }

        public EmployeeAssert isDismissed(IdCard expectedCard) {
            if (!isSnapshot()) {
                isNotNull();
            }
            // те же проверки, что и у неработающего
            if (employed()) {
                failWithMessage("Сотрудник не должен быть работающим");
            }
            if (department() != null) {
                failWithMessage("У уволенного сотрудника не должно быть отдела");
            }
            if (card() != null) {
                failWithMessage("У уволенного сотрудника не должно быть пропуска");
            }
            if (expectedCard == null) {
                failWithMessage("Ожидаемая карта не должна быть null");
            }
            if (expectedCard.isActive()) {
                failWithMessage("Пропуск должен быть неактивным");
            }
            return this;
        }

        public EmployeeAssert hasEducation(Education expected) {
            if (!isSnapshot()) {
                isNotNull();
            }
            assertThat(education()).as("образование сотрудника").isEqualTo(expected);
            return this;
        }
    }

    // ---------------------------------------------------------------
    // Кастомное утверждение для Department
    public static class DepartmentAssert extends AbstractAssert<DepartmentAssert, Department> {

        public DepartmentAssert(Department actual) {
            super(actual, DepartmentAssert.class);
        }

        public static DepartmentAssert assertThatDepartment(Department actual) {
            return new DepartmentAssert(actual);
        }

        public DepartmentAssert hasHeadcount(int expected) {
            isNotNull();
            int actualCount = actual.getHeadcount();
            if (actualCount != expected) {
                failWithMessage("Ожидалось %d сотрудников в отделе <%s>, но их %d",
                        expected, actual.getName(), actualCount);
            }
            return this;
        }

        public DepartmentAssert hasAvailableVacancies(int expected) {
            isNotNull();
            int actualVac = actual.availableVacancies();
            if (actualVac != expected) {
                failWithMessage("Ожидалось %d вакансий в отделе <%s>, но их %d",
                        expected, actual.getName(), actualVac);
            }
            return this;
        }

        public DepartmentAssert hasName(String expected) {
            isNotNull();
            assertThat(actual.getName())
                    .as("название отдела")
                    .isEqualTo(expected);
            return this;
        }
    }

    public record EventSnapshot(
            EmployeeEventType type,
            Employee source,
            Department prevDept,
            Department currentDept,
            Education prevEd,
            Education currentEd,
            EmployeeStateSnapshot state,
            DepartmentStateSnapshot currentDepartmentState,
            DepartmentStateSnapshot previousDepartmentState
    ) {
    }

    public record EmployeeStateSnapshot(
            boolean employed,
            Department department,
            IdCard card,
            boolean cardActive,
            Education education
    ) {
    }

    public record DepartmentStateSnapshot(
            int headcount,
            int availableVacancies
    ) {
    }

    // Коллектор событий
    private static class SnapshotCollector implements EmployeeListener {
        final List<EventSnapshot> events = new ArrayList<>();

        private static EmployeeStateSnapshot stateOf(Employee e) {
            IdCard c = e.getIdCard();
            return new EmployeeStateSnapshot(
                    e.isWorks(),
                    e.getDepartment(),
                    c,
                    c != null && c.isActive(),
                    e.getEducation()
            );
        }

        private static DepartmentStateSnapshot deptStateOf(Department d) {
            return d == null
                    ? new DepartmentStateSnapshot(0, 0)
                    : new DepartmentStateSnapshot(d.getHeadcount(), d.availableVacancies());
        }

        @Override
        public void employeeEnrolled(EmployeeEvent e) {
            Employee emp = (Employee) e.getSource();
            Department cur = e.getCurrentDepartment();
            events.add(new EventSnapshot(EmployeeEventType.ENROLLED, emp,
                    null, cur,
                    emp.getEducation(), emp.getEducation(),
                    stateOf(emp),
                    deptStateOf(cur),
                    new DepartmentStateSnapshot(0, 0)));   // prev отсутствует
        }

        @Override
        public void employeeTransferred(EmployeeEvent e) {
            Employee emp = (Employee) e.getSource();
            Department prev = e.getPrevDepartment();
            Department cur = e.getCurrentDepartment();
            events.add(new EventSnapshot(EmployeeEventType.TRANSFERRED, emp,
                    prev, cur,
                    emp.getEducation(), emp.getEducation(),
                    stateOf(emp),
                    deptStateOf(cur),
                    deptStateOf(prev)));
        }

        @Override
        public void employeeDismissed(EmployeeEvent e) {
            Employee emp = (Employee) e.getSource();
            Department prev = e.getPrevDepartment();
            events.add(new EventSnapshot(EmployeeEventType.DISMISSED, emp,
                    prev, null,
                    emp.getEducation(), emp.getEducation(),
                    stateOf(emp),
                    new DepartmentStateSnapshot(0, 0),   // текущего отдела нет
                    deptStateOf(prev)));
        }

        @Override
        public void employeeStudied(EmployeeEvent e) {
            Employee emp = (Employee) e.getSource();
            Department cur = emp.getDepartment();
            events.add(new EventSnapshot(EmployeeEventType.STUDIED, emp,
                    cur, cur,
                    e.getPrevEducation(), e.getCurrentEducation(),
                    stateOf(emp),
                    deptStateOf(cur),
                    new DepartmentStateSnapshot(0, 0)));
        }
    }

    // ---------------------------------------------------------------
    // Ожидаемое событие
    public static class ExpectedEvent {
        private final EmployeeEventType type;
        private final List<Consumer<EmployeeAssert>> employeeChecks = new ArrayList<>();
        private final List<Consumer<DepartmentAssert>> departmentChecks = new ArrayList<>();
        private final List<Consumer<DepartmentAssert>> prevDepartmentChecks = new ArrayList<>();
        private Employee expectedEmployee;
        private Department expectedDepartment;
        private Department expectedPrevDepartment;

        public ExpectedEvent(EmployeeEventType type) {
            this.type = type;
        }

        public EmployeeAssert assertThatEmployee(Employee emp) {
            this.expectedEmployee = emp;
            return new EmployeeAssert(emp) {
                @Override
                public EmployeeAssert isEmployed(Department dep, IdCard card) {
                    employeeChecks.add(employeeAssert -> employeeAssert.isEmployed(dep, card));
                    return this;
                }

                @Override
                public EmployeeAssert isUnemployed() {
                    employeeChecks.add(EmployeeAssert::isUnemployed);
                    return this;
                }

                @Override
                public EmployeeAssert hasEducation(Education ed) {
                    employeeChecks.add(employeeAssert -> employeeAssert.hasEducation(ed));
                    return this;
                }

                @Override
                public EmployeeAssert isDismissed(IdCard card) {
                    employeeChecks.add(employeeAssert -> employeeAssert.isDismissed(card));
                    return this;
                }
            };
        }

        public DepartmentAssert assertThatDepartment(Department dep) {
            this.expectedDepartment = dep;
            return new DepartmentAssert(dep) {
                @Override
                public DepartmentAssert hasHeadcount(int cnt) {
                    departmentChecks.add(d -> d.hasHeadcount(cnt));
                    return this;
                }

                @Override
                public DepartmentAssert hasAvailableVacancies(int cnt) {
                    departmentChecks.add(d -> d.hasAvailableVacancies(cnt));
                    return this;
                }

                @Override
                public DepartmentAssert hasName(String name) {
                    departmentChecks.add(d -> d.hasName(name));
                    return this;
                }
            };
        }

        public DepartmentAssert assertThatPreviousDepartment(Department dep) {
            this.expectedPrevDepartment = dep;
            return new DepartmentAssert(dep) {
                @Override
                public DepartmentAssert hasHeadcount(int cnt) {
                    prevDepartmentChecks.add(d -> d.hasHeadcount(cnt));
                    return this;
                }

                @Override
                public DepartmentAssert hasAvailableVacancies(int cnt) {
                    prevDepartmentChecks.add(d -> d.hasAvailableVacancies(cnt));
                    return this;
                }

                @Override
                public DepartmentAssert hasName(String name) {
                    prevDepartmentChecks.add(d -> d.hasName(name));
                    return this;
                }
            };
        }

        void verify(EventSnapshot actualSnapshot) {
            assertThat(actualSnapshot.type()).isEqualTo(type);

            // Проверка сотрудника (через снимок)
            if (expectedEmployee != null) {
                assertThat(actualSnapshot.source()).isSameAs(expectedEmployee);
                EmployeeAssert ass = EmployeeAssert.assertThatState(actualSnapshot.state());
                employeeChecks.forEach(employeeCheck -> employeeCheck.accept(ass));
            }

            // Предыдущий отдел
            if (expectedPrevDepartment != null || !prevDepartmentChecks.isEmpty()) {
                Department prev = actualSnapshot.prevDept();
                if (prev == null) {
                    fail("Ожидался предыдущий отдел в событии, но он null");
                }
                // Сверяем, что это именно ожидаемый отдел (по ссылке)
                if (expectedPrevDepartment != null) {
                    assertThat(prev).isEqualTo(expectedPrevDepartment);
                }
                // Создаём ассерт на основе снимка предыдущего отдела
                DepartmentAssert dAssert = DepartmentAssert.assertThatDepartmentState(
                        actualSnapshot.previousDepartmentState());
                prevDepartmentChecks.forEach(prevCheck -> prevCheck.accept(dAssert));
            }

            // Текущий отдел
            if (expectedDepartment != null || !departmentChecks.isEmpty()) {
                Department dept = switch (type) {
                    case ENROLLED, STUDIED, TRANSFERRED -> actualSnapshot.currentDept();
                    case DISMISSED -> actualSnapshot.prevDept();
                };
                if (dept == null) {
                    fail("Ожидался отдел в событии, но он null");
                }
                if (expectedDepartment != null) {
                    assertThat(dept).isEqualTo(expectedDepartment);
                }
                // Определяем, какой снимок использовать
                DepartmentStateSnapshot deptState = (type == EmployeeEventType.DISMISSED)
                        ? actualSnapshot.previousDepartmentState()
                        : actualSnapshot.currentDepartmentState();
                DepartmentAssert dAssert = DepartmentAssert.assertThatDepartmentState(deptState);
                departmentChecks.forEach(check -> check.accept(dAssert));
            }
        }

        public static class DepartmentAssert extends AbstractAssert<DepartmentAssert, Department> {

            private final DepartmentStateSnapshot _snapshotDept;

            public DepartmentAssert(Department actual) {
                super(actual, DepartmentAssert.class);
                this._snapshotDept = null;
            }

            // Пакетный конструктор для снимка
            DepartmentAssert(DepartmentStateSnapshot state) {
                super(null, DepartmentAssert.class);
                this._snapshotDept = state;
            }

            public static DepartmentAssert assertThatDepartment(Department actual) {
                return new DepartmentAssert(actual);
            }

            // Для использования в verify
            static DepartmentAssert assertThatDepartmentState(DepartmentStateSnapshot state) {
                return new DepartmentAssert(state);
            }

            private boolean isSnapshot() {
                return _snapshotDept != null;
            }

            private int headcount() {
                return isSnapshot() ? _snapshotDept.headcount() : actual.getHeadcount();
            }

            private int vacancies() {
                return isSnapshot() ? _snapshotDept.availableVacancies() : actual.availableVacancies();
            }

            public DepartmentAssert hasHeadcount(int expected) {
                if (!isSnapshot()) {
                    isNotNull();
                }
                int actualCount = headcount();
                if (actualCount != expected) {
                    failWithMessage("Ожидалось %d сотрудников в отделе, но их %d",
                            expected, actualCount);
                }
                return this;
            }

            public DepartmentAssert hasAvailableVacancies(int expected) {
                if (!isSnapshot()) {
                    isNotNull();
                }
                int actualVac = vacancies();
                if (actualVac != expected) {
                    failWithMessage("Ожидалось %d вакансий в отделе, но их %d",
                            expected, actualVac);
                }
                return this;
            }

            public DepartmentAssert hasName(String expected) {
                if (isSnapshot()) {
                    return this;
                }
                isNotNull();
                assertThat(actual.getName()).as("название отдела").isEqualTo(expected);
                return this;
            }
        }
    }

    // ---------------------------------------------------------------
    // Утверждение для списка событий
    public static class EventsAssert extends AbstractAssert<EventsAssert, List<EventSnapshot>> {

        protected EventsAssert(List<EventSnapshot> actual) {
            super(actual, EventsAssert.class);
        }

        public static EventsAssert assertThatEvents(List<EventSnapshot> actual) {
            return new EventsAssert(actual);
        }

        public void containsExactlyInOrder(ExpectedEvent... expectations) {
            isNotNull();
            if (actual.size() != expectations.length) {
                failWithMessage("Ожидалось %d событий, но получено %d", expectations.length, actual.size());
            }
            for (int i = 0; i < expectations.length; i++) {
                expectations[i].verify(actual.get(i));
            }
        }
    }

    public static ExpectedEvent assertEnrollEvent() {
        return new ExpectedEvent(EmployeeEventType.ENROLLED);
    }

    public static ExpectedEvent assertDismissEvent() {
        return new ExpectedEvent(EmployeeEventType.DISMISSED);
    }

    public static ExpectedEvent assertTransferEvent() {
        return new ExpectedEvent(EmployeeEventType.TRANSFERRED);
    }

    public static ExpectedEvent assertStudyEvent() {
        return new ExpectedEvent(EmployeeEventType.STUDIED);
    }

    // ---------------------------------------------------------------
    // Статические методы для короткого синтаксиса
    public static EmployeeAssert assertThatEmployee(Employee actual) {
        return EmployeeAssert.assertThatEmployee(actual);
    }

    public static DepartmentAssert assertThatDepartment(Department actual) {
        return DepartmentAssert.assertThatDepartment(actual);
    }

    public static EventsAssert assertThatEvents(List<EventSnapshot> actual) {
        return EventsAssert.assertThatEvents(actual);
    }


    // ---------------------------------------------------------------
    // Вспомогательные фабрики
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

    //endregion
}


