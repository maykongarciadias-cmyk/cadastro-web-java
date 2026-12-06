# Cadastro Web Full-Stack em Java Puro, MySQL e Docker

Projeto prático de desenvolvimento **Full-Stack** construído com o objetivo de compreender, na prática e sem abstrações ocultas de frameworks pesados, como todas as camadas de uma aplicação web real se conectam — desde o front-end no navegador até a persistência em banco de dados relacional, segurança de sessão, containerização e deploy em nuvem.

> **Nota de Desenvolvimento e Aprendizado:** Este projeto foi desenvolvido com o apoio e mentoria técnica do **Gemini (IA)** como ferramenta de pair programming e resolução de problemas. O foco central da construção não foi apenas entregar o código pronto, mas entender o porquê de cada decisão arquitetural, diagnosticar falhas reais de ambiente e vivenciar o ciclo completo de engenharia de software (desenvolvimento local, controle de versão e publicação em nuvem).

---

## Tecnologias Utilizadas

* **Back-end:** Java (JDK 21 / 27) utilizando apenas bibliotecas nativas (`com.sun.net.httpserver.HttpServer`, `java.sql.*`, `java.util.UUID`) sem frameworks externos.
* **Banco de Dados:** MySQL (`mysql-connector-j`) com persistência relacional e queries parametrizadas (`PreparedStatement`).
* **Front-end:** HTML5, CSS3 (Dark Theme responsivo) e JavaScript puro (`Fetch API` e `localStorage`).
* **Segurança:** Autenticação por sessão com geração de tokens `UUID` em memória, bloqueio de rotas da API (`HTTP 401 Unauthorized`) e gestão de credenciais via variáveis de ambiente.
* **Infraestrutura e Deploy:** Docker (`eclipse-temurin:21-jdk-alpine`), Git/GitHub e Railway.app.

---

## Arquitetura do Projeto

```text
api-java/
├── .gitignore            # Ignora arquivos compilados locais (bin/)
├── Dockerfile            # Receita de build e execução em container Linux
├── lib/
│   └── mysql-connector-j-26.10.0.jar
├── public/
│   ├── index.html        # Interface de Login e Sistema de Cadastro
│   ├── style.css         # Estilização em tema escuro
│   └── script.js         # Consumo da API REST e controle de sessão
└── src/
    ├── ConexaoDB.java    # Gerenciador de conexão JDBC (Local e Nuvem)
    └── ServidorCadastro.java # Servidor HTTP, rotas REST e autenticação