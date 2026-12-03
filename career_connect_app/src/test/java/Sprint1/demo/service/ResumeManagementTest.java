package Sprint1.demo.service;

import Sprint1.demo.controller.ResumeController;
import Sprint1.demo.model.Resume;
import Sprint1.demo.model.User;
import Sprint1.demo.repository.ResumeRepository;
import Sprint1.demo.repository.UserRepository;

import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.Test;
import org.mockito.ArgumentCaptor;

import org.springframework.http.HttpHeaders;
import org.springframework.http.HttpStatus;
import org.springframework.mock.web.MockMultipartFile;
import org.springframework.mock.web.MockHttpSession;
import org.springframework.web.server.ResponseStatusException;
import org.springframework.web.servlet.mvc.support.RedirectAttributesModelMap;

import java.io.ByteArrayOutputStream;
import java.io.IOException;
import java.nio.charset.StandardCharsets;
import java.util.List;
import java.util.Optional;
import java.util.zip.ZipEntry;
import java.util.zip.ZipOutputStream;

import static org.junit.jupiter.api.Assertions.*;
import static org.mockito.Mockito.*;

class ResumeManagementTest {

    private static final String EMAIL =
            "seeker@example.com";

    private static final byte[] PDF =
            "%PDF-1.7\nTest fixture"
            .getBytes(StandardCharsets.US_ASCII);

    private static final String DOCX_TYPE =
            "application/vnd.openxmlformats-officedocument"
            + ".wordprocessingml.document";

    private User user;

    private UserRepository users;
    private ResumeRepository resumes;
    private ResumeService service;

    @BeforeEach
    void setUp() {

        users = mock(UserRepository.class);

        resumes = mock(ResumeRepository.class);

        service = new ResumeService(resumes, users);

        user = new User();

        user.setId(2L);
        user.setEmail(EMAIL);

        when(users.findByEmail(EMAIL))
                .thenReturn(Optional.of(user));
    }

    // Helper method: Create test PDF

    private MockMultipartFile pdf() {

        return new MockMultipartFile(
                "resumeFile",
                "resume.pdf",
                "application/pdf",
                PDF);
    }

    // Helper method: Create owned resume

    private Resume ownedResume() {

        Resume resume = new Resume(
                user,
                "resume.pdf",
                "application/pdf",
                PDF);

        when(resumes.findByIdAndUser_IdAndDeletedFalse(10L, 2L))
                .thenReturn(Optional.of(resume));

        return resume;
    }

    // Helper method: Capture saved resume

    private Resume captureSavedResume() {

        ArgumentCaptor<Resume> captor =
                ArgumentCaptor.forClass(Resume.class);

        verify(resumes).save(captor.capture());

        return captor.getValue();
    }

    // TEST 1: Upload PDF successfully

    @Test
    void uploadsPdfAndStoresBytesAndOwner() {

        service.upload(EMAIL, pdf());

        Resume saved = captureSavedResume();

        assertSame(user, saved.getUser());

        assertEquals(
                "resume.pdf",
                saved.getFilename());

        assertEquals(
                "application/pdf",
                saved.getContentType());

        assertEquals(
                PDF.length,
                saved.getFileSize());

        assertArrayEquals(PDF, saved.getData());

        assertNotNull(saved.getUploadedAt());
    }

    // TEST 2: Upload DOCX successfully

    @Test
    void uploadsDocxWithRequiredZipEntries()
            throws IOException {

        ByteArrayOutputStream bytes =
                new ByteArrayOutputStream();

        try (ZipOutputStream zip =
                new ZipOutputStream(bytes)) {

            for (String name : List.of(
                    "[Content_Types].xml",
                    "word/document.xml")) {

                zip.putNextEntry(
                        new ZipEntry(name));

                zip.write(
                        "<test/>".getBytes(
                                StandardCharsets.UTF_8));

                zip.closeEntry();
            }
        }

        byte[] docx = bytes.toByteArray();

        service.upload(
                EMAIL,
                new MockMultipartFile(
                        "resumeFile",
                        "resume.docx",
                        DOCX_TYPE,
                        docx));

        Resume saved = captureSavedResume();

        assertEquals(
                DOCX_TYPE,
                saved.getContentType());

        assertArrayEquals(docx, saved.getData());
    }

