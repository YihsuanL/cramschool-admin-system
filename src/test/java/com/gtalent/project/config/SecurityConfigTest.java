package com.gtalent.project.config;

import com.gtalent.project.controller.InvoiceController;
import com.gtalent.project.controller.ReportController;
import com.gtalent.project.controller.StudentController;
import com.gtalent.project.model.Invoice.InvoiceStatus;
import com.gtalent.project.model.InvoiceDto.InvoiceResponse;
import com.gtalent.project.model.ReportDto.DashboardSummaryResponse;
import com.gtalent.project.service.EsSearchService;
import com.gtalent.project.service.InvoiceService;
import com.gtalent.project.service.PromotionEngineService;
import com.gtalent.project.service.ReportService;
import com.gtalent.project.service.StudentService;
import org.junit.jupiter.api.Test;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.boot.test.autoconfigure.web.servlet.WebMvcTest;
import org.springframework.boot.test.mock.mockito.MockBean;
import org.springframework.context.annotation.Import;
import org.springframework.data.domain.PageImpl;
import org.springframework.data.domain.Pageable;
import org.springframework.http.MediaType;
import org.springframework.security.core.userdetails.UserDetails;
import org.springframework.security.core.userdetails.UserDetailsService;
import org.springframework.security.core.userdetails.UsernameNotFoundException;
import org.springframework.security.crypto.bcrypt.BCryptPasswordEncoder;
import org.springframework.security.crypto.password.PasswordEncoder;
import org.springframework.test.context.TestPropertySource;
import org.springframework.test.web.servlet.MockMvc;

import java.math.BigDecimal;
import java.util.List;

import static org.assertj.core.api.Assertions.assertThat;
import static org.assertj.core.api.Assertions.assertThatThrownBy;
import static org.mockito.ArgumentMatchers.any;
import static org.mockito.Mockito.when;
import static org.springframework.security.test.web.servlet.request.SecurityMockMvcRequestPostProcessors.httpBasic;
import static org.springframework.test.web.servlet.request.MockMvcRequestBuilders.get;
import static org.springframework.test.web.servlet.request.MockMvcRequestBuilders.post;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.jsonPath;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.status;

/** 正式環境 (非 local profile) 的權限行為。 */
@WebMvcTest(controllers = {StudentController.class, InvoiceController.class, ReportController.class})
@Import(SecurityConfig.class)
@TestPropertySource(properties = {
        "app.security.admin-username=boss",
        "app.security.admin-password=test-admin-pw",
        "app.security.staff-username=staff",
        "app.security.staff-password=test-staff-pw",
        "app.security.teacher-username=teacher",
        "app.security.teacher-password=test-teacher-pw",
        "app.security.student-username=student",
        "app.security.student-password=test-student-pw"
})
class SecurityConfigTest {

    @Autowired private MockMvc mockMvc;
    @Autowired private UserDetailsService userDetailsService;
    @Autowired private PasswordEncoder passwordEncoder;

    @MockBean private StudentService studentService;
    @MockBean private EsSearchService esSearchService;
    @MockBean private InvoiceService invoiceService;
    @MockBean private PromotionEngineService promotionEngineService;
    @MockBean private ReportService reportService;

    private static final String REISSUE_BODY =
            "{\"oldInvoiceId\":1,\"reason\":\"加選\",\"termName\":\"2026-11\",\"newCourseIds\":[],\"manualItems\":[]}";

    @Test
    void anonymousCannotCallApi() throws Exception {
        mockMvc.perform(get("/api/v1/students")).andExpect(status().isUnauthorized());
        mockMvc.perform(post("/api/v1/invoices").contentType(MediaType.APPLICATION_JSON).content("{}"))
                .andExpect(status().isUnauthorized());
    }

    @Test
    void anonymousCannotUseShortAliasPathsEither() throws Exception {
        mockMvc.perform(get("/students")).andExpect(status().isUnauthorized());
    }

    @Test
    void anonymousCanOpenPortalHomePageButCannotCallApi() throws Exception {
        mockMvc.perform(get("/index.html"))
                .andExpect(status().isOk());

        mockMvc.perform(get("/api/v1/students"))
                .andExpect(status().isUnauthorized());
    }

    @Test
    void wrongPasswordIsRejected() throws Exception {
        mockMvc.perform(get("/api/v1/students").with(httpBasic("boss", "admin123")))
                .andExpect(status().isUnauthorized())
                .andExpect(jsonPath("$.code").value(401));
    }

    @Test
    void staffCanUseGeneralApi() throws Exception {
        when(studentService.getStudents(any(Pageable.class))).thenReturn(new PageImpl<>(List.of()));

        mockMvc.perform(get("/api/v1/students").with(httpBasic("staff", "test-staff-pw")))
                .andExpect(status().isOk());
    }

