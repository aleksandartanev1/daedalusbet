package daedalus.daedalusbet;

import org.junit.jupiter.api.Test;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.boot.test.autoconfigure.web.servlet.AutoConfigureMockMvc;
import org.springframework.boot.test.context.SpringBootTest;
import org.springframework.mock.web.MockHttpSession;
import org.springframework.security.authentication.UsernamePasswordAuthenticationToken;
import org.springframework.security.core.authority.AuthorityUtils;
import org.springframework.security.core.context.SecurityContextImpl;
import org.springframework.test.web.servlet.MockMvc;

import static org.hamcrest.Matchers.containsString;
import static org.hamcrest.Matchers.not;
import static org.hamcrest.Matchers.stringContainsInOrder;
import static org.springframework.test.web.servlet.request.MockMvcRequestBuilders.get;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.content;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.status;

@SpringBootTest
@AutoConfigureMockMvc
class HomePageTest {

    @Autowired
    MockMvc mvc;

    @Test
    void guestSeesRegisterAndLogin() throws Exception {
        mvc.perform(get("/"))
                .andExpect(status().isOk())
                .andExpect(content().string(containsString("Регистрирај се")))
                .andExpect(content().string(containsString("Најави се")))
                .andExpect(content().string(not(containsString("Нов облог"))));
    }

    @Test
    void customerSeesBalanceAndNewBet() throws Exception {
        mvc.perform(get("/").session(login("petar_k", "ROLE_CUSTOMER")))
                .andExpect(status().isOk())
                .andExpect(content().string(containsString("petar_k")))
                .andExpect(content().string(containsString("Салдо")))
                .andExpect(content().string(containsString("Нов облог")))
                .andExpect(content().string(not(containsString("Регистрирај се"))));
    }

    @Test
    void employeeDoesNotSeeCustomerActions() throws Exception {
        mvc.perform(get("/").session(login("admin_anna", "ROLE_ADMIN")))
                .andExpect(status().isOk())
                .andExpect(content().string(containsString("admin_anna")))
                .andExpect(content().string(not(containsString("Салдо"))))
                .andExpect(content().string(not(containsString("Нов облог"))));
    }

    @Test
    void showsFinishedMatches() throws Exception {
        mvc.perform(get("/"))
                .andExpect(content().string(stringContainsInOrder("Завршени натпревари", "Arsenal – Chelsea", "2 : 1")));
    }

    @Test
    void faviconIsPublic() throws Exception {
        mvc.perform(get("/favicon.ico")).andExpect(status().isOk());
    }

    private MockHttpSession login(String username, String role) {
        MockHttpSession session = new MockHttpSession();
        session.setAttribute("SPRING_SECURITY_CONTEXT", new SecurityContextImpl(
                new UsernamePasswordAuthenticationToken(username, null, AuthorityUtils.createAuthorityList(role))));
        return session;
    }
}
