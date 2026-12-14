package com.save.link.api.view;

import com.save.link.api.model.dto.form.LinkForm;
import com.save.link.api.service.LinkService;
import com.save.link.api.util.exception.BusinessException;
import org.springframework.security.core.annotation.AuthenticationPrincipal;
import org.springframework.stereotype.Controller;
import org.springframework.ui.Model;
import org.springframework.web.bind.annotation.*;
import org.springframework.web.servlet.mvc.support.RedirectAttributes;
import com.save.link.api.commons.AzureAuthenticationProvider.UsuarioAutenticado;
import java.util.List;

@Controller
public class LinkPageController {

    private final LinkService linkService;

    public LinkPageController(LinkService linkService) {
        this.linkService = linkService;
    }

    @GetMapping("/meus-links")
    public String listar(
            @RequestParam(defaultValue = "") String pesquisa,
            Model model,
            @AuthenticationPrincipal UsuarioAutenticado usuario) {

        model.addAttribute("titulo", "Save Your Links");
        model.addAttribute("pesquisa", pesquisa);
        model.addAttribute("links",
                pesquisa.isBlank() ? List.of() : linkService.findByURL(pesquisa, usuario.getId())
                );

        return "pages/links/buscador";
    }

    @GetMapping("/links/cadastrar")
    public String cadastrarNovoLink() {
        return "pages/links/cadastro-link";
    }

    @DeleteMapping("/links/delete/{idLink}")
    public String deleteLink(
            @PathVariable Long idLink,
            @RequestParam(defaultValue = "") String pesquisa,
            RedirectAttributes redirectAttributes,
            @AuthenticationPrincipal UsuarioAutenticado usuario
    ) {

        redirectAttributes.addAttribute("pesquisa", pesquisa);
        try {
            linkService.deleteLink(idLink, usuario.getId());
            redirectAttributes.addFlashAttribute("mensagemSucesso", "Link deletado com sucesso.");
        } catch (BusinessException businessException) {
            redirectAttributes.addFlashAttribute("mensagemErro", businessException.getMessage());
        }

        return "redirect:/meus-links";
    }

    @PostMapping("/links/cadastrar")
    public String salvarLink(
            @RequestParam String descTitle,
            @RequestParam String descURL,
            RedirectAttributes redirectAttributes,
            @AuthenticationPrincipal UsuarioAutenticado usuario
    ) {

        try {
            LinkForm form = new LinkForm();
            form.descTitle = descTitle;
            form.descURL = descURL;
            form.emailUser = usuario.email();

            linkService.save(form);
        } catch (BusinessException businessException) {
            redirectAttributes.addFlashAttribute(
                    "mensagemErro",
                    businessException.getMessage()
            );

            return "redirect:/links/cadastrar";
        }

        redirectAttributes.addFlashAttribute(
                "mensagemSucesso",
                "Link cadastrado com sucesso."
        );

        return "redirect:/meus-links";
    }
}
