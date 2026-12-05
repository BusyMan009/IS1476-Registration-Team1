import org.junit.jupiter.api.Test;
import registration.Course;
import registration.RegistrationResult;
import registration.RegistrationRules;
import registration.Registry;
import registration.Section;
import registration.MeetingTime;
import registration.Student;
import registration.Term;

import java.time.LocalDate;
import java.util.LinkedHashMap;
import java.util.List;
import java.util.Map;

import static org.junit.jupiter.api.Assertions.*;

/**
 * R2 - Prerequisites. Expected results come from R2.1 / R2.2 and the client
 * answers 2.1-2.3 (grade scale A, A-, B+, B, C+, C, D; D or better passes).
 * NOTE: grade F is not in the seed data. It is used here as added test data.
 */
public class R2_Tests {

    private static Student studentWith(Map<String, String> completed) {
        return new Student("999999", "Test Student", 3.0, 60, completed);
    }

    private static Map<String, String> history(String... pairs) {
        Map<String, String> m = new LinkedHashMap<>();
        for (int i = 0; i < pairs.length; i += 2) {
            m.put(pairs[i], pairs[i + 1]);
        }
        return m;
    }

    private static final Course NO_PREREQ = new Course("IS1130", "Requirements Engineering", 3, List.of());
    private static final Course ONE_PREREQ = new Course("IS1241", "Project Management", 3, List.of("IS1235"));
    private static final Course TWO_PREREQS = new Course("IS1220", "Introduction to Databases", 4,
            List.of("IS1130", "CS1242"));
    private static final Course THREE_PREREQS = new Course("IS1480", "Graduation Project 1", 3,
            List.of("IS1241", "IS1290", "IS1337"));

    // ---------------- Equivalence classes: number of prerequisites
    // ----------------

    @Test
    void R2_01_NoPrerequisites_Allowed() {
        assertTrue(RegistrationRules.hasSatisfiedPrerequisites(studentWith(history()), NO_PREREQ),
                "R2-01: a course with no prerequisites is open to everyone");
    }

    @Test
    void R2_02_OnePrerequisite_Passed_Allowed() {
        assertTrue(RegistrationRules.hasSatisfiedPrerequisites(
                studentWith(history("IS1235", "B")), ONE_PREREQ),
                "R2-02: the only prerequisite passed with B");
    }

    @Test
    void R2_03_OnePrerequisite_NotTaken_Refused() {
        assertFalse(RegistrationRules.hasSatisfiedPrerequisites(
                studentWith(history()), ONE_PREREQ),
                "R2-03: the only prerequisite was never taken");
    }

    // ---------------- Boundary values on the grade (pass mark = D)
    // ----------------

    @Test
    void R2_04_GradeD_LowestPass_Allowed() {
        assertTrue(RegistrationRules.hasSatisfiedPrerequisites(
                studentWith(history("IS1235", "D")), ONE_PREREQ),
                "R2-04: D is the lowest passing grade (R2.2)");
    }

    @Test
    void R2_05_GradeCPlus_OneStepAboveD_Allowed() {
        assertTrue(RegistrationRules.hasSatisfiedPrerequisites(
                studentWith(history("IS1235", "C+")), ONE_PREREQ),
                "R2-05: C+ is above the pass mark");
    }

    @Test
    void R2_06_GradeA_TopOfScale_Allowed() {
        assertTrue(RegistrationRules.hasSatisfiedPrerequisites(
                studentWith(history("IS1235", "A")), ONE_PREREQ),
                "R2-06: A is the highest grade");
    }

    @Test
    void R2_07_GradeF_BelowPassMark_Refused() {
        assertFalse(RegistrationRules.hasSatisfiedPrerequisites(
                studentWith(history("IS1235", "F")), ONE_PREREQ),
                "R2-07: F (added test data) is below D, so not a pass");
    }

    // ---------------- Multiple prerequisites: every one must be completed
    // ----------------

    @Test
    void R2_08_TwoPrerequisites_BothPassed_Allowed() {
        assertTrue(RegistrationRules.hasSatisfiedPrerequisites(
                studentWith(history("IS1130", "B", "CS1242", "C")), TWO_PREREQS),
                "R2-08: both prerequisites passed");
    }

    @Test
    void R2_09_TwoPrerequisites_FirstMissing_Refused() {
        assertFalse(RegistrationRules.hasSatisfiedPrerequisites(
                studentWith(history("CS1242", "A")), TWO_PREREQS),
                "R2-09: IS1130 missing, CS1242 passed");
    }

    @Test
    void R2_10_TwoPrerequisites_SecondMissing_Refused() {
        assertFalse(RegistrationRules.hasSatisfiedPrerequisites(
                studentWith(history("IS1130", "A")), TWO_PREREQS),
                "R2-10: IS1130 passed, CS1242 missing; R2.1 requires EVERY prerequisite");
    }

