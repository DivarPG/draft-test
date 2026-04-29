package HumanResourcesManagement.EmployeeAndDepartment;

import HumanResourcesManagement.Education;
import HumanResourcesManagement.Generator;
import org.junit.jupiter.api.Test;

import static org.assertj.core.api.Assertions.*;

class ComputerTest {

    // Снимок состояния компьютера
    record ComputerSnapshot(boolean occupied, Employee assignedEmployee, String reportPrefix) {
        static ComputerSnapshot free() {
            return new ComputerSnapshot(false, null, "");
        }

        static ComputerSnapshot assignedTo(Employee emp, String reportStart) {
            return new ComputerSnapshot(true, emp, reportStart);
        }
    }

    static class ComputerAssert {
        private final Computer actual;

        ComputerAssert(Computer actual) {
            this.actual = actual;
        }

        static ComputerAssert assertThatComputer(Computer actual) {
            return new ComputerAssert(actual);
        }

        ComputerAssert matchesSnapshot(ComputerSnapshot expected) {
            assertThat(actual.isOccupied()).as("occupied").isEqualTo(expected.occupied());
            // Проверка отчёта: если ожидается пустой, то и реальный должен быть "" пустой
            String report = actual.makeReport();
            if (expected.reportPrefix().isEmpty()) {
                assertThat(report).as("report").isEmpty();
            } else {
                assertThat(report).as("report").startsWith(expected.reportPrefix());
            }
            // Не проверяем связь с сотрудником через сам компьютер (у Computer нет getEmployee),
            // но в тестах мы дополнительно проверяем emp.getComputer() отдельно
            return this;
        }
    }

    // Вспомогательные методы
    private static Employee newEmployee(String name, Education edu) {
        return new Employee(name, edu);
    }

    private static Department newDepartment(String prefix, int capacity) {
        return new Department(Generator.generateUniqueName(prefix), capacity);
    }

    // Тесты
    @Test
    void giveComputerToUnemployedPerson() {
        Employee emp = newEmployee("Иванов Иван Иванович",
                Education.bachelorOf(Education.Speciality.SPECIALITY_SOFTWARE_ENGINEER));
        Computer comp = new Computer(1);

        assertThatThrownBy(() -> comp.startUsingBy(emp))
                .isInstanceOf(RuntimeException.class);

        ComputerAssert.assertThatComputer(comp)
                .matchesSnapshot(ComputerSnapshot.free());

        assertThat(emp.getComputer()).isNull();
    }

    @Test
    void giveComputerToEmployee() {
        Employee emp = newEmployee("Иванов Иван Иванович",
                Education.bachelorOf(Education.Speciality.SPECIALITY_SOFTWARE_ENGINEER));
        Department dep = newDepartment("Отдел тестирования", 10);
        emp.enrollIn(dep);
        Computer comp = new Computer(1);

        comp.startUsingBy(emp);

        ComputerAssert.assertThatComputer(comp)
                .matchesSnapshot(ComputerSnapshot.assignedTo(emp,
                        "Computer has been assigned to employee " + emp.getFIO() + " since "));

        assertThat(emp.getComputer()).isEqualTo(comp);
    }

    @Test
    void giveSameComputerToEmployee() {
        Employee emp = newEmployee("Иванов Иван Иванович",
                Education.bachelorOf(Education.Speciality.SPECIALITY_SOFTWARE_ENGINEER));
        Department dep = newDepartment("Отдел тестирования", 10);
        emp.enrollIn(dep);
        Computer comp = new Computer(1);

        comp.startUsingBy(emp);
        comp.startUsingBy(emp);

        ComputerAssert.assertThatComputer(comp)
                .matchesSnapshot(ComputerSnapshot.assignedTo(emp,
                        "Computer has been assigned to employee " + emp.getFIO() + " since "));
        assertThat(emp.getComputer()).isEqualTo(comp);
    }

    @Test
    void giveTwoComputers() {
        Employee emp = newEmployee("Иванов Иван Иванович",
                Education.bachelorOf(Education.Speciality.SPECIALITY_SOFTWARE_ENGINEER));
        Department dep = newDepartment("Отдел тестирования", 10);
        emp.enrollIn(dep);
        Computer comp1 = new Computer(1);
        Computer comp2 = new Computer(2);

        comp1.startUsingBy(emp);

        assertThatThrownBy(() -> comp2.startUsingBy(emp))
                .isInstanceOf(RuntimeException.class);

        ComputerAssert.assertThatComputer(comp1)
                .matchesSnapshot(ComputerSnapshot.assignedTo(emp,
                        "Computer has been assigned to employee " + emp.getFIO() + " since "));
        assertThat(emp.getComputer()).isEqualTo(comp1);

        ComputerAssert.assertThatComputer(comp2)
                .matchesSnapshot(ComputerSnapshot.free());
    }

    @Test
    void takeComputer() {
        Employee emp = newEmployee("Иванов Иван Иванович",
                Education.bachelorOf(Education.Speciality.SPECIALITY_SOFTWARE_ENGINEER));
        Department dep = newDepartment("Отдел тестирования", 10);
        emp.enrollIn(dep);
        Computer comp = new Computer(1);

        comp.startUsingBy(emp);
        comp.stopUsing();

        ComputerAssert.assertThatComputer(comp)
                .matchesSnapshot(ComputerSnapshot.free());

        assertThat(emp.getComputer()).isNull();

        // TODO {
        assertThat(comp.makeReport()).isEmpty();
        // } TODO
    }

    @Test
    void giveOccupiedComputer() {
        Employee emp1 = newEmployee("Иванов Иван Иванович",
                Education.bachelorOf(Education.Speciality.SPECIALITY_SOFTWARE_ENGINEER));
        Employee emp2 = newEmployee("Петров Петр Петрович",
                Education.bachelorOf(Education.Speciality.SPECIALITY_SOFTWARE_ENGINEER));
        Department dep = newDepartment("Отдел тестирования", 10);
        emp1.enrollIn(dep);
        emp2.enrollIn(dep);
        Computer comp = new Computer(1);

        comp.startUsingBy(emp1);

        assertThatThrownBy(() -> comp.startUsingBy(emp2))
                .isInstanceOf(RuntimeException.class);

        ComputerAssert.assertThatComputer(comp)
                .matchesSnapshot(ComputerSnapshot.assignedTo(emp1,
                        "Computer has been assigned to employee " + emp1.getFIO() + " since "));
        assertThat(emp1.getComputer()).isEqualTo(comp);

        assertThat(emp2.getComputer()).isNull();
    }
}