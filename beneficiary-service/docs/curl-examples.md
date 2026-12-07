# Beneficiary Service - curl examples

Base URL: `http://localhost:8081`

## Health
```bash
curl -s http://localhost:8081/actuator/health
```

## Create beneficiary
```bash
curl -s -X POST http://localhost:8081/api/beneficiaries \
  -H "Content-Type: application/json" \
  -d '{"firstName":"Ahmed","lastName":"Alaoui","rib":"011780000012345678901234","personType":"PHYSICAL"}'
```

## Get all
```bash
curl -s http://localhost:8081/api/beneficiaries
```

## Get by id
```bash
curl -s http://localhost:8081/api/beneficiaries/{id}
```

## Update
```bash
curl -s -X PUT http://localhost:8081/api/beneficiaries/{id} \
  -H "Content-Type: application/json" \
  -d '{"firstName":"Ahmed","lastName":"Bennani","rib":"011780000012345678901234","personType":"MORAL"}'
```

## Delete
```bash
curl -s -X DELETE http://localhost:8081/api/beneficiaries/{id}
```

## Events
```bash
curl -s http://localhost:8081/api/beneficiaries/{id}/events
```

## MCP SSE (check)
```bash
curl -N http://localhost:8081/sse
```