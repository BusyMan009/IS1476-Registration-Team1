import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertFalse;
import static org.junit.jupiter.api.Assertions.assertTrue;

import java.util.ArrayList;
import java.util.Collections;
import java.util.List;

import org.junit.jupiter.api.DisplayName;
import org.junit.jupiter.api.Nested;
import org.junit.jupiter.api.Test;
import org.junit.jupiter.params.ParameterizedTest;
import org.junit.jupiter.params.provider.CsvSource;

/**
 * Tests for:
 * R4.1 A student may not register in a section whose meeting times conflict
 * with a section already on their schedule.
 * R4.2 Two meeting slots conflict when they fall on the same day and overlap
 * in time. A session that ends at the moment another begins does not
 * conflict with it.
 *
 * Assumptions (adjust if your code differs):
 * - RegistrationRules.hasTimeConflict is a static method.
 * - MeetingTime.parse accepts "DAY HH:mm-HH:mm".
 * - Requires junit-jupiter-api and junit-jupiter-params (JUnit 5).
 */
class MeetingTimeConflictTest {

    private static MeetingTime mt(String text) {
        return MeetingTime.parse(text);
    }

    private static List<MeetingTime> slots(String... texts) {
        List<MeetingTime> list = new ArrayList<>();
        for (String t : texts) {
            list.add(mt(t));
        }
        return list;
    }

    // ------------------------------------------------------------------
    // R4.2: MeetingTime.overlaps
    // ------------------------------------------------------------------
    @Nested
    @DisplayName("R4.2 MeetingTime.overlaps")
    class OverlapsTests {

        @Test
        @DisplayName("identical slots overlap")
        void identicalSlotsOverlap() {
            assertTrue(mt("SUN 09:00-09:50").overlaps(mt("SUN 09:00-09:50")));
        }

        @Test
        @DisplayName("a slot overlaps itself")
        void slotOverlapsItself() {
            MeetingTime a = mt("MON 10:00-11:00");
            assertTrue(a.overlaps(a));
        }

        @Test
        @DisplayName("other starts inside this slot (partial overlap)")
        void otherStartsInside() {
            assertTrue(mt("SUN 09:00-10:00").overlaps(mt("SUN 09:30-10:30")));
        }

        @Test
        @DisplayName("other ends inside this slot (partial overlap)")
        void otherEndsInside() {
            assertTrue(mt("SUN 09:30-10:30").overlaps(mt("SUN 09:00-10:00")));
        }

        @Test
        @DisplayName("one slot fully contains the other")
        void containment() {
            MeetingTime outer = mt("TUE 08:00-12:00");
            MeetingTime inner = mt("TUE 09:00-10:00");
            assertTrue(outer.overlaps(inner));
            assertTrue(inner.overlaps(outer));
        }

        @Test
        @DisplayName("same start, different end overlaps")
        void sameStartDifferentEnd() {
            assertTrue(mt("WED 09:00-09:50").overlaps(mt("WED 09:00-10:40")));
        }

        @Test
        @DisplayName("same end, different start overlaps")
        void sameEndDifferentStart() {
            assertTrue(mt("WED 09:00-10:00").overlaps(mt("WED 09:30-10:00")));
        }

        @Test
        @DisplayName("one-minute overlap is a conflict")
        void oneMinuteOverlap() {
            assertTrue(mt("THU 09:00-10:00").overlaps(mt("THU 09:59-11:00")));
            assertTrue(mt("THU 09:59-11:00").overlaps(mt("THU 09:00-10:00")));
        }

        @Test
        @DisplayName("back-to-back: first ends exactly when second begins -> no overlap")
        void backToBackFirstThenSecond() {
            assertFalse(mt("SUN 09:00-09:50").overlaps(mt("SUN 09:50-10:40")));
        }

        @Test
        @DisplayName("back-to-back: second ends exactly when first begins -> no overlap")
        void backToBackSecondThenFirst() {
            assertFalse(mt("SUN 09:50-10:40").overlaps(mt("SUN 09:00-09:50")));
        }

        @Test
        @DisplayName("one-minute gap -> no overlap")
        void oneMinuteGap() {
            assertFalse(mt("SUN 09:00-09:50").overlaps(mt("SUN 09:51-10:40")));
            assertFalse(mt("SUN 09:51-10:40").overlaps(mt("SUN 09:00-09:50")));
        }

        @Test
        @DisplayName("large gap on same day -> no overlap")
        void largeGap() {
            assertFalse(mt("MON 08:00-09:00").overlaps(mt("MON 15:00-16:00")));
        }

