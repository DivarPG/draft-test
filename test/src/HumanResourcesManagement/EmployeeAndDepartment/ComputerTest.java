package HumanResourcesManagement.EmployeeAndDepartment;

import HumanResourcesManagement.Education;
import HumanResourcesManagement.Generator;
import org.junit.Assert;
import org.junit.jupiter.api.Assertions;
import org.junit.jupiter.api.Test;
import org.assertj.core.api.Assertions.*;

import static org.assertj.core.api.Assertions.assertThat;

/* TODO: нужно проверить корректность работы с сессиями */
public class ComputerTest {


    @Test
    public void giveComputerToUnemployedPerson() {
        String FIO = "Иванов Иван Иванович";
        Employee emp = new Employee(FIO, Education.bachelorOf(Education.Speciality.SPECIALITY_SOFTWARE_ENGINEER));

        Computer comp = new Computer(1);

        Assertions.assertThrows(RuntimeException.class, () ->
            comp.startUsingBy(emp)
        );

        String report = comp.makeReport();

        assertThat(emp.getComputer()).isNull();
        assertThat(comp.isOccupied()).isFalse();
        assertThat(report).isBlank();
    }

    @Test
    public void giveComputerToEmployee() {
        String FIO = "Иванов Иван Иванович";
        Employee emp = new Employee(FIO, Education.bachelorOf(Education.Speciality.SPECIALITY_SOFTWARE_ENGINEER));
        Department dep = new Department(Generator.generateUniqueName("Отдел тестирования"), 10);
        emp.enrollIn(dep);

        Computer comp = new Computer(1);

        comp.startUsingBy(emp);

        String report = comp.makeReport();

        assertThat(emp.getComputer()).isEqualTo(comp);
        assertThat(comp.isOccupied()).isTrue();
        assertThat(report).startsWith("Computer has been assigned to employee " + FIO + " since ");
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

        String report = comp.makeReport();

        assertThat(emp.getComputer()).isEqualTo(comp);
        assertThat(comp.isOccupied()).isTrue();
        assertThat(report).startsWith("Computer has been assigned to employee " + FIO + " since ");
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
        Assert.assertThrows(RuntimeException.class, () -> comp2.startUsingBy(emp) );
        String report = comp2.makeReport();

        assertThat(emp.getComputer()).isEqualTo(comp1);
        assertThat(comp1.isOccupied()).isTrue();
        assertThat(comp2.isOccupied()).isFalse();
        assertThat(report).isEmpty();
    }

    @Test
    public void takeComputer() {
        Employee emp = new Employee("Иванов Иван Иванович",
                Education.bachelorOf(Education.Speciality.SPECIALITY_SOFTWARE_ENGINEER));
        Department dep = new Department(Generator.generateUniqueName("Отдел тестирования"), 10);
        emp.enrollIn(dep);

        Computer comp = new Computer(1);

        comp.startUsingBy(emp);
        comp.stopUsing();
        String report = comp.makeReport();

        assertThat(emp.getComputer()).isNull();
        assertThat(comp.isOccupied()).isFalse();
        // TODO {
        assertThat(report).isEmpty();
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
        Assert.assertThrows(RuntimeException.class, () -> comp.startUsingBy(emp2));
        String report = comp.makeReport();

        assertThat(emp1.getComputer()).isEqualTo(comp);
        assertThat(emp2.getComputer()).isNull();
        assertThat(comp.isOccupied()).isTrue();
        assertThat(report).startsWith("Computer has been assigned to employee " + FIO + " since ");
    }
}
