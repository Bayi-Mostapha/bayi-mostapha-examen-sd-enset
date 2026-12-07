# Bank POC — Bénéficiaires & Virements (Spring Cloud + Axon + Spring AI MCP)

Preuve de concept bancaire distribuée : CQRS / event sourcing avec Axon Server, découverte de
services et configuration centralisée, une passerelle API, un assistant conversationnel qui
manipule les services via des outils MCP, et un frontend React.

## Démarrage de la plateforme complète

```bash
cp .env.example .env      # facultatif : aucun secret n'est requis, le chatbot démarre en mode OFFLINE
docker compose up -d --build
docker compose ps         # attendre que tous les services soient "healthy" (environ 90 s)
```

Arrêt **sans perdre les données Axon** (ne jamais utiliser `down -v`) :

```bash
docker compose down
```

## URLs

| Composant | URL |
| --- | --- |
| Frontend (React, nginx) | http://localhost:3000 |
| Passerelle (gateway) | http://localhost:8080 |
| Tableau de bord Eureka | http://localhost:8761 |
| Config Server | http://localhost:8888 |
| Tableau de bord Axon | http://localhost:8024 |
| Service bénéficiaires | http://localhost:8081 |
| Service virements | http://localhost:8082 |
| Service chatbot | http://localhost:8083 |

## Principaux scénarios

### Bénéficiaires (via la passerelle)

```bash
curl -X POST http://localhost:8080/api/beneficiaries -H 'Content-Type: application/json' \
  -d '{"firstName":"Ahmed","lastName":"Alami","rib":"007780000123456789012345","bankName":"Attijariwafa","personType":"PHYSICAL"}'
curl http://localhost:8080/api/beneficiaries
```

`personType` accepte `PHYSICAL` ou `MORAL`. Un RIB invalide ou un champ manquant renvoie `400`.

### Virements

```bash
curl -X POST http://localhost:8080/api/transfers -H 'Content-Type: application/json' \
  -d '{"beneficiaryId":"<id>","sourceRib":"007780000999999999999999","amount":1500,"description":"Salaire","type":"NORMAL"}'
curl -X POST http://localhost:8080/api/transfers/<id>/execute
curl -X POST http://localhost:8080/api/transfers/<id>/reject -H 'Content-Type: application/json' -d '{"reason":"Compte bloqué"}'
curl http://localhost:8080/api/transfers
```

Un montant supérieur au solde disponible est refusé avec `422 Unprocessable Entity`.

### Assistant conversationnel (outils MCP en SSE)

```bash
curl http://localhost:8080/api/chat/tools
curl -X POST http://localhost:8080/api/chat -H 'Content-Type: application/json' \
  -d '{"message":"combien de virements en attente ?"}'
```

L'assistant fonctionne en mode `OFFLINE` (routage déterministe, vrais appels MCP) sauf si
`LLM_API_KEY` est renseignée dans `.env` : il utilise alors l'API compatible OpenAI définie par
`LLM_BASE_URL` / `LLM_MODEL`. Si le fournisseur est injoignable, la requête retombe sur la réponse
hors ligne.

## Port 8080 déjà utilisé ?

La passerelle publie le port hôte `8080`. Si un autre processus l'occupe, modifiez le mapping de la
passerelle dans `docker-compose.yml` (par exemple `"18080:8080"`) et adaptez le proxy du frontend.
