package com.gtalent.project.controller;

import com.gtalent.project.config.SecurityConfig;
import com.gtalent.project.model.Course;
import com.gtalent.project.model.EnrollmentDto;
import com.gtalent.project.model.FamilyGroupDto;
import com.gtalent.project.model.Invoice.InvoiceStatus;
import com.gtalent.project.model.InvoiceItemDto;
import com.gtalent.project.model.InvoiceDto.ItemDetail;
import com.gtalent.project.model.InvoiceDto.InvoiceResponse;
import com.gtalent.project.model.InvoiceDto.PreviewResponse;
import com.gtalent.project.model.PaymentDoc;
import com.gtalent.project.model.PaymentDto.PaymentResponse;
import com.gtalent.project.model.ReportDto.DashboardSummaryResponse;
import com.gtalent.project.model.StudentDoc;
import com.gtalent.project.model.StudentDto.StudentDetailResponse;
import com.gtalent.project.model.StudentDto.StudentSummaryResponse;
import com.gtalent.project.model.StudentDto.UpdateStudentRequest;
import com.gtalent.project.service.EsSearchService;
import com.gtalent.project.service.EnrollmentService;
import com.gtalent.project.service.FamilyGroupService;
import com.gtalent.project.service.InvoiceService;
import com.gtalent.project.service.InvoiceItemService;
import com.gtalent.project.service.PaymentService;
import com.gtalent.project.service.PromotionEngineService;
import com.gtalent.project.service.ReportService;
import com.gtalent.project.service.StudentService;
import com.gtalent.project.repository.CourseRepository;
import org.junit.jupiter.api.Test;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.boot.test.autoconfigure.web.servlet.WebMvcTest;
import org.springframework.boot.test.mock.mockito.MockBean;
import org.springframework.context.annotation.Import;
import org.springframework.data.domain.PageImpl;
import org.springframework.data.domain.Pageable;
import org.springframework.http.MediaType;
import org.springframework.test.context.ActiveProfiles;
import org.springframework.test.web.servlet.MockMvc;

import java.math.BigDecimal;
import java.util.List;

import static org.mockito.ArgumentMatchers.any;
import static org.mockito.ArgumentMatchers.eq;
import static org.mockito.Mockito.when;
import static org.springframework.test.web.servlet.request.MockMvcRequestBuilders.get;
import static org.springframework.test.web.servlet.request.MockMvcRequestBuilders.post;
import static org.springframework.test.web.servlet.request.MockMvcRequestBuilders.put;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.jsonPath;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.status;

@WebMvcTest(controllers = {
        StudentController.class,
        CourseController.class,
        FamilyGroupController.class,
        EnrollmentController.class,
        InvoiceItemController.class,
        InvoiceController.class,
        PaymentController.class,
        ReportController.class
})
@ActiveProfiles("local")
@Import(SecurityConfig.class)
class ControllerApiTest {

    @Autowired
    private MockMvc mockMvc;

    @MockBean
    private StudentService studentService;

    @MockBean
    private CourseRepository courseRepository;

    @MockBean
    private FamilyGroupService familyGroupService;

    @MockBean
    private EnrollmentService enrollmentService;

    @MockBean
    private InvoiceItemService invoiceItemService;

    @MockBean
    private InvoiceService invoiceService;

    @MockBean
    private PromotionEngineService promotionEngineService;

    @MockBean
    private PaymentService paymentService;

    @MockBean
    private EsSearchService esSearchService;

    @MockBean
    private ReportService reportService;

    @Test
    void createsStudent() throws Exception {
        when(studentService.createStudent(any())).thenReturn(studentDetail());

        mockMvc.perform(post("/api/v1/students")
                        .contentType(MediaType.APPLICATION_JSON)
                        .content("""
                                {"name":"Amy","schoolName":"Central School","gradeLevel":"G7",\
                                "parentName":"Alice","parentPhone":"0912345678","courseIds":[]}
                                """))
                .andExpect(status().isOk())
                .andExpect(jsonPath("$.code").value(200))
                .andExpect(jsonPath("$.data.name").value("Amy"));
    }

    @Test
    void getsStudentSearchResults() throws Exception {
        when(esSearchService.searchStudents("Amy"))
                .thenReturn(List.of(StudentDoc.builder().id(1L).name("Amy").gradeLevel("G7").build()));

        mockMvc.perform(get("/api/v1/students/search").param("keyword", "Amy"))
                .andExpect(status().isOk())
                .andExpect(jsonPath("$.data[0].name").value("Amy"));
    }

