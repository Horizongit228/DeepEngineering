# Deep Engineering 0.4.0 — Fabric / Minecraft 1.21.1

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

## 0.4.0 — Shaft & Charges

Шахтопроходческая машина: разместите контроллер на краю будущей шахты, лицом в сторону проходки. Центр шахты на два блока впереди; проходка 3×3 начинается ниже уровня контроллера. За цикл в 20 тиков добывается один блок, расход 2 единицы топлива. Слот 1 — уголь, слот 2 — обычные лестницы (необязательно), слоты 3–27 — выход. Лестница автоматически устанавливается на ближайшую стенку при наличии твёрдой опоры и запаса. Пустые слои пропускаются, перед работой проверяется весь текущий слой. Машина останавливается перед водой, лавой, контейнерами, зарядами, бедроком, незагруженными чанками и неподходящими блоками. Редстоун — пауза. Для безопасного спуска проверьте наличие лестниц и вход, не спускайтесь в работающую шахту.

Шесть размещаемых игровых зарядов: карьерный TNT (мощность 4.5, таймер 3 с), тяжёлый TNT (7, 4 с), глубинный TNT (9.5, 5 с); лёгкая шашка (3, 2 с), шахтная шашка (4.5, 2.5 с), глубинная шашка (6, 3 с). Активация огнивом, огненным зарядом, горящей стрелой или редстоуном. При взрыве соседних зарядов запускается цепная реакция с сокращённым таймером. Заряды остаются на месте во время отсчёта и светятся; шашки имеют уменьшенную модель. Удаление активированного блока до взрыва обезвреживает его без возврата предмета. Реализовано только в игровой механике Minecraft, используются стандартные взрывы движка.

## 0.4.0 — Blueprints

Четыре расходуемых чертежа: угольная буровая, усиленная буровая, дробильная линия, шахтная станция. Каждый крафтится из соответствующей машины, 2 воронок, 2 сундуков и бумаги. ПКМ по верхней стороне блока ставит пять рабочих блоков, ориентированных по взгляду игрока. Верхний сундук подаёт уголь и материалы (для дробилки — сырьё, для шахтной машины — лестницы), нижняя воронка выводит продукцию в боковой сундук. Места установки должны быть пустыми и загруженными; постройка не заменяет существующие блоки. В выживании чертёж расходуется. Чертёж не включает топливо. Внешние системы приватов не интегрированы.

Все восемь руд используют точные исходные пиксели камня и глубинного сланца из клиентского JAR Minecraft 1.21.1 с приглушёнными вкраплениями металлов. Генератор не распространяет исходный клиентский JAR. Перерисованы 24 текстуры зарядов 16×16, включая активные варианты.

## 0.4.0 — Quarry Age
- Малый карьер: до 32×32, 2 блока/с, железный уровень; промышленный: до 128×128, до 15 блоков/с; мега: до 512×512, до 160 блоков/с (при 20 TPS, если хватает топлива и места). Последние два имеют алмазный уровень. 1 уголь на 8 добытых блоков.
- Поставьте маркеры на одной высоте. Геодезическим планшетом Shift+ПКМ по первому маркеру, затем ПКМ по остальным в порядке границы. Две точки — прямоугольник; 3–32 — простой многоугольник, в том числе вогнутый. Shift+ПКМ по другому блоку ниже маркеров задаёт нижнюю Y, по умолчанию дно мира. ПКМ планшетом по карьеру снаружи области применяет разметку и начинает проходку при наличии топлива. Повторное применение сбрасывает курсор. ПКМ — инвентарь, Shift+ПКМ пустой рукой — статус.
- Машина работает по слоям и не подгружает чанки. Останавливается на незагруженном целевом чанке, при заполнении выхода, без топлива или по редстоуну. Пропускает жидкости, блоки с инвентарями, заряды, неподходящие материалы и бедрок. Не учитывает приваты других модов. Добыча начинается на один блок ниже маркеров.
- Предметные трубы соединяются автоматически; извлекающую трубу ставьте на грань источника, из которой разрешён вывод (для карьера — снизу или сбоку, для старого бура — снизу). Обычные трубы служат соединениями. Извлекающая — 1 предмет / 8 тиков; скоростная — до 8 / 4 тика. Маршрут до 256 труб, учитывает доступность слотов и стороны инвентарей. Частицы показывают перемещение; передача происходит атомарно, без отдельных летящих сущностей. Редстоун отключает извлечение.
- Карьерный склад: 216 слотов (4 страницы, до 13 824 предметов); промышленный силос: 864 слота (16 страниц, до 55 296 предметов). Оба принимают разные типы предметов. Shift+ПКМ переключает страницу, затем ПКМ открывает её; трубы и воронки используют все слоты.
- В новых чанках подходящих биомов редкая генерация террасированных открытых карьеров двух форм (21×21 / до 27×27, до 15 блоков глубиной) с гравийным съездом. Это worldgen feature, не структура для /locate. При неподходящем рельефе или жидкости генерация отменяется.

