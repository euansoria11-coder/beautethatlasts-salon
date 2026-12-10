package com.beautethatlasts.salon;

import static org.hamcrest.Matchers.containsString;
import static org.springframework.test.web.servlet.request.MockMvcRequestBuilders.get;
import static org.springframework.test.web.servlet.request.MockMvcRequestBuilders.post;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.redirectedUrlPattern;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.status;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.content;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.redirectedUrl;
import static org.springframework.test.web.servlet.setup.MockMvcBuilders.webAppContextSetup;

import java.time.LocalDate;
import java.security.Principal;

import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.Test;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.boot.test.context.SpringBootTest;
import org.springframework.mock.web.MockHttpSession;
import org.springframework.test.web.servlet.MvcResult;
import org.springframework.test.web.servlet.MockMvc;
import org.springframework.web.context.WebApplicationContext;

import com.beautethatlasts.salon.repository.AppointmentRepository;
import com.beautethatlasts.salon.repository.CustomerRepository;
import com.beautethatlasts.salon.model.Customer;
import org.springframework.security.crypto.password.PasswordEncoder;

@SpringBootTest
class SalonControllerTest {

    @Autowired
    private WebApplicationContext webApplicationContext;

    private MockMvc mockMvc;

    @Autowired
    private AppointmentRepository appointmentRepository;

    @Autowired
    private CustomerRepository customerRepository;

    @Autowired
    private PasswordEncoder passwordEncoder;

    private Principal customerPrincipal() {
        return () -> "taylor@example.com";
    }

    private void createCustomer() {
        Customer customer = new Customer("Taylor Client", "taylor@example.com", "+63 917 555 0100");
        customer.setPasswordHash(passwordEncoder.encode("Password123!"));
        customerRepository.save(customer);
    }

    @BeforeEach
    void clearSavedBookings() {
        mockMvc = webAppContextSetup(webApplicationContext).build();
        appointmentRepository.deleteAll();
        customerRepository.deleteAll();
    }

    @Test
    void homePageRedirectsToCustomerWelcomePage() throws Exception {
        mockMvc.perform(get("/"))
                .andExpect(status().is3xxRedirection())
                .andExpect(redirectedUrl("/user/page1"));
    }

    @Test
    void signedInCustomerCanBookAndStaffCanSeeSavedAppointment() throws Exception {
        createCustomer();
        MvcResult bookingPage = mockMvc.perform(get("/user/page2").principal(customerPrincipal()))
                .andExpect(status().isOk())
                .andExpect(content().string(containsString("Appointment date")))
                .andReturn();
        MockHttpSession session = (MockHttpSession) bookingPage.getRequest().getSession(false);

        mockMvc.perform(post("/user/review")
                        .session(session).principal(customerPrincipal())
                        .param("serviceCode", "SILK_PRESS")
                        .param("appointmentDate", LocalDate.now().plusDays(2).toString())
                        .param("appointmentTime", "14:30"))
                .andExpect(status().isOk())
                .andExpect(content().string(containsString("Taylor Client")))
                .andExpect(content().string(containsString("Silk Press &amp; Treatment")));

        mockMvc.perform(get("/user/page4").session(session).principal(customerPrincipal()))
                .andExpect(status().isOk())
                .andExpect(content().string(containsString("Online payment processing is not connected yet")))
                .andExpect(content().string(containsString("booking-confirm-dialog")))
                .andExpect(content().string(containsString("Taylor Client")));

        MvcResult confirmation = mockMvc.perform(post("/appointments").session(session).principal(customerPrincipal())
                        .param("confirmSubmission", "true"))
                .andExpect(status().is3xxRedirection())
                .andExpect(redirectedUrlPattern("/user/page5?reference=*"))
                .andReturn();
        String redirectedUrl = confirmation.getResponse().getRedirectedUrl();
        String reference = redirectedUrl.substring(redirectedUrl.lastIndexOf('=') + 1);

        mockMvc.perform(get("/user/page5").principal(customerPrincipal()).param("reference", reference))
                .andExpect(status().isOk())
                .andExpect(content().string(containsString("taylor@example.com")))
                .andExpect(content().string(containsString("Booking receipt")));

        mockMvc.perform(get("/admin/page4"))
                .andExpect(status().isOk())
                .andExpect(content().string(containsString("taylor@example.com")))
                .andExpect(content().string(containsString("Silk Press &amp; Treatment")));

        org.junit.jupiter.api.Assertions.assertEquals(1, appointmentRepository.count());
        org.junit.jupiter.api.Assertions.assertEquals(1, customerRepository.count());
    }

