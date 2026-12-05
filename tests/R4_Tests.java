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

import static org.junit.jupiter.api.Assertions.*;

/**
 * R4 - Timetable conflicts. Expected results are derived from R4.1 / R4.2 only.
 * Reference slot A = SUN 09:00-09:50.
 */
public class R4_Tests {

    private static boolean clash(String a, String b) {
        return MeetingTime.parse(a).overlaps(MeetingTime.parse(b));
    }

    // ---------------- Equivalence classes ----------------

    @Test
    void R4_01_DifferentDaySameTime_NoConflict() {
        assertFalse(clash("SUN 09:00-09:50", "MON 09:00-09:50"),
                "R4-01: different days never conflict (R4.2)");
    }

    @Test
    void R4_02_SameDay_GapAfter_NoConflict() {
        assertFalse(clash("SUN 09:00-09:50", "SUN 11:00-11:50"),
                "R4-02: same day, clear gap after A");
    }

    @Test
    void R4_03_SameDay_GapBefore_NoConflict() {
        assertFalse(clash("SUN 09:00-09:50", "SUN 07:00-07:50"),
                "R4-03: same day, clear gap before A");
    }

    @Test
    void R4_10_PartialOverlap_Conflict() {
        assertTrue(clash("SUN 09:00-09:50", "SUN 09:40-10:30"),
                "R4-10: partial overlap must conflict");
    }

    @Test
    void R4_11_SecondInsideFirst_Conflict() {
        assertTrue(clash("SUN 09:00-09:50", "SUN 09:10-09:40"),
                "R4-11: B fully inside A must conflict");
    }

    @Test
    void R4_12_SecondContainsFirst_Conflict() {
        assertTrue(clash("SUN 09:00-09:50", "SUN 08:00-10:30"),
                "R4-12: B fully contains A must conflict");
    }

    @Test
    void R4_13_IdenticalSlots_Conflict() {
        assertTrue(clash("SUN 09:00-09:50", "SUN 09:00-09:50"),
                "R4-13: identical slots must conflict");
    }

    // ---------------- Boundary values (both sides + on the edge) ----------------

    @Test
    void R4_04_StartsOneMinuteAfterEnd_NoConflict() {
        assertFalse(clash("SUN 09:00-09:50", "SUN 09:51-10:40"),
                "R4-04: B starts 1 minute after A ends");
    }

    @Test
    void R4_05_StartsExactlyWhenFirstEnds_NoConflict() {
        assertFalse(clash("SUN 09:00-09:50", "SUN 09:50-10:40"),
                "R4-05: touching slots do not conflict (R4.2)");
    }

    @Test
    void R4_06_StartsOneMinuteBeforeEnd_Conflict() {
        assertTrue(clash("SUN 09:00-09:50", "SUN 09:49-10:40"),
                "R4-06: 1 minute of overlap must conflict");
    }

    @Test
    void R4_07_EndsExactlyWhenFirstStarts_NoConflict() {
        assertFalse(clash("SUN 09:00-09:50", "SUN 08:10-09:00"),
                "R4-07: B ends exactly when A starts, no conflict (R4.2)");
    }

    @Test
    void R4_08_EndsOneMinuteBeforeStart_NoConflict() {
        assertFalse(clash("SUN 09:00-09:50", "SUN 08:10-08:59"),
                "R4-08: B ends 1 minute before A starts");
    }

    @Test
    void R4_09_EndsOneMinuteAfterStart_Conflict() {
        assertTrue(clash("SUN 09:00-09:50", "SUN 08:10-09:01"),
                "R4-09: B ends 1 minute after A starts, must conflict");
    }

    // ---------------- hasTimeConflict (lists of meetings) ----------------

    @Test
    void R4_14_ConflictOnlyInSecondSlot_Conflict() {
        List<MeetingTime> scheduled = List.of(
                MeetingTime.parse("SUN 08:00-09:20"), MeetingTime.parse("TUE 08:00-09:20"));
        List<MeetingTime> proposed = List.of(
                MeetingTime.parse("MON 08:00-09:20"), MeetingTime.parse("TUE 09:00-10:00"));
        assertTrue(RegistrationRules.hasTimeConflict(scheduled, proposed),
                "R4-14: a clash on any one slot must be reported");
    }

    @Test
    void R4_15_OnlyTouchingSlotsAcrossLists_NoConflict() {
        List<MeetingTime> scheduled = List.of(
                MeetingTime.parse("SUN 10:00-10:50"), MeetingTime.parse("TUE 10:00-10:50"));
        List<MeetingTime> proposed = List.of(
                MeetingTime.parse("SUN 10:50-11:40"), MeetingTime.parse("TUE 10:50-11:40"));
        assertFalse(RegistrationRules.hasTimeConflict(scheduled, proposed),
                "R4-15: back-to-back sections must be allowed");
    }

    @Test
    void R4_16_EmptySchedule_NoConflict() {
        assertFalse(RegistrationRules.hasTimeConflict(
                List.of(), List.of(MeetingTime.parse("SUN 09:00-09:50"))),
                "R4-16: nothing scheduled, nothing to clash with");
    }

    // ---------------- End to end through Registry.register() ----------------

    private Registry registryWithTwoSections(String firstSlot, String secondSlot) {
        Registry registry = new Registry();
        registry.term = new Term("Test Term", LocalDate.of(2026, 9, 1),
                LocalDate.of(2026, 9, 15), LocalDate.of(2026, 10, 15));
        registry.today = LocalDate.of(2026, 9, 5);

        registry.courses.put("CS9001", new Course("CS9001", "Course One", 3, List.of()));
        registry.courses.put("CS9002", new Course("CS9002", "Course Two", 3, List.of()));
        registry.sections.put("CS9001-01", new Section("CS9001-01", "CS9001", 30,
                List.of(MeetingTime.parse(firstSlot)), 0));
        registry.sections.put("CS9002-01", new Section("CS9002-01", "CS9002", 30,
                List.of(MeetingTime.parse(secondSlot)), 0));
        registry.students.put("999999",
                new Student("999999", "Test Student", 3.0, 60, new LinkedHashMap<>()));
        return registry;
    }

    @Test
    void R4_17_Registry_BackToBackSections_BothAccepted() {
        Registry registry = registryWithTwoSections("SUN 10:00-10:50", "SUN 10:50-11:40");

        assertTrue(registry.register("999999", "CS9001-01").success);
        RegistrationResult second = registry.register("999999", "CS9002-01");

        assertTrue(second.success,
                "R4-17: back-to-back sections must both be accepted, but got: " + second);
    }

    @Test
    void R4_18_Registry_OverlappingSections_SecondRejectedAsTimeConflict() {
        Registry registry = registryWithTwoSections("SUN 10:00-10:50", "SUN 10:40-11:30");

        assertTrue(registry.register("999999", "CS9001-01").success);
        RegistrationResult second = registry.register("999999", "CS9002-01");

        assertFalse(second.success, "R4-18: overlapping sections must be rejected");
        assertEquals("R4-TIME-CONFLICT", second.ruleCode);
    }
}