    // TEST 3: Reject empty resume

    @Test
    void rejectsEmptyFile() {

        assertThrows(
                IllegalArgumentException.class,
                () -> service.upload(
                        EMAIL,
                        new MockMultipartFile(
                                "resumeFile",
                                "empty.pdf",
                                "application/pdf",
                                new byte[0])));

        verify(resumes, never())
                .save(any(Resume.class));
    }

    // TEST 4: Reject files larger than 4 MB

    @Test
    void rejectsFileLargerThanFourMb() {

        byte[] bytes =
                new byte[(int) ResumeService.MAX_SIZE + 1];

        System.arraycopy(
                PDF, 0, bytes, 0, PDF.length);

        assertThrows(
                IllegalArgumentException.class,
                () -> service.upload(
                        EMAIL,
                        new MockMultipartFile(
                                "resumeFile",
                                "large.pdf",
                                "application/pdf",
                                bytes)));

        verify(resumes, never())
                .save(any(Resume.class));
    }

    // TEST 5: Reject sixth resume

    @Test
    void rejectsSixthResume() {

        when(resumes.countByUser_IdAndDeletedFalse(2L))
                .thenReturn(5L);

        assertThrows(
                IllegalArgumentException.class,
                () -> service.upload(EMAIL, pdf()));

        verify(resumes, never())
                .save(any(Resume.class));
    }

    // TEST 6: Allow fifth resume

    @Test
    void allowsFifthResume() {

        when(resumes.countByUser_IdAndDeletedFalse(2L))
                .thenReturn(4L);

        service.upload(EMAIL, pdf());

        verify(resumes)
                .save(any(Resume.class));
    }

    // TEST 7: Reject unsupported file format

    @Test
    void rejectsUnsupportedExtension() {

        assertThrows(
                IllegalArgumentException.class,
                () -> service.upload(
                        EMAIL,
                        new MockMultipartFile(
                                "resumeFile",
                                "resume.exe",
                                "application/octet-stream",
                                PDF)));

        verify(resumes, never())
                .save(any(Resume.class));
    }

    // TEST 8: Reject invalid PDF content

    @Test
    void rejectsFakePdfContent() {

        assertThrows(
                IllegalArgumentException.class,
                () -> service.upload(
                        EMAIL,
                        new MockMultipartFile(
                                "resumeFile",
                                "fake.pdf",
                                "application/pdf",
                                new byte[]{1, 2, 3, 4, 5})));

        verify(resumes, never())
                .save(any(Resume.class));
    }

    // TEST 9: Sanitize resume filename

    @Test
    void sanitizesPathFromFilename() {

        service.upload(
                EMAIL,
                new MockMultipartFile(
                        "resumeFile",
                        "C:\\private\\resume.pdf",
                        "application/pdf",
                        PDF));

        assertEquals(
                "resume.pdf",
                captureSavedResume().getFilename());
    }

    // TEST 10: List current user's resumes

    @Test
    void listsOnlyCurrentUsersResumes() {

        Resume resume = new Resume(
                user,
                "resume.pdf",
                "application/pdf",
                PDF);

        when(resumes
                .findByUser_IdAndDeletedFalseOrderByUploadedAtDesc(2L))
                .thenReturn(List.of(resume));

        assertEquals(
                List.of(resume),
                service.list(EMAIL));

        verify(resumes)
                .findByUser_IdAndDeletedFalseOrderByUploadedAtDesc(2L);
    }

    // TEST 11: Retrieve owned resume

