# Meus Aportes

Aplicativo Android em **Kotlin + Jetpack Compose** (Material 3) para acompanhar a evolução financeira a partir de aportes mensais corrigidos pela **taxa Selic oficial do Banco Central do Brasil (BCB)** — 100% em português do Brasil, valores em R$, sem conta e sem servidor próprio.

> **Aviso:** Todas as projeções e saldos apresentados são **estimativas brutas**, antes de Imposto de Renda, IOF, taxas e inflação, e não constituem recomendação de investimento.

---

## Funcionalidades

- **Selic automática (API pública do Banco Central - SGS)**
  - Consulta automática ao abrir o app e ao tocar em **Atualizar**:
    - Selic meta anual (série `432`): `https://api.bcb.gov.br/dados/serie/bcdata.sgs.432/dados/ultimos/1?formato=json`
    - Selic acumulada no mês (série `4390`, opcional para conferência): `https://api.bcb.gov.br/dados/serie/bcdata.sgs.4390/dados/ultimos/1?formato=json`
  - Exibe na tela inicial: `"Selic atual: X,XX% ao ano (Banco Central, atualizado em DD/MM/AAAA)"`.
  - Cache local em DataStore: se estiver sem internet, usa a última taxa salva e exibe o aviso `"Sem conexão — usando última taxa salva"` com botão **Tentar novamente**.
  - Conversão anual → mensal: `(1 + selic_anual)^(1/12) - 1`.
- **Cadastro de aportes (Room local)**
  - Valor, data (com seletor de calendário) e descrição opcional (com atalhos: *Tesouro Selic*, *CDB*, *Poupança*, *Reserva*, *LCI/LCA*).
  - Edição e exclusão com confirmação.
- **Saldo corrigido (juros compostos pro rata die)**
  - Cada aporte rende da sua data até hoje pelos dias corridos usando a taxa mensal equivalente da Selic atual.
  - Exibe total aportado, rendimentos acumulados, saldo atual estimado e percentual acumulado.
- **Aporte mensal recorrente e meta**
  - Configure seu **aporte mensal planejado** e **meta (valor objetivo)**.
  - Projeção mês a mês (`saldo = saldo anterior × (1 + taxa mensal) + aporte`) indicando em quantos meses a meta será atingida e a data estimada.
- **Simulador em tempo real**
  - Sliders e campos numéricos para valor inicial, aporte mensal, prazo (anos) e meta.
  - Gráfico de linha com 3 curvas: **Só aportes**, **Aportes + rendimentos** e **Meta**.
  - Usa a Selic do Banco Central por padrão, com opção **Usar outra taxa**.
- **Histórico e evolução**
  - Gráfico do saldo mês a mês desde o primeiro aporte até hoje.
  - Tabela ano a ano (aportado no ano, rendimentos no ano e saldo ao fim do ano).
- **Renda passiva estimada**
  - Mostra quanto o saldo atual renderia por mês apenas com a Selic, sem novos aportes.
- **Exportar e compartilhar**
  - Compartilhamento de resumo em texto e exportação dos aportes em **CSV** (UTF-8 com BOM, separador `;`, compatível com Excel em português).
- **Privacidade, tema e acessibilidade**
  - Sem login, sem anúncios, sem rastreamento; única requisição externa é à API pública do BCB.
  - Suporte a tema **Claro**, **Escuro** e **Automático do sistema**, além de respeitar o tamanho de fonte do sistema.

---

## Estrutura do Projeto (MVVM simples)

```text
app/src/main/java/com/meusaportes/app/
├── MeusAportesApp.kt                 # Application e AppContainer (DI simples)
├── MainActivity.kt                   # Scaffold Material 3 + Navegação inferior
├── data/
│   ├── local/
│   │   ├── AporteEntity.kt           # Entidade Room
│   │   ├── AporteDao.kt              # DAO (CRUD + Flow)
│   │   ├── AppDatabase.kt            # Banco SQLite local (meus_aportes.db)
│   │   └── PreferencesRepository.kt  # DataStore (cache Selic, meta, tema)
│   ├── remote/
│   │   └── BcbSelicService.kt        # Cliente OkHttp + kotlinx.serialization para BCB SGS
│   └── repository/
│       └── AportesRepository.kt      # Orquestração local + fallback offline
├── domain/
│   ├── CalculadoraFinanceira.kt      # Fórmulas de juros compostos, meta, simulador e tabela anual
│   ├── FormatadoresBr.kt             # Formatação R$, %, datas e parser numérico pt-BR
│   └── ExportadorDados.kt            # Geração do resumo em texto e arquivo CSV
└── ui/
    ├── theme/Theme.kt                # Paleta Material 3 (Claro / Escuro)
    ├── viewmodel/MeusAportesViewModel.kt
    ├── components/
    │   ├── ComponentesComuns.kt      # Banner Selic + aviso de estimativa bruta
    │   └── GraficosCompose.kt        # Gráficos responsivos em Compose Canvas
    ├── screens/
    │   ├── InicioScreen.kt
    │   ├── AportesScreen.kt
    │   ├── SimuladorScreen.kt
    │   └── EvolucaoScreen.kt
    └── util/CompartilhamentoHelper.kt
```

---

## Como compilar e gerar os APKs

### Pré-requisitos
- **JDK 17 ou 21**
- **Android SDK** com `compileSdk 35` e `ANDROID_HOME` configurado

### Rodar testes unitários
```bash
./gradlew testDebugUnitTest
```

### Gerar APK Debug
```bash
./gradlew assembleDebug
```
Arquivo gerado:
`app/build/outputs/apk/debug/app-debug.apk`

### Gerar APK Release
```bash
./gradlew assembleRelease
```
Arquivo gerado:
`app/build/outputs/apk/release/app-release.apk`

#### Assinatura própria para distribuição (opcional)
Por padrão, se `keystore.properties` não existir na raiz do projeto, o `assembleRelease` utiliza a chave de debug local apenas para permitir instalação direta em testes. Para assinar com sua própria chave de produção (por exemplo, para Google Play):

1. Gere uma keystore:
   ```bash
   keytool -genkey -v -keystore meus-aportes-release.jks -keyalg RSA -keysize 2048 -validity 10000 -alias meusaportes
   ```
2. Crie o arquivo `keystore.properties` na raiz do projeto (ignorado pelo Git):
   ```properties
   storeFile=../meus-aportes-release.jks
   storePassword=SUA_SENHA
   keyAlias=meusaportes
   keyPassword=SUA_SENHA
   ```
3. Execute `./gradlew assembleRelease`.

---

## Como instalar o APK no celular Android

1. Baixe o APK mais recente na aba **[Releases do GitHub](https://github.com/anewbies/meus-aportes/releases/latest)** (ou transfira o `app-release.apk` compilado localmente para o seu celular).
2. No celular, abra o gerenciador de arquivos (ex.: **Files do Google** ou **Meus Arquivos**) e toque no arquivo `.apk`.
3. Caso o Android peça permissão para instalar aplicativos de fora da Play Store:
   - Toque em **Configurações** no aviso exibido (ou acesse **Configurações → Apps → Acesso especial → Instalar apps desconhecidos**).
   - Selecione o aplicativo que você usou para abrir o APK (por exemplo, *Files*, *Chrome* ou *WhatsApp*) e ative **Permitir desta fonte**.
4. Volte e toque em **Instalar**.
5. Após concluir, abra **Meus Aportes** na tela inicial do aparelho. (Se quiser, depois da instalação você pode desativar novamente a opção "Instalar apps desconhecidos".)
