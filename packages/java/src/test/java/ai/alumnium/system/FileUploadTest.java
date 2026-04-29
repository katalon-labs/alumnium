package ai.alumnium.system;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertInstanceOf;
import static org.junit.jupiter.api.Assertions.assertTrue;

import java.io.IOException;
import java.nio.file.Files;
import java.nio.file.Path;
import java.util.List;
import java.util.UUID;

import org.junit.jupiter.api.AfterEach;
import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.Tag;
import org.junit.jupiter.api.Test;

/**
 * Port of {@code fileUpload.test.ts}. Exercises {@code UploadTool} (in the driver's default
 * tool set) — single-file and multi-file uploads.
 */
@Tag("system")
class FileUploadTest extends SystemTestBase {

    private Path testFile1;
    private Path testFile2;

    @BeforeEach
    void createFixtures() throws IOException {
        Path tmp = Path.of(System.getProperty("java.io.tmpdir"));
        testFile1 = tmp.resolve(UUID.randomUUID() + ".txt");
        testFile2 = tmp.resolve(UUID.randomUUID() + ".txt");
        Files.writeString(testFile1, "Test content 1");
        Files.writeString(testFile2, "Test content 2");
    }

    @AfterEach
    void deleteFixtures() {
        try { Files.deleteIfExists(testFile1); } catch (IOException ignored) {}
        try { Files.deleteIfExists(testFile2); } catch (IOException ignored) {}
    }

    @Test
    void singleFileUpload() {
        var al = setupAlumni();
        navigate("https://the-internet.herokuapp.com/upload");

        al.doAction("upload '" + testFile1.toAbsolutePath() + "'");
        al.doAction("click on 'Upload' button");

        assertEquals("File Uploaded!", al.get("heading"));
        pass();
    }

    @Test
    void multipleFileUpload() {
        var al = setupAlumni();
        navigate("multiple_file_upload.html");

        al.doAction(
            "upload files '" + testFile1.toAbsolutePath() + "', '" + testFile2.toAbsolutePath() + "'");
        al.doAction("click 'Upload Files' button");

        Object message = al.get("success message");
        assertInstanceOf(String.class, message);
        assertTrue(((String) message).contains("Upload Successful"),
            "expected success marker; got: " + message);

        Object uploadedFiles = al.get("uploaded files names");
        assertEquals(
            List.of(testFile1.getFileName().toString(), testFile2.getFileName().toString()),
            uploadedFiles);

        pass();
    }
}
