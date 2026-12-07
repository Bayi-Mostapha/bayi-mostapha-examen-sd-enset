## Technical architecture
```mermaid
flowchart LR
  U[Browser] --> F[frontend nginx :3000]
  F -->|/api| G[gateway-service :8080]
  G --> B[beneficiary-service :8081]
  G --> T[transfer-service :8082]
  G --> C[chat-bot-service :8083]
  C -- MCP SSE read tools --> B
  C -- MCP SSE read tools --> T
  C -->|OpenAI-compatible API| L[(LLM provider)]
  B <-->|commands, events, queries| AX[(Axon Server :8124)]
  T <-->|commands, events, queries| AX
  CFG[config-service :8888]
  D[discovery-service Eureka :8761]
  G -.register.-> D
  B -.register.-> D
  T -.register.-> D
  C -.register.-> D
  B -.config.-> CFG
  T -.config.-> CFG
  C -.config.-> CFG
  G -.config.-> CFG
```

## Global class diagram
```mermaid
classDiagram
  class BeneficiaryAggregate { UUID id; String firstName; String lastName; String rib; PersonType personType; boolean deleted }
  class TransferAggregate { UUID id; UUID beneficiaryId; String sourceRib; BigDecimal amount; String description; Instant date; TransferType type; TransferStatus status }
  class PersonType { <<enum>> PHYSICAL MORAL }
  class TransferType { <<enum>> NORMAL INSTANT }
  class TransferStatus { <<enum>> PENDING EXECUTED REJECTED CANCELED }
  class BeneficiaryEntity { <<read model>> }
  class TransferEntity { <<read model>> }
  class CreateBeneficiaryCommand
  class BeneficiaryCreatedEvent
  class CreateTransferCommand
  class TransferCreatedEvent
  class TransferExecutedEvent
  class TransferRejectedEvent
  class TransferCanceledEvent
  BeneficiaryAggregate --> PersonType
  TransferAggregate --> TransferType
  TransferAggregate --> TransferStatus
  CreateBeneficiaryCommand ..> BeneficiaryAggregate : handled by
  BeneficiaryAggregate ..> BeneficiaryCreatedEvent : applies
  CreateTransferCommand ..> TransferAggregate : handled by
  TransferAggregate ..> TransferCreatedEvent : applies
  TransferAggregate ..> TransferExecutedEvent : applies
  TransferAggregate ..> TransferRejectedEvent : applies
  TransferAggregate ..> TransferCanceledEvent : applies
  BeneficiaryCreatedEvent ..> BeneficiaryEntity : projected
  TransferCreatedEvent ..> TransferEntity : projected
  TransferEntity "*" --> "1" BeneficiaryEntity : beneficiaryId (by id only)
```