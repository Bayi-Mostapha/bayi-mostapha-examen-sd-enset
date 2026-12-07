# Report evidence — screenshots to capture

The stack is left running by `docker compose up -d`. Capture these in order.

1. **`docker compose ps`** — all 8 containers `healthy` (config, discovery, axon-server,
   beneficiary, transfer, gateway, chat-bot, frontend).
2. **Eureka** — http://localhost:8761 → 4 applications registered: `BENEFICIARY-SERVICE`,
   `TRANSFER-SERVICE`, `GATEWAY-SERVICE`, `CHAT-BOT-SERVICE`.
3. **Axon dashboard** — http://localhost:8024 → contexts and the two client applications connected.
4. **Config Server proof** — http://localhost:8888/beneficiary-service/default shows
   `"app.config-source": "config-server"` in the property sources.
5. **Frontend — Beneficiaries tab** — http://localhost:3000 → list of beneficiaries, create form.
6. **Frontend — Transfers tab** — create a transfer, show it `PENDING`, then `EXECUTED` / `REJECTED`
   after the action buttons; show the `422` message for an excessive amount.
7. **Gateway** — http://localhost:8080/api/beneficiaries and
   http://localhost:8080/api/transfers return the same JSON as the frontend.
8. **Chatbot tools** — http://localhost:8080/api/chat/tools lists the 7 MCP tools
   (`list_beneficiaries`, `get_beneficiary`, `search_beneficiaries`, `list_transfers`,
   `get_transfer`, `list_transfers_by_beneficiary`, `get_transfer_statistics`).
9. **Chatbot answers with real data** — Frontend Chat tab:
   - « combien de virements en attente ? » → totals by status + total amount, `toolsUsed:
     ["get_transfer_statistics"]`, `mode: OFFLINE`.
   - « liste les bénéficiaires » → the beneficiary list from the MCP tool.

## Notes for the report

- Event sourcing is real: every command is handled by an Axon aggregate, persisted as events in Axon
  Server, and the read model is rebuilt by projections (`GET /api/beneficiaries/{id}/events`).
- The chatbot calls the services only through MCP (SSE), not through REST or the database.
- `LLM_API_KEY` is empty in `.env`, so the demo shows the deterministic `OFFLINE` mode; with a valid
  key the same tools are offered to the LLM.
