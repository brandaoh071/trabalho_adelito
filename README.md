# Diário do Tempo

Aplicativo Android (Java) para registrar o tempo do dia: você tira **fotos e vídeos do céu**, marca a condição (☀️ Sol, ☁️ Nublado, 🌧️ Chuva), a temperatura e uma observação. O app guarda **onde e quando** cada registro foi feito pelo GPS e mostra tudo num **mapa com o trajeto** por onde você passou.

Trabalho acadêmico de desenvolvimento mobile: SQLite, câmera com a Activity Result API, FileProvider, GPS e navegação entre telas.

## Telas

| Registros | Detalhe | Novo / Editar | Mapa do histórico |
|:---:|:---:|:---:|:---:|
| <img src="docs/prints/lista.png" width="200" alt="Lista de registros"> | <img src="docs/prints/detalhe.png" width="200" alt="Detalhe do registro"> | <img src="docs/prints/formulario.png" width="200" alt="Formulário de registro"> | <img src="docs/prints/mapa.png" width="200" alt="Mapa com o trajeto"> |
| Busca, filtro por condição e contador | Galeria, minimapa e ações | GPS, várias fotos/vídeos e dados do tempo | Pinos numerados, trajeto e linha do tempo |

> Os prints usam dados e imagens de exemplo.

## Funcionalidades

- **CRUD completo** dos registros (criar, listar, editar e excluir)
- **Várias fotos e vídeos por registro**, capturados pela câmera do aparelho
- **GPS**: latitude, longitude, precisão e nome do bairro/cidade de cada registro
- **Mapa do histórico** (OpenStreetMap) com o trajeto em ordem cronológica, distância total e filtro *Hoje / 7 dias / Tudo*
- **Busca** pela observação ou pelo local e **filtro** por condição do tempo
- Miniaturas de fotos (com correção de rotação EXIF) e de vídeos
- Layout que se adapta a telas pequenas e a fonte grande de acessibilidade

## Conceitos aplicados

| Conceito | Onde |
|---|---|
| `SQLiteOpenHelper`, `ContentValues`, `Cursor`, `?` nos filtros | `DatabaseHelper` |
| Relação **1:N** com chave estrangeira e `ON DELETE CASCADE` | tabelas `registros` → `midias` |
| **Transação** ao salvar registro + mídias | `DatabaseHelper.salvar()` |
| **Migração de banco** v1 → v2 → v3 (`ALTER TABLE` e recriação de tabela) | `DatabaseHelper.onUpgrade()` |
| Câmera com `TakePicture` / `CaptureVideo` (Activity Result API) | `FormularioActivity` |
| `FileProvider` e pasta privada do app | `Arquivos`, `res/xml/file_paths.xml` |
| Permissão em tempo de execução (`RequestMultiplePermissions`) | `FormularioActivity` |
| GPS com `LocationManager` (fused/GPS/rede) e `Geocoder` | `Localizador` |
| Navegação entre Activities com `Intent` e extras | `MainActivity` → `DetalheActivity` → `FormularioActivity` |
| `onSaveInstanceState` para não perder a captura em andamento | `FormularioActivity` |

## Estrutura

```
app/src/main/java/com/example/aplicativo_adelito/
├── MainActivity.java         # abas Registros e Mapa
├── DetalheActivity.java      # detalhe com galeria e minimapa
├── FormularioActivity.java   # novo/editar, câmera e GPS
├── DatabaseHelper.java       # SQLite: criação, migrações e CRUD
├── Registro.java, Midia.java, Condicao.java   # modelos
├── RegistroAdapter.java, ParadaAdapter.java   # listas
├── Localizador.java          # posição atual e nome do lugar
├── Mapas.java                # configuração do mapa e pinos numerados
├── Miniatura.java            # miniaturas de foto e vídeo
└── Arquivos.java             # criar, abrir e apagar mídias
```

## Banco de dados

**registros**: `id`, `condicao`, `temperatura`, `observacao`, `data_criacao`, `momento` (ms), `latitude`, `longitude`, `cidade`

**midias**: `id`, `registro_id` → `registros.id` (cascade), `tipo` (FOTO/VIDEO), `caminho`

O banco fica em `/data/data/com.example.aplicativo_adelito/databases/diario_tempo.db`. Para inspecionar com o app rodando, use **View → Tool Windows → App Inspection → Database Inspector**. Exemplo de consulta:

```sql
SELECT condicao, COUNT(*) AS total FROM registros GROUP BY condicao;
```

## Como rodar

Requisitos: **JDK 21**, **Android SDK** (API 36) e um emulador ou celular com Android 7.0 ou mais novo.

```bash
./gradlew installDebug
```

Ou abra a pasta no Android Studio / IntelliJ, escolha o dispositivo e clique em ▶.

No celular, permita a **localização** quando o app pedir. O mapa e o nome do lugar precisam de internet.

## Release automático

Toda tag que começa com `v` gera um APK assinado e publica uma release no GitHub (`.github/workflows/release.yml`):

```bash
git tag v1.0.0
git push origin v1.0.0
```

O APK aparece em **Releases** como `DiarioDoTempo-v1.0.0.apk`.

Antes da primeira release, cadastre estes secrets em **Settings → Secrets and variables → Actions**:

| Secret | Conteúdo |
|---|---|
| `KEYSTORE_BASE64` | a keystore em base64 (`base64 -w0 sua-chave.jks`) |
| `KEYSTORE_PASSWORD` | senha da keystore |
| `KEY_ALIAS` | alias da chave |
| `KEY_PASSWORD` | senha da chave |

Guarde a keystore em lugar seguro e **nunca** a envie para o repositório. Sem ela não é possível publicar atualizações que instalem por cima da versão anterior.

## Créditos

Mapas © [colaboradores do OpenStreetMap](https://www.openstreetmap.org/copyright), servidos por [openstreetmap.de](https://openstreetmap.de), exibidos com [osmdroid](https://github.com/osmdroid/osmdroid).
# trabalho_adelito
# trabalho_adelito
# trabalho_adelito