        @Test
        @DisplayName("identical times on different days -> no overlap")
        void sameTimesDifferentDays() {
            assertFalse(mt("SUN 09:00-09:50").overlaps(mt("MON 09:00-09:50")));
            assertFalse(mt("MON 09:00-09:50").overlaps(mt("SUN 09:00-09:50")));
        }

        @Test
        @DisplayName("overlapping times on different days -> no overlap")
        void overlappingTimesDifferentDays() {
            assertFalse(mt("TUE 09:00-11:00").overlaps(mt("THU 10:00-12:00")));
        }

        @Test
        @DisplayName("slots at start and end of day behave correctly")
        void dayBoundaries() {
            assertFalse(mt("FRI 00:00-08:00").overlaps(mt("FRI 08:00-23:59")));
            assertTrue(mt("FRI 00:00-08:01").overlaps(mt("FRI 08:00-23:59")));
        }

        @ParameterizedTest(name = "{0} overlaps {1} == {2}")
        @CsvSource({
                "'SUN 09:00-09:50', 'SUN 09:00-09:50', true",
                "'SUN 09:00-09:50', 'SUN 09:49-10:40', true",
                "'SUN 09:00-09:50', 'SUN 09:50-10:40', false",
                "'SUN 09:00-09:50', 'SUN 08:10-09:00', false",
                "'SUN 09:00-09:50', 'SUN 08:10-09:01', true",
                "'SUN 09:00-09:50', 'MON 09:00-09:50', false",
                "'MON 10:00-12:00', 'MON 10:30-11:00', true",
                "'MON 10:00-12:00', 'MON 12:00-13:00', false"
        })
        void overlapTable(String a, String b, boolean expected) {
            assertEquals(expected, mt(a).overlaps(mt(b)));
        }

        @ParameterizedTest(name = "symmetry: {0} vs {1}")
        @CsvSource({
                "'SUN 09:00-09:50', 'SUN 09:30-10:30'",
                "'SUN 09:00-09:50', 'SUN 09:50-10:40'",
                "'SUN 09:00-09:50', 'MON 09:00-09:50'",
                "'TUE 08:00-12:00', 'TUE 09:00-10:00'",
                "'TUE 08:00-09:00', 'TUE 13:00-14:00'"
        })
        void overlapIsSymmetric(String a, String b) {
            assertEquals(mt(a).overlaps(mt(b)), mt(b).overlaps(mt(a)));
        }
    }

    // ------------------------------------------------------------------
    // R4.1 / R4.2: RegistrationRules.hasTimeConflict
    // ------------------------------------------------------------------
    @Nested
    @DisplayName("R4.1 RegistrationRules.hasTimeConflict")
    class HasTimeConflictTests {

        @Test
        @DisplayName("empty schedule never conflicts")
        void emptySchedule() {
            assertFalse(RegistrationRules.hasTimeConflict(
                    Collections.<MeetingTime>emptyList(),
                    slots("SUN 09:00-09:50")));
        }

        @Test
        @DisplayName("proposed section with no meeting times never conflicts")
        void emptyProposed() {
            assertFalse(RegistrationRules.hasTimeConflict(
                    slots("SUN 09:00-09:50"),
                    Collections.<MeetingTime>emptyList()));
        }

        @Test
        @DisplayName("both lists empty -> no conflict")
        void bothEmpty() {
            assertFalse(RegistrationRules.hasTimeConflict(
                    Collections.<MeetingTime>emptyList(),
                    Collections.<MeetingTime>emptyList()));
        }

        @Test
        @DisplayName("identical single slot conflicts")
        void identicalSlot() {
            assertTrue(RegistrationRules.hasTimeConflict(
                    slots("SUN 09:00-09:50"),
                    slots("SUN 09:00-09:50")));
        }

        @Test
        @DisplayName("partial overlap on same day conflicts")
        void partialOverlap() {
            assertTrue(RegistrationRules.hasTimeConflict(
                    slots("MON 10:00-11:00"),
                    slots("MON 10:30-11:30")));
        }

        @Test
        @DisplayName("proposed slot fully inside scheduled slot conflicts")
        void proposedInsideScheduled() {
            assertTrue(RegistrationRules.hasTimeConflict(
                    slots("MON 09:00-12:00"),
                    slots("MON 10:00-11:00")));
        }

        @Test
        @DisplayName("scheduled slot fully inside proposed slot conflicts")
        void scheduledInsideProposed() {
            assertTrue(RegistrationRules.hasTimeConflict(
                    slots("MON 10:00-11:00"),
                    slots("MON 09:00-12:00")));
        }

