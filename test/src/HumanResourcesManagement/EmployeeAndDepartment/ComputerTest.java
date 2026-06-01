package HumanResourcesManagement.EmployeeAndDepartment;

import HumanResourcesManagement.Education;
import HumanResourcesManagement.Generator;
import org.assertj.core.api.AbstractAssert;
import org.junit.jupiter.api.Test;
import org.junit.runner.Computer;

import static org.assertj.core.api.Assertions.*;

/* TODO: нужно проверить корректность работы с сессиями */

public class ComputerTest {

    @Test
    public void giveComputerToUnemployedPerson() {
        String FIO = "Иванов Иван Иванович";
        Employee emp = new Employee(FIO, Education.bachelorOf(Education.Speciality.SPECIALITY_SOFTWARE_ENGINEER));
        Computer comp = new Computer(1);

        assertThatThrownBy(() -> comp.startUsingBy(emp)).isInstanceOf(RuntimeException.class);

        assertThatComputer(comp).isFree().hasEmptyReport();
    }

    @Test
    public void giveComputerToEmployee() {
        String FIO = "Иванов Иван Иванович";
        Employee emp = new Employee(FIO, Education.bachelorOf(Education.Speciality.SPECIALITY_SOFTWARE_ENGINEER));
        Department dep = new Department(Generator.generateUniqueName("Отдел тестирования"), 10);
        emp.enrollIn(dep);
        Computer comp = new Computer(1);

        comp.startUsingBy(emp);

        assertThatComputer(comp).isOccupied().hasReportStartingWith("Computer has been assigned to employee " + FIO + " since ");
    }

    @Test
    public void giveSameComputerToEmployee() {
        String FIO = "Иванов Иван Иванович";
        Employee emp = new Employee(FIO, Education.bachelorOf(Education.Speciality.SPECIALITY_SOFTWARE_ENGINEER));
        Department dep = new Department(Generator.generateUniqueName("Отдел тестирования"), 10);
        emp.enrollIn(dep);
        Computer comp = new Computer(1);
        comp.startUsingBy(emp);

        comp.startUsingBy(emp);

        assertThatComputer(comp).isOccupied().hasReportStartingWith("Computer has been assigned to employee " + FIO + " since ");
    }

    @Test
    public void giveTwoComputers() {
        String FIO = "Иванов Иван Иванович";
        Employee emp = new Employee(FIO, Education.bachelorOf(Education.Speciality.SPECIALITY_SOFTWARE_ENGINEER));
        Department dep = new Department(Generator.generateUniqueName("Отдел тестирования"), 10);
        emp.enrollIn(dep);
        Computer comp1 = new Computer(1);
        Computer comp2 = new Computer(2);
        comp1.startUsingBy(emp);

        assertThatThrownBy(() -> comp2.startUsingBy(emp)).isInstanceOf(RuntimeException.class);

        assertThatComputer(comp1).isOccupied();
        assertThatComputer(comp2).isFree().hasEmptyReport();
    }

    @Test
    public void takeComputer() {
        String FIO = "Иванов Иван Иванович";
        Employee emp = new Employee(FIO, Education.bachelorOf(Education.Speciality.SPECIALITY_SOFTWARE_ENGINEER));
        Department dep = new Department(Generator.generateUniqueName("Отдел тестирования"), 10);
        emp.enrollIn(dep);

        Computer comp = new Computer(1);

        comp.startUsingBy(emp);
        comp.stopUsing();

        // TODO {
        assertThatComputer(comp).isFree().hasEmptyReport();
        // } TODO
    }

    @Test
    public void giveOccupiedComputer() {
        String FIO = "Иванов Иван Иванович";
        Employee emp1 = new Employee(FIO, Education.bachelorOf(Education.Speciality.SPECIALITY_SOFTWARE_ENGINEER));
        Employee emp2 = new Employee("Петров Петр Петрович",
                Education.bachelorOf(Education.Speciality.SPECIALITY_SOFTWARE_ENGINEER));
        Department dep = new Department(Generator.generateUniqueName("Отдел тестирования"), 10);
        emp1.enrollIn(dep);
        emp2.enrollIn(dep);
        Computer comp = new Computer(1);
        comp.startUsingBy(emp1);

        assertThatThrownBy(() -> comp.startUsingBy(emp2)).isInstanceOf(RuntimeException.class);

        assertThatComputer(comp).isOccupied().hasReportStartingWith("Computer has been assigned to employee " + FIO + " since ");
    }

    //region DSL

    private static ComputerAssert assertThatComputer(Computer actual) {
        return ComputerAssert.assertThatComputer(actual);
    }

    static class ComputerAssert extends AbstractAssert<ComputerAssert, Computer> {

        ComputerAssert(Computer actual) {
            super(actual, ComputerAssert.class);
        }

        static ComputerAssert assertThatComputer(Computer actual) {
            return new ComputerAssert(actual);
        }

        ComputerAssert isOccupied() {
            isNotNull();
            assertThat(actual.isOccupied()).as("occupied").isTrue();
            return this;
        }

        ComputerAssert isFree() {
            isNotNull();
            assertThat(actual.isOccupied()).as("occupied").isFalse();
            return this;
        }

        ComputerAssert hasReportStartingWith(String prefix) {
            isNotNull();
            String report = actual.makeReport();
            assertThat(report).as("report").startsWith(prefix);
            return this;
        }

        ComputerAssert hasEmptyReport() {
            isNotNull();
            String report = actual.makeReport();
            assertThat(report).as("report").isEmpty();
            return this;
        }
    }
    //endregion
}
