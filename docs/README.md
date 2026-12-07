# Sistema hospitalar

> **Pontifícia Universidade Católica de Minas Gerais (PUC Minas)**  
> **Curso:** Bacharelado em Engenharia de Software  
> **Disciplina:** Programação Modular  
> **Sprint:** 2 – Implementação da API REST, Modelo de Domínio e Regras de Negócio  

---

## Estado verificado da entrega

As regras do domínio Java estão em `classes/`, um projeto Maven independente com testes JUnit 5.

A API Spring Boot mantém seus modelos de persistência e utiliza as classes de
`classes/` para validar e executar as operações de atendimento. As rotas existentes
foram preservadas, com ações adicionais de consultas, altas e observações, além de
emergências, cirurgias, encaminhamentos e histórico. Consulte o [guia do backend](../backend/README.md).
O frontend consulta a API em `http://localhost:8080` por padrão. Configure `VITE_API_URL` para usar outro endereço.

Os PDFs não definem tipos de quarto. A API distingue `INTERNACAO` e `CIRURGIA`; confirme com o professor se essa divisão atende à especificação.

## Sumário

1. [Sobre o projeto](#sobre-o-projeto)
2. [Objetivos da Sprint 2](#objetivos-da-sprint-2)
3. [Arquitetura do projeto](#arquitetura-do-projeto)
4. [Regras de negócio do domínio](#regras-de-negócio-do-domínio)
5. [Máquinas de estado](#máquinas-de-estado)
6. [Endpoints da API REST](#endpoints-da-api-rest)
7. [Como executar](#como-executar)
8. [Estrutura de pastas](#estrutura-de-pastas)
9. [Documentos de apoio](#documentos-de-apoio)

---

## Sobre o projeto

Sistema para cadastrar pacientes e profissionais e acompanhar consultas, internações e leitos. As regras de domínio ficam em `classes/`, a API em `backend/` e a interface em `frontend/`.

---

## Objetivos da Sprint 2

Evoluir o sistema desenvolvido na Sprint 1 com as seguintes entregas:
1. **Diagrama de Classes atualizado:** Representando a hierarquia de profissionais e modalidades de atendimento.
2. **Classes de domínio com regras de negócio implementadas:** Validações de pré-condições, compatibilidade de especialidades e restrições de transição.
3. **Endpoints REST no Spring Boot:**
   - `/pacientes`
   - `/profissionais`
   - `/consultas`
   - `/internacoes`
   - `/quartos`
4. **Implementação das regras de negócio:** Categorias de profissionais, modalidades de atendimento, situações de consultas, procedimentos cirúrgicos e tipos de quartos.

---

## Arquitetura do projeto

A solução tem três módulos:

```
trabalho-pratico-programacao-modular/
├── backend/      # API REST construída com Spring Boot e MongoDB
├── frontend/     # Interface React + TypeScript + Vite + TanStack Router
└── classes/      # Modelagem pura dos objetos de domínio e regras de negócio em Java
```

---

## Regras de negócio do domínio

Para as regras numeradas, consulte [REGRAS_DE_NEGOCIO.md](./REGRAS_DE_NEGOCIO.md).

### 1. Categorias de Profissionais de Saúde
* **Profissional (Superclasse):** Contém registro profissional único (CRM), nome, telefone e e-mail.
* **Médico Clínico Geral:** Realiza consultas de rotina, avaliações iniciais e pode encaminhar pacientes para especialistas.
* **Médico Especialista:** Possui uma `AreaAtuacao` associada (`CARDIOLOGIA`, `NEUROLOGIA`, `ORTOPEDIA`). A API permite filtrar os cadastros por especialidade; o cadastro é convertido para a classe de domínio correspondente ao executar as operações.
* **Médico Cirurgião:** Possui uma `AreaAtuacaoCirurgica` (`CIRURGIA_GERAL`, `CIRURGIA_CARDIOVASCULAR`, `NEUROCIRURGIA`). É o único profissional habilitado a ser o cirurgião responsável por procedimentos cirúrgicos.

### 2. Modalidades de Atendimento (Polimorfismo)
* **Atendimento (Superclasse Abstrata):** Reúne atributos comuns (`id`, `paciente`, `profissional`, `observacoes`); `Consulta` concentra `motivo`, `dataHora` e `situacao` e declara o método abstrato `validarCondicoes()`.
* **Consulta de Rotina:** Destinada à avaliação geral do paciente; realizada por Clínico Geral.
* **Consulta Especializada:** **Exige compatibilidade rigorosa** entre a área da consulta solicitada e a especialidade do médico alocado. Médicos com especialidade divergente são rejeitados.
* **Atendimento de Emergência:** Possui prioridade de risco obrigatória (`BAIXA`, `MODERADA`, `ALTA`, `CRITICA`) e controle de fila (`AGUARDANDO`, `EM_ATENDIMENTO`, `CONCLUIDO`).
* **Procedimento Cirúrgico:** Deve possuir cirurgião compatível, tipo de cirurgia, observações pré e pós-operatórias, datas previstas e efetivas.
  - Um procedimento só pode ser concluído depois de iniciado (`EM_ANDAMENTO`). Não pode passar diretamente de `AGENDADO` para `CONCLUIDO`.

---

## Máquinas de estado

### Ciclo de Vida da Consulta (`SituacaoConsulta`)

```mermaid
stateDiagram-v2
    [*] --> AGENDADA : Criar Consulta
    
    AGENDADA --> CONFIRMADA : Confirmar Presença
    AGENDADA --> EM_ATENDIMENTO : Iniciar Consulta
    AGENDADA --> CANCELADA : Cancelar Agendamento
    AGENDADA --> NAO_COMPARECEU : Paciente Faltou

    CONFIRMADA --> EM_ATENDIMENTO : Iniciar Consulta
    CONFIRMADA --> CANCELADA : Cancelar
    CONFIRMADA --> NAO_COMPARECEU : Paciente Faltou

    EM_ATENDIMENTO --> CONCLUIDA : Finalizar Consulta
    EM_ATENDIMENTO --> CANCELADA : Interromper Consulta

    CONCLUIDA --> [*]
    CANCELADA --> [*]
    NAO_COMPARECEU --> [*]
```

* **Imutabilidade:** Consultas `CONCLUIDA`, `CANCELADA` ou `NAO_COMPARECEU` são estados terminais. Uma consulta concluída nunca pode retroceder para agendada ou em atendimento.

### Ciclo de Vida do Procedimento Cirúrgico (`SituacaoProcedimento`)

```mermaid
stateDiagram-v2
    [*] --> AGENDADO : Agendar Procedimento
    
    AGENDADO --> EM_ANDAMENTO : Iniciar Cirurgia (Preenche data efetiva)
    AGENDADO --> CANCELADO : Cancelar
    
    EM_ANDAMENTO --> CONCLUIDO : Concluir Cirurgia (Gera laudo pós-operatório)
    EM_ANDAMENTO --> CANCELADO : Interromper Procedimento

    CONCLUIDO --> [*]
    CANCELADO --> [*]
```

---

## Endpoints da API REST

A API preserva os cadastros existentes e expõe as ações do domínio. Os corpos de requisição e as demais rotas estão no [guia do backend](../backend/README.md):

| Método | Endpoint | Descrição |
| :--- | :--- | :--- |
| `GET / POST` | `/pacientes` | Listagem e cadastro de pacientes com validação de CPF e dados |
| `GET / PUT / DELETE` | `/pacientes/{id}` | Busca, atualização e remoção de paciente por ID |
| `GET / POST` | `/profissionais` | Listagem e cadastro de profissionais com especialidades e CRM |
| `GET / PUT / DELETE` | `/profissionais/{id}` | Busca, atualização e remoção de profissional de saúde |
| `GET / POST` | `/consultas` | Listagem e agendamento de consultas de rotina e especializadas |
| `PATCH` | `/consultas/{id}/confirmar, /iniciar, /concluir, /cancelar ou /ausencia` | Transição controlada de situação (confirmar, iniciar, concluir, cancelar) |
| `GET / POST` | `/internacoes` | Gestão de internações hospitalares e alocação de leitos |
| `PATCH` | `/internacoes/{id}/alta` | Registro de alta médica com liberação automática do quarto |
| `GET / POST` | `/quartos` | Listagem de quartos e controle de disponibilidade e capacidade |

---

## Como executar

### Pré-requisitos
- **Java JDK 25** instalado e configurado no `PATH`
- **Maven 3.9+** (não há wrapper incluído)
- **Node.js 18+** e **npm**

---

### Desenvolvimento

Abra dois terminais na raiz do projeto. Execute o backend no primeiro:

```sh
mvn -pl backend spring-boot:run
```

No segundo terminal, inicie o frontend:

```sh
cd frontend && npm run dev
```

---

### Testar o domínio

Na raiz do repositório, execute:

```sh
mvn -f classes/pom.xml test
java -cp classes/target/classes Main
```

O Maven compila as pastas Java atuais e executa os testes em
`classes/src/test/java`. Não é necessário iniciar o Spring Boot ou um banco de dados.

---

## Estrutura de pastas

- `classes/`: domínio Java, demonstração `Main`, `pom.xml` e testes em `src/test/java`.
- `backend/`: API Spring Boot, persistência MongoDB, integração com o domínio e testes das rotas e serviços.
- `frontend/`: interface React que consulta a API.
- `docs/`: documentação e diagrama da Sprint 2.

## Documentos de apoio

- [Regras de negócio e limites da integração](./REGRAS_DE_NEGOCIO.md)
- [Rotas e execução do backend](../backend/README.md)
- [Diagrama da Sprint 2](./Diagrama%20Sprint%202.pdf)