        @Test
        @DisplayName("back-to-back (proposed begins when scheduled ends) is allowed")
        void backToBackProposedAfter() {
            assertFalse(RegistrationRules.hasTimeConflict(
                    slots("SUN 09:00-09:50"),
                    slots("SUN 09:50-10:40")));
        }

        @Test
        @DisplayName("back-to-back (proposed ends when scheduled begins) is allowed")
        void backToBackProposedBefore() {
            assertFalse(RegistrationRules.hasTimeConflict(
                    slots("SUN 09:50-10:40"),
                    slots("SUN 09:00-09:50")));
        }

        @Test
        @DisplayName("same time on different days is allowed")
        void differentDays() {
            assertFalse(RegistrationRules.hasTimeConflict(
                    slots("SUN 09:00-09:50"),
                    slots("MON 09:00-09:50")));
        }

        @Test
        @DisplayName("same day with a gap is allowed")
        void sameDayGap() {
            assertFalse(RegistrationRules.hasTimeConflict(
                    slots("SUN 09:00-09:50"),
                    slots("SUN 13:00-13:50")));
        }

        @Test
        @DisplayName("conflict is found with a later scheduled slot, not only the first")
        void conflictWithLastScheduledSlot() {
            assertTrue(RegistrationRules.hasTimeConflict(
                    slots("MON 08:00-08:50", "TUE 08:00-08:50", "WED 14:00-15:00"),
                    slots("WED 14:30-15:30")));
        }

        @Test
        @DisplayName("conflict is found with a later proposed slot, not only the first")
        void conflictWithLastProposedSlot() {
            assertTrue(RegistrationRules.hasTimeConflict(
                    slots("WED 14:00-15:00"),
                    slots("MON 08:00-08:50", "TUE 08:00-08:50", "WED 14:30-15:30")));
        }

        @Test
        @DisplayName("multi-day section: only one of several slots conflicts -> conflict")
        void onlyOneSlotConflicts() {
            assertTrue(RegistrationRules.hasTimeConflict(
                    slots("MON 09:00-09:50", "WED 09:00-09:50", "FRI 09:00-09:50"),
                    slots("MON 11:00-11:50", "WED 09:30-10:20", "FRI 11:00-11:50")));
        }

        @Test
        @DisplayName("multi-day sections with no overlapping slots -> no conflict")
        void multiDayNoConflict() {
            assertFalse(RegistrationRules.hasTimeConflict(
                    slots("MON 09:00-09:50", "WED 09:00-09:50", "FRI 09:00-09:50"),
                    slots("MON 09:50-10:40", "WED 10:00-10:50", "TUE 09:00-09:50")));
        }

        @Test
        @DisplayName("same weekdays, different times -> no conflict")
        void sameDaysDifferentTimes() {
            assertFalse(RegistrationRules.hasTimeConflict(
                    slots("MON 09:00-09:50", "WED 09:00-09:50"),
                    slots("MON 13:00-13:50", "WED 13:00-13:50")));
        }

        @Test
        @DisplayName("conflict check is symmetric in scheduled/proposed")
        void symmetric() {
            List<MeetingTime> a = slots("MON 09:00-10:00", "WED 09:00-10:00");
            List<MeetingTime> b = slots("TUE 09:00-10:00", "WED 09:30-10:30");
            assertEquals(
                    RegistrationRules.hasTimeConflict(a, b),
                    RegistrationRules.hasTimeConflict(b, a));
            assertTrue(RegistrationRules.hasTimeConflict(a, b));
        }

        @Test
        @DisplayName("input lists are not modified")
        void inputsNotModified() {
            List<MeetingTime> scheduled = slots("MON 09:00-10:00", "WED 09:00-10:00");
            List<MeetingTime> proposed = slots("MON 09:30-10:30");
            List<MeetingTime> scheduledCopy = new ArrayList<>(scheduled);
            List<MeetingTime> proposedCopy = new ArrayList<>(proposed);

            RegistrationRules.hasTimeConflict(scheduled, proposed);

            assertEquals(scheduledCopy, scheduled);
            assertEquals(proposedCopy, proposed);
        }

        @Test
        @DisplayName("repeated calls give the same answer")
        void repeatable() {
            List<MeetingTime> scheduled = slots("MON 09:00-10:00");
            List<MeetingTime> proposed = slots("MON 09:30-10:30");
            assertTrue(RegistrationRules.hasTimeConflict(scheduled, proposed));
            assertTrue(RegistrationRules.hasTimeConflict(scheduled, proposed));
        }
    }
}