# Checkerly

O **Checkerly** é uma aplicação web desenvolvida como projeto de extensão acadêmica, com o objetivo de **organizar eventos**, **gerenciar inscrições** e **validar a presença dos participantes** de forma segura, utilizando **QR Code** e **verificação de localização**, evitando fraudes na emissão de certificados.

Este repositório contém **exclusivamente o código do back-end** da aplicação.

## Visão Geral do Projeto

A API é responsável por:

- Cadastrar e autenticar os dois perfis da plataforma:
  - **Organizadores**, que criam e gerenciam eventos
  - **Participantes**, que se inscrevem e confirmam presença
- Armazenar os eventos com:
  - Nome e assunto do evento
  - Data de início, data de término e horário
  - Localização (latitude e longitude), usada pelo front-end para validar a presença no local
  - Lista de participantes
- Gerar o **certificado em PDF** e enviá-lo **automaticamente por e-mail** quando a presença é confirmada

## Funcionalidades do Back-end

- Cadastro e login de participantes e organizadores, com emissão de token **JWT**
- Criação, consulta, edição e exclusão de eventos, participantes e organizadores
- Busca de eventos por assunto
- Busca completa por texto e intervalo de datas
- Confirmação de presença via QR Code, com envio do certificado
- Geração de certificado em PDF (A4 paisagem)
- Envio de e-mail em HTML com o certificado em anexo
- Carga opcional de dados de exemplo para desenvolvimento (`SEED_DATA=true`)

## Tecnologias Utilizadas (Back-end)

- **Java 21**
- **Spring Boot 3.3**
- **Spring Web**
- **Spring Security**
- **Spring Data MongoDB**
- **MongoDB**
- **JWT** (Auth0 java-jwt)
- **BCrypt**
- **Apache PDFBox**
- **Spring Mail** (SMTP)
- **Lombok**
- **Maven**

## Autenticação e Segurança

- As senhas são armazenadas com hash **BCrypt**.
- O login retorna um **token JWT** assinado com HMAC256, válido por **2 horas**. No cadastro, o token também é enviado em um cookie `httpOnly`.
- A API é **stateless**: cada requisição protegida é validada pelo token, sem sessão no servidor.
- O **CORS** aceita requisições do front-end em `http://localhost:5173`.

**Rotas públicas:** login, cadastros, confirmação de presença (`/auth/validate/qr`) e envio de e-mail (`/email`).
**Rotas protegidas:** todas as demais exigem o cabeçalho `Authorization: Bearer <token>`.

## Certificados

Quando a presença do participante é confirmada, a API:

1. Gera o certificado em **PDF** (A4 paisagem), em memória, sem gravar arquivos no servidor
2. Monta um e-mail em **HTML** a partir do template `template-email.html`, com o nome do participante e do evento
3. Envia o e-mail com o certificado em anexo

A arte do certificado fica em `BackEnd/src/main/resources/certificado.jpg`. Se esse arquivo não existir, a API gera um certificado simples, com moldura, o nome do participante e o nome do evento.

## Rotas da API

### Autenticação

| Método | Rota | Descrição |
| --- | --- | --- |
| POST | `/auth/login` | Login de participante ou organizador (retorna o token JWT) |
| POST | `/auth/register/user` | Cadastro de participante |
| POST | `/auth/register/organizer` | Cadastro de organizador |
| POST | `/auth/register/event` | Cadastro de evento |
| POST | `/auth/validate/qr` | Confirma a presença e envia o certificado por e-mail |

### Eventos

| Método | Rota | Descrição |
| --- | --- | --- |
| POST | `/event` | Cria um evento |
| GET | `/event/{id}` | Detalhes de um evento |
| PUT | `/event/{id}` | Atualiza um evento |
| DELETE | `/event/{id}` | Exclui um evento |
| GET | `/event/assuntosearch?text=` | Busca eventos por assunto |
| GET | `/event/fullsearch?text=&minDate=&maxDate=` | Busca por texto e intervalo de datas (`yyyy-MM-dd`) |

### Participantes e organizadores

| Método | Rota | Descrição |
| --- | --- | --- |
| POST | `/user` · `/organizer` | Cria |
| GET | `/user/{id}` · `/organizer/{id}` | Detalhes |
| PUT | `/user/{id}` · `/organizer/{id}` | Atualiza |
| DELETE | `/user/{id}` · `/organizer/{id}` | Exclui |

### E-mail

| Método | Rota | Descrição |
| --- | --- | --- |
| POST | `/email?name=&eventName=` | Envia o certificado para o e-mail informado no corpo da requisição |

## Integração com Front-end

O front-end da aplicação foi desenvolvido separadamente e é responsável por:

- Interface para criação, listagem e visualização de eventos
- Inscrição de participantes
- Leitura e interação com o QR Code
- Mapa interativo
- Coleta da localização do usuário no momento da confirmação de presença

### Tecnologias do Front-end

- **React**
- **TypeScript**
- **Leaflet**
- **OpenStreetMap**

**Repositório do Front-end:**
[Checkerly-FrontEnd](https://github.com/Pedro-Andre/Checkerly-FrontEnd)

## Como Executar o Back-end Localmente

### Pré-requisitos

- **Java 21**
- **MongoDB** (local ou Atlas)
- Uma conta de e-mail com acesso SMTP (o projeto usa o Gmail, com uma **senha de app**)

O Maven não precisa estar instalado: o projeto inclui o Maven Wrapper (`mvnw`).

### Clone este repositório

```bash
git clone https://github.com/LuScaAndrade/Checkerly-Back.git
```

### Acesse a pasta do projeto

```bash
cd Checkerly-Back/BackEnd
```

### Configure as variáveis de ambiente

| Variável | Descrição |
| --- | --- |
| `MONGO_URI` | String de conexão do MongoDB |
| `JWT_KEY` | Chave secreta usada para assinar os tokens JWT |
| `EMAIL` | Endereço de e-mail que envia os certificados |
| `EMAIL_KEY` | Senha de app do e-mail |
| `SEED_DATA` | Opcional. Com `true`, cria participantes, um organizador e um evento de exemplo quando o banco está vazio (senha `1234`). Use só em desenvolvimento. |

No Linux ou macOS:

```bash
export MONGO_URI="mongodb://localhost:27017/checkerly"
export JWT_KEY="uma-chave-secreta-longa"
export EMAIL="seu-email@gmail.com"
export EMAIL_KEY="sua-senha-de-app"
```

No Windows (PowerShell):

```powershell
$env:MONGO_URI="mongodb://localhost:27017/checkerly"
$env:JWT_KEY="uma-chave-secreta-longa"
$env:EMAIL="seu-email@gmail.com"
$env:EMAIL_KEY="sua-senha-de-app"
```

### Execute a aplicação

```bash
./mvnw spring-boot:run
```

### ou, no Windows

```bash
mvnw.cmd spring-boot:run
```

A API fica disponível em `http://localhost:8080`.

### Gere o pacote para deploy

```bash
./mvnw clean package
java -jar target/BackEnd-0.0.1-SNAPSHOT.jar
```