    @Test
    void bookingAlwaysUsesTheSignedInCustomerProfileInsteadOfSubmittedIdentity() throws Exception {
        createCustomer();
        MvcResult bookingPage = mockMvc.perform(get("/user/page2").principal(customerPrincipal()))
                .andExpect(status().isOk())
                .andReturn();
        MockHttpSession session = (MockHttpSession) bookingPage.getRequest().getSession(false);

        mockMvc.perform(post("/user/review")
                        .session(session).principal(customerPrincipal())
                        .param("fullName", "Someone Else")
                        .param("email", "not-an-email")
                        .param("phone", "invalid-phone")
                        .param("serviceCode", "SILK_PRESS")
                        .param("appointmentDate", LocalDate.now().plusDays(2).toString())
                        .param("appointmentTime", "14:30"))
                .andExpect(status().isOk())
                .andExpect(content().string(containsString("Taylor Client")))
                .andExpect(content().string(containsString("taylor@example.com")));

        MvcResult confirmation = mockMvc.perform(post("/appointments").session(session).principal(customerPrincipal())
                        .param("confirmSubmission", "true")
                        .param("fullName", "Someone Else")
                        .param("email", "not-an-email")
                        .param("phone", "invalid-phone"))
                .andExpect(status().is3xxRedirection())
                .andReturn();
        String reference = confirmation.getResponse().getRedirectedUrl()
                .substring(confirmation.getResponse().getRedirectedUrl().lastIndexOf('=') + 1);
        mockMvc.perform(get("/user/page5").principal(customerPrincipal()).param("reference", reference))
                .andExpect(status().isOk())
                .andExpect(content().string(containsString("Taylor Client")))
                .andExpect(content().string(containsString("taylor@example.com")));
        org.junit.jupiter.api.Assertions.assertEquals(1, appointmentRepository.count());
    }

    @Test
    void confirmationDialogueRejectsInvalidSessionInputsAndPreservesDialogOpen() throws Exception {
        createCustomer();
        MvcResult bookingPage = mockMvc.perform(get("/user/page2").principal(customerPrincipal()))
                .andExpect(status().isOk())
                .andReturn();
        MockHttpSession session = (MockHttpSession) bookingPage.getRequest().getSession(false);

        mockMvc.perform(post("/user/review")
                        .session(session).principal(customerPrincipal())
                        .param("serviceCode", "SILK_PRESS")
                        .param("appointmentDate", LocalDate.now().plusDays(2).toString())
                        .param("appointmentTime", "14:30"))
                .andExpect(status().isOk());

        mockMvc.perform(post("/appointments")
                        .session(session).principal(customerPrincipal())
                        .param("confirmSubmission", "true")
                        .param("serviceCode", "NON_EXISTENT")
                        .param("appointmentDate", LocalDate.now().minusDays(1).toString())
                        .param("appointmentTime", "14:30"))
                .andExpect(status().isOk())
                .andExpect(content().string(containsString("data-open-on-load=\"true\"")))
                .andExpect(content().string(containsString("Choose today or a future appointment date.")))
                .andExpect(content().string(containsString("Choose a valid salon service.")));

        org.junit.jupiter.api.Assertions.assertEquals(0, appointmentRepository.count());
    }

