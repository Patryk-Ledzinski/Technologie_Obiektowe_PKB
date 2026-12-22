package pl.edu.agh.pkb.integration;

import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.Test;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.boot.test.context.SpringBootTest;
import org.springframework.http.MediaType;
import org.springframework.test.web.servlet.MockMvc;
import org.springframework.test.web.servlet.setup.MockMvcBuilders;
import org.springframework.transaction.annotation.Transactional;
import org.springframework.web.context.WebApplicationContext;
import pl.edu.agh.pkb.model.contract.Contract;
import pl.edu.agh.pkb.repository.ContractRepository;
import pl.edu.agh.pkb.security.AuthService;
import pl.edu.agh.pkb.security.SecuritySeedRunner;
import pl.edu.agh.pkb.service.AccountingService;

import java.nio.charset.StandardCharsets;

import static org.hamcrest.Matchers.containsString;
import static org.hamcrest.Matchers.hasSize;
import static org.junit.jupiter.api.Assertions.assertTrue;
import static org.springframework.test.web.servlet.request.MockMvcRequestBuilders.get;
import static org.springframework.test.web.servlet.request.MockMvcRequestBuilders.post;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.jsonPath;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.status;

@SpringBootTest(properties = {
        "spring.datasource.url=jdbc:h2:mem:web-it;DB_CLOSE_DELAY=-1",
        "spring.jpa.show-sql=false",
        "pkb.csv.demo.enabled=false",
        "pkb.security.demo.enabled=false"
})
@Transactional
class WebApiIntegrationTest {

    @Autowired private WebApplicationContext webApplicationContext;
    @Autowired private AuthService authService;
    @Autowired private ContractRepository contractRepository;
    @Autowired private AccountingService accountingService;

    private MockMvc mockMvc;

    @BeforeEach
    void setUp() {
        mockMvc = MockMvcBuilders.webAppContextSetup(webApplicationContext).build();
        authService.logout();
    }

    @Test
    void staticDashboardPageIsServed() throws Exception {
        String html = mockMvc.perform(get("/index.html"))
                .andExpect(status().isOk())
                .andReturn()
                .getResponse()
                .getContentAsString(StandardCharsets.UTF_8);

        assertTrue(html.contains("Biuro Podróży PKB"));
    }

    @Test
    void unauthenticatedRequestsReceive401() throws Exception {
        mockMvc.perform(get("/api/orders"))
                .andExpect(status().isUnauthorized())
                .andExpect(jsonPath("$.error").exists());

        mockMvc.perform(get("/api/auth/me"))
                .andExpect(status().isOk())
                .andExpect(jsonPath("$.authenticated").value(false));
    }

    @Test
    void officeCanLoginViewAndCancelOrders() throws Exception {
        Contract city = contractRepository.findByNumber("ST-2027-002").orElseThrow();

        mockMvc.perform(post("/api/auth/login")
                        .contentType(MediaType.APPLICATION_JSON)
                        .content("{\"username\":\"biuro\",\"password\":\"" + SecuritySeedRunner.DEMO_PASSWORD + "\"}"))
                .andExpect(status().isOk())
                .andExpect(jsonPath("$.authenticated").value(true))
                .andExpect(jsonPath("$.user.roleName").value("OFFICE"));

        mockMvc.perform(get("/api/orders"))
                .andExpect(status().isOk())
                .andExpect(jsonPath("$", hasSize(2)));

        mockMvc.perform(post("/api/orders/" + city.getId() + "/cancel"))
                .andExpect(status().isOk())
                .andExpect(jsonPath("$.cancelled").value(true));
    }

    @Test
    void accountingViewsAndRecordsPaymentsButGets403OnOrderEdit() throws Exception {
        Contract city = contractRepository.findByNumber("ST-2027-002").orElseThrow();
        Long chargeId = accountingService.getCharges(city.getId()).get(0).getId();

        mockMvc.perform(post("/api/auth/switch")
                        .contentType(MediaType.APPLICATION_JSON)
                        .content("{\"username\":\"ksiegowosc\"}"))
                .andExpect(status().isOk())
                .andExpect(jsonPath("$.user.roleName").value("ACCOUNTING"));

        mockMvc.perform(get("/api/accounting"))
                .andExpect(status().isOk())
                .andExpect(jsonPath("$", hasSize(2)));

        mockMvc.perform(post("/api/orders/" + city.getId() + "/cancel"))
                .andExpect(status().isForbidden())
                .andExpect(jsonPath("$.error").value(containsString("EDIT_ALL_ORDERS")));

        mockMvc.perform(post("/api/accounting/charges/" + chargeId + "/payments")
                        .contentType(MediaType.APPLICATION_JSON)
                        .content("{\"amount\":500.00,\"method\":\"CARD\"}"))
                .andExpect(status().isOk())
                .andExpect(jsonPath("$.paymentStatus").value("PARTIALLY_PAID"));
    }

    @Test
    void providerSeesOwnOrdersAndGets403ForAllOrdersOrAccounting() throws Exception {
        mockMvc.perform(post("/api/auth/switch")
                        .contentType(MediaType.APPLICATION_JSON)
                        .content("{\"username\":\"lokalne\"}"))
                .andExpect(status().isOk())
                .andExpect(jsonPath("$.user.roleName").value("PROVIDER"));

        mockMvc.perform(get("/api/providers/my/orders"))
                .andExpect(status().isOk())
                .andExpect(jsonPath("$", hasSize(2)));

        mockMvc.perform(get("/api/orders"))
                .andExpect(status().isForbidden());

        mockMvc.perform(get("/api/accounting"))
                .andExpect(status().isForbidden());
    }
}