    @Test
    void getsStudentsThroughApiAndShortPath() throws Exception {
        when(studentService.getStudents(any(Pageable.class))).thenReturn(new PageImpl<>(List.of(
                new StudentSummaryResponse(1L, "Amy", "Central School", "G7", "Alice",
                        "0912345678", "ACTIVE", null, null)
        )));

        mockMvc.perform(get("/api/v1/students"))
                .andExpect(status().isOk())
                .andExpect(jsonPath("$.data.content[0].name").value("Amy"));

        mockMvc.perform(get("/students"))
                .andExpect(status().isOk())
                .andExpect(jsonPath("$.data.content[0].name").value("Amy"));
    }

    @Test
    void updatesStudentThroughApi() throws Exception {
        when(studentService.updateStudent(eq(1L), any(UpdateStudentRequest.class)))
                .thenReturn(studentDetail());

        mockMvc.perform(put("/api/v1/students/1")
                        .contentType(MediaType.APPLICATION_JSON)
                        .content("""
                                {"name":"Amy","schoolName":"Central School","gradeLevel":"G7",\
                                "parentName":"Alice","parentPhone":"0912345678"}
                                """))
                .andExpect(status().isOk())
                .andExpect(jsonPath("$.data.name").value("Amy"));
    }

    @Test
    void getsActiveCoursesThroughApiAndShortPath() throws Exception {
        when(courseRepository.findByIsActiveTrue()).thenReturn(List.of(
                Course.builder().id(1L).courseCode("J-MATH").name("國中數學")
                        .category("ACADEMIC").targetStage("JUNIOR")
                        .standardPrice(new BigDecimal("2000")).isActive(true).build()
        ));

        mockMvc.perform(get("/api/v1/courses"))
                .andExpect(status().isOk())
                .andExpect(jsonPath("$.data[0].name").value("國中數學"));

        mockMvc.perform(get("/courses"))
                .andExpect(status().isOk())
                .andExpect(jsonPath("$.data[0].name").value("國中數學"));
    }

    @Test
    void getsFamilyGroupsThroughApiAndModelAliases() throws Exception {
        when(familyGroupService.getFamilyGroups()).thenReturn(List.of(
                new FamilyGroupDto(1L, "Alice", "0912345678",
                        "Taipei", java.time.LocalDateTime.of(2026, 1, 1, 0, 0))
        ));

        mockMvc.perform(get("/api/v1/family-groups"))
                .andExpect(status().isOk())
                .andExpect(jsonPath("$.data[0].parentName").value("Alice"));

        mockMvc.perform(get("/family-groups"))
                .andExpect(status().isOk())
                .andExpect(jsonPath("$.data[0].parentPhone").value("0912345678"));

        mockMvc.perform(get("/family_groups"))
                .andExpect(status().isOk())
                .andExpect(jsonPath("$.data[0].address").value("Taipei"));
    }

    @Test
    void getsActiveEnrollmentsThroughApiAndShortPath() throws Exception {
        when(enrollmentService.getActiveEnrollments()).thenReturn(List.of(
                new EnrollmentDto(1L, 1L, "Amy", 2L, "國中數學",
                        java.time.LocalDate.of(2026, 1, 1), true)
        ));

        mockMvc.perform(get("/api/v1/enrollments"))
                .andExpect(status().isOk())
                .andExpect(jsonPath("$.data[0].studentName").value("Amy"))
                .andExpect(jsonPath("$.data[0].courseName").value("國中數學"));

        mockMvc.perform(get("/enrollments"))
                .andExpect(status().isOk())
                .andExpect(jsonPath("$.data[0].isActive").value(true));
    }

    @Test
    void getsInvoiceItemsThroughApiAndModelAliases() throws Exception {
        when(invoiceItemService.getInvoiceItems()).thenReturn(List.of(
                new InvoiceItemDto(1L, 1L, "INV-001", 2L, "MATH",
                        "國中數學", new BigDecimal("2000"), BigDecimal.ZERO,
                        new BigDecimal("2000"), false, null)
        ));

        mockMvc.perform(get("/api/v1/invoice-items"))
                .andExpect(status().isOk())
                .andExpect(jsonPath("$.data[0].invoiceNo").value("INV-001"));

        mockMvc.perform(get("/invoice-items"))
                .andExpect(status().isOk())
                .andExpect(jsonPath("$.data[0].title").value("國中數學"));

        mockMvc.perform(get("/invoice_items"))
                .andExpect(status().isOk())
                .andExpect(jsonPath("$.data[0].actualAmount").value(2000));
    }

