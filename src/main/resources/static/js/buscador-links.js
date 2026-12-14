const modalExcluirLink = document.querySelector("#modal-excluir-link");
const formularioExclusao = modalExcluirLink.querySelector("form");
const confirmarExclusao = formularioExclusao.querySelector('button[type="submit"]');

modalExcluirLink.addEventListener("show.bs.modal", (evento) => {
    const url = evento.relatedTarget?.dataset.url;
    confirmarExclusao.disabled = !url;
    if (url) {
        formularioExclusao.action = url;
    }
});
