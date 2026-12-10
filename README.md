# Salva os dados da pluggy no banco de dados

Serviço Spring Boot que consulta os itens da API da Pluggy, guarda cada um no PostgreSQL com o JSON completo e permite buscar essas conexões por `clientUserId`.

## Configuração


Na primeira execução, a tabela `pluggy_connections` é criada no banco configurado.

## Rotas

### `POST /pluggy/items`: salvar no banco de dados

Percorre todas as páginas de `GET /v2/items` da Pluggy e salva os itens cujo conector tem o nome informado. Itens cujo `id` já está no banco são pulados, então rodar de novo não duplica.

Header obrigatório:

- `X-API-KEY`: chave da API da Pluggy. É repassada para a Pluggy e não é guardada.

Body (JSON):

```json
{ "connectorName": "Nubank Empresas" }
```

##
### `GET /pluggy/items?clientUserId=...`: buscar conexões de um cliente

Retorna todas as conexões salvas com esse `clientUserId`, com o JSON completo em `information`.

##