    @Test
    void R2_11_TwoPrerequisites_BothMissing_Refused() {
        assertFalse(RegistrationRules.hasSatisfiedPrerequisites(
                studentWith(history()), TWO_PREREQS),
                "R2-11: neither prerequisite taken");
    }

    @Test
    void R2_12_TwoPrerequisites_FirstPassedSecondGradeF_Refused() {
        assertFalse(RegistrationRules.hasSatisfiedPrerequisites(
                studentWith(history("IS1130", "A", "CS1242", "F")), TWO_PREREQS),
                "R2-12: second prerequisite failed (F, added test data)");
    }

    @Test
    void R2_13_TwoPrerequisites_SecondOnPassMarkD_Allowed() {
        assertTrue(RegistrationRules.hasSatisfiedPrerequisites(
                studentWith(history("IS1130", "A", "CS1242", "D")), TWO_PREREQS),
                "R2-13: second prerequisite on the boundary grade D");
    }

    @Test
    void R2_14_ThreePrerequisites_LastMissing_Refused() {
        assertFalse(RegistrationRules.hasSatisfiedPrerequisites(
                studentWith(history("IS1241", "B", "IS1290", "A")), THREE_PREREQS),
                "R2-14: IS1337 (the third prerequisite) is missing");
    }

    @Test
    void R2_15_ThreePrerequisites_AllPassed_Allowed() {
        assertTrue(RegistrationRules.hasSatisfiedPrerequisites(
                studentWith(history("IS1241", "B", "IS1290", "A", "IS1337", "D")), THREE_PREREQS),
                "R2-15: all three prerequisites passed");
    }

    // ---------------- N1: the rejection must say what is missing ----------------

    @Test
    void R2_16_MissingList_NamesOnlyTheMissingPrerequisite() {
        String missing = RegistrationRules.missingPrerequisites(
                studentWith(history("IS1130", "B")), TWO_PREREQS);
        assertTrue(missing.contains("CS1242"), "R2-16: must name CS1242");
        assertFalse(missing.contains("IS1130"), "R2-16: must not name a prerequisite already passed");
    }

    @Test
    void R2_17_MissingList_NamesBothWhenBothMissing() {
        String missing = RegistrationRules.missingPrerequisites(studentWith(history()), TWO_PREREQS);
        assertTrue(missing.contains("IS1130") && missing.contains("CS1242"),
                "R2-17: must name both missing prerequisites, got: " + missing);
    }

    // ---------------- End to end through Registry.register() ----------------

    private Registry registryFor(Map<String, String> completed) {
        Registry registry = new Registry();
        registry.term = new Term("Test Term", LocalDate.of(2026, 9, 1),
                LocalDate.of(2026, 9, 15), LocalDate.of(2026, 10, 15));
        registry.today = LocalDate.of(2026, 9, 5);

        registry.courses.put("IS1130", new Course("IS1130", "Requirements Engineering", 3, List.of()));
        registry.courses.put("CS1242", new Course("CS1242", "Data Structures", 4, List.of()));
        registry.courses.put("IS1220", TWO_PREREQS);
        registry.sections.put("IS1220-01", new Section("IS1220-01", "IS1220", 30,
                List.of(MeetingTime.parse("MON 14:30-16:20")), 0));
        registry.students.put("999999", studentWith(completed));
        return registry;
    }

    @Test
    void R2_18_Registry_BothPrerequisitesPassed_Registered() {
        Registry registry = registryFor(history("IS1130", "B", "CS1242", "C"));
        RegistrationResult result = registry.register("999999", "IS1220-01");
        assertTrue(result.success, "R2-18: should be accepted, but got: " + result);
    }

    @Test
    void R2_19_Registry_FirstPrerequisiteMissing_RejectedAsPrerequisite() {
        Registry registry = registryFor(history("CS1242", "B"));
        RegistrationResult result = registry.register("999999", "IS1220-01");
        assertFalse(result.success, "R2-19: IS1130 missing, must be rejected");
        assertEquals("R2-PREREQUISITE", result.ruleCode);
    }

    @Test
    void R2_20_Registry_SecondPrerequisiteMissing_RejectedAsPrerequisite() {
        Registry registry = registryFor(history("IS1130", "B"));
        RegistrationResult result = registry.register("999999", "IS1220-01");
        assertFalse(result.success, "R2-20: CS1242 missing, must be rejected, but got: " + result);
        assertEquals("R2-PREREQUISITE", result.ruleCode);
        assertTrue(result.message.contains("CS1242"), "R2-20: message must name CS1242 (N1)");
    }
}