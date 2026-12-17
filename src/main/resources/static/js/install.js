import { el } from './ui.js';

let installPrompt;
window.addEventListener?.('beforeinstallprompt', event => {
    event.preventDefault();
    installPrompt = event;
});

export function installCard() {
    const body = el('div', {}, [
        el('p', { text: 'No iPhone ou iPad, abra no Safari, toque em Compartilhar e depois em Adicionar Ã  Tela de InÃ­cio.' }),
        el('p', { text: 'No Android, use a opÃ§Ã£o de instalar do navegador quando estiver disponÃ­vel.' })
    ]);
    if (installPrompt) {
        body.append(el('button', { class: 'btn-primary', type: 'button', text: 'Instalar o app', onClick: async () => {
            const prompt = installPrompt;
            installPrompt = null;
            await prompt.prompt();
        } }));
    }
    return el('div', { class: 'card profile-card' }, [el('h2', { text: 'Instalar o app' }), body]);
}
