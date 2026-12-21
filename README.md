# ARCANE LEGACY — O Legado dos Poderes
Mod de RPG para **Minecraft Java 1.20.1 (Fabric)**.

## Como compilar
1. Instale o **JDK 17**.
2. Na pasta do projeto: `./gradlew build` (Windows: `gradlew.bat build`).
3. O mod fica em `build/libs/arcane-legacy-1.0.0.jar` → coloque em `.minecraft/mods` junto com **Fabric Loader 0.15+** e **Fabric API 0.92.2+1.20.1**.
Para testar direto: `./gradlew runClient`.
(Para abrir em IDE: importe como projeto Gradle no IntelliJ IDEA.)

## Como jogar
* Ache o **Núcleo Arcano** (baús de masmorras, minas, templos, fortalezas, cidade antiga, bastiões...). Segure o botão direito 2,5 s: sua classe é escolhida segundo o ambiente (Nether → Infernal, neve → Glacial, floresta → Natureza, tempestade → Tempestade, subsolo → Abismo, dia a céu aberto → Divino, vida baixa → Sanguíneo, End → Cósmico).
* **K** menu (5 abas) • **Z X C V B** habilidades • **G** transformação.
* Matar monstros dá XP arcano; cada nível = 3 pontos de atributo (aba Evolução).
* Armas (Lâmina/Lança/Cajado × 6 raridades) evoluem até +10 com Essência Arcana e Coração de Chefe (aba Arsenal). Botão direito = habilidade da arma.
* Chefes: Selo (receita sem forma) ou ovo no criativo. Soltam Coração de Chefe, Essências e armas Épicas+.

## Comandos de teste (OP)
`/arcane awaken <classe>` • `/arcane level <1-100>` • `/arcane xp <n>` • `/arcane reset`

## Regenerar texturas / dados
`python3 tools/gen_assets.py` (precisa de Pillow + numpy) e `python3 tools/gen_data.py`.
