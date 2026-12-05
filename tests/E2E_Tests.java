import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.Test;
import registration.DataLoader;
import registration.Registry;
import registration.WebApp;

import java.net.ServerSocket;
import java.net.URI;
import java.net.http.HttpClient;
import java.net.http.HttpRequest;
import java.net.http.HttpResponse;
import java.nio.file.Path;
import java.time.Duration;
import java.util.regex.Matcher;
import java.util.regex.Pattern;

import static org.junit.jupiter.api.Assertions.*;

/**
 * End-to-end tests through the web interface: real HTTP requests to /add and
 * /drop
 * against a running WebApp. Every test starts a FRESH registry and server, so
 * seat
 * counts never carry over between tests (a rejected attempt can change them,
 * see E2E_06).
 *
 * Run from the project folder (the one that contains the data/ directory).
 * Expected results come from REQUIREMENTS.md and the client answers, not from
 * the code.
 */
public class E2E_Tests {

    private static final String SARA = "440102"; // GPA 3.05, passed IS1310, IS1220, IS1241 ...
    private static final String REEM = "440104";
    private static final String ABDULLAH = "440105"; // has IS1130, does NOT have CS1242 or IS1220

    private Registry registry;
    private HttpClient client;
    private String base;

    @BeforeEach
    void startFreshApplication() throws Exception {
        registry = DataLoader.load(Path.of(System.getProperty("data.dir", "data")));
        int port;
        try (ServerSocket socket = new ServerSocket(0)) {
            port = socket.getLocalPort();
        }
        new WebApp(registry).start(port); // WebApp has no stop(); the console launcher exits the JVM
        base = "http://localhost:" + port;
        client = HttpClient.newBuilder().followRedirects(HttpClient.Redirect.NORMAL).build();
    }

    // ---------------------------------------------------------------- helpers

    private String post(String path, String studentId, String sectionId) throws Exception {
        HttpRequest request = HttpRequest.newBuilder(URI.create(base + path))
                .timeout(Duration.ofSeconds(5))
                .header("Content-Type", "application/x-www-form-urlencoded")
                .POST(HttpRequest.BodyPublishers.ofString("id=" + studentId + "&section=" + sectionId))
                .build();
        return client.send(request, HttpResponse.BodyHandlers.ofString()).body();
    }

    private String add(String studentId, String sectionId) throws Exception {
        return post("/add", studentId, sectionId);
    }

    private String drop(String studentId, String sectionId) throws Exception {
        return post("/drop", studentId, sectionId);
    }

    /** True when the page after the redirect shows the green "ok" notice. */
    private static boolean accepted(String page) {
        return page.contains("<div class='notice ok'>");
    }

    /**
     * The text of the notice box only (the page also contains the word
     * "Prerequisites" in a table header).
     */
    private static String notice(String page) {
        Matcher m = Pattern.compile("<div class='notice (?:ok|error)'>(.*?)</div>", Pattern.DOTALL).matcher(page);
        return m.find() ? m.group(1) : "";
    }

    /** Only the "My schedule" part of the page. */
    private static String mySchedule(String page) {
        int from = page.indexOf("<h2>My schedule</h2>");
        int to = page.indexOf("<h2>Offered sections</h2>");
        return page.substring(from, to);
    }

    // ---------------------------------------------------------------- paths that
    // should work

    @Test
    void E2E_01_Add_ValidSection_AppearsInScheduleWithCredits() throws Exception {
        String page = add(SARA, "IS1476-01");

        assertTrue(accepted(page), "E2E-01: a valid add must be accepted, notice was: " + notice(page));
        assertTrue(mySchedule(page).contains("IS1476-01"), "E2E-01: section must appear in My schedule");
        assertTrue(page.contains("Registered credit hours: 3"), "E2E-01: credit total must show 3");
    }