### Жидкости и энергия
- Жидкостные трубы соединяют насос и резервуар. Установите насос лицом к источнику воды/лавы или другому резервуару; насос забирает по одному ведру за 10 тиков при наличии топлива или 40 DE. Не смешивает разные жидкости. Резервуар хранит до 128 вёдер, ПКМ с ведром заполняет или опустошает его. Резервуар теряет жидкость при разрушении.
- Угольный генератор: уголь даёт 160 DE, угольный блок 1600 DE; буфер 6400 DE. Кабели передают до 640 DE за 4 тика по сети до 256 кабелей. Все буры, дробилки, шахтные и карьерные машины принимают DE (20 DE на единицу прежнего топлива). Встроенные буферы 16 000 DE; насос принимает DE и может работать на угле напрямую.
- У карьерных машин вывод доступен снизу и с боков, что позволяет подключить несколько скоростных извлекающих труб. Верх принимает топливо. Трубы имеют полупрозрачные текстуры и отдельные модели соединений. Сети жидкости и DE пока внутренние, без поддержки сторонних энергетических/жидкостных API.

## Build / тестирование

Install JDK 21 and Gradle 8.8. Run `gradle build` then use `build/libs/deep-engineering-0.4.0.jar` (not the sources JAR). Run `gradle runClient` to play in a development environment, `gradle runGameTest` to execute server tests. The build generates original pixel textures with the included Java generator.

GitHub Actions compiles the mod, uploads the remapped JAR, and runs seventeen server GameTests (real mining, crushing, fuel gating, advanced drill, shaft excavation and obstacle handling, charge fuse and redstone ignition). The first green run is the verification gate. Manual client checks: place machines, inspect textures and GUI, craft survival recipes, generate new chunks, test hoppers and redstone, save/reload.

## 0.4.1 — animated extraction and interoperability
- Client-side rotating 3D cutting head and vertical suspension follow the actual mined position; interpolated updates every four ticks, no extra item entities, no inventory data in visual packets. The controller must be within the client's tracked chunks.
- Fabric Transfer API for item networks and tanks, including partial bucket transactions and other fluid variants. Existing water/lava bucket NBT migrates automatically. Pumps can move fluid from other API storages. Tank bucket interactions remain water/lava only.
- Team Reborn Energy 4.1.0 is bundled as a nested mod. External energy API uses the original DE buffer, 1 DE = 1 API unit. Generator exports to compatible consumers; machines accept external sources. No duplication of stored energy, rollback supported.
- Worldgen uses a surface height placement before biome selection. Server-side carving uses the runtime heightmap when invoked manually.

The GameTests additionally carve six seeded synthetic terrain profiles and verify head coordinates. CI starts a real client under Xvfb/Mesa and checks baked block-state models after the title screen resource reload. This is a startup/model smoke check, not a human visual inspection of a live quarry or a multi-world natural-generation benchmark.

## 0.4.2 — Client startup hotfix
The client smoke test accepts first-run accessibility and onboarding screens after resources finish loading, rather than waiting only for TitleScreen. CI uses a null OpenAL backend and installs the Linux narrator library. Rendering skips quarry heads outside loaded client chunks. No registry IDs or saved data formats changed.

## 0.5.0 — Natural quarries and rapid deployment
- Natural quarry is now a registered multi-chunk structure: /locate structure deep_engineering:natural_quarry. New terrain only. Random-spread spacing 24 chunks, separation 8; biome and relief checks may reject a site. Two excavation shapes, up to 47×47 and 21 deep, stone terraces and a cobblestone haul ramp. The former feature is retained for /place feature but no longer injected into biomes.
- Three quick quarry blueprints (8×8, 16×16, 32×32 presets) are crafted from the corresponding quarry, depot, express extraction pipe, paper and three machine casings. Right-click a block facing the desired pit. The station searches up to 12 levels for free space, places a three-block foundation and working quarry/pipe/depot, automatically assigns the area and depth to world bottom. Add fuel or energy. Works on uneven ground without flattening it, requires loaded chunks, permission and clear space. Mining top is the maximum surface height capped at 16 above the clicked block. Full polygon survey remains available. No third-party claim integration.
