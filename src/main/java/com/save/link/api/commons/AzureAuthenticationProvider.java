package com.save.link.api.commons;

import com.save.link.api.model.entity.User;
import com.save.link.api.service.AzureCadastroService;
import com.save.link.api.service.UserService;
import org.springframework.security.authentication.AuthenticationProvider;
import org.springframework.security.authentication.AuthenticationServiceException;
import org.springframework.security.authentication.BadCredentialsException;
import org.springframework.security.authentication.UsernamePasswordAuthenticationToken;
import org.springframework.security.core.Authentication;
import org.springframework.security.core.authority.SimpleGrantedAuthority;
import org.springframework.security.oauth2.jwt.JwtException;
import org.springframework.stereotype.Component;
import org.springframework.web.client.RestClientException;

import java.io.Serializable;
import java.security.Principal;
import java.util.List;

@Component
public class AzureAuthenticationProvider implements AuthenticationProvider {

    public record UsuarioAutenticado(Long id, String nome, String email) implements Principal, Serializable {
        @Override
        public String getName() {
            return email;
        }
        public Long getId() {
            return id;
        }
    }

    private final AzureCadastroService azureCadastroService;
    private final UserService userService;

    public AzureAuthenticationProvider(
            AzureCadastroService azureCadastroService,
            UserService userService
    ) {
        this.azureCadastroService = azureCadastroService;
        this.userService = userService;
    }

    @Override
    public Authentication authenticate(Authentication entrada) {
        String email = entrada.getName().trim();
        String senha = (String) entrada.getCredentials();

        if (email.isBlank() || senha == null || senha.isBlank()) {
            throw new BadCredentialsException("E-mail ou senha inválidos.");
        }

        try {
            String oid = azureCadastroService.autenticar(email, senha);
            User usuario = userService.autenticar(oid);

            return UsernamePasswordAuthenticationToken.authenticated(
                    new UsuarioAutenticado(usuario.getId(), usuario.getName(), usuario.getEmail()),
                    null,
                    List.of(new SimpleGrantedAuthority("ROLE_USER"))
            );
        } catch (JwtException | RestClientException | org.springframework.dao.DataAccessException ex) {
            throw new AuthenticationServiceException(
                    "Não foi possível concluir a autenticação.", ex);
        }
    }

    @Override
    public boolean supports(Class<?> tipo) {
        return UsernamePasswordAuthenticationToken.class.isAssignableFrom(tipo);
    }
}