    @Test
    void teacherAndStudentCanOnlyCallGetApi() throws Exception {
        when(studentService.getStudents(any(Pageable.class))).thenReturn(new PageImpl<>(List.of()));

        // GET 查詢應放行
        mockMvc.perform(get("/api/v1/students").with(httpBasic("teacher", "test-teacher-pw")))
                .andExpect(status().isOk());
        mockMvc.perform(get("/api/v1/students").with(httpBasic("student", "test-student-pw")))
                .andExpect(status().isOk());

        // POST 修改應回傳 403 Forbidden
        mockMvc.perform(post("/api/v1/invoices").with(httpBasic("teacher", "test-teacher-pw"))
                        .contentType(MediaType.APPLICATION_JSON).content("{}"))
                .andExpect(status().isForbidden())
                .andExpect(jsonPath("$.code").value(403));

        mockMvc.perform(post("/api/v1/invoices").with(httpBasic("student", "test-student-pw"))
                        .contentType(MediaType.APPLICATION_JSON).content("{}"))
                .andExpect(status().isForbidden())
                .andExpect(jsonPath("$.code").value(403));
    }

    @Test
    void staffGetsForbiddenNotBadRequestOnAdminOnlyEndpoints() throws Exception {
        mockMvc.perform(post("/api/v1/invoices/replace-reissue").with(httpBasic("staff", "test-staff-pw"))
                        .contentType(MediaType.APPLICATION_JSON).content(REISSUE_BODY))
                .andExpect(status().isForbidden())
                .andExpect(jsonPath("$.code").value(403));

        mockMvc.perform(get("/api/v1/reports/dashboard-summary").param("month", "2026-11")
                        .with(httpBasic("staff", "test-staff-pw")))
                .andExpect(status().isForbidden());
    }

    @Test
    void adminCanUseAdminOnlyEndpoints() throws Exception {
        when(invoiceService.replaceAndReissueInvoice(any())).thenReturn(new InvoiceResponse(
                2L, "INV-002", null, "Amy", "國二", "2026-11",
                new BigDecimal("2000"), BigDecimal.ZERO, BigDecimal.ZERO, BigDecimal.ZERO, new BigDecimal("2000"),
                BigDecimal.ZERO, BigDecimal.ZERO, InvoiceStatus.PENDING,
                null, null, null, 1L, "admin_staff", null, List.of()));
        when(reportService.getDashboardSummary("2026-11")).thenReturn(new DashboardSummaryResponse(
                "2026-11", BigDecimal.ZERO, BigDecimal.ZERO, BigDecimal.ZERO, 0.0, 0,
                BigDecimal.ZERO, BigDecimal.ZERO));

        mockMvc.perform(post("/api/v1/invoices/replace-reissue").with(httpBasic("boss", "test-admin-pw"))
                        .contentType(MediaType.APPLICATION_JSON).content(REISSUE_BODY))
                .andExpect(status().isOk());
        mockMvc.perform(get("/api/v1/reports/dashboard-summary").param("month", "2026-11")
                        .with(httpBasic("boss", "test-admin-pw")))
                .andExpect(status().isOk());
    }

    @Test
    void passwordsAreStoredAsBcryptHashes() {
        UserDetails admin = userDetailsService.loadUserByUsername("boss");

        assertThat(admin.getPassword())
                .startsWith("$2a$")
                .doesNotStartWith("{bcrypt}")
                .doesNotContain("test-admin-pw");
        assertThat(passwordEncoder.matches("test-admin-pw", admin.getPassword())).isTrue();
    }

    @Test
    void refusesToStartWithoutAdminCredentials() {
        PasswordEncoder encoder = new BCryptPasswordEncoder();

        assertThatThrownBy(() -> new SecurityConfig().userDetailsService(
                "boss", "", "staff", "", "", "", "", "", encoder))
                .isInstanceOf(IllegalStateException.class)
                .hasMessageContaining("APP_SECURITY_ADMIN_PASSWORD");
    }

    @Test
    void acceptsPreHashedPasswordAndSkipsOptionalUsersWithoutCredentials() {
        PasswordEncoder encoder = new BCryptPasswordEncoder();
        String hashed = encoder.encode("s3cret");

        UserDetailsService users = new SecurityConfig().userDetailsService(
                "boss", hashed,
                "staff", "",
                "teacher", "",
                "student", "",
                encoder);

        assertThat(users.loadUserByUsername("boss").getPassword()).isEqualTo(hashed);
        assertThat(encoder.matches("s3cret", hashed)).isTrue();
        assertThatThrownBy(() -> users.loadUserByUsername("staff"))
                .isInstanceOf(UsernameNotFoundException.class);
        assertThatThrownBy(() -> users.loadUserByUsername("teacher"))
                .isInstanceOf(UsernameNotFoundException.class);
        assertThatThrownBy(() -> users.loadUserByUsername("student"))
                .isInstanceOf(UsernameNotFoundException.class);
    }
}
