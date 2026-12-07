# Preuves de vérification — rapport

La plateforme est laissée démarrée par `docker compose up -d`. Les preuves ci-dessous sont des
sorties de commandes et des réponses HTTP uniquement.

## 1. Tous les conteneurs sont sains

```bash
docker compose ps
```

Attendu : les 8 conteneurs `config-service`, `discovery-service`, `axon-server`,
`beneficiary-service`, `transfer-service`, `gateway-service`, `chat-bot-service` et `frontend`
sont à l'état `healthy`.

## 2. Enregistrement Eureka

```bash
curl -s http://localhost:8761/eureka/apps -H 'Accept: application/json'
```

Attendu : 4 applications enregistrées — `BENEFICIARY-SERVICE`, `TRANSFER-SERVICE`,
`GATEWAY-SERVICE`, `CHAT-BOT-SERVICE`.

## 3. Connexion Axon Server

```bash
docker logs bank-poc-beneficiary-service-1 2>&1 | grep -i "connected to axon"
docker logs bank-poc-transfer-service-1 2>&1 | grep -i "connected to axon"
```

Attendu : `Successfully connected to axon-server:8124` pour les deux services ; les événements sont
persistés et les projections alimentent les modèles de lecture.

## 4. Configuration centralisée

```bash
curl -s http://localhost:8888/beneficiary-service/default | grep -i "config-source"
```

Attendu : `"app.config-source": "config-server"` dans les sources de propriétés.

## 5. Bénéficiaires via la passerelle

```bash
curl -s -o /dev/null -w '%{http_code}\n' -X POST http://localhost:8080/api/beneficiaries \
  -H 'Content-Type: application/json' \
  -d '{"firstName":"Ahmed","lastName":"Alami","rib":"007780000123456789012345","bankName":"Attijariwafa","personType":"PHYSICAL"}'
curl -s http://localhost:8080/api/beneficiaries
```

Attendu : `201` à la création, puis `200` avec la liste des bénéficiaires. Une requête invalide
renvoie `400`.

## 6. Cycle de vie des virements

```bash
curl -s -X POST http://localhost:8080/api/transfers -H 'Content-Type: application/json' \
  -d '{"beneficiaryId":"<id>","sourceRib":"007780000999999999999999","amount":1500,"description":"Salaire","type":"NORMAL"}'
curl -s -X POST http://localhost:8080/api/transfers/<id>/execute
curl -s -X POST http://localhost:8080/api/transfers/<id>/reject -H 'Content-Type: application/json' -d '{"reason":"Compte bloqué"}'
```

Attendu : le virement passe à `PENDING`, puis `EXECUTED` après exécution et `REJECTED` après rejet.
Un montant supérieur au solde renvoie `422` avec `{"error":"Unprocessable Entity","message":"Insufficient balance"}`.

## 7. Passerelle et frontend

```bash
curl -s -o /dev/null -w '%{http_code}\n' http://localhost:3000
curl -s http://localhost:3000/api/beneficiaries | head -c 200
curl -s http://localhost:3000/api/chat/tools | head -c 200
```

Attendu : `200` sur le frontend ; les routes `/api/*` proxifiées par nginx renvoient les mêmes
données JSON que la passerelle sur le port 8080.

## 8. Outils MCP exposés au chatbot

```bash
curl -s http://localhost:8080/api/chat/tools
```

Attendu : les 7 outils `list_beneficiaries`, `get_beneficiary`, `search_beneficiaries`,
`list_transfers`, `get_transfer`, `list_transfers_by_beneficiary`, `get_transfer_statistics`.

## 9. Réponses du chatbot avec de vraies données

```bash
curl -s -X POST http://localhost:8080/api/chat -H 'Content-Type: application/json' \
  -d '{"message":"combien de virements en attente ?"}'
curl -s -X POST http://localhost:8080/api/chat -H 'Content-Type: application/json' \
  -d '{"message":"liste les beneficiaires"}'
```

Attendu : la première réponse contient les totaux par statut et le montant total avec
`toolsUsed:["get_transfer_statistics"]` et `mode: "OFFLINE"` ; la seconde renvoie la liste des
bénéficiaires obtenue via l'outil MCP `list_beneficiaries`.

## Notes pour le rapport

- L'event sourcing est réel : chaque commande est traitée par un agrégat Axon, persistée sous forme
  d'événements dans Axon Server, et le modèle de lecture est reconstruit par les projections
  (`GET /api/beneficiaries/{id}/events`).
- Le chatbot n'appelle les services que via MCP (SSE), jamais par REST ni directement en base.
- `LLM_API_KEY` est vide dans `.env`, la démonstration montre donc le mode déterministe `OFFLINE` ;
  avec une clé valide, les mêmes outils sont proposés au LLM.