    @Test
    void confirmationDialogueAllowsUpdatingValidSessionInputsBeforeSaving() throws Exception {
        createCustomer();
        MvcResult bookingPage = mockMvc.perform(get("/user/page2").principal(customerPrincipal()))
                .andExpect(status().isOk())
                .andReturn();
        MockHttpSession session = (MockHttpSession) bookingPage.getRequest().getSession(false);

        mockMvc.perform(post("/user/review")
                        .session(session).principal(customerPrincipal())
                        .param("serviceCode", "SILK_PRESS")
                        .param("appointmentDate", LocalDate.now().plusDays(2).toString())
                        .param("appointmentTime", "14:30"))
                .andExpect(status().isOk());

        MvcResult confirmation = mockMvc.perform(post("/appointments")
                        .session(session).principal(customerPrincipal())
                        .param("confirmSubmission", "true")
                        .param("serviceCode", "SILK_PRESS")
                        .param("appointmentDate", LocalDate.now().plusDays(3).toString())
                        .param("appointmentTime", "15:00"))
                .andExpect(status().is3xxRedirection())
                .andExpect(redirectedUrlPattern("/user/page5?reference=*"))
                .andReturn();

        String redirectedUrl = confirmation.getResponse().getRedirectedUrl();
        String reference = redirectedUrl.substring(redirectedUrl.lastIndexOf('=') + 1);
        mockMvc.perform(get("/user/page5").principal(customerPrincipal()).param("reference", reference))
                .andExpect(status().isOk())
                .andExpect(content().string(containsString("Taylor Client")))
                .andExpect(content().string(containsString("taylor@example.com")));

        org.junit.jupiter.api.Assertions.assertEquals(1, appointmentRepository.count());
    }

    @Test
    void customerAccountOpensDashboardWithAppointmentAndPaymentSections() throws Exception {
        createCustomer();
        mockMvc.perform(get("/customer/account").principal(customerPrincipal()))
                .andExpect(status().isOk())
                .andExpect(content().string(containsString("My appointments")))
                .andExpect(content().string(containsString("My payment records")))
                .andExpect(content().string(containsString("Taylor Client")));
    }

    @Test
    void bookingWithoutCustomerAuthenticationIsRejected() throws Exception {
        mockMvc.perform(get("/user/page2"))
                .andExpect(status().isUnauthorized());
        mockMvc.perform(post("/appointments"))
                .andExpect(status().isUnauthorized());
        org.junit.jupiter.api.Assertions.assertEquals(0, appointmentRepository.count());
    }

    @Test
    void databaseManagementScreensRender() throws Exception {
        mockMvc.perform(get("/admin/services"))
                .andExpect(status().isOk())
                .andExpect(content().string(containsString("Manage services")));
        mockMvc.perform(get("/admin/inventory"))
                .andExpect(status().isOk())
                .andExpect(content().string(containsString("Stock items")));
        mockMvc.perform(get("/admin/payments"))
                .andExpect(status().isOk())
                .andExpect(content().string(containsString("Payment records")));
        mockMvc.perform(get("/admin/service-records"))
                .andExpect(status().isOk())
                .andExpect(content().string(containsString("Saved service records")));
        mockMvc.perform(get("/admin/staff-requests"))
                .andExpect(status().isOk())
                .andExpect(content().string(containsString("Staff access requests")));
        mockMvc.perform(get("/admin/feedback"))
                .andExpect(status().isOk())
                .andExpect(content().string(containsString("Customer feedback")));
        mockMvc.perform(get("/admin/audit"))
                .andExpect(status().isOk())
                .andExpect(content().string(containsString("Change history")));
        mockMvc.perform(get("/admin/reports"))
                .andExpect(status().isOk())
                .andExpect(content().string(containsString("Salon reports")));
        mockMvc.perform(get("/user/feedback"))
                .andExpect(status().isOk())
                .andExpect(content().string(containsString("Tell us about your visit")));
    }
}
