import org.junit.jupiter.api.Test;
import registration.Course;
import registration.MeetingTime;
import registration.RegistrationResult;
import registration.RegistrationRules;
import registration.Registry;
import registration.Section;
import registration.Student;
import registration.Term;

import java.time.LocalDate;
import java.util.LinkedHashMap;
import java.util.List;
import java.util.Map;

import static org.junit.jupiter.api.Assertions.*;

public class R1_R6_Tests {

    private Student studentWith(Map<String, String> completed, double gpa, int creditsCompleted) {
        return new Student("445014889", "Saeed Majdi Abdan", gpa, creditsCompleted, completed);
    }

    // =========================================================
    // R1: Credit-Hour Load (EP & 3-Value BVA: Inside / On / Out)
    // =========================================================

    @Test
    void R1_01_RegularStudent_17Credits_InsideBoundary_Accepted() {
        Student student = studentWith(new LinkedHashMap<>(), 3.00, 90);
        int limit = RegistrationRules.maxCreditsFor(student);
        assertFalse(RegistrationRules.exceedsCreditLimit(14, 3, limit),
                "R1-01 Failed: 17 credits (inside 18 limit) should be accepted");
    }

    @Test
    void R1_02_RegularStudent_18Credits_OnBoundary_Accepted() {
        Student student = studentWith(new LinkedHashMap<>(), 3.00, 90);
        int limit = RegistrationRules.maxCreditsFor(student);
        assertFalse(RegistrationRules.exceedsCreditLimit(15, 3, limit),
                "R1-02 Failed: 18 credits (on 18 limit) should be accepted");
    }

    @Test
    void R1_03_RegularStudent_19Credits_OutsideBoundary_Rejected() {
        Student student = studentWith(new LinkedHashMap<>(), 3.00, 90);
        int limit = RegistrationRules.maxCreditsFor(student);
        assertTrue(RegistrationRules.exceedsCreditLimit(16, 3, limit),
                "R1-03 Failed: 19 credits (outside 18 limit) should be rejected");
    }

    @Test
    void R1_04_GpaBoundary_1_99_InsideWarning_GetsLimit12() {
        Student student = studentWith(new LinkedHashMap<>(), 1.99, 60);
        assertEquals(12, RegistrationRules.maxCreditsFor(student),
                "R1-04 Failed: GPA 1.99 should trigger academic warning (limit 12)");
    }

    @Test
    void R1_05_GpaBoundary_2_00_OnThreshold_GetsLimit18() {
        Student student = studentWith(new LinkedHashMap<>(), 2.00, 60);
        assertEquals(18, RegistrationRules.maxCreditsFor(student),
                "R1-05 Failed: GPA 2.00 is not below 2.00, limit should be 18");
    }

    @Test
    void R1_06_GpaBoundary_2_01_OutsideWarning_GetsLimit18() {
        Student student = studentWith(new LinkedHashMap<>(), 2.01, 60);
        assertEquals(18, RegistrationRules.maxCreditsFor(student),
                "R1-06 Failed: GPA 2.01 should get regular limit 18");
    }

    @Test
    void R1_07_WarningStudent_11Credits_InsideBoundary_Accepted() {
        Student student = studentWith(new LinkedHashMap<>(), 1.80, 60);
        int limit = RegistrationRules.maxCreditsFor(student);
        assertFalse(RegistrationRules.exceedsCreditLimit(8, 3, limit),
                "R1-07 Failed: 11 credits (inside 12 limit) should be accepted");
    }

    @Test
    void R1_08_WarningStudent_12Credits_OnBoundary_Accepted() {
        Student student = studentWith(new LinkedHashMap<>(), 1.80, 60);
        int limit = RegistrationRules.maxCreditsFor(student);
        assertFalse(RegistrationRules.exceedsCreditLimit(9, 3, limit),
                "R1-08 Failed: 12 credits (on 12 limit) should be accepted");
    }

    @Test
    void R1_09_WarningStudent_13Credits_OutsideBoundary_Rejected() {
        Student student = studentWith(new LinkedHashMap<>(), 1.80, 60);
        int limit = RegistrationRules.maxCreditsFor(student);
        assertTrue(RegistrationRules.exceedsCreditLimit(10, 3, limit),
                "R1-09 Failed: 13 credits (outside 12 limit) should be rejected");
    }

    @Test
    void R1_10_NotGraduating_112CreditsCompleted_OutsideBoundary_GetsLimit18() {
        Student student = studentWith(new LinkedHashMap<>(), 3.00, 112); // 22 remaining
        assertEquals(18, RegistrationRules.maxCreditsFor(student),
                "R1-10 Failed: 112 completed credits (22 remaining) should get limit 18");
    }

    @Test
    void R1_11_Graduating_113CreditsCompleted_OnBoundary_GetsLimit21() {
        Student student = studentWith(new LinkedHashMap<>(), 3.00, 113); // 21 remaining
        assertEquals(21, RegistrationRules.maxCreditsFor(student),
                "R1-11 Failed: 113 completed credits (21 remaining) should get limit 21");
    }

    @Test
    void R1_12_Graduating_114CreditsCompleted_InsideBoundary_GetsLimit21() {
        Student student = studentWith(new LinkedHashMap<>(), 3.00, 114); // 20 remaining
        assertEquals(21, RegistrationRules.maxCreditsFor(student),
                "R1-12 Failed: 114 completed credits (20 remaining) should get limit 21");
    }