    @Test
    void E2E_02_AddDropAdd_SameStudent_SeatReturnedAndSectionAddableAgain() throws Exception {
        assertTrue(accepted(add(SARA, "IS1476-01")), "E2E-02: first add");

        String afterDrop = drop(SARA, "IS1476-01");
        assertTrue(accepted(afterDrop), "E2E-02: drop must succeed, notice was: " + notice(afterDrop));
        assertTrue(afterDrop.contains("Nothing registered yet."), "E2E-02: schedule must be empty after drop");
        assertTrue(afterDrop.contains("19 of 30"), "E2E-02: seat must be back (19 of 30 free, R3.3)");

        assertTrue(accepted(add(SARA, "IS1476-01")), "E2E-02: re-adding after the drop must succeed");
    }

    @Test
    void E2E_03_FullSection_SeatFreedByDrop_IsImmediatelyAvailableToNextStudent() throws Exception {
        // IS1476-02 has capacity 30 and 29 taken: exactly one seat left.
        assertTrue(accepted(add(SARA, "IS1476-02")), "E2E-03: Sara takes the last seat");

        String refused = add(REEM, "IS1476-02");
        assertFalse(accepted(refused), "E2E-03: section is full, Reem must be refused (R3.1)");

        assertTrue(accepted(drop(SARA, "IS1476-02")), "E2E-03: Sara drops");

        String retry = add(REEM, "IS1476-02");
        assertTrue(accepted(retry), "E2E-03: freed seat must be available at once (R3.3, client 3.1), notice: "
                + notice(retry));
    }

    // ---------------------------------------------------------------- R4 through
    // the interface

    @Test
    void E2E_04_Add_OverlappingSection_Rejected() throws Exception {
        // IS1382-01 SUN 10:00-10:50 and IS1474-01 SUN 09:30-10:50 genuinely overlap.
        assertTrue(accepted(add(SARA, "IS1382-01")), "E2E-04: first section accepted");

        String page = add(SARA, "IS1474-01");

        assertFalse(accepted(page), "E2E-04: overlapping section must be rejected (R4.1)");
        assertFalse(mySchedule(page).contains("IS1474-01"), "E2E-04: rejected section must not be on the schedule");
    }

    @Test
    void E2E_05_Add_BackToBackSection_Accepted() throws Exception {
        // IS1382-01 ends 10:50 and IS1341-01 starts 10:50 on SUN/TUE/THU: touching, not
        // clashing (R4.2).
        assertTrue(accepted(add(SARA, "IS1382-01")), "E2E-05: first section accepted");

        String page = add(SARA, "IS1341-01");

        assertTrue(accepted(page), "E2E-05: back-to-back sections must be allowed (R4.2), notice was: " + notice(page));
    }

    @Test
    void E2E_06_RejectedAttempt_MustNotChangeSeatCount() throws Exception {
        // IS1474-01: capacity 25, 18 taken. The attempt is rejected for a real overlap
        // (R4.1).
        assertEquals(18, registry.sections.get("IS1474-01").enrolled(), "E2E-06: baseline from sections.txt");
        assertTrue(accepted(add(SARA, "IS1382-01")), "E2E-06: set-up add");

        add(SARA, "IS1474-01"); // rejected

        assertEquals(18, registry.sections.get("IS1474-01").enrolled(),
                "E2E-06: a rejected registration must not take a seat (R3.3 / seat leak)");
    }

    // ---------------------------------------------------------------- R2 and N1
    // through the interface

    @Test
    void E2E_07_Add_SecondPrerequisiteMissing_Rejected() throws Exception {
        // IS1220 needs IS1130 and CS1242. Abdullah has IS1130 only (R2.1: EVERY
        // prerequisite).
        String page = add(ABDULLAH, "IS1220-01");

        assertFalse(accepted(page), "E2E-07: CS1242 is missing, the add must be rejected (R2.1)");
    }

    @Test
    void E2E_08_Rejection_MessageTellsStudentWhatIsMissing() throws Exception {
        // IS1474 needs IS1220, which Abdullah has not completed (single prerequisite:
        // correctly rejected).
        String page = add(ABDULLAH, "IS1474-01");

        assertFalse(accepted(page), "E2E-08: must be rejected (R2.1)");
        String text = notice(page).toLowerCase();
        assertTrue(text.contains("prerequisite") || text.contains("is1220"),
                "E2E-08: N1 requires the message to say which requirement was not met, but the screen shows: '"
                        + notice(page) + "'");
    }
}