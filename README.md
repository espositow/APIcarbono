Calculadora de Carbono — EcoRota

Resumo
------
Aplicativo para estimar emissões de CO2 e economia ao escolher modo de transporte (bicicleta, carro combustão, carro elétrico, ônibus) entre dois locais. Projeto dividido em frontend (HTML/CSS/JS + Leaflet) e backend (Java Spring Boot) com endpoint POST /api/calculate.

Estrutura do workspace
----------------------
- backend/  -> Spring Boot (API)
- frontend/ -> index.html, css/, js/

Rodando o backend (Windows PowerShell)
-------------------------------------
1. Entrar na pasta do backend:
   cd "...\APIcarbono\backend"

2. Build e execução (requer Maven e JDK 17+):
   mvn clean package; mvn spring-boot:run

   Alternativa: gerar jar e executar:
   mvn clean package; java -Dors.api.key=YOUR_ORS_KEY -jar target/*.jar

Configurar chave OpenRouteService (opcional)
--------------------------------------------
- O serviço utiliza OpenRouteService (ORS) se a chave estiver disponível. A propriedade esperada é `ors.api.key`.
- Você pode configurar a chave de três formas:
  - Adicionar em `src/main/resources/application.yml`:
    ors:
      api:
        key: YOUR_ORS_KEY
  - Ou passar como propriedade JVM ao executar o jar: `-Dors.api.key=YOUR_ORS_KEY`.
  - Ou definir variável de ambiente (Spring Boot relaxed binding): `ORS_API_KEY=YOUR_ORS_KEY` antes de iniciar a aplicação.

Observação: sem chave ORS o backend usa Nominatim (geocoding) e um servidor público OSRM para roteamento.

Rodando o frontend
------------------
Recomendo servir os arquivos por um servidor estático (evita problemas de CORS/Fetch quando abrir via file://).

Opções simples:
- Usando Python (se disponível):
  cd frontend; python -m http.server 8000
  Abra: http://localhost:8000

- Usando VS Code Live Server: instalar extensão e abrir `frontend/index.html` com Live Server.

Uso
---
O frontend faz POST para `http://localhost:8080/api/calculate` com JSON:
{
  "origin": "Avenida Paulista, São Paulo, BR",
  "destination": "Praça da Sé, São Paulo, BR",
  "vehicleType": "CAR_COMBUSTION",
  "passengers": 1,
  "electricIntensity": 400
}

Resposta (exemplo):
{
  "distance_km": 3.21,
  "emission_g": 616.32,
  "emission_kg": 0.61632,
  "reference_emission_g": 616.32,
  "reference_emission_kg": 0.61632,
  "saved_g": 0.0,
  "saved_kg": 0.0,
  "saved_percent": 0.0,
  "geojson": { ... } // opcional, usado pelo Leaflet
}

Testando com curl (exemplo)
--------------------------
curl -X POST http://localhost:8080/api/calculate -H "Content-Type: application/json" -d "{\"origin\":\"Avenida Paulista, SP\",\"destination\":\"Praça da Sé, SP\",\"vehicleType\":\"CAR_COMBUSTION\",\"passengers\":1}"

Notas importantes
-----------------
- O backend usa Nominatim para geocoding. Respeite a política de uso (rate limits, User-Agent). Em produção deve usar uma chave/comercialização apropriada.
- Valores de fatores de emissão são aproximados e configuráveis no código (`RouteService`). Ajuste conforme fonte local para maior precisão.
- Para testes rápidos, o serviço funciona sem chave ORS; resultados dependem da disponibilidade dos serviços públicos (Nominatim/OSRM).

Próximos passos recomendados
---------------------------
- Ajustar/parametrizar fatores e consumo elétrico por perfil de veículo.
- Tratar mensagens de erro no frontend (ex.: origem/destino não localizados).
- Adicionar cache de geocoding para reduzir chamadas externas.
- Configurar CI/CD e deploy (containerizar backend + CDN para frontend).

Se quiser, eu posso:
- Gerar `application.yml` de exemplo com placeholders.
- Melhorar mensagens de erro no frontend.
- Implementar testes unitários para o backend.