    @Test
    void retrievesOwnedResume() {

        Resume resume = ownedResume();

        assertSame(
                resume,
                service.getOwned(EMAIL, 10L));
    }

    // TEST 12: Prevent unauthorized resume access

    @Test
    void deniesAccessToMissingOrOtherUsersResume() {

        when(resumes.findByIdAndUser_IdAndDeletedFalse(99L, 2L))
                .thenReturn(Optional.empty());

        ResponseStatusException error =
                assertThrows(
                    ResponseStatusException.class,
                    () -> service.getOwned(
                            EMAIL, 99L));

        assertEquals(
                HttpStatus.NOT_FOUND,
                error.getStatusCode());
    }

    // TEST 13: Delete owned resume

   @Test
void deletesOwnedResume() {

    Resume resume = ownedResume();

    service.delete(EMAIL, 10L);

    assertTrue(resume.isDeleted());

    verify(resumes).save(resume);

    verify(resumes, never())
            .delete(any(Resume.class));
}

    // TEST 14: Prevent unauthorized deletion

  
@Test
void cannotDeleteOtherUsersResume() {

    when(resumes.findByIdAndUser_IdAndDeletedFalse(99L, 2L))
            .thenReturn(Optional.empty());

    ResponseStatusException error =
            assertThrows(
                ResponseStatusException.class,
                () -> service.delete(EMAIL, 99L));

    assertEquals(
            HttpStatus.NOT_FOUND,
            error.getStatusCode());

    verify(resumes, never())
            .save(any(Resume.class));

    verify(resumes, never())
            .delete(any(Resume.class));
}
    // TEST 15: Reject unauthenticated upload

    @Test
    void rejectsUnauthenticatedUpload() {

        ResponseStatusException error =
                assertThrows(
                    ResponseStatusException.class,
                    () -> service.upload(
                            null, pdf()));

        assertEquals(
                HttpStatus.UNAUTHORIZED,
                error.getStatusCode());

        verifyNoInteractions(resumes);
    }

    // TEST 16: View and download resume

    @Test
    void controllerReturnsInlineViewAndAttachmentDownload() {

        ownedResume();

        ResumeController controller =
                new ResumeController(service);

        MockHttpSession session =
                new MockHttpSession();

        session.setAttribute(
                "loggedInUserEmail", EMAIL);

        var view =
                controller.viewResume(10L, session);

        var download =
                controller.downloadResume(10L, session);

        assertEquals(
                HttpStatus.OK,
                view.getStatusCode());

        assertEquals(
                HttpStatus.OK,
                download.getStatusCode());

        assertTrue(
                view.getHeaders()
                    .getFirst(HttpHeaders.CONTENT_DISPOSITION)
                    .startsWith("inline;"));

        assertTrue(
                download.getHeaders()
                    .getFirst(HttpHeaders.CONTENT_DISPOSITION)
                    .startsWith("attachment;"));

        assertEquals(
                "nosniff",
                view.getHeaders()
                    .getFirst("X-Content-Type-Options"));

        assertArrayEquals(PDF, view.getBody());

        assertArrayEquals(PDF, download.getBody());
    }

    // TEST 17: Display upload validation error

    @Test
    void controllerReportsUploadValidationError() {

        ResumeController controller =
                new ResumeController(service);

        MockHttpSession session =
                new MockHttpSession();

        session.setAttribute(
                "loggedInUserEmail", EMAIL);

        RedirectAttributesModelMap flash =
                new RedirectAttributesModelMap();

        String result = controller.uploadResume(
                new MockMultipartFile(
                        "resumeFile",
                        new byte[0]),
                session,
                flash);

        assertEquals(
                "redirect:/profile",
                result);

        assertEquals(
                "Please choose a resume.",
                flash.getFlashAttributes()
                    .get("resumeError"));

        verify(resumes, never())
                .save(any(Resume.class));
    }
}
