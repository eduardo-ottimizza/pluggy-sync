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

### `POST /pluggy/items/delete`: apagar itens na Pluggy

Apaga cada item na Pluggy (`DELETE /items/{id}`) em lotes de 100 ids. Dentro de cada lote, até 10 chamadas rodam ao mesmo tempo, no máximo 200 requisições por minuto (`pluggy.delete.max-requests-per-minute`), e há uma pausa entre os lotes (`pluggy.delete.batch-delay-ms`, padrão `1000` ms). O banco local não é alterado: as linhas de `pluggy_connections` continuam lá. Os ids que falharam aparecem em `failures` e são gravados na tabela `pluggy_delete_fails`.

Header obrigatório:

- `X-API-KEY`: chave da API da Pluggy. É repassada para a Pluggy e não é guardada.

Body (JSON), de 1 a 5000 ids por requisição:

```json
{ "itemIds": ["e8618886-b3ab-4a54-88e7-e0f8dffd8da8", "b233fefc-0aa6-42bf-b7ca-710d17e69085"] }
```
