# Deep Engineering 0.1.0 — Fabric / Minecraft 1.21.1

Industrial mining and metallurgy. Java 21, Fabric Loader 0.16.10+, Fabric API 0.115.6+1.21.1. Install the remapped JAR from Actions alongside Fabric API in both client and dedicated server mods folders.

## Игровой процесс

- Четыре металла: олово (Y 0…96), свинец (−48…40), серебро (−56…16), вольфрам (−60…−24). Генерация в новых чанках Overworld, обычные и глубинные варианты. Вольфрам требует алмазной кирки; остальные руды — железной.
- Переплавляйте руду, сырьё и дроблёное сырьё в обычной печи или плавильной печи. Дробилка удваивает сырую руду (1 → 2), затем переплавляйте результат.
- Создайте бронзу из 3 медных и 1 оловянного слитка, пластины, шестерни, головку и корпус. Рецепты появляются в книге рецептов при получении компонентов.
- Угольный бур: 100 тиков на блок (5 секунд при 20 TPS), железный уровень добычи, 1 единица топлива.
- Усиленный бур: 40 тиков (2 секунды), алмазный уровень добычи, 2 единицы топлива.
- Дробилка: 80 тиков (4 секунды) на сырой металл, 1 единица топлива.
- Уголь/древесный уголь дают 8 единиц топлива, угольный блок — 80.
- Ставьте бур на поверхности рядом с местом добычи. Его передняя сторона направлена туда, куда вы смотрите при установке. Он бурит соседний столб вниз, начиная на один блок ниже основания. Верхний блок столба на высоте машины не затрагивается.
- ПКМ открывает 27 слотов. Первый — топливо, у дробилки второй — сырая руда, остальные — выход. Shift+ПКМ пустой рукой: статус. Воронки сверху/сбоку подают материалы, снизу забирают продукцию.
- Редстоун останавливает машину. Бур не создаёт руду из воздуха, пропускает пустоты, не ломает жидкости, блоки с BlockEntity, неподходящие для кирки и непробиваемые блоки. Глубина, остаток топлива и инвентарь сохраняются; незавершённый цикл после перезапуска начинается заново. Машины не загружают чанки принудительно.
- Права приватов сторонних модов не интегрированы: используйте в доверенных мирах, пока не добавлена поддержка защиты территорий. Встроенный бур не начисляет опыт за добычу.

## Build / тестирование

Install JDK 21 and Gradle 8.8. Run `gradle build` then use `build/libs/deep-engineering-0.1.0.jar` (not the sources JAR). Run `gradle runClient` to play in a development environment, `gradle runGameTest` to execute server tests. The build generates original pixel textures with the included Java generator.

GitHub Actions compiles the mod, uploads the remapped JAR, and runs four server GameTests (real mining, crushing, fuel gating, advanced drill). The first green run is the verification gate. Manual client checks: place machines, inspect textures and GUI, craft survival recipes, generate new chunks, test hoppers and redstone, save/reload.