    @Test
    void R1_13_GraduatingStudent_20Credits_InsideBoundary_Accepted() {
        Student student = studentWith(new LinkedHashMap<>(), 3.00, 115);
        int limit = RegistrationRules.maxCreditsFor(student);
        assertFalse(RegistrationRules.exceedsCreditLimit(17, 3, limit),
                "R1-13 Failed: 20 credits (inside 21 limit) should be accepted");
    }

    @Test
    void R1_14_GraduatingStudent_21Credits_OnBoundary_Accepted() {
        Student student = studentWith(new LinkedHashMap<>(), 3.00, 115);
        int limit = RegistrationRules.maxCreditsFor(student);
        assertFalse(RegistrationRules.exceedsCreditLimit(18, 3, limit),
                "R1-14 Failed: 21 credits (on 21 limit) should be accepted");
    }

    @Test
    void R1_15_GraduatingStudent_22Credits_OutsideBoundary_Rejected() {
        Student student = studentWith(new LinkedHashMap<>(), 3.00, 115);
        int limit = RegistrationRules.maxCreditsFor(student);
        assertTrue(RegistrationRules.exceedsCreditLimit(19, 3, limit),
                "R1-15 Failed: 22 credits (outside 21 limit) should be rejected");
    }

    @Test
    void R1_16_WarningAndGraduating_WarningWins_GetsLimit12() {
        Student student = studentWith(new LinkedHashMap<>(), 1.80, 115);
        assertEquals(12, RegistrationRules.maxCreditsFor(student),
                "R1-16 Failed: Academic warning (R1.2) must win over graduating limit (R1.3) -> 12 credits");
    }

    // =========================================================
    // R6: Repeating a Course (R6.1 & R6.2)
    // =========================================================

    @Test
    void R6_01_CourseNeverTaken_Allowed() {
        Student student = studentWith(new LinkedHashMap<>(), 3.00, 60);
        assertFalse(RegistrationRules.isRepeatBlocked(student, "IS1476"),
                "R6-01 Failed: Course never taken before should be allowed");
    }

    @Test
    void R6_02_CourseFailedWithF_Allowed() {
        Map<String, String> history = Map.of("IS1476", "F");
        Student student = studentWith(history, 2.50, 60);
        assertFalse(RegistrationRules.isRepeatBlocked(student, "IS1476"),
                "R6-02 Failed: Failed course (F) should be allowed to repeat");
    }

    @Test
    void R6_03_CoursePassedWithD_AllowedToImprove() {
        Map<String, String> history = Map.of("IS1476", "D");
        Student student = studentWith(history, 2.50, 60);
        assertFalse(RegistrationRules.isRepeatBlocked(student, "IS1476"),
                "R6-03 Failed: Course passed with D should be allowed to repeat (R6.2)");
    }

    @Test
    void R6_04_CoursePassedWithDPlus_BoundaryInsideAllowed_Allowed() {
        Map<String, String> history = Map.of("IS1476", "D+");
        Student student = studentWith(history, 2.50, 60);
        assertFalse(RegistrationRules.isRepeatBlocked(student, "IS1476"),
                "R6-04 Failed: Course passed with D+ should be allowed to repeat (R6.2)");
    }

    @Test
    void R6_05_CoursePassedWithC_BoundaryEdge_Blocked() {
        Map<String, String> history = Map.of("IS1476", "C");
        Student student = studentWith(history, 2.50, 60);
        assertTrue(RegistrationRules.isRepeatBlocked(student, "IS1476"),
                "R6-05 Failed: Course passed with C must be blocked from repeating (R6.1)");
    }

    @Test
    void R6_06_CoursePassedWithCPlus_BoundaryJustOutside_Blocked() {
        Map<String, String> history = Map.of("IS1476", "C+");
        Student student = studentWith(history, 2.50, 60);
        assertTrue(RegistrationRules.isRepeatBlocked(student, "IS1476"),
                "R6-06 Failed: Course passed with C+ must be blocked from repeating (R6.1)");
    }

    @Test
    void R6_07_CoursePassedWithA_Blocked() {
        Map<String, String> history = Map.of("IS1476", "A");
        Student student = studentWith(history, 3.80, 60);
        assertTrue(RegistrationRules.isRepeatBlocked(student, "IS1476"),
                "R6-07 Failed: Course passed with A must be blocked from repeating (R6.1)");
    }

    @Test
    void R6_08_RegistryRegister_BlocksRepeatForGradeC() {
        Registry registry = new Registry();
        registry.term = new Term("2026-1", LocalDate.of(2026, 9, 1),
                LocalDate.of(2026, 9, 15), LocalDate.of(2026, 10, 15));
        registry.today = LocalDate.of(2026, 9, 5);

        registry.courses.put("IS1476", new Course("IS1476", "Software Quality", 3, List.of()));
        registry.sections.put("IS1476-01", new Section("IS1476-01", "IS1476", 30,
                List.of(MeetingTime.parse("SUN 08:00-09:20")), 5));
        registry.students.put("445014889", studentWith(Map.of("IS1476", "C"), 3.00, 90));

        RegistrationResult result = registry.register("445014889", "IS1476-01");
        assertFalse(result.success, "R6-08 Failed: Registry should reject repeating a C-grade course");
        assertEquals("R6-REPEAT", result.ruleCode);
    }
}