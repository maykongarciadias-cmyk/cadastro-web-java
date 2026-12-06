const API_URL = '/api/pessoas';
const LOGIN_URL = '/api/login';

const telaLogin = document.getElementById('telaLogin');
const sistemaPrincipal = document.getElementById('sistemaPrincipal');
const formLogin = document.getElementById('formLogin');
const formCadastro = document.getElementById('formCadastro');
const tabelaCorpo = document.getElementById('tabelaCorpo');

document.addEventListener('DOMContentLoaded', verificarSessao);

function obterToken() {
    return sessionStorage.getItem('auth_token');
}

function verificarSessao() {
    if (obterToken()) {
        telaLogin.style.display = 'none';
        sistemaPrincipal.style.display = 'block';
        renderizarTabela();
    } else {
        telaLogin.style.display = 'block';
        sistemaPrincipal.style.display = 'none';
    }
}

formLogin.addEventListener('submit', async function (event) {
    event.preventDefault();

    const credenciais = {
        usuario: document.getElementById('loginUsuario').value.trim(),
        senha: document.getElementById('loginSenha').value
    };

    try {
        const resposta = await fetch(LOGIN_URL, {
            method: 'POST',
            headers: { 'Content-Type': 'application/json' },
            body: JSON.stringify(credenciais)
        });

        if (!resposta.ok) {
            alert('Usuário ou senha incorretos.');
            return;
        }

        const dados = await resposta.json();
        sessionStorage.setItem('auth_token', dados.token);
        formLogin.reset();
        verificarSessao();
    } catch (erro) {
        console.error(erro);
        alert('Erro ao conectar com o servidor.');
    }
});

function sair() {
    sessionStorage.removeItem('auth_token');
    verificarSessao();
}

formCadastro.addEventListener('submit', async function (event) {
    event.preventDefault();

    const pessoa = {
        codigo: document.getElementById('codigo').value.trim(),
        nome: document.getElementById('nome').value.trim(),
        email: document.getElementById('email').value.trim(),
        dataNascimento: document.getElementById('dataNascimento').value
    };

    try {
        const resposta = await fetch(API_URL, {
            method: 'POST',
            headers: {
                'Content-Type': 'application/json',
                'Authorization': `Bearer ${obterToken()}`
            },
            body: JSON.stringify(pessoa)
        });

        if (resposta.status === 401) {
            alert('Sessão expirada. Faça login novamente.');
            sair();
            return;
        }

        if (resposta.status === 409) {
            alert('Erro: Código ou e-mail já cadastrado.');
            return;
        }

        if (!resposta.ok) throw new Error('Erro ao salvar no banco.');

        formCadastro.reset();
        renderizarTabela();
    } catch (erro) {
        console.error(erro);
        alert('Falha ao salvar registro.');
    }
});

async function removerRegistro(codigo) {
    try {
        const resposta = await fetch(`${API_URL}/${codigo}`, {
            method: 'DELETE',
            headers: { 'Authorization': `Bearer ${obterToken()}` }
        });

        if (resposta.status === 401) {
            sair();
            return;
        }

        renderizarTabela();
    } catch (erro) {
        console.error(erro);
        alert('Erro ao excluir registro.');
    }
}

function formatarDataBR(dataISO) {
    if (!dataISO) return '';
    const [ano, mes, dia] = dataISO.split('-');
    return `${dia}/${mes}/${ano}`;
}

async function renderizarTabela() {
    try {
        const resposta = await fetch(API_URL, {
            headers: { 'Authorization': `Bearer ${obterToken()}` }
        });

        if (resposta.status === 401) {
            sair();
            return;
        }

        const registros = await resposta.json();
        tabelaCorpo.innerHTML = '';

        registros.forEach(pessoa => {
            const tr = document.createElement('tr');
            tr.innerHTML = `
                <td>${pessoa.codigo}</td>
                <td>${pessoa.nome}</td>
                <td>${pessoa.email}</td>
                <td>${formatarDataBR(pessoa.dataNascimento)}</td>
                <td>
                    <button class="btn-excluir" onclick="removerRegistro('${pessoa.codigo}')">Excluir</button>
                </td>
            `;
            tabelaCorpo.appendChild(tr);
        });
    } catch (erro) {
        console.error('Erro ao carregar registros:', erro);
    }
}