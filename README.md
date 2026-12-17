# Agenda de Exames de Imagem

[![CI](https://github.com/Emanuel-Almada/agenda-exames/actions/workflows/ci.yml/badge.svg)](https://github.com/Emanuel-Almada/agenda-exames/actions/workflows/ci.yml)

Sistema web para uma clínica de **diagnóstico por imagem** organizar a agenda de exames:
ressonância magnética, tomografia, raio-X, ultrassonografia, mamografia e densitometria.

O projeto tem duas partes:

- **API REST** em **Java 21 + Spring Boot 4**, com login por **JWT**, banco **MySQL** (ou H2 para testes) e testes com **JUnit 5 + Mockito**.
- **Front-end** em **Angular 22**, com login, agenda do dia, cadastro de pacientes e marcação de exames com os horários livres.

> Trabalhei como técnico de ressonância magnética e tomografia, e criei este projeto a partir de problemas reais
> que via na rotina de agendamento: equipamento com horário duplicado, paciente marcado em dois exames
> ao mesmo tempo, contraste pedido para exame que não usa contraste.

![Agenda do dia](docs/agenda.jpg)

![Novo agendamento com horários livres](docs/novo-agendamento.jpg)

## Funcionalidades

- Login com e-mail e senha; a API devolve um **token JWT** que o front-end envia em cada requisição.
- Dois perfis: **ADMIN** e **RECEPCAO**. Só o ADMIN pode excluir pacientes.
- Cadastro, edição, busca e exclusão de **pacientes** (o **CPF é validado** e não pode se repetir).
- **Agenda do dia** com resumo (total, a confirmar, confirmados, realizados) e filtro por status.
- **Novo agendamento** mostrando só os **horários livres** do equipamento no dia escolhido.
- Mudança de status: **agendado → confirmado → realizado**, ou **cancelado**.

## Regras de negócio

| Regra | Onde está |
|---|---|
| A clínica funciona de segunda a sábado, das 07:00 às 19:00, e o exame precisa terminar até 19:00 | `AgendamentoService` |
| Os horários começam de 15 em 15 minutos | `AgendamentoService` |
| Cada tipo de exame tem uma duração (ex.: ressonância 45 min, raio-X 15 min) | `TipoExame` |
| Dois exames do mesmo tipo não podem se sobrepor (um equipamento por tipo) | `AgendamentoService` |
| O mesmo paciente não pode ter dois exames ao mesmo tempo | `AgendamentoService` |
| Contraste só em ressonância e tomografia | `AgendamentoService` |
| É preciso agendar com pelo menos 1 hora de antecedência | `AgendamentoService` |
| Exame realizado não pode ser cancelado | `Agendamento` |
| Paciente com exames não pode ser excluído | `PacienteService` |

## Tecnologias

**Back-end:** Java 21, Spring Boot 4, Spring Web MVC, Spring Data JPA (Hibernate), Spring Security
(OAuth2 Resource Server com JWT HS256), Bean Validation, MySQL 8, H2, Maven.

**Front-end:** Angular 22 (componentes standalone, signals, formulários reativos, rotas com *lazy loading*,
interceptor HTTP e *guard* de autenticação), TypeScript e CSS puro.

**Testes e entrega:** JUnit 5, Mockito, AssertJ, MockMvc, Vitest, Docker, Docker Compose e GitHub Actions.

## Como rodar

### Opção 1: sem Docker (mais simples)

Precisa ter instalado: **Java 21 ou mais novo**, **Maven** e **Node.js 22 ou mais novo**.

1. Suba a API. Ela usa o banco H2 em memória, então não é preciso instalar MySQL.

   ```bash
   cd api
   mvn spring-boot:run
   ```

2. Em outro terminal, suba o front-end:

   ```bash
   cd web
   npm install
   npm start
   ```

3. Abra http://localhost:4200 e entre com um dos usuários de teste:

   | Perfil | E-mail | Senha |
   |---|---|---|
   | Recepção | `recepcao@clinica.dev` | `recepcao123` |
   | Administrador | `admin@clinica.dev` | `admin123` |

A API já começa com 3 pacientes e 4 exames de exemplo no próximo dia útil.

### Opção 2: com Docker (API + front-end + MySQL)

```bash
docker compose up --build
```

Depois abra http://localhost:4200. Os dados ficam salvos no MySQL, num volume do Docker.

## Endpoints da API

Todos, menos o login, exigem o cabeçalho `Authorization: Bearer <token>`.

| Método | Caminho | O que faz |
|---|---|---|
| POST | `/auth/login` | Faz login e devolve o token |
| GET | `/pacientes?busca=` | Lista pacientes (com busca por nome) |
| GET | `/pacientes/{id}` | Busca um paciente |
| POST | `/pacientes` | Cadastra paciente |
| PUT | `/pacientes/{id}` | Atualiza paciente |
| DELETE | `/pacientes/{id}` | Exclui paciente (só ADMIN) |
| GET | `/tipos-exame` | Lista os tipos de exame e a duração de cada um |
| GET | `/agendamentos?data=&status=&pacienteId=` | Lista agendamentos com filtros |
| GET | `/agendamentos/horarios-disponiveis?tipoExame=&data=` | Horários livres de um equipamento no dia |
| GET | `/agendamentos/{id}` | Busca um agendamento |
| POST | `/agendamentos` | Agenda um exame |
| PATCH | `/agendamentos/{id}/confirmar` | Confirma |
| PATCH | `/agendamentos/{id}/realizar` | Marca como realizado |
| PATCH | `/agendamentos/{id}/cancelar` | Cancela |

Exemplo de agendamento:

```bash
curl -X POST http://localhost:8080/agendamentos \
  -H "Authorization: Bearer SEU_TOKEN" \
  -H "Content-Type: application/json" \
  -d '{"pacienteId": 1, "tipoExame": "TOMOGRAFIA", "dataHora": "2027-01-04T10:00", "comContraste": true}'
```

Os erros sempre voltam no mesmo formato JSON, por exemplo:

```json
{ "status": 422, "erro": "Unprocessable Content", "mensagem": "O paciente já tem outro exame neste horário.", "campos": [] }
```

## Testes

```bash
cd api && mvn test                 # 23 testes: unitários (regras) + integração (HTTP, segurança, banco)
cd web && npm test -- --watch=false  # 9 testes do front-end
```

Os testes das regras de agendamento usam um **relógio fixo** (`Clock`), para darem sempre o mesmo resultado,
seja qual for o dia em que rodarem.

## Estrutura

```
agenda-exames/
├── api/                      # Spring Boot
│   └── src/main/java/br/com/agendaexames/
│       ├── agendamento/      # entidade, regras, controller
│       ├── paciente/
│       ├── usuario/
│       ├── auth/             # login e geração do token JWT
│       ├── config/           # segurança, CORS, dados iniciais
│       └── erro/             # tratamento de erros padronizado
├── web/                      # Angular
│   └── src/app/
│       ├── core/             # serviços HTTP, autenticação, interceptor, guard
│       ├── layout/           # cabeçalho e menu
│       └── pages/            # login, agenda, pacientes, novo agendamento
├── docker-compose.yml
└── .github/workflows/ci.yml  # roda os testes no GitHub a cada push
```

## Próximos passos

- Remarcar um exame (mudar data e hora).
- Mais de um equipamento por tipo de exame (ex.: duas salas de raio-X).
- Documentação interativa da API com Swagger / OpenAPI.
- Migrações de banco com Flyway.
