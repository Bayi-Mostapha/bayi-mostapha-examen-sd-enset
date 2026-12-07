# Bank POC — Bénéficiaires & Virements (Spring Cloud + Axon + Spring AI MCP)

Distributed banking proof-of-concept: CQRS/event sourcing with Axon Server, service discovery and
configuration, an API gateway, a chat assistant over MCP tools, and a React frontend.

## Start the whole stack

```bash
cp .env.example .env      # optional: no secret required, the chatbot runs in OFFLINE mode
docker compose up -d --build
docker compose ps         # wait until every service is "healthy" (about 90 s)
```

Stop without losing Axon data (never use `down -v`):

```bash
docker compose down
```

## URLs

| Component | URL |
| --- | --- |
| Frontend (React, nginx) | http://localhost:3000 |
| Gateway | http://localhost:8080 |
| Eureka dashboard | http://localhost:8761 |
| Config Server | http://localhost:8888 |
| Axon dashboard | http://localhost:8024 |
| Beneficiary service | http://localhost:8081 |
| Transfer service | http://localhost:8082 |
| Chat-bot service | http://localhost:8083 |

## Main workflows

Beneficiaries (through the gateway):

```bash
curl -X POST http://localhost:8080/api/beneficiaries -H 'Content-Type: application/json' \
  -d '{"firstName":"Ahmed","lastName":"Alami","rib":"007780000123456789012345","bankName":"Attijariwafa","personType":"PHYSICAL"}'
curl http://localhost:8080/api/beneficiaries
```

`personType` accepts `PHYSICAL` or `MORAL`. An invalid RIB / missing field returns `400`.

Transfers:

```bash
curl -X POST http://localhost:8080/api/transfers -H 'Content-Type: application/json' \
  -d '{"beneficiaryId":"<id>","sourceRib":"007780000999999999999999","amount":1500,"description":"Salaire","type":"NORMAL"}'
curl -X POST http://localhost:8080/api/transfers/<id>/execute
curl -X POST http://localhost:8080/api/transfers/<id>/reject -H 'Content-Type: application/json' -d '{"reason":"Compte bloqué"}'
curl http://localhost:8080/api/transfers
```

An amount above the available balance is refused with `422 Unprocessable Entity`.

Chat assistant (MCP tools over SSE):

```bash
curl http://localhost:8080/api/chat/tools
curl -X POST http://localhost:8080/api/chat -H 'Content-Type: application/json' \
  -d '{"message":"combien de virements en attente ?"}'
```

The assistant runs in `OFFLINE` mode (deterministic routing, real MCP calls) unless `LLM_API_KEY`
is set in `.env`, in which case it uses the OpenAI-compatible `LLM_BASE_URL`/`LLM_MODEL`. If the
provider is unreachable the request falls back to the offline answer.

## Ports already in use?

The gateway publishes host port `8080`. If another process holds it, change the gateway mapping in
`docker-compose.yml` (`"18080:8080"`) and set the frontend proxy accordingly.
