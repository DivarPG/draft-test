package HumanResourcesManagement;

import HumanResourcesManagement.EmployeeAndDepartment.Department;
import HumanResourcesManagement.EmployeeAndDepartment.Employee;
import HumanResourcesManagement.EmployeeAndDepartment.IdCard;
import org.junit.jupiter.api.Test;

import static org.assertj.core.api.Assertions.assertThat;

/* TODO: нужно проверить как дирекция формирует кадровую историю работников  */
class DirectorateTest {

    // Снимок отчёта дирекции
    record DirectorateSnapshot(String expectedReport) {
        static DirectorateSnapshot of(String report) {
            return new DirectorateSnapshot(report);
        }
    }

    // Assert для Directorate
    static class DirectorateAssert {
        private final Directorate actual;

        DirectorateAssert(Directorate actual) {
            this.actual = actual;
        }

        static DirectorateAssert assertThatDirectorate(Directorate actual) {
            return new DirectorateAssert(actual);
        }

        DirectorateAssert matchesSnapshot(DirectorateSnapshot expected) {
            assertThat(actual.makeReport()).as("report").isEqualTo(expected.expectedReport());
            return this;
        }
    }

    // Фабрики сущностей
    private static Employee newEmployee(String name, Education edu) {
        return new Employee(name, edu);
    }

    private static Department newDepartment(String prefix, int capacity) {
        return new Department(HumanResourcesManagement.Generator.generateUniqueName(prefix), capacity);
    }

    // Тесты
    @Test
    void shouldReportStudyNextDegreeWithSameSpeciality() {
        String fio = "Иванов Иван Иванович";
        Education ed = Education.bachelorOf(Education.Speciality.SPECIALITY_SOFTWARE_ENGINEER);
        Employee emp = newEmployee(fio, ed);
        Directorate directorate = new Directorate();
        emp.addEmployeeListener(directorate);

        emp.completeNextDegreeOfStudy();

        String expectedReport = "1: Employee " + fio + " was received a new qualification \"" + ed.nextDegree() + "\"";
        DirectorateAssert.assertThatDirectorate(directorate)
                .matchesSnapshot(DirectorateSnapshot.of(expectedReport));
    }

    @Test
    void shouldReportStudyNextDegreeWithOtherSpeciality() {
        String fio = "Иванов Иван Иванович";
        Education ed = Education.bachelorOf(Education.Speciality.SPECIALITY_SOFTWARE_ENGINEER);
        Employee emp = newEmployee(fio, ed);
        Directorate directorate = new Directorate();
        emp.addEmployeeListener(directorate);
        Education.Speciality newSp = Education.Speciality.SPECIALITY_ROBOTICS;

        emp.completeNextDegreeOfStudy(newSp);

        String expectedReport = "1: Employee " + fio + " was received a new qualification \"" + ed.nextDegree(newSp) + "\"";
        DirectorateAssert.assertThatDirectorate(directorate)
                .matchesSnapshot(DirectorateSnapshot.of(expectedReport));
    }

    @Test
    void shouldReportEnrollment() {
        String fio = "Иванов Иван Иванович";
        Employee emp = newEmployee(fio, Education.bachelorOf(Education.Speciality.SPECIALITY_SOFTWARE_ENGINEER));
        Directorate directorate = new Directorate();
        String depName = HumanResourcesManagement.Generator.generateUniqueName("Отдел тестирования");
        Department dep = new Department(depName, 10);
        emp.addEmployeeListener(directorate);

        emp.enrollIn(dep);
        IdCard card = emp.getIdCard();

        String expectedReport = "1: Employee " + fio + " (ID: " + card.getNumber() + ") was enrolled in department \"" + depName + "\"";
        DirectorateAssert.assertThatDirectorate(directorate)
                .matchesSnapshot(DirectorateSnapshot.of(expectedReport));
    }

    @Test
    void shouldReportDismissal() {
        String fio = "Иванов Иван Иванович";
        Employee emp = newEmployee(fio, Education.bachelorOf(Education.Speciality.SPECIALITY_SOFTWARE_ENGINEER));
        Directorate directorate = new Directorate();
        emp.addEmployeeListener(directorate);
        String depName = HumanResourcesManagement.Generator.generateUniqueName("Отдел тестирования");
        Department dep = new Department(depName, 10);

        emp.enrollIn(dep);
        IdCard card = emp.getIdCard();

        emp.dismiss();

        String expectedReport = "1: Employee " + fio + " (ID: " + card.getNumber() + ") was enrolled in department \"" + depName + "\""
                + "\n2: Employee " + fio + " was dismissed from department \"" + depName + "\"";
        DirectorateAssert.assertThatDirectorate(directorate)
                .matchesSnapshot(DirectorateSnapshot.of(expectedReport));
    }

    @Test
    void shouldReportTransfer() {
        String fio = "Иванов Иван Иванович";
        Employee emp = newEmployee(fio, Education.bachelorOf(Education.Speciality.SPECIALITY_SOFTWARE_ENGINEER));
        Directorate directorate = new Directorate();
        emp.addEmployeeListener(directorate);
        String baseDepName = HumanResourcesManagement.Generator.generateUniqueName("Отдел тестирования");
        Department baseDep = new Department(baseDepName, 10);
        String nextDepName = HumanResourcesManagement.Generator.generateUniqueName("Отдел аналитики");
        Department nextDep = new Department(nextDepName, 10);

        emp.enrollIn(baseDep);
        IdCard card = emp.getIdCard();

        emp.transferTo(nextDep);

        String expectedReport = "1: Employee " + fio + " (ID: " + card.getNumber() + ") was enrolled in department \"" + baseDepName + "\""
                + "\n2: Employee " + fio + " (ID: " + card.getNumber() + ") was transferred from department \"" + baseDepName + "\"  to department \"" + nextDepName + "\"";
        DirectorateAssert.assertThatDirectorate(directorate)
                .matchesSnapshot(DirectorateSnapshot.of(expectedReport));
    }
}