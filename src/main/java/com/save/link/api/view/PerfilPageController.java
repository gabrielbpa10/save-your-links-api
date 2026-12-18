package com.save.link.api.view;

import org.springframework.stereotype.Controller;
import org.springframework.web.bind.annotation.GetMapping;

@Controller
public class PerfilPageController {

    @GetMapping("/perfil")
    public String cadastroPerfil() {
        return "pages/perfil/cadastro-perfil";
    }
}
