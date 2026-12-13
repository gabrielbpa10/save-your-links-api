const loading = document.getElementById("loading");
const textoEntrar = document.getElementById("texto-entrar");
const formularioLogin = loading?.closest("form");
const botaoEntrar = formularioLogin?.querySelector('button[type="submit"]');

if (botaoEntrar && textoEntrar) {
    formularioLogin.addEventListener("submit", (evento) => {
        if (evento.defaultPrevented || botaoEntrar.disabled) {
            evento.preventDefault();
            return;
        }

        loading.hidden = false;
        textoEntrar.hidden = true;
        botaoEntrar.disabled = true;
    });

    window.addEventListener("pageshow", () => {
        loading.hidden = true;
        textoEntrar.hidden = false;
        botaoEntrar.disabled = false;
    });
}
