package com.save.link.api.config;

import com.save.link.api.commons.AzureAuthenticationProvider;
import com.save.link.api.model.entity.User;
import com.save.link.api.model.repository.UserRepository;
import com.save.link.api.service.AzureCadastroService;
import com.save.link.api.service.UserService;
import org.springframework.context.annotation.Bean;
import org.springframework.mock.web.MockHttpSession;
import org.springframework.security.authentication.BadCredentialsException;
import org.springframework.security.config.annotation.web.builders.HttpSecurity;
import org.springframework.security.core.context.SecurityContext;
import org.springframework.security.web.SecurityFilterChain;
import org.springframework.security.web.csrf.CsrfToken;
import org.springframework.test.web.servlet.ResultActions;
import java.util.Optional;
import static org.junit.jupiter.api.Assertions.*;
import static org.mockito.Mockito.*;
import org.junit.jupiter.api.AfterEach;
import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.Test;
import org.springframework.context.annotation.Configuration;
import org.springframework.context.annotation.Import;
import org.springframework.mock.web.MockServletContext;
import org.springframework.security.config.annotation.web.configuration.EnableWebSecurity;
import org.springframework.security.web.FilterChainProxy;
import org.springframework.test.web.servlet.MockMvc;
import org.springframework.test.web.servlet.setup.MockMvcBuilders;
import org.springframework.web.bind.annotation.GetMapping;
import org.springframework.web.bind.annotation.RestController;
import org.springframework.web.context.support.AnnotationConfigWebApplicationContext;
import org.springframework.web.servlet.config.annotation.EnableWebMvc;
import static org.springframework.test.web.servlet.request.MockMvcRequestBuilders.*;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.*;

class SecurityConfigTest {
    private AnnotationConfigWebApplicationContext context;
    private MockMvc mvc;

    @Configuration
    @EnableWebMvc
    @EnableWebSecurity
    @Import({AzureAuthenticationProvider.class, UserService.class, Pages.class})
    static class Config {
        @Bean
        SecurityFilterChain filterChain(HttpSecurity http) throws Exception {
            return new SecurityConfig().securityFilterChain(http);
        }

        @Bean
        AzureCadastroService azure() { return mock(AzureCadastroService.class); }

        @Bean
        UserRepository users() { return mock(UserRepository.class); }
    }

    @RestController
    static class Pages {
        @GetMapping({"/login", "/signup", "/signup-valida-email", "/signup-valida-password", "/css/style.css", "/meus-links"})
        String page(CsrfToken csrf) { return csrf.getToken(); }
    }

    @BeforeEach
    void setup() {
        context = new AnnotationConfigWebApplicationContext();
        context.setServletContext(new MockServletContext());
        context.register(Config.class);
        context.refresh();
        mvc = MockMvcBuilders.webAppContextSetup(context)
                .addFilters(context.getBean(FilterChainProxy.class)).build();
    }

    @AfterEach
    void close() { context.close(); }

    @Test
    void signupAndAssetsAreAccessibleWithoutLogin() throws Exception {
        for (String path : new String[]{"/login", "/signup", "/signup-valida-email", "/signup-valida-password", "/css/style.css"}) {
            mvc.perform(get(path)).andExpect(status().isOk());
        }
    }

    @Test
    void signupIsAccessibleWithApplicationContextPath() throws Exception {
        mvc.perform(get("/save-your-links/signup").contextPath("/save-your-links"))
                .andExpect(status().isOk());
    }

    @Test
    void applicationPagesStillRequireLogin() throws Exception {
        mvc.perform(get("/meus-links")).andExpect(status().is3xxRedirection())
                .andExpect(redirectedUrl("/login"));
    }

    @Test
    void signupPostsStillRequireCsrfProtection() throws Exception {
        mvc.perform(post("/cadastrar-novo-usuario")).andExpect(status().isForbidden());
    }

    private ResultActions login(MockHttpSession session) throws Exception {
        String csrf = mvc.perform(get("/login").session(session))
                .andReturn().getResponse().getContentAsString();
        return mvc.perform(post("/realizar-login").session(session)
                .param("_csrf", csrf).param("email", "ana@example.com").param("password", "teste"));
    }

    @Test
    void loginPersistsLocalIdentityWithoutPassword() throws Exception {
        when(context.getBean(AzureCadastroService.class).autenticar("ana@example.com", "teste"))
                .thenReturn("oid-ana");
        User ana = new User("Ana", "Silva", "ana@example.com");
        ana.setId(42L);
        when(context.getBean(UserRepository.class).findByIdEntreAzure("oid-ana"))
                .thenReturn(Optional.of(ana));
        var session = new MockHttpSession();
        String previousId = session.getId();
        login(session).andExpect(redirectedUrl("/meus-links"));
        assertNotEquals(previousId, session.getId());
        var security = (SecurityContext) session.getAttribute("SPRING_SECURITY_CONTEXT");
        var auth = security.getAuthentication();
        assertNull(auth.getCredentials());
        assertEquals(42L, ((AzureAuthenticationProvider.UsuarioAutenticado) auth.getPrincipal()).id());
        mvc.perform(get("/meus-links").session(session)).andExpect(status().isOk());
    }

    @Test
    void rejectsUnknownLocalIdentity() throws Exception {
        when(context.getBean(AzureCadastroService.class).autenticar("ana@example.com", "teste"))
                .thenReturn("sem-vinculo");
        var session = new MockHttpSession();
        login(session).andExpect(redirectedUrl("/login?erro=credenciais"));
        assertNull(session.getAttribute("SPRING_SECURITY_CONTEXT"));
    }

    @Test
    void rejectsWrongPasswordBeforeLocalLookup() throws Exception {
        when(context.getBean(AzureCadastroService.class).autenticar("ana@example.com", "teste"))
                .thenThrow(new BadCredentialsException("inválida"));
        var session = new MockHttpSession();
        login(session).andExpect(redirectedUrl("/login?erro=credenciais"));
        verifyNoInteractions(context.getBean(UserRepository.class));
        assertNull(session.getAttribute("SPRING_SECURITY_CONTEXT"));
    }
}