    @Test
    void previewsInvoice() throws Exception {
        when(promotionEngineService.calculateBilling(eq(1L), any(), any(), any()))
                .thenReturn(new PreviewResponse(1L, new BigDecimal("2000"), BigDecimal.ZERO,
                        BigDecimal.ZERO, BigDecimal.ZERO, new BigDecimal("2000"), List.of()));

        mockMvc.perform(post("/api/v1/invoices/calculate-preview")
                        .contentType(MediaType.APPLICATION_JSON)
                        .content("{" + "\"studentId\":1,\"courseIds\":[1],\"bookCourseIds\":[],\"manualItems\":[]}"))
                .andExpect(status().isOk())
                .andExpect(jsonPath("$.data.payableAmount").value(2000));
    }

    @Test
    void getsInvoicePageWithoutSerializingHibernateEntities() throws Exception {
        InvoiceResponse invoice = new InvoiceResponse(
                1L, "INV-001", null, "Amy", "G7", "2026-01",
                new BigDecimal("2000"), BigDecimal.ZERO, BigDecimal.ZERO, BigDecimal.ZERO, new BigDecimal("2000"),
                BigDecimal.ZERO, BigDecimal.ZERO, InvoiceStatus.PENDING,
                null, null, null, null, "admin_staff", null, List.of()
        );
        when(invoiceService.getInvoices(any(Pageable.class)))
                .thenReturn(new PageImpl<>(List.of(invoice)));

        mockMvc.perform(get("/api/v1/invoices"))
                .andExpect(status().isOk())
                .andExpect(jsonPath("$.data.content[0].invoiceNo").value("INV-001"))
                .andExpect(jsonPath("$.data.content[0].items").isArray());

        mockMvc.perform(get("/invoices"))
                .andExpect(status().isOk())
                .andExpect(jsonPath("$.data.content[0].invoiceNo").value("INV-001"));
    }

    @Test
    void allowsAnonymousReplaceAndReissueInvoice() throws Exception {
        InvoiceResponse invoice = new InvoiceResponse(
                2L, "INV-001", null, "Amy", "G7", "2026-01",
                new BigDecimal("2000"), BigDecimal.ZERO, BigDecimal.ZERO, BigDecimal.ZERO, new BigDecimal("2000"),
                BigDecimal.ZERO, BigDecimal.ZERO, InvoiceStatus.PENDING,
                null, null, null, 1L, "admin_staff", null, List.of()
        );
        when(invoiceService.replaceAndReissueInvoice(any())).thenReturn(invoice);

        mockMvc.perform(post("/api/v1/invoices/replace-reissue")
                        .contentType(MediaType.APPLICATION_JSON)
                        .content("{" + "\"oldInvoiceId\":1,\"reason\":\"Correction\",\"termName\":\"2026-01\",\"newCourseIds\":[],\"manualItems\":[]}"))
                .andExpect(status().isOk())
                .andExpect(jsonPath("$.data.invoiceNo").value("INV-001"));
    }

    @Test
    void getsPaymentTransferSearchResults() throws Exception {
        when(esSearchService.searchPaymentsByLastFive("12345"))
                .thenReturn(List.of(PaymentDoc.builder().id(1L).transferLastFive("12345").build()));

        mockMvc.perform(get("/api/v1/payments/search-transfer").param("lastFive", "12345"))
                .andExpect(status().isOk())
                .andExpect(jsonPath("$.data[0].transferLastFive").value("12345"));
    }

    @Test
    void getsPaymentsThroughApi() throws Exception {
        when(paymentService.getPayments(any(Pageable.class))).thenReturn(new PageImpl<>(List.of(
                new PaymentResponse(1L, "REC-001", 2L, 3L, new BigDecimal("500"),
                        "CASH", null, "Staff", null, java.time.LocalDateTime.of(2026, 1, 1, 10, 0))
        )));

        mockMvc.perform(get("/api/v1/payments"))
                .andExpect(status().isOk())
                .andExpect(jsonPath("$.data.content[0].receiptNo").value("REC-001"))
                .andExpect(jsonPath("$.data.content[0].amount").value(500));
    }

    @Test
    void allowsAnonymousDashboardSummary() throws Exception {
        when(reportService.getDashboardSummary("2026-01"))
                .thenReturn(new DashboardSummaryResponse("2026-01", new BigDecimal("1000"),
                        new BigDecimal("800"), new BigDecimal("200"), 80.0, 3,
                        new BigDecimal("100"), new BigDecimal("50")));

        mockMvc.perform(get("/api/v1/reports/dashboard-summary").param("month", "2026-01"))
                .andExpect(status().isOk())
                .andExpect(jsonPath("$.data.totalPaidRevenue").value(800));
    }

    private StudentDetailResponse studentDetail() {
        return new StudentDetailResponse(1L, "Amy", "Central School", "G7", "Alice",
                "0912345678", "ACTIVE", null, null, List.of());
    }
}
