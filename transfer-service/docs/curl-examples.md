# Transfer Service - curl examples

Base URL: `http://localhost:8082`

## Health
```bash
curl -s http://localhost:8082/actuator/health
```

## Create transfer (201)
```bash
curl -s -X POST http://localhost:8082/api/transfers \
  -H "Content-Type: application/json" \
  -d '{"beneficiaryId":"b1","sourceRib":"011780000012345678901234","amount":1500,"description":"Rent","type":"NORMAL"}'
```

## Execute
```bash
curl -s -X POST http://localhost:8082/api/transfers/{id}/execute
```

## Reject
```bash
curl -s -X POST http://localhost:8082/api/transfers/{id}/reject \
  -H "Content-Type: application/json" \
  -d '{"reason":"fraud"}'
```

## Cancel
```bash
curl -s -X POST http://localhost:8082/api/transfers/{id}/cancel
```

## List (with filters)
```bash
curl -s "http://localhost:8082/api/transfers"
curl -s "http://localhost:8082/api/transfers?status=PENDING"
curl -s "http://localhost:8082/api/transfers?beneficiaryId=b1"
```

## Get by id
```bash
curl -s http://localhost:8082/api/transfers/{id}
```

## Events
```bash
curl -s http://localhost:8082/api/transfers/{id}/events
```

## MCP SSE (check)
```bash
curl -N http://localhost:8082/sse
```