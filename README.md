# ProSet

App Android nativo de academia e nutrição simplificada.

- Kotlin + Jetpack Compose + Material Design 3 (dark mode)
- Triagem: IMC, TMB (Mifflin-St Jeor), TDEE, volume semanal seguro
- Treino 1-toque (OK) com cronômetro, vibração e alerta sonoro
- Dieta em 3–5 refeições com gramas de P/C/G e sugestões práticas
- Room 100% offline + DataStore

## Arquitetura

```
app/src/main/java/com/proset/app/
  ProSetApplication.kt              ← AppContainer (Room, DataStore, RestCue)
  MainActivity.kt
  domain/
    model/Models.kt                 ← User profile (RoutineConfig), DietPlan, MealPlan
    screening/ScreeningEngine.kt    ← IMC, TMB, TDEE, volume, descanso por idade
    nutrition/DietPlanner.kt        ← 3–5 refeições + sugestões
    generator/RoutineGenerator.kt   ← Full Body, AB, ABC, ABCD, ABCDE, PHUL
    catalog/ExerciseCatalog.kt
    catalog/ExerciseDemos.kt        ← YouTube / GIF
  data/
    local/ProSetDatabase.kt         ← Room v2
    local/entity/Entities.kt        ← Workout, Exercise, Set, LoadHistory
    local/entity/ProfileEntities.kt ← User, DietPlan, DietMeal
    local/dao/WorkoutDao.kt
    local/dao/UserDietDao.kt
    repository/WorkoutRepository.kt
    repository/DietRepository.kt
    prefs/UserPreferencesRepository.kt
  platform/RestCue.kt               ← vibração + tom no fim do descanso
  ui/
    today/TodayScreen.kt            ← treino do dia, checklist, cronômetro
    nutrition/NutritionScreen.kt
    setup/SetupScreen.kt            ← triagem guiada
    routine/  history/  settings/
```

### Entidades Room

| Conceito  | Tabela            | Classe               |
|-----------|-------------------|----------------------|
| User      | `users`           | `UserEntity`         |
| Workout   | `workout_days`    | `WorkoutDayEntity`   |
| Exercise  | `workout_exercises` | `WorkoutExerciseEntity` |
| DietPlan  | `diet_plans`      | `DietPlanEntity`     |
| DietMeal  | `diet_meals`      | `DietMealEntity`     |

Cargas do treino anterior preenchem as séries via `load_history`.

## Instalar no celular

O ProSet é um app Android. Abrir esta página no navegador **não** instala o aplicativo.

1. No GitHub, abra **Releases** e baixe `app-debug.apk` (ou o APK da versão).
2. No celular: **Configurações → Segurança → Instalar apps desconhecidos** e permita o navegador ou o app de arquivos.
3. Abra o APK e toque em **Instalar**.
4. Na primeira vez o ProSet pergunta corpo, rotina, se você quer comida junto e o objetivo. Depois disso o treino do dia aparece em **Hoje**.

Requisitos: Android 8.0 ou mais novo. Os vídeos dos exercícios precisam de internet. Sem internet o treino, a água e o histórico continuam no aparelho.

Quem só quer musculação escolhe **Só treino** no cadastro. Dá para ligar a nutrição depois em **Ajustes**.

## Gerar o APK

### Android Studio

1. Abra esta pasta no Android Studio.
2. Aguarde o Gradle Sync (JDK 17).
3. **Build > Build Bundle(s) / APK(s) > Build APK(s)**.
4. APK: `app/build/outputs/apk/debug/app-debug.apk`.

### Terminal

```powershell
.\gradlew.bat assembleDebug
```

O APK de debug instala como `com.proset.app.debug`.

## Prévia no navegador

A prévia (`preview/proset.html`) serve para ver a tela. Não substitui o APK.

```
preview/proset.html
```

## GIFs de execução

Coloque arquivos em `app/src/main/assets/gifs/` com o **id** do exercício (`supino_reto.gif`). Sem o arquivo, o app usa o vídeo/thumbnail do movimento.